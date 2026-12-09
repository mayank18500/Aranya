package com.example.aranya.data.maps

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

interface MapRepository {
    val regions: StateFlow<List<OfflineMapRegion>>
    val savedDestinations: StateFlow<List<SavedDestination>>
    val userMarkers: StateFlow<List<UserMarker>>
    val visiblePois: StateFlow<List<OfflinePoi>>
    val storageSummary: StateFlow<MapStorageSummary>

    fun isNetworkConnected(): Boolean
    fun getAvailableDeviceBytes(): Long
    fun refreshAll()

    fun startPredefinedDownload(
        regionId: String,
        includeRouting: Boolean,
        detailLevelOverride: MapDetailLevel? = null,
        styleUrl: String = MapProviderConstants.STYLE_LIBERTY
    ): MapDownloadStartResult

    fun startCustomAreaDownload(
        name: String,
        selectionMethod: AreaSelectionMethod,
        polygon: List<GeoPoint>,
        bounds: BoundingBox,
        radiusKm: Double?,
        detailLevel: MapDetailLevel,
        includeRouting: Boolean,
        styleUrl: String = MapProviderConstants.STYLE_LIBERTY
    ): MapDownloadStartResult

    suspend fun searchAdministrativeAreas(
        query: String,
        methodFilter: AreaSelectionMethod
    ): List<AdministrativeSearchResult>

    fun pauseRegionDownload(regionId: String)
    fun resumeRegionDownload(regionId: String, includeRouting: Boolean = false): MapDownloadStartResult
    fun cancelRegionDownload(regionId: String)
    fun updateRegion(regionId: String): MapDownloadStartResult
    fun deleteRegion(regionId: String)

    fun downloadRoutingData(regionId: String): MapDownloadStartResult
    fun deleteRoutingData(regionId: String)

    fun isDestinationSaved(id: String): Boolean
    fun toggleSaveDestination(
        id: String,
        name: String,
        categoryLabel: String,
        latitude: Double,
        longitude: Double,
        regionId: String?,
        note: String = ""
    )
    fun deleteSavedDestination(id: String)

    fun addUserMarker(title: String, note: String, latitude: Double, longitude: Double): UserMarker
    fun deleteUserMarker(id: String)

    fun loadPoisForBounds(bounds: BoundingBox?)
    suspend fun searchOffline(
        query: String,
        categoryFilter: OfflinePoiCategory? = null,
        referencePoint: GeoPoint? = null
    ): OfflineSearchResult

    suspend fun getNearbyLandmarks(point: GeoPoint, limit: Int = 8): List<OfflineSearchMatch>

    suspend fun calculateRoute(
        origin: GeoPoint,
        destination: GeoPoint,
        destinationName: String,
        mode: RouteTravelMode
    ): OfflineRouteResult
}

class LocalMapRepository(context: Context) : MapRepository {

    private val appContext = context.applicationContext
    private val db = AranyaMapDatabaseHelper(appContext)
    private val overpassClient = OsmOverpassClient()
    private val boundarySearchClient = OsmBoundarySearchClient()
    private val downloadManager = MapDownloadManager(appContext, db, overpassClient)
    private val storageManager = MapStorageManager(appContext, db)
    private val searchRepository = OfflineSearchRepository(db)
    private val routingRepository = OfflineRoutingRepository(db)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val regions: StateFlow<List<OfflineMapRegion>> = downloadManager.regions

    private val _savedDestinations = MutableStateFlow(db.getAllSavedDestinations())
    override val savedDestinations: StateFlow<List<SavedDestination>> = _savedDestinations.asStateFlow()

    private val _userMarkers = MutableStateFlow(db.getAllUserMarkers())
    override val userMarkers: StateFlow<List<UserMarker>> = _userMarkers.asStateFlow()

    private val _visiblePois = MutableStateFlow(db.getPoisInBounds(null, limit = 400))
    override val visiblePois: StateFlow<List<OfflinePoi>> = _visiblePois.asStateFlow()

    private val _storageSummary = MutableStateFlow(
        storageManager.computeSummary(regions.value, _savedDestinations.value, _userMarkers.value)
    )
    override val storageSummary: StateFlow<MapStorageSummary> = _storageSummary.asStateFlow()

    init {
        scope.launch {
            combine(regions, _savedDestinations, _userMarkers) { r, s, m ->
                storageManager.computeSummary(r, s, m)
            }.collect { summary ->
                _storageSummary.value = summary
                // Refresh visible POIs whenever regions change (e.g. download completes or deletes)
                _visiblePois.value = db.getPoisInBounds(null, limit = 400)
            }
        }
    }

    override fun isNetworkConnected(): Boolean = downloadManager.isNetworkConnected()

    override fun getAvailableDeviceBytes(): Long = downloadManager.getAvailableDeviceBytes()

    override fun refreshAll() {
        downloadManager.refreshRegions()
        _savedDestinations.value = db.getAllSavedDestinations()
        _userMarkers.value = db.getAllUserMarkers()
        _visiblePois.value = db.getPoisInBounds(null, limit = 400)
    }

    override fun startPredefinedDownload(
        regionId: String,
        includeRouting: Boolean,
        detailLevelOverride: MapDetailLevel?,
        styleUrl: String
    ): MapDownloadStartResult {
        return downloadManager.startPredefinedDownload(regionId, includeRouting, detailLevelOverride, styleUrl)
    }

    override fun startCustomAreaDownload(
        name: String,
        selectionMethod: AreaSelectionMethod,
        polygon: List<GeoPoint>,
        bounds: BoundingBox,
        radiusKm: Double?,
        detailLevel: MapDetailLevel,
        includeRouting: Boolean,
        styleUrl: String
    ): MapDownloadStartResult {
        return downloadManager.startCustomAreaDownload(
            name = name,
            selectionMethod = selectionMethod,
            polygon = polygon,
            bounds = bounds,
            radiusKm = radiusKm,
            detailLevel = detailLevel,
            includeRouting = includeRouting,
            styleUrl = styleUrl
        )
    }

    override suspend fun searchAdministrativeAreas(
        query: String,
        methodFilter: AreaSelectionMethod
    ): List<AdministrativeSearchResult> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        boundarySearchClient.searchAdministrativeAreas(
            query = query,
            methodFilter = methodFilter,
            isOnline = isNetworkConnected()
        )
    }

    override fun pauseRegionDownload(regionId: String) = downloadManager.pauseDownload(regionId)

    override fun resumeRegionDownload(regionId: String, includeRouting: Boolean): MapDownloadStartResult {
        return downloadManager.resumeOrRetryDownload(regionId, includeRouting)
    }

    override fun cancelRegionDownload(regionId: String) = downloadManager.cancelDownload(regionId)

    override fun updateRegion(regionId: String): MapDownloadStartResult {
        return downloadManager.updateRegionPackage(regionId)
    }

    override fun deleteRegion(regionId: String) = downloadManager.deleteRegion(regionId)

    override fun downloadRoutingData(regionId: String): MapDownloadStartResult {
        return downloadManager.downloadRoutingData(regionId)
    }

    override fun deleteRoutingData(regionId: String) = downloadManager.deleteRoutingData(regionId)

    override fun isDestinationSaved(id: String): Boolean {
        return _savedDestinations.value.any { it.id == id }
    }

    override fun toggleSaveDestination(
        id: String,
        name: String,
        categoryLabel: String,
        latitude: Double,
        longitude: Double,
        regionId: String?,
        note: String
    ) {
        val exists = _savedDestinations.value.any { it.id == id }
        if (exists) {
            db.deleteSavedDestination(id)
        } else {
            db.upsertSavedDestination(
                SavedDestination(
                    id = id,
                    name = name,
                    categoryLabel = categoryLabel,
                    latitude = latitude,
                    longitude = longitude,
                    regionId = regionId,
                    note = note
                )
            )
        }
        _savedDestinations.value = db.getAllSavedDestinations()
    }

    override fun deleteSavedDestination(id: String) {
        db.deleteSavedDestination(id)
        _savedDestinations.value = db.getAllSavedDestinations()
    }

    override fun addUserMarker(
        title: String,
        note: String,
        latitude: Double,
        longitude: Double
    ): UserMarker {
        val marker = UserMarker(
            id = "marker_${System.currentTimeMillis()}",
            title = title.trim().ifBlank { "Waypoint Marker" },
            note = note.trim(),
            latitude = latitude,
            longitude = longitude
        )
        db.upsertUserMarker(marker)
        _userMarkers.value = db.getAllUserMarkers()
        return marker
    }

    override fun deleteUserMarker(id: String) {
        db.deleteUserMarker(id)
        _userMarkers.value = db.getAllUserMarkers()
    }

    override fun loadPoisForBounds(bounds: BoundingBox?) {
        scope.launch {
            _visiblePois.value = db.getPoisInBounds(bounds, limit = 400)
        }
    }

    override suspend fun searchOffline(
        query: String,
        categoryFilter: OfflinePoiCategory?,
        referencePoint: GeoPoint?
    ): OfflineSearchResult {
        return searchRepository.searchOffline(
            query = query,
            categoryFilter = categoryFilter,
            referencePoint = referencePoint,
            downloadedRegions = regions.value
        )
    }

    override suspend fun getNearbyLandmarks(point: GeoPoint, limit: Int): List<OfflineSearchMatch> {
        return searchRepository.getNearbyDownloadedLandmarks(point, limit)
    }

    override suspend fun calculateRoute(
        origin: GeoPoint,
        destination: GeoPoint,
        destinationName: String,
        mode: RouteTravelMode
    ): OfflineRouteResult {
        return routingRepository.calculateOfflineRoute(
            origin = origin,
            destination = destination,
            destinationName = destinationName,
            mode = mode,
            allRegions = regions.value
        )
    }
}

/**
 * Lightweight preview/test repository with zero native MapLibre calls.
 */
class PreviewMapRepository : MapRepository {
    private val _regions = MutableStateFlow(
        PredefinedIndiaRegionsCatalog.toInitialOfflineRegions().mapIndexed { idx, region ->
            if (idx == 0) {
                region.copy(
                    status = MapDownloadStatus.INSTALLED,
                    actualDownloadedBytes = 18_400_000L,
                    poiCount = 128,
                    routingStatus = RoutingDataStatus.INSTALLED,
                    routingBytes = 1_450_000L,
                    routingNodeCount = 2400,
                    routingEdgeCount = 5100,
                    lastUpdatedMs = System.currentTimeMillis() - 86_400_000L
                )
            } else region
        }
    )
    override val regions: StateFlow<List<OfflineMapRegion>> = _regions.asStateFlow()

    private val _saved = MutableStateFlow(
        listOf(
            SavedDestination(
                id = "prev_saved_1",
                name = "Chandrashila Summit",
                categoryLabel = "Peak / Mountain",
                latitude = 30.4839,
                longitude = 79.2225,
                regionId = "reg_garhwal_himalayas",
                note = "4,000 m alpine viewpoint above Tungnath"
            )
        )
    )
    override val savedDestinations: StateFlow<List<SavedDestination>> = _saved.asStateFlow()

    private val _markers = MutableStateFlow<List<UserMarker>>(emptyList())
    override val userMarkers: StateFlow<List<UserMarker>> = _markers.asStateFlow()

    private val _pois = MutableStateFlow(
        listOf(
            OfflinePoi(
                id = "prev_poi_1",
                regionId = "reg_garhwal_himalayas",
                name = "Tungnath Temple Trailhead",
                category = OfflinePoiCategory.TRAIL,
                latitude = 30.4886,
                longitude = 79.2169,
                elevationMeters = 3680,
                description = "Trail / Path · 3680 m"
            ),
            OfflinePoi(
                id = "prev_poi_2",
                regionId = "reg_garhwal_himalayas",
                name = "Deoria Tal",
                category = OfflinePoiCategory.LAKE,
                latitude = 30.5222,
                longitude = 79.1264,
                elevationMeters = 2438,
                description = "Lake · 2438 m"
            )
        )
    )
    override val visiblePois: StateFlow<List<OfflinePoi>> = _pois.asStateFlow()

    private val _summary = MutableStateFlow(
        MapStorageSummary(
            totalTileBytes = 18_400_000L,
            totalRoutingBytes = 1_450_000L,
            databaseBytes = 1_800_000L,
            totalUsedBytes = 21_650_000L,
            availableDeviceBytes = 12L * 1024L * 1024L * 1024L,
            installedRegionCount = 1,
            routedRegionCount = 1,
            savedDestinationCount = 1,
            userMarkerCount = 0
        )
    )
    override val storageSummary: StateFlow<MapStorageSummary> = _summary.asStateFlow()

    override fun isNetworkConnected(): Boolean = true
    override fun getAvailableDeviceBytes(): Long = 12L * 1024L * 1024L * 1024L
    override fun refreshAll() = Unit
    override fun startPredefinedDownload(regionId: String, includeRouting: Boolean, detailLevelOverride: MapDetailLevel?, styleUrl: String) = MapDownloadStartResult.STARTED
    override fun startCustomAreaDownload(name: String, selectionMethod: AreaSelectionMethod, polygon: List<GeoPoint>, bounds: BoundingBox, radiusKm: Double?, detailLevel: MapDetailLevel, includeRouting: Boolean, styleUrl: String) = MapDownloadStartResult.STARTED
    override suspend fun searchAdministrativeAreas(query: String, methodFilter: AreaSelectionMethod): List<AdministrativeSearchResult> =
        OsmBoundarySearchClient().searchAdministrativeAreas(query, methodFilter, isOnline = false)
    override fun pauseRegionDownload(regionId: String) = Unit
    override fun resumeRegionDownload(regionId: String, includeRouting: Boolean) = MapDownloadStartResult.STARTED
    override fun cancelRegionDownload(regionId: String) = Unit
    override fun updateRegion(regionId: String) = MapDownloadStartResult.STARTED
    override fun deleteRegion(regionId: String) = Unit
    override fun downloadRoutingData(regionId: String) = MapDownloadStartResult.STARTED
    override fun deleteRoutingData(regionId: String) = Unit
    override fun isDestinationSaved(id: String): Boolean = _saved.value.any { it.id == id }
    override fun toggleSaveDestination(id: String, name: String, categoryLabel: String, latitude: Double, longitude: Double, regionId: String?, note: String) = Unit
    override fun deleteSavedDestination(id: String) = Unit
    override fun addUserMarker(title: String, note: String, latitude: Double, longitude: Double) =
        UserMarker("m1", title, note, latitude, longitude)
    override fun deleteUserMarker(id: String) = Unit
    override fun loadPoisForBounds(bounds: BoundingBox?) = Unit
    override suspend fun searchOffline(query: String, categoryFilter: OfflinePoiCategory?, referencePoint: GeoPoint?) =
        OfflineSearchResult(query, emptyList(), 1, null)
    override suspend fun getNearbyLandmarks(point: GeoPoint, limit: Int) = emptyList<OfflineSearchMatch>()
    override suspend fun calculateRoute(origin: GeoPoint, destination: GeoPoint, destinationName: String, mode: RouteTravelMode) =
        OfflineRouteResult.Unavailable("Preview mode")
}

class PreviewLocationRepository : LocationRepository {
    private val _state = MutableStateFlow(
        LocationState(
            status = LocationFixStatus.LAST_KNOWN,
            latitude = 30.4886,
            longitude = 79.2169,
            accuracyMeters = 12f,
            altitudeMeters = 2850.0,
            timestampMs = System.currentTimeMillis() - 120_000L,
            providerLabel = "GPS / GNSS (Preview)",
            statusMessage = "Last known GPS · ±12 m"
        )
    )
    override val locationState: StateFlow<LocationState> = _state.asStateFlow()
    override fun hasLocationPermission(): Boolean = true
    override fun isGpsProviderEnabled(): Boolean = true
    override fun startTracking() = Unit
    override fun stopTracking() = Unit
    override fun refreshLocation() = Unit
    override fun onPermissionResult(granted: Boolean) = Unit
}
