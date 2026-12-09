package com.example.aranya.data.maps

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.offline.OfflineGeometryRegionDefinition
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.offline.OfflineRegion
import org.maplibre.android.offline.OfflineRegionError
import org.maplibre.android.offline.OfflineRegionStatus
import org.maplibre.android.offline.OfflineTilePyramidRegionDefinition
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.milliseconds

enum class MapDownloadStartResult {
    STARTED,
    ALREADY_ACTIVE,
    INSUFFICIENT_STORAGE,
    NO_NETWORK,
    EXCEEDS_PROVIDER_LIMIT,
    REGION_NOT_FOUND
}

class MapDownloadManager(
    private val context: Context,
    private val db: AranyaMapDatabaseHelper,
    private val overpassClient: OsmOverpassClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dbDispatcher = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "AranyaMapDbWriter").apply { isDaemon = true }
    }.asCoroutineDispatcher()
    private val dbScope = CoroutineScope(SupervisorJob() + dbDispatcher)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val activeObservers = ConcurrentHashMap<String, OfflineRegion>()
    private val activePostTileJobs = ConcurrentHashMap<String, Job>()
    private val activeRetryJobs = ConcurrentHashMap<String, Job>()

    private val _regions = MutableStateFlow<List<OfflineMapRegion>>(emptyList())
    val regions: StateFlow<List<OfflineMapRegion>> = _regions.asStateFlow()

    init {
        MapLibreInitializer.ensureInitialized(context)
        db.seedPredefinedRegionsIfMissing(PredefinedIndiaRegionsCatalog.toInitialOfflineRegions())
        reloadRegionsAndReconcile()
    }

    fun getAvailableDeviceBytes(): Long {
        return runCatching {
            StatFs(context.filesDir.path).availableBytes
        }.getOrDefault(0L)
    }

    fun isNetworkConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun refreshRegions() {
        _regions.value = db.getAllRegions()
    }

    private fun reloadRegionsAndReconcile() {
        val stored = db.getAllRegions()
        _regions.value = stored

        mainHandler.post {
            val offlineManager = OfflineManager.getInstance(context)
            offlineManager.listOfflineRegions(object : OfflineManager.ListOfflineRegionsCallback {
                override fun onList(offlineRegions: Array<OfflineRegion>?) {
                    val mlById = offlineRegions.orEmpty().associateBy { it.id }
                    scope.launch {
                        val updated = stored.map { region ->
                            val mlRegion = region.mapLibreRegionId?.let { mlById[it] }
                            if (region.status.isActiveTransfer) {
                                // Recover state after app restart cleanly
                                if (mlRegion != null) {
                                    val status = fetchRegionStatus(mlRegion)
                                    if (status != null && status.isComplete && region.poiCount > 0) {
                                        region.copy(
                                            status = MapDownloadStatus.INSTALLED,
                                            actualDownloadedBytes = status.completedResourceSize,
                                            completedResources = status.completedResourceCount,
                                            requiredResources = status.requiredResourceCount,
                                            errorMessage = null
                                        ).also { db.upsertRegion(it) }
                                    } else {
                                        region.copy(
                                            status = MapDownloadStatus.PAUSED,
                                            actualDownloadedBytes = status?.completedResourceSize ?: region.actualDownloadedBytes,
                                            completedResources = status?.completedResourceCount ?: region.completedResources,
                                            requiredResources = status?.requiredResourceCount ?: region.requiredResources,
                                            errorMessage = "Paused after app restart. Tap Resume to finish."
                                        ).also { db.upsertRegion(it) }
                                    }
                                } else {
                                    region.copy(
                                        status = MapDownloadStatus.PAUSED,
                                        errorMessage = "Download interrupted. Tap Resume to continue."
                                    ).also { db.upsertRegion(it) }
                                }
                            } else if (region.routingStatus == RoutingDataStatus.DOWNLOADING) {
                                region.copy(
                                    routingStatus = if (region.routingEdgeCount > 0) {
                                        RoutingDataStatus.INSTALLED
                                    } else {
                                        RoutingDataStatus.NOT_DOWNLOADED
                                    }
                                ).also { db.upsertRegion(it) }
                            } else {
                                region
                            }
                        }
                        _regions.value = updated
                    }
                }

                override fun onError(error: String) {
                    // Keep persisted SQLite snapshot if MapLibre listing fails
                }
            })
        }
    }

    fun startPredefinedDownload(
        regionId: String,
        includeRouting: Boolean,
        detailLevelOverride: MapDetailLevel? = null,
        styleUrl: String = MapProviderConstants.STYLE_LIBERTY
    ): MapDownloadStartResult {
        val region = _regions.value.firstOrNull { it.id == regionId }
            ?: return MapDownloadStartResult.REGION_NOT_FOUND
        if (region.status.isActiveTransfer) return MapDownloadStartResult.ALREADY_ACTIVE

        val chosenDetail = detailLevelOverride ?: region.detailLevel
        val estimate = IndiaGeographyCatalog.calculateIntelligentEstimate(
            selectionMethod = region.selectionMethod,
            polygon = region.effectivePolygon,
            detailLevel = chosenDetail,
            includeRouting = includeRouting,
            availableDeviceBytes = getAvailableDeviceBytes(),
            existingInstalledRegions = _regions.value.filter { it.id != regionId },
            styleUrl = styleUrl,
            radiusKm = region.radiusKm
        )

        if (!estimate.withinProviderTileLimit || !estimate.withinProviderSizeLimit) {
            return MapDownloadStartResult.EXCEEDS_PROVIDER_LIMIT
        }
        if (!estimate.hasEnoughStorage) {
            return MapDownloadStartResult.INSUFFICIENT_STORAGE
        }
        if (!isNetworkConnected()) {
            return MapDownloadStartResult.NO_NETWORK
        }

        val queued = region.copy(
            detailLevel = chosenDetail,
            minZoom = chosenDetail.minZoom,
            maxZoom = chosenDetail.maxZoom,
            estimatedTileCount = estimate.tileCount,
            reusedTileCount = estimate.reusedExistingTiles,
            estimatedTotalBytes = estimate.totalEstimatedBytes,
            styleUrl = styleUrl,
            status = MapDownloadStatus.QUEUED,
            errorMessage = null
        )
        persistAndPublish(queued)
        MapDownloadService.start(context)
        launchTileDownload(queued, includeRouting = estimate.includeRouting, isUpdate = false)
        return MapDownloadStartResult.STARTED
    }

    fun startCustomAreaDownload(
        name: String,
        selectionMethod: AreaSelectionMethod,
        polygon: List<GeoPoint>,
        bounds: BoundingBox,
        radiusKm: Double?,
        detailLevel: MapDetailLevel,
        includeRouting: Boolean,
        styleUrl: String = MapProviderConstants.STYLE_LIBERTY
    ): MapDownloadStartResult {
        val effectivePolygon = if (polygon.size >= 3) {
            GeoGeometry.simplifyPolygon(polygon, maxPoints = 96)
        } else {
            GeoGeometry.createBoundingBoxPolygon(bounds)
        }
        val effectiveBounds = GeoGeometry.computePolygonBounds(effectivePolygon)
        val estimate = IndiaGeographyCatalog.calculateIntelligentEstimate(
            selectionMethod = selectionMethod,
            polygon = effectivePolygon,
            detailLevel = detailLevel,
            includeRouting = includeRouting,
            availableDeviceBytes = getAvailableDeviceBytes(),
            existingInstalledRegions = _regions.value,
            styleUrl = styleUrl,
            radiusKm = radiusKm
        )
        if (!estimate.withinProviderTileLimit || !estimate.withinProviderSizeLimit) {
            return MapDownloadStartResult.EXCEEDS_PROVIDER_LIMIT
        }
        if (!estimate.hasEnoughStorage) {
            return MapDownloadStartResult.INSUFFICIENT_STORAGE
        }
        if (!isNetworkConnected()) {
            return MapDownloadStartResult.NO_NETWORK
        }

        // Prevent duplicate identical active custom download
        val duplicate = _regions.value.firstOrNull {
            it.isCustomArea && it.status.isActiveTransfer &&
                kotlin.math.abs(it.bounds.centerLat - effectiveBounds.centerLat) < 0.005 &&
                kotlin.math.abs(it.bounds.centerLon - effectiveBounds.centerLon) < 0.005
        }
        if (duplicate != null) return MapDownloadStartResult.ALREADY_ACTIVE

        val cleanName = name.trim().ifBlank {
            when (selectionMethod) {
                AreaSelectionMethod.RADIUS -> String.format(
                    java.util.Locale.US,
                    "Radius %.0f km (%.2f, %.2f)",
                    radiusKm ?: 15.0,
                    effectiveBounds.centerLat,
                    effectiveBounds.centerLon
                )
                else -> String.format(
                    java.util.Locale.US,
                    "%s (%.2f, %.2f)",
                    selectionMethod.shortLabel,
                    effectiveBounds.centerLat,
                    effectiveBounds.centerLon
                )
            }
        }
        val radiusSummary = if (selectionMethod == AreaSelectionMethod.RADIUS && radiusKm != null) {
            " · ${String.format(java.util.Locale.US, "%.0f km", radiusKm)} radius"
        } else ""
        val customRegion = OfflineMapRegion(
            id = "custom_${System.currentTimeMillis()}",
            name = cleanName,
            macroGroup = null,
            subtitle = "${selectionMethod.shortLabel}$radiusSummary · ${detailLevel.label}",
            coverageDescription = buildString {
                append("Area ~${estimate.areaKm2.toInt()} km² · ${estimate.tileCount} tiles")
                if (estimate.reusedExistingTiles > 0L) {
                    append(" (${estimate.reusedExistingTiles} reused)")
                }
            },
            bounds = effectiveBounds,
            minZoom = detailLevel.minZoom,
            maxZoom = detailLevel.maxZoom,
            detailLevel = detailLevel,
            polygon = effectivePolygon,
            selectionMethod = selectionMethod,
            radiusKm = radiusKm,
            isCustomArea = true,
            styleUrl = styleUrl,
            estimatedTileCount = estimate.tileCount,
            reusedTileCount = estimate.reusedExistingTiles,
            estimatedTotalBytes = estimate.totalEstimatedBytes,
            status = MapDownloadStatus.QUEUED
        )
        persistAndPublish(customRegion)
        MapDownloadService.start(context)
        launchTileDownload(customRegion, includeRouting = estimate.includeRouting, isUpdate = false)
        return MapDownloadStartResult.STARTED
    }

    fun pauseDownload(regionId: String) {
        activeRetryJobs.remove(regionId)?.cancel()
        activePostTileJobs.remove(regionId)?.cancel()
        val mlRegion = activeObservers[regionId]
        if (mlRegion != null) {
            mainHandler.post {
                mlRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
            }
        }
        updateRegion(regionId) { current ->
            if (current.status.isActiveTransfer) {
                current.copy(
                    status = MapDownloadStatus.PAUSED,
                    errorMessage = null
                )
            } else {
                current
            }
        }
    }

    fun resumeOrRetryDownload(regionId: String, includeRouting: Boolean = false): MapDownloadStartResult {
        val region = _regions.value.firstOrNull { it.id == regionId }
            ?: return MapDownloadStartResult.REGION_NOT_FOUND
        if (region.status.isActiveTransfer) return MapDownloadStartResult.ALREADY_ACTIVE
        if (getAvailableDeviceBytes() < region.estimatedTotalBytes + STORAGE_BUFFER_BYTES) {
            return MapDownloadStartResult.INSUFFICIENT_STORAGE
        }
        if (!isNetworkConnected()) {
            return MapDownloadStartResult.NO_NETWORK
        }

        activeRetryJobs.remove(regionId)?.cancel()
        val resumed = region.copy(status = MapDownloadStatus.QUEUED, errorMessage = null)
        persistAndPublish(resumed)
        MapDownloadService.start(context)

        val existingId = region.mapLibreRegionId
        if (existingId != null) {
            mainHandler.post {
                OfflineManager.getInstance(context).getOfflineRegion(
                    existingId,
                    object : OfflineManager.GetOfflineRegionCallback {
                        override fun onRegion(offlineRegion: OfflineRegion) {
                            attachObserverAndStart(resumed, offlineRegion, includeRouting, isUpdate = false)
                        }

                        override fun onRegionNotFound() {
                            launchTileDownload(resumed, includeRouting, isUpdate = false)
                        }

                        override fun onError(error: String) {
                            launchTileDownload(resumed, includeRouting, isUpdate = false)
                        }
                    }
                )
            }
        } else {
            launchTileDownload(resumed, includeRouting, isUpdate = false)
        }
        return MapDownloadStartResult.STARTED
    }

    fun updateRegionPackage(regionId: String): MapDownloadStartResult {
        val region = _regions.value.firstOrNull { it.id == regionId }
            ?: return MapDownloadStartResult.REGION_NOT_FOUND
        if (region.status.isActiveTransfer) return MapDownloadStartResult.ALREADY_ACTIVE
        if (!isNetworkConnected()) return MapDownloadStartResult.NO_NETWORK
        if (getAvailableDeviceBytes() < region.estimatedTotalBytes + STORAGE_BUFFER_BYTES) {
            return MapDownloadStartResult.INSUFFICIENT_STORAGE
        }

        val includeRouting = region.routingStatus == RoutingDataStatus.INSTALLED
        val updating = region.copy(
            status = MapDownloadStatus.QUEUED,
            errorMessage = null
        )
        persistAndPublish(updating)
        MapDownloadService.start(context)

        val oldId = region.mapLibreRegionId
        if (oldId != null) {
            mainHandler.post {
                OfflineManager.getInstance(context).getOfflineRegion(
                    oldId,
                    object : OfflineManager.GetOfflineRegionCallback {
                        override fun onRegion(offlineRegion: OfflineRegion) {
                            offlineRegion.delete(object : OfflineRegion.OfflineRegionDeleteCallback {
                                override fun onDelete() {
                                    launchTileDownload(updating.copy(mapLibreRegionId = null), includeRouting, isUpdate = true)
                                }

                                override fun onError(error: String) {
                                    launchTileDownload(updating.copy(mapLibreRegionId = null), includeRouting, isUpdate = true)
                                }
                            })
                        }

                        override fun onRegionNotFound() {
                            launchTileDownload(updating.copy(mapLibreRegionId = null), includeRouting, isUpdate = true)
                        }

                        override fun onError(error: String) {
                            launchTileDownload(updating.copy(mapLibreRegionId = null), includeRouting, isUpdate = true)
                        }
                    }
                )
            }
        } else {
            launchTileDownload(updating, includeRouting, isUpdate = true)
        }
        return MapDownloadStartResult.STARTED
    }

    fun cancelDownload(regionId: String) {
        activeRetryJobs.remove(regionId)?.cancel()
        activePostTileJobs.remove(regionId)?.cancel()
        val mlRegion = activeObservers.remove(regionId)
        val storedMlId = _regions.value.firstOrNull { it.id == regionId }?.mapLibreRegionId
        val targetId = mlRegion?.id ?: storedMlId

        if (mlRegion != null) {
            mainHandler.post {
                mlRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                mlRegion.delete(object : OfflineRegion.OfflineRegionDeleteCallback {
                    override fun onDelete() = Unit
                    override fun onError(error: String) = Unit
                })
            }
        } else if (targetId != null) {
            deleteMapLibreRegionById(targetId)
        }

        dbScope.launch {
            db.deletePoisForRegion(regionId)
            val current = _regions.value.firstOrNull { it.id == regionId } ?: return@launch
            if (current.isCustomArea) {
                db.deleteCustomRegionRow(regionId)
                _regions.update { list -> list.filterNot { it.id == regionId } }
            } else {
                val reset = current.copy(
                    mapLibreRegionId = null,
                    actualDownloadedBytes = 0L,
                    completedResources = 0L,
                    requiredResources = 0L,
                    status = MapDownloadStatus.NOT_DOWNLOADED,
                    poiCount = 0,
                    errorMessage = null
                )
                db.upsertRegion(reset)
                _regions.update { list -> list.map { if (it.id == regionId) reset else it } }
            }
        }
    }

    /**
     * Deletes downloaded map region tiles, POIs, and optional routing graph.
     * Explicitly preserves Saved Destinations and User Markers.
     */
    fun deleteRegion(regionId: String) {
        activeRetryJobs.remove(regionId)?.cancel()
        activePostTileJobs.remove(regionId)?.cancel()
        activeObservers.remove(regionId)
        val region = _regions.value.firstOrNull { it.id == regionId } ?: return
        region.mapLibreRegionId?.let { deleteMapLibreRegionById(it) }

        dbScope.launch {
            db.deletePoisForRegion(regionId)
            db.deleteRoutingGraphForRegion(regionId)
            if (region.isCustomArea) {
                db.deleteCustomRegionRow(regionId)
                _regions.update { list -> list.filterNot { it.id == regionId } }
            } else {
                val reset = region.copy(
                    mapLibreRegionId = null,
                    actualDownloadedBytes = 0L,
                    completedResources = 0L,
                    requiredResources = 0L,
                    status = MapDownloadStatus.NOT_DOWNLOADED,
                    poiCount = 0,
                    routingStatus = RoutingDataStatus.NOT_DOWNLOADED,
                    routingBytes = 0L,
                    routingNodeCount = 0,
                    routingEdgeCount = 0,
                    lastUpdatedMs = null,
                    errorMessage = null
                )
                db.upsertRegion(reset)
                _regions.update { list -> list.map { if (it.id == regionId) reset else it } }
            }
        }
    }

    /**
     * Independently downloads the OSM highway/trail routing graph for [regionId]
     * without redownloading map tiles.
     */
    fun downloadRoutingData(regionId: String): MapDownloadStartResult {
        val region = _regions.value.firstOrNull { it.id == regionId }
            ?: return MapDownloadStartResult.REGION_NOT_FOUND
        if (region.routingStatus == RoutingDataStatus.DOWNLOADING) {
            return MapDownloadStartResult.ALREADY_ACTIVE
        }
        if (getAvailableDeviceBytes() < MapProviderConstants.ROUTING_ESTIMATE_BYTES + STORAGE_BUFFER_BYTES) {
            return MapDownloadStartResult.INSUFFICIENT_STORAGE
        }
        if (!isNetworkConnected()) {
            return MapDownloadStartResult.NO_NETWORK
        }

        updateRegion(regionId) {
            it.copy(routingStatus = RoutingDataStatus.DOWNLOADING, errorMessage = null)
        }
        MapDownloadService.start(context)

        scope.launch {
            if (region.effectiveAreaKm2 > MapProviderConstants.MAX_SINGLE_PASS_ROUTING_AREA_KM2) {
                updateRegion(regionId) {
                    it.copy(
                        routingStatus = RoutingDataStatus.UNAVAILABLE,
                        errorMessage = "Routing graph requires an area under 14,000 km² (select a city, radius, or smaller polygon)."
                    )
                }
                return@launch
            }
            try {
                val graph = overpassClient.fetchRegionRoutingGraph(region.bounds)
                if (graph.nodes.isEmpty() || graph.edges.isEmpty()) {
                    updateRegion(regionId) {
                        it.copy(
                            routingStatus = RoutingDataStatus.UNAVAILABLE,
                            errorMessage = "No routable OpenStreetMap road/trail segments found in this area."
                        )
                    }
                    return@launch
                }
                db.replaceRoutingGraphForRegion(regionId, graph.nodes, graph.edges)
                updateRegion(regionId) {
                    it.copy(
                        routingStatus = RoutingDataStatus.INSTALLED,
                        routingBytes = graph.rawPayloadBytes,
                        routingNodeCount = graph.nodes.size,
                        routingEdgeCount = graph.edges.size,
                        errorMessage = null
                    )
                }
            } catch (t: Throwable) {
                updateRegion(regionId) {
                    it.copy(
                        routingStatus = RoutingDataStatus.ERROR,
                        errorMessage = "Routing download failed: ${t.message ?: "Network error"}"
                    )
                }
            }
        }
        return MapDownloadStartResult.STARTED
    }

    fun deleteRoutingData(regionId: String) {
        scope.launch {
            db.deleteRoutingGraphForRegion(regionId)
            updateRegion(regionId) {
                it.copy(
                    routingStatus = RoutingDataStatus.NOT_DOWNLOADED,
                    routingBytes = 0L,
                    routingNodeCount = 0,
                    routingEdgeCount = 0
                )
            }
        }
    }

    private fun launchTileDownload(
        region: OfflineMapRegion,
        includeRouting: Boolean,
        isUpdate: Boolean
    ) {
        mainHandler.post {
            val definition = if (region.polygon.size >= 3) {
                OfflineGeometryRegionDefinition(
                    region.styleUrl,
                    GeoGeometry.toMapLibrePolygon(region.polygon),
                    region.minZoom,
                    region.maxZoom,
                    context.resources.displayMetrics.density,
                    false
                )
            } else {
                val latLngBounds = LatLngBounds.Builder()
                    .include(LatLng(region.bounds.north, region.bounds.east))
                    .include(LatLng(region.bounds.south, region.bounds.west))
                    .build()
                OfflineTilePyramidRegionDefinition(
                    region.styleUrl,
                    latLngBounds,
                    region.minZoom,
                    region.maxZoom,
                    context.resources.displayMetrics.density,
                    false
                )
            }

            val metadata = JSONObject()
                .put("id", region.id)
                .put("name", region.name)
                .toString()
                .toByteArray(Charsets.UTF_8)

            OfflineManager.getInstance(context).createOfflineRegion(
                definition,
                metadata,
                object : OfflineManager.CreateOfflineRegionCallback {
                    override fun onCreate(offlineRegion: OfflineRegion) {
                        val withMlId = region.copy(mapLibreRegionId = offlineRegion.id)
                        persistAndPublish(withMlId)
                        attachObserverAndStart(withMlId, offlineRegion, includeRouting, isUpdate)
                    }

                    override fun onError(error: String) {
                        updateRegion(region.id) {
                            it.copy(
                                status = MapDownloadStatus.ERROR,
                                errorMessage = "Unable to create offline region: $error"
                            )
                        }
                    }
                }
            )
        }
    }

    private fun attachObserverAndStart(
        region: OfflineMapRegion,
        offlineRegion: OfflineRegion,
        includeRouting: Boolean,
        isUpdate: Boolean
    ) {
        activeObservers[region.id] = offlineRegion
        activeRetryJobs.remove(region.id)?.cancel()
        var completionStarted = false
        var lastUiEmitMs = 0L
        var lastDbPersistMs = 0L
        var lastCompletedCount = -1L
        var retryAttempt = 0

        offlineRegion.setObserver(object : OfflineRegion.OfflineRegionObserver {
            override fun onStatusChanged(status: OfflineRegionStatus) {
                val currentStored = _regions.value.firstOrNull { it.id == region.id }
                if (currentStored?.status == MapDownloadStatus.PAUSED) return

                if (status.completedResourceCount > lastCompletedCount) {
                    lastCompletedCount = status.completedResourceCount
                    retryAttempt = 0
                }

                if (status.isComplete && !completionStarted) {
                    completionStarted = true
                    activeRetryJobs.remove(region.id)?.cancel()
                    offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                    activeObservers.remove(region.id)
                    finalizeAfterTilesComplete(
                        regionId = region.id,
                        status = status,
                        includeRouting = includeRouting,
                        isUpdate = isUpdate
                    )
                } else if (!status.isComplete) {
                    val now = System.currentTimeMillis()
                    val statusChanged = currentStored?.status != MapDownloadStatus.DOWNLOADING_TILES ||
                        currentStored.errorMessage != null
                    val shouldUpdateUi = statusChanged || now - lastUiEmitMs >= PROGRESS_UI_THROTTLE_MS
                    val shouldPersistDb = statusChanged || now - lastDbPersistMs >= PROGRESS_DB_THROTTLE_MS
                    if (!shouldUpdateUi && !shouldPersistDb) return

                    if (shouldUpdateUi) lastUiEmitMs = now
                    if (shouldPersistDb) lastDbPersistMs = now

                    updateRegion(region.id, persistToDb = shouldPersistDb) {
                        it.copy(
                            status = MapDownloadStatus.DOWNLOADING_TILES,
                            actualDownloadedBytes = status.completedResourceSize,
                            completedResources = status.completedResourceCount,
                            requiredResources = status.requiredResourceCount,
                            errorMessage = null
                        )
                    }
                }
            }

            override fun onError(error: OfflineRegionError) {
                val currentStored = _regions.value.firstOrNull { it.id == region.id }
                if (currentStored == null || currentStored.status == MapDownloadStatus.PAUSED) return

                if (isTransientTileError(error) &&
                    retryAttempt < MAX_TILE_RETRY_ATTEMPTS &&
                    isNetworkConnected()
                ) {
                    retryAttempt += 1
                    val attempt = retryAttempt
                    val backoffMs = (1_500L shl (attempt - 1)).coerceAtMost(8_000L)
                    offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                    updateRegion(region.id) {
                        it.copy(
                            status = MapDownloadStatus.DOWNLOADING_TILES,
                            errorMessage = "Server busy — retrying ($attempt/$MAX_TILE_RETRY_ATTEMPTS)…"
                        )
                    }
                    activeRetryJobs.remove(region.id)?.cancel()
                    activeRetryJobs[region.id] = scope.launch {
                        delay(backoffMs.milliseconds)
                        val latest = _regions.value.firstOrNull { it.id == region.id }
                        if (latest != null && latest.status == MapDownloadStatus.DOWNLOADING_TILES) {
                            mainHandler.post {
                                if (activeObservers[region.id] === offlineRegion) {
                                    offlineRegion.setDownloadState(OfflineRegion.STATE_ACTIVE)
                                }
                            }
                        }
                    }
                    return
                }

                activeRetryJobs.remove(region.id)?.cancel()
                offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                activeObservers.remove(region.id)
                updateRegion(region.id) {
                    it.copy(
                        status = MapDownloadStatus.ERROR,
                        errorMessage = formatTileErrorMessage(error, attemptCount = retryAttempt)
                    )
                }
            }

            override fun mapboxTileCountLimitExceeded(limit: Long) {
                activeRetryJobs.remove(region.id)?.cancel()
                offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                activeObservers.remove(region.id)
                updateRegion(region.id) {
                    it.copy(
                        status = MapDownloadStatus.ERROR,
                        errorMessage = "Device offline tile limit ($limit) exceeded. Delete unused regions first."
                    )
                }
            }
        })

        offlineRegion.setDownloadState(OfflineRegion.STATE_ACTIVE)
    }

    private fun isTransientTileError(error: OfflineRegionError): Boolean {
        val reason = error.reason.lowercase()
        val msg = error.message.lowercase()
        if (reason.contains("connection") || reason.contains("server") || reason.contains("other")) {
            return true
        }
        return msg.contains("timeout") ||
            msg.contains("timed out") ||
            msg.contains("504") ||
            msg.contains("503") ||
            msg.contains("502") ||
            msg.contains("500") ||
            msg.contains("429") ||
            msg.contains("reset") ||
            msg.contains("eof")
    }

    private fun formatTileErrorMessage(error: OfflineRegionError, attemptCount: Int): String {
        val retryNote = if (attemptCount > 0) " after $attemptCount retries" else ""
        return if (isTransientTileError(error)) {
            "Tile server timed out$retryNote (${error.reason}). Progress is saved — tap Retry to resume."
        } else {
            "${error.reason}: ${error.message}"
        }
    }

    private fun finalizeAfterTilesComplete(
        regionId: String,
        status: OfflineRegionStatus,
        includeRouting: Boolean,
        isUpdate: Boolean
    ) {
        val job = scope.launch {
            val snapshot = _regions.value.firstOrNull { it.id == regionId } ?: return@launch

            // Stage 1: Verify MapLibre tile completeness
            updateRegion(regionId) {
                it.copy(
                    status = MapDownloadStatus.VERIFYING,
                    actualDownloadedBytes = status.completedResourceSize,
                    completedResources = status.completedResourceCount,
                    requiredResources = status.requiredResourceCount,
                    errorMessage = null
                )
            }
            if (status.completedTileCount <= 0L && status.completedResourceCount <= 0L) {
                updateRegion(regionId) {
                    it.copy(
                        status = MapDownloadStatus.ERROR,
                        errorMessage = "Verification failed: 0 offline map tiles stored."
                    )
                }
                return@launch
            }

            // Stage 2: Index OpenStreetMap POIs & Nature/Trekking landmarks locally
            updateRegion(regionId) { it.copy(status = MapDownloadStatus.DOWNLOADING_POIS) }
            val pois = runCatching {
                overpassClient.fetchRegionPois(regionId, snapshot.bounds, snapshot.polygon)
            }.getOrElse { emptyList() }
            if (pois.isNotEmpty()) {
                withContext(dbDispatcher) {
                    db.replacePoisForRegion(regionId, pois)
                }
            }

            // Stage 3: Optional independent routing graph download
            var routingStatus = snapshot.routingStatus
            var routingBytes = snapshot.routingBytes
            var routingNodes = snapshot.routingNodeCount
            var routingEdges = snapshot.routingEdgeCount

            if (includeRouting &&
                snapshot.effectiveAreaKm2 <= MapProviderConstants.MAX_SINGLE_PASS_ROUTING_AREA_KM2
            ) {
                updateRegion(regionId) {
                    it.copy(
                        status = MapDownloadStatus.DOWNLOADING_ROUTING,
                        routingStatus = RoutingDataStatus.DOWNLOADING
                    )
                }
                val graphResult = runCatching {
                    overpassClient.fetchRegionRoutingGraph(snapshot.bounds)
                }.getOrNull()
                if (graphResult != null && graphResult.nodes.isNotEmpty() && graphResult.edges.isNotEmpty()) {
                    withContext(dbDispatcher) {
                        db.replaceRoutingGraphForRegion(regionId, graphResult.nodes, graphResult.edges)
                    }
                    routingStatus = RoutingDataStatus.INSTALLED
                    routingBytes = graphResult.rawPayloadBytes
                    routingNodes = graphResult.nodes.size
                    routingEdges = graphResult.edges.size
                } else {
                    routingStatus = RoutingDataStatus.ERROR
                }
            }

            val nextVersion = if (isUpdate) snapshot.mapVersion + 1 else snapshot.mapVersion
            updateRegion(regionId) {
                it.copy(
                    status = MapDownloadStatus.INSTALLED,
                    actualDownloadedBytes = status.completedResourceSize,
                    completedResources = status.completedResourceCount,
                    requiredResources = status.requiredResourceCount,
                    poiCount = pois.size,
                    routingStatus = routingStatus,
                    routingBytes = routingBytes,
                    routingNodeCount = routingNodes,
                    routingEdgeCount = routingEdges,
                    mapVersion = nextVersion,
                    availableVersion = nextVersion,
                    lastUpdatedMs = System.currentTimeMillis(),
                    errorMessage = if (pois.isEmpty()) {
                        "Map tiles installed offline. Local POI index was empty or unreachable; tap Update on Wi-Fi to refresh POIs."
                    } else null
                )
            }
            activePostTileJobs.remove(regionId)
        }
        activePostTileJobs[regionId] = job
    }

    private fun deleteMapLibreRegionById(mapLibreRegionId: Long) {
        mainHandler.post {
            OfflineManager.getInstance(context).getOfflineRegion(
                mapLibreRegionId,
                object : OfflineManager.GetOfflineRegionCallback {
                    override fun onRegion(offlineRegion: OfflineRegion) {
                        offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                        offlineRegion.delete(object : OfflineRegion.OfflineRegionDeleteCallback {
                            override fun onDelete() = Unit
                            override fun onError(error: String) = Unit
                        })
                    }

                    override fun onRegionNotFound() = Unit
                    override fun onError(error: String) = Unit
                }
            )
        }
    }

    private suspend fun fetchRegionStatus(offlineRegion: OfflineRegion): OfflineRegionStatus? =
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                offlineRegion.getStatus(object : OfflineRegion.OfflineRegionStatusCallback {
                    override fun onStatus(status: OfflineRegionStatus?) {
                        if (cont.isActive) cont.resume(status)
                    }

                    override fun onError(error: String?) {
                        if (cont.isActive) cont.resume(null)
                    }
                })
            }
        }

    private fun updateRegion(
        regionId: String,
        persistToDb: Boolean = true,
        transform: (OfflineMapRegion) -> OfflineMapRegion
    ) {
        var updatedRegion: OfflineMapRegion? = null
        _regions.update { list ->
            list.map { region ->
                if (region.id == regionId) {
                    transform(region).also { updatedRegion = it }
                } else {
                    region
                }
            }
        }
        if (persistToDb) {
            updatedRegion?.let { snapshot ->
                dbScope.launch { db.upsertRegion(snapshot) }
            }
        }
    }

    private fun persistAndPublish(region: OfflineMapRegion) {
        _regions.update { list ->
            val exists = list.any { it.id == region.id }
            if (exists) {
                list.map { if (it.id == region.id) region else it }
            } else {
                list + region
            }
        }
        dbScope.launch { db.upsertRegion(region) }
    }

    private companion object {
        const val STORAGE_BUFFER_BYTES = 50L * 1024L * 1024L
        const val PROGRESS_UI_THROTTLE_MS = 250L
        const val PROGRESS_DB_THROTTLE_MS = 2_000L
        const val MAX_TILE_RETRY_ATTEMPTS = 4
    }
}
