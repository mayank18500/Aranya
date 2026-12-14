package com.example.aranya.ui.maps

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.aranya.data.maps.AdministrativeSearchResult
import com.example.aranya.data.maps.AreaSelectionMethod
import com.example.aranya.data.maps.BoundingBox
import com.example.aranya.data.maps.CustomAreaEstimate
import com.example.aranya.data.maps.GeoGeometry
import com.example.aranya.data.maps.GeoPoint
import com.example.aranya.data.maps.IndiaGeographyCatalog
import com.example.aranya.data.maps.LocationRepository
import com.example.aranya.data.maps.MapDetailLevel
import com.example.aranya.data.maps.MapDownloadStartResult
import com.example.aranya.data.maps.MapLayerType
import com.example.aranya.data.maps.MapRepository
import com.example.aranya.data.maps.OfflinePoi
import com.example.aranya.data.maps.OfflinePoiCategory
import com.example.aranya.data.maps.OfflineRouteResult
import com.example.aranya.data.maps.OfflineSearchMatch
import com.example.aranya.data.maps.OfflineSearchResult
import com.example.aranya.data.maps.RouteTravelMode
import com.example.aranya.data.maps.SavedDestination
import com.example.aranya.data.maps.UserMarker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed class SelectedMapPlace {
    abstract val id: String
    abstract val name: String
    abstract val subtitle: String
    abstract val point: GeoPoint
    abstract val regionId: String?

    data class PoiPlace(val poi: OfflinePoi) : SelectedMapPlace() {
        override val id: String = poi.id
        override val name: String = poi.name
        override val subtitle: String = buildString {
            append(poi.category.label)
            poi.elevationMeters?.let { append(" · $it m") }
        }
        override val point: GeoPoint = GeoPoint(poi.latitude, poi.longitude)
        override val regionId: String = poi.regionId
    }

    data class SavedPlace(val saved: SavedDestination) : SelectedMapPlace() {
        override val id: String = saved.id
        override val name: String = saved.name
        override val subtitle: String = saved.categoryLabel
        override val point: GeoPoint = GeoPoint(saved.latitude, saved.longitude)
        override val regionId: String? = saved.regionId
    }

    data class MarkerPlace(val marker: UserMarker) : SelectedMapPlace() {
        override val id: String = marker.id
        override val name: String = marker.title
        override val subtitle: String = if (marker.note.isNotBlank()) marker.note else "Custom waypoint"
        override val point: GeoPoint = GeoPoint(marker.latitude, marker.longitude)
        override val regionId: String? = null
    }

    data class DroppedPinPlace(
        override val id: String,
        override val name: String,
        override val subtitle: String,
        override val point: GeoPoint
    ) : SelectedMapPlace() {
        override val regionId: String? = null
    }
}

data class CameraCommand(
    val id: Long,
    val center: GeoPoint? = null,
    val zoom: Double? = null,
    val bounds: BoundingBox? = null,
    val zoomDelta: Double? = null,
    val resetNorth: Boolean = false
)

@Stable
class MapStateController(
    private val mapRepository: MapRepository,
    private val locationRepository: LocationRepository,
    private val scope: CoroutineScope
) {
    var selectedLayer by mutableStateOf(MapLayerType.STANDARD)
        private set
    var showPoisOverlay by mutableStateOf(true)
        private set
    var layerNoticeMessage by mutableStateOf<String?>(null)
        private set

    var searchQuery by mutableStateOf("")
        private set
    var searchCategoryFilter by mutableStateOf<OfflinePoiCategory?>(null)
        private set
    var isSearchExpanded by mutableStateOf(false)
        private set
    var searchResult by mutableStateOf<OfflineSearchResult?>(null)
        private set

    var selectedPlace by mutableStateOf<SelectedMapPlace?>(null)
        private set

    var routeStart by mutableStateOf<SelectedMapPlace.MarkerPlace?>(null)
        private set
    private var routeJob: Job? = null
    private var routeFromMarker = false

    var routeMode by mutableStateOf(RouteTravelMode.TREKKING)
        private set
    var routeResult by mutableStateOf<OfflineRouteResult?>(null)
        private set
    var isComputingRoute by mutableStateOf(false)
        private set

    // 4-mode Custom Area Selection state
    var isSelectingCustomArea by mutableStateOf(false)
        private set
    var areaSelectionMethod by mutableStateOf(AreaSelectionMethod.STATE)
        private set
    var adminSearchQuery by mutableStateOf("")
        private set
    var adminSearchResults by mutableStateOf<List<AdministrativeSearchResult>>(emptyList())
        private set
    var isSearchingAdmin by mutableStateOf(false)
        private set
    var selectedAdminArea by mutableStateOf<AdministrativeSearchResult?>(null)
        private set
    var radiusCenter by mutableStateOf<GeoPoint?>(null)
        private set
    var radiusKm by mutableFloatStateOf(15f)
        private set
    var drawnPolygonVertices by mutableStateOf<List<GeoPoint>>(emptyList())
        private set
    var isPolygonClosed by mutableStateOf(false)
        private set
    var suggestedCustomAreaName by mutableStateOf("")
        private set

    var customDetailLevel by mutableStateOf(MapDetailLevel.DETAILED)
        private set
    var customIncludeRouting by mutableStateOf(true)
        private set
    var currentVisibleBounds by mutableStateOf(
        BoundingBox(north = 25.4, south = 21.9, east = 88.0, west = 83.3)
    )
        private set
    var currentZoom by mutableStateOf(7.5)
        private set
    var currentBearing by mutableStateOf(0f)
        private set
    var customAreaEstimate by mutableStateOf<CustomAreaEstimate?>(null)
        private set

    var cameraCommand by mutableStateOf<CameraCommand?>(null)
        private set

    var feedbackBanner by mutableStateOf<String?>(null)
        private set

    private var commandCounter by mutableIntStateOf(0)
    private var searchJob: Job? = null
    private var adminSearchJob: Job? = null

    val activeSelectionPolygon: List<GeoPoint>
        get() = when {
            !isSelectingCustomArea -> emptyList()
            areaSelectionMethod == AreaSelectionMethod.STATE ||
                areaSelectionMethod == AreaSelectionMethod.CITY_OR_DISTRICT ->
                selectedAdminArea?.polygon.orEmpty()
            areaSelectionMethod == AreaSelectionMethod.RADIUS -> {
                val c = radiusCenter
                if (c != null) GeoGeometry.createCirclePolygon(c, radiusKm.toDouble()) else emptyList()
            }
            areaSelectionMethod == AreaSelectionMethod.POLYGON -> {
                if (drawnPolygonVertices.size >= 3) drawnPolygonVertices else emptyList()
            }
            else -> emptyList()
        }

    private fun currentReferencePoint(): GeoPoint? {
        val loc = locationRepository.locationState.value
        val lat = loc.latitude
        val lon = loc.longitude
        return if (lat != null && lon != null) GeoPoint(lat, lon) else null
    }

    fun clearFeedback() {
        feedbackBanner = null
        layerNoticeMessage = null
    }

    fun selectLayer(layer: MapLayerType) {
        when (layer) {
            MapLayerType.SATELLITE -> {
                layerNoticeMessage =
                    "Offline satellite imagery requires a separate licensed aerial dataset and is unavailable in this open-data build."
            }
            MapLayerType.POINTS_OF_INTEREST -> {
                showPoisOverlay = !showPoisOverlay
                layerNoticeMessage = if (showPoisOverlay) {
                    "Offline POIs & trail markers shown."
                } else {
                    "Offline POIs & trail markers hidden."
                }
            }
            MapLayerType.STANDARD, MapLayerType.TERRAIN -> {
                selectedLayer = layer
                layerNoticeMessage = if (layer == MapLayerType.TERRAIN) {
                    "Terrain hillshade relief enabled."
                } else {
                    "Standard vector map selected."
                }
            }
        }
    }

    fun updateSearchExpanded(expanded: Boolean) {
        isSearchExpanded = expanded
        if (expanded) {
            runSearch(searchQuery, searchCategoryFilter)
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery = query
        isSearchExpanded = true
        searchJob?.cancel()
        searchJob = scope.launch {
            delay(140L)
            runSearch(query, searchCategoryFilter)
        }
    }

    fun selectSearchCategory(category: OfflinePoiCategory?) {
        searchCategoryFilter = if (searchCategoryFilter == category) null else category
        isSearchExpanded = true
        runSearch(searchQuery, searchCategoryFilter)
    }

    private fun runSearch(query: String, category: OfflinePoiCategory?) {
        searchJob?.cancel()
        searchJob = scope.launch {
            searchResult = mapRepository.searchOffline(
                query = query,
                categoryFilter = category,
                referencePoint = currentReferencePoint()
            )
        }
    }

    fun selectPoi(poi: OfflinePoi, focusCamera: Boolean = true) {
        selectedPlace = SelectedMapPlace.PoiPlace(poi)
        isSearchExpanded = false
        clearRoute()
        if (focusCamera) {
            moveCameraTo(GeoPoint(poi.latitude, poi.longitude), zoom = currentZoom.coerceAtLeast(12.5))
        }
    }

    fun selectSearchMatch(match: OfflineSearchMatch) {
        selectPoi(
            OfflinePoi(
                id = match.id,
                regionId = match.regionId,
                name = match.name,
                category = match.category,
                latitude = match.latitude,
                longitude = match.longitude,
                elevationMeters = match.elevationMeters,
                description = match.description,
                source = match.source
            ),
            focusCamera = true
        )
    }

    fun selectSavedDestination(saved: SavedDestination) {
        selectedPlace = SelectedMapPlace.SavedPlace(saved)
        isSearchExpanded = false
        clearRoute()
        moveCameraTo(GeoPoint(saved.latitude, saved.longitude), zoom = currentZoom.coerceAtLeast(12.5))
    }

    fun selectUserMarker(marker: UserMarker) {
        selectedPlace = SelectedMapPlace.MarkerPlace(marker)
        isSearchExpanded = false
        clearRoute()
        moveCameraTo(GeoPoint(marker.latitude, marker.longitude), zoom = currentZoom.coerceAtLeast(13.0))
    }

    fun handleMapTap(point: GeoPoint) {
        if (isSelectingCustomArea) {
            when (areaSelectionMethod) {
                AreaSelectionMethod.RADIUS -> {
                    radiusCenter = point
                    suggestedCustomAreaName = String.format(
                        java.util.Locale.US,
                        "Radius %.0f km (%.2f°N, %.2f°E)",
                        radiusKm,
                        point.latitude,
                        point.longitude
                    )
                    recomputeCustomAreaEstimate()
                }
                AreaSelectionMethod.POLYGON -> {
                    if (isPolygonClosed) {
                        // Start a fresh polygon if user taps after closing
                        drawnPolygonVertices = listOf(point)
                        isPolygonClosed = false
                    } else {
                        drawnPolygonVertices = drawnPolygonVertices + point
                    }
                    recomputeCustomAreaEstimate()
                }
                else -> Unit
            }
            return
        }

        val nearestPoi = mapRepository.visiblePois.value.minByOrNull { poi ->
            GeoPoint(poi.latitude, poi.longitude).distanceMetersTo(point)
        }
        if (nearestPoi != null) {
            val tapRadiusMeters = when {
                currentZoom >= 13.0 -> 350.0
                currentZoom >= 10.5 -> 1_600.0
                else -> 5_000.0
            }
            if (GeoPoint(nearestPoi.latitude, nearestPoi.longitude).distanceMetersTo(point) <= tapRadiusMeters) {
                selectPoi(nearestPoi, focusCamera = false)
                return
            }
        }
        val nearestMarker = mapRepository.userMarkers.value.minByOrNull { m ->
            GeoPoint(m.latitude, m.longitude).distanceMetersTo(point)
        }
        if (nearestMarker != null &&
            GeoPoint(nearestMarker.latitude, nearestMarker.longitude).distanceMetersTo(point) <= 800.0
        ) {
            selectUserMarker(nearestMarker)
            return
        }
        selectedPlace = null
    }

    fun handleMapLongPress(point: GeoPoint) {
        if (isSelectingCustomArea) return
        clearRoute()
        selectedPlace = SelectedMapPlace.DroppedPinPlace(
            id = "pin_${(point.latitude * 100_000).toInt()}_${(point.longitude * 100_000).toInt()}",
            name = "Dropped Location",
            subtitle = String.format(java.util.Locale.US, "%.4f°, %.4f°", point.latitude, point.longitude),
            point = point
        )
    }

    fun clearSelection() {
        selectedPlace = null
        clearRoute()
    }

    fun toggleSaveSelectedPlace() {
        val place = selectedPlace ?: return
        val categoryLabel = when (place) {
            is SelectedMapPlace.PoiPlace -> place.poi.category.label
            is SelectedMapPlace.SavedPlace -> place.saved.categoryLabel
            is SelectedMapPlace.MarkerPlace -> "Custom Waypoint"
            is SelectedMapPlace.DroppedPinPlace -> "Pinned Coordinate"
        }
        mapRepository.toggleSaveDestination(
            id = place.id,
            name = place.name,
            categoryLabel = categoryLabel,
            latitude = place.point.latitude,
            longitude = place.point.longitude,
            regionId = place.regionId,
            note = place.subtitle
        )
    }

    fun addCustomMarker(title: String, note: String, point: GeoPoint) {
        val created = mapRepository.addUserMarker(
            title = title,
            note = note,
            latitude = point.latitude,
            longitude = point.longitude
        )
        selectedPlace = SelectedMapPlace.MarkerPlace(created)
        feedbackBanner = "Saved marker \"${created.title}\""
    }

    fun deleteUserMarker(id: String) {
        mapRepository.deleteUserMarker(id)
        if (routeStart?.id == id) clearRouteStart()
        if (selectedPlace?.id == id) {
            clearSelection()
        }
    }

    fun setSelectedMarkerAsRouteStart() {
        val marker = selectedPlace as? SelectedMapPlace.MarkerPlace ?: return
        clearRoute()
        routeStart = marker
    }

    fun clearRouteStart() {
        clearRoute()
        routeStart = null
        routeFromMarker = false
    }

    fun computeRouteToSelected(mode: RouteTravelMode = routeMode, fromMarker: Boolean = routeFromMarker) {
        val target = selectedPlace ?: return
        clearRoute()
        routeMode = mode
        routeFromMarker = fromMarker
        val start = routeStart
        val origin = if (fromMarker) start?.point else currentReferencePoint()

        if (origin == null || (fromMarker && start?.id == target.id)) {
            routeResult = OfflineRouteResult.Unavailable(
                reason = if (origin == null) "No starting location is available." else "Start and destination are the same marker.",
                missingCoverageHint = "Enable location or choose two different markers."
            )
            return
        }

        isComputingRoute = true
        routeJob = scope.launch {
            val result = try {
                mapRepository.calculateRoute(origin, target.point, target.name, mode)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                android.util.Log.e("OfflineRouting", "Could not calculate offline route", error)
                OfflineRouteResult.Unavailable(
                    reason = "The offline route could not be calculated.",
                    missingCoverageHint = "Check the routing download or try again."
                )
            }
            if (selectedPlace?.id != target.id) {
                isComputingRoute = false
                return@launch
            }
            routeResult = result
            isComputingRoute = false
            if (result is OfflineRouteResult.Success && result.points.size >= 2) {
                val minLat = result.points.minOf { it.latitude }
                val maxLat = result.points.maxOf { it.latitude }
                val minLon = result.points.minOf { it.longitude }
                val maxLon = result.points.maxOf { it.longitude }
                fitBounds(BoundingBox(maxLat, minLat, maxLon, minLon))
            }
        }
    }

    fun clearRoute() {
        routeJob?.cancel()
        routeJob = null
        isComputingRoute = false
        routeResult = null
    }

    fun moveCameraTo(point: GeoPoint, zoom: Double? = null) {
        commandCounter++
        cameraCommand = CameraCommand(
            id = commandCounter.toLong(),
            center = point,
            zoom = zoom
        )
    }

    fun fitBounds(bounds: BoundingBox) {
        commandCounter++
        cameraCommand = CameraCommand(
            id = commandCounter.toLong(),
            bounds = bounds
        )
    }

    fun zoomBy(delta: Double) {
        commandCounter++
        cameraCommand = CameraCommand(
            id = commandCounter.toLong(),
            zoomDelta = delta
        )
    }

    fun resetNorth() {
        commandCounter++
        cameraCommand = CameraCommand(
            id = commandCounter.toLong(),
            resetNorth = true
        )
    }

    fun recenterOnUserLocation() {
        locationRepository.refreshLocation()
        val loc = locationRepository.locationState.value
        val lat = loc.latitude
        val lon = loc.longitude
        if (lat != null && lon != null) {
            moveCameraTo(GeoPoint(lat, lon), zoom = currentZoom.coerceAtLeast(13.5))
        } else {
            feedbackBanner = loc.statusMessage
        }
    }

    fun onCameraIdle(bounds: BoundingBox, zoom: Double, bearing: Float) {
        currentVisibleBounds = bounds
        currentZoom = zoom
        currentBearing = bearing
        mapRepository.loadPoisForBounds(bounds)
    }

    // ---- 4-Mode Custom Area Selection Actions ----

    fun enterCustomAreaSelection(initialMethod: AreaSelectionMethod = AreaSelectionMethod.STATE) {
        isSelectingCustomArea = true
        isSearchExpanded = false
        selectedPlace = null
        selectAreaMethod(initialMethod)
    }

    fun exitCustomAreaSelection() {
        isSelectingCustomArea = false
        customAreaEstimate = null
        adminSearchJob?.cancel()
    }

    fun selectAreaMethod(method: AreaSelectionMethod) {
        areaSelectionMethod = method
        adminSearchQuery = ""
        when (method) {
            AreaSelectionMethod.STATE -> {
                val defaultState = IndiaGeographyCatalog.states.first() // Jharkhand benchmark
                val result = AdministrativeSearchResult(
                    id = defaultState.id,
                    name = defaultState.name,
                    subtitle = defaultState.parentOrSubtitle,
                    method = AreaSelectionMethod.STATE,
                    polygon = defaultState.polygon,
                    bounds = defaultState.bounds,
                    isFromOnlineLookup = false
                )
                adminSearchResults = IndiaGeographyCatalog.states.map {
                    AdministrativeSearchResult(
                        id = it.id,
                        name = it.name,
                        subtitle = it.parentOrSubtitle,
                        method = it.method,
                        polygon = it.polygon,
                        bounds = it.bounds,
                        isFromOnlineLookup = false
                    )
                }
                selectAdminArea(result)
            }
            AreaSelectionMethod.CITY_OR_DISTRICT -> {
                val defaultCity = IndiaGeographyCatalog.citiesAndDistricts.first() // Ranchi
                val result = AdministrativeSearchResult(
                    id = defaultCity.id,
                    name = defaultCity.name,
                    subtitle = defaultCity.parentOrSubtitle,
                    method = AreaSelectionMethod.CITY_OR_DISTRICT,
                    polygon = defaultCity.polygon,
                    bounds = defaultCity.bounds,
                    isFromOnlineLookup = false
                )
                adminSearchResults = IndiaGeographyCatalog.citiesAndDistricts.map {
                    AdministrativeSearchResult(
                        id = it.id,
                        name = it.name,
                        subtitle = it.parentOrSubtitle,
                        method = it.method,
                        polygon = it.polygon,
                        bounds = it.bounds,
                        isFromOnlineLookup = false
                    )
                }
                selectAdminArea(result)
            }
            AreaSelectionMethod.RADIUS -> {
                val center = radiusCenter ?: currentReferencePoint()
                    ?: GeoPoint(currentVisibleBounds.centerLat, currentVisibleBounds.centerLon)
                radiusCenter = center
                suggestedCustomAreaName = String.format(
                    java.util.Locale.US,
                    "Radius %.0f km (%.2f°N, %.2f°E)",
                    radiusKm,
                    center.latitude,
                    center.longitude
                )
                val poly = GeoGeometry.createCirclePolygon(center, radiusKm.toDouble())
                fitBounds(GeoGeometry.computePolygonBounds(poly))
                recomputeCustomAreaEstimate()
            }
            AreaSelectionMethod.POLYGON -> {
                suggestedCustomAreaName = "Custom Polygon Area"
                recomputeCustomAreaEstimate()
            }
        }
    }

    fun updateAdminSearchQuery(query: String) {
        adminSearchQuery = query
        val method = areaSelectionMethod
        adminSearchJob?.cancel()
        adminSearchJob = scope.launch {
            isSearchingAdmin = true
            delay(220L)
            adminSearchResults = mapRepository.searchAdministrativeAreas(query, method)
            isSearchingAdmin = false
        }
    }

    fun selectAdminArea(area: AdministrativeSearchResult) {
        selectedAdminArea = area
        suggestedCustomAreaName = if (area.method == AreaSelectionMethod.STATE) {
            "${area.name} (State)"
        } else {
            area.name
        }
        fitBounds(area.bounds)
        recomputeCustomAreaEstimate()
    }

    fun updateRadiusKm(newRadiusKm: Float) {
        radiusKm = newRadiusKm.coerceIn(2f, 60f)
        val center = radiusCenter ?: currentReferencePoint()
            ?: GeoPoint(currentVisibleBounds.centerLat, currentVisibleBounds.centerLon)
        radiusCenter = center
        suggestedCustomAreaName = String.format(
            java.util.Locale.US,
            "Radius %.0f km (%.2f°N, %.2f°E)",
            radiusKm,
            center.latitude,
            center.longitude
        )
        recomputeCustomAreaEstimate()
    }

    fun setRadiusCenterToGpsOrMap(useGps: Boolean) {
        val pt = if (useGps) {
            currentReferencePoint() ?: GeoPoint(currentVisibleBounds.centerLat, currentVisibleBounds.centerLon)
        } else {
            GeoPoint(currentVisibleBounds.centerLat, currentVisibleBounds.centerLon)
        }
        radiusCenter = pt
        val circle = GeoGeometry.createCirclePolygon(pt, radiusKm.toDouble())
        fitBounds(GeoGeometry.computePolygonBounds(circle))
        recomputeCustomAreaEstimate()
    }

    fun undoPolygonVertex() {
        if (drawnPolygonVertices.isNotEmpty()) {
            drawnPolygonVertices = drawnPolygonVertices.dropLast(1)
            if (drawnPolygonVertices.size < 3) isPolygonClosed = false
            recomputeCustomAreaEstimate()
        }
    }

    fun clearPolygonVertices() {
        drawnPolygonVertices = emptyList()
        isPolygonClosed = false
        recomputeCustomAreaEstimate()
    }

    fun closeDrawnPolygon() {
        if (drawnPolygonVertices.size >= 3) {
            isPolygonClosed = true
            fitBounds(GeoGeometry.computePolygonBounds(drawnPolygonVertices))
            recomputeCustomAreaEstimate()
        }
    }

    fun updateCustomDetailLevel(level: MapDetailLevel) {
        customDetailLevel = level
        recomputeCustomAreaEstimate()
    }

    fun updateCustomIncludeRouting(include: Boolean) {
        customIncludeRouting = include
        recomputeCustomAreaEstimate()
    }

    fun recomputeCustomAreaEstimate() {
        val poly = activeSelectionPolygon
        if (poly.size < 3) {
            customAreaEstimate = null
            return
        }
        customAreaEstimate = IndiaGeographyCatalog.calculateIntelligentEstimate(
            selectionMethod = areaSelectionMethod,
            polygon = poly,
            detailLevel = customDetailLevel,
            includeRouting = customIncludeRouting,
            availableDeviceBytes = mapRepository.getAvailableDeviceBytes(),
            existingInstalledRegions = mapRepository.regions.value,
            radiusKm = if (areaSelectionMethod == AreaSelectionMethod.RADIUS) radiusKm.toDouble() else null
        )
    }

    fun startCustomAreaDownload(customName: String): MapDownloadStartResult {
        val estimate = customAreaEstimate ?: return MapDownloadStartResult.REGION_NOT_FOUND
        val finalName = customName.trim().ifBlank { suggestedCustomAreaName }
        val result = mapRepository.startCustomAreaDownload(
            name = finalName,
            selectionMethod = areaSelectionMethod,
            polygon = estimate.polygon,
            bounds = estimate.bounds,
            radiusKm = estimate.radiusKm,
            detailLevel = customDetailLevel,
            includeRouting = customIncludeRouting
        )
        if (result == MapDownloadStartResult.STARTED) {
            isSelectingCustomArea = false
            customAreaEstimate = null
            drawnPolygonVertices = emptyList()
            isPolygonClosed = false
            feedbackBanner = "Downloading $finalName in background…"
        }
        return result
    }
}
