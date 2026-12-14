package com.example.aranya.ui.maps

import android.annotation.SuppressLint
import android.location.Location
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.aranya.data.maps.BoundingBox
import com.example.aranya.data.maps.GeoPoint
import com.example.aranya.data.maps.LocationFixStatus
import com.example.aranya.data.maps.LocationState
import com.example.aranya.data.maps.MapLayerType
import com.example.aranya.data.maps.MapLibreInitializer
import com.example.aranya.data.maps.MapProviderConstants
import com.example.aranya.data.maps.OfflineMapRegion
import com.example.aranya.data.maps.OfflinePoi
import com.example.aranya.data.maps.OfflineRouteResult
import com.example.aranya.data.maps.SavedDestination
import com.example.aranya.data.maps.UserMarker
import com.example.aranya.ui.theme.aranyaColors
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.LocationComponentOptions
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.HillshadeLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.RasterDemSource
import org.maplibre.android.style.sources.TileSet

private const val SRC_REGIONS = "aranya-regions-src"
private const val LAYER_REGIONS_FILL = "aranya-regions-fill"
private const val LAYER_REGIONS_LINE = "aranya-regions-line"

private const val SRC_TERRAIN = "aranya-terrain-dem"
private const val LAYER_HILLSHADE = "aranya-terrain-hillshade"

private const val SRC_ROUTE = "aranya-route-src"
private const val LAYER_ROUTE_CASING = "aranya-route-casing"
private const val LAYER_ROUTE_LINE = "aranya-route-line"

private const val SRC_POIS = "aranya-pois-src"
private const val LAYER_POIS_CIRCLE = "aranya-pois-circle"
private const val LAYER_POIS_LABEL = "aranya-pois-label"

private const val SRC_SAVED = "aranya-saved-src"
private const val LAYER_SAVED_CIRCLE = "aranya-saved-circle"

private const val SRC_MARKERS = "aranya-markers-src"
private const val LAYER_MARKERS_CIRCLE = "aranya-markers-circle"

private const val SRC_SELECTED = "aranya-selected-src"
private const val LAYER_SELECTED_RING = "aranya-selected-ring"
private const val LAYER_SELECTED_DOT = "aranya-selected-dot"

private const val SRC_SELECTION_POLY = "aranya-selection-poly-src"
private const val LAYER_SELECTION_FILL = "aranya-selection-poly-fill"
private const val LAYER_SELECTION_LINE = "aranya-selection-poly-line"

private const val SRC_SELECTION_DRAFT = "aranya-selection-draft-src"
private const val LAYER_SELECTION_DRAFT_LINE = "aranya-selection-draft-line"
private const val LAYER_SELECTION_DRAFT_POINTS = "aranya-selection-draft-points"

@Composable
fun MapLibreComposeView(
    selectedLayer: MapLayerType,
    showPois: Boolean,
    regions: List<OfflineMapRegion>,
    pois: List<OfflinePoi>,
    savedDestinations: List<SavedDestination>,
    userMarkers: List<UserMarker>,
    selectedPlace: SelectedMapPlace?,
    routeResult: OfflineRouteResult?,
    locationState: LocationState,
    hasLocationPermission: Boolean,
    cameraCommand: CameraCommand?,
    onMapTap: (GeoPoint) -> Unit,
    onMapLongPress: (GeoPoint) -> Unit,
    onCameraIdle: (BoundingBox, Double, Float) -> Unit,
    modifier: Modifier = Modifier,
    selectionPolygon: List<GeoPoint> = emptyList(),
    selectionDraftVertices: List<GeoPoint> = emptyList(),
    selectionDraftCenter: GeoPoint? = null,
    darkTheme: Boolean = isSystemInDarkTheme()
) {
    if (LocalInspectionMode.current) {
        MapPreviewPlaceholder(modifier = modifier)
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    remember(context) {
        MapLibreInitializer.ensureInitialized(context)
        true
    }

    val latestTap by rememberUpdatedState(onMapTap)
    val latestLongPress by rememberUpdatedState(onMapLongPress)
    val latestCameraIdle by rememberUpdatedState(onCameraIdle)

    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }

    val mapView = remember {
        MapView(context).apply {
            onCreate(null)
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    val connectivity = remember(context) { context.getSystemService(ConnectivityManager::class.java) }
    fun hasInternet(): Boolean =
        connectivity.getNetworkCapabilities(connectivity.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

    var online by remember(connectivity) { mutableStateOf(hasInternet()) }
    DisposableEffect(connectivity, mapView) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                mapView.post { online = hasInternet() }
            }

            override fun onLost(network: Network) {
                mapView.post { online = hasInternet() }
            }
        }
        connectivity.registerDefaultNetworkCallback(callback)
        onDispose { connectivity.unregisterNetworkCallback(callback) }
    }

    var cameraCenter by remember { mutableStateOf<GeoPoint?>(null) }
    val installedRegions = regions.filter { it.isMapUsableOffline }
    val installedStyle = installedRegions.firstOrNull { region ->
        cameraCenter?.let { region.bounds.contains(it.latitude, it.longitude) } == true
    }?.styleUrl ?: installedRegions.firstOrNull()?.styleUrl
    val themeStyle = if (darkTheme) MapProviderConstants.STYLE_DARK else MapProviderConstants.STYLE_LIBERTY
    val styleUrl = if (online) themeStyle else installedStyle ?: themeStyle
    var fallbackUsed by remember(styleUrl, mapRef) { mutableStateOf(false) }

    fun ensureOverlaySourcesAndLayers(style: Style) {
        if (style.getSource(SRC_REGIONS) == null) {
            style.addSource(GeoJsonSource(SRC_REGIONS, EMPTY_FEATURE_COLLECTION))
        }
        if (style.getLayer(LAYER_REGIONS_FILL) == null) {
            style.addLayer(
                FillLayer(LAYER_REGIONS_FILL, SRC_REGIONS).withProperties(
                    PropertyFactory.fillColor("#183D32"),
                    PropertyFactory.fillOpacity(0.06f)
                )
            )
        }
        if (style.getLayer(LAYER_REGIONS_LINE) == null) {
            style.addLayer(
                LineLayer(LAYER_REGIONS_LINE, SRC_REGIONS).withProperties(
                    PropertyFactory.lineColor("#2D6B56"),
                    PropertyFactory.lineWidth(1.6f),
                    PropertyFactory.lineDasharray(arrayOf(3f, 2f)),
                    PropertyFactory.lineOpacity(0.7f)
                )
            )
        }

        if (style.getSource(SRC_SELECTION_POLY) == null) {
            style.addSource(GeoJsonSource(SRC_SELECTION_POLY, EMPTY_FEATURE_COLLECTION))
        }
        if (style.getLayer(LAYER_SELECTION_FILL) == null) {
            style.addLayer(
                FillLayer(LAYER_SELECTION_FILL, SRC_SELECTION_POLY).withProperties(
                    PropertyFactory.fillColor("#1B5E48"),
                    PropertyFactory.fillOpacity(0.20f)
                )
            )
        }
        if (style.getLayer(LAYER_SELECTION_LINE) == null) {
            style.addLayer(
                LineLayer(LAYER_SELECTION_LINE, SRC_SELECTION_POLY).withProperties(
                    PropertyFactory.lineColor("#183D32"),
                    PropertyFactory.lineWidth(2.8f),
                    PropertyFactory.lineOpacity(0.95f)
                )
            )
        }

        if (style.getSource(SRC_SELECTION_DRAFT) == null) {
            style.addSource(GeoJsonSource(SRC_SELECTION_DRAFT, EMPTY_FEATURE_COLLECTION))
        }
        if (style.getLayer(LAYER_SELECTION_DRAFT_LINE) == null) {
            style.addLayer(
                LineLayer(LAYER_SELECTION_DRAFT_LINE, SRC_SELECTION_DRAFT).withProperties(
                    PropertyFactory.lineColor("#C47D27"),
                    PropertyFactory.lineWidth(2.5f),
                    PropertyFactory.lineDasharray(arrayOf(2.5f, 1.5f))
                )
            )
        }
        if (style.getLayer(LAYER_SELECTION_DRAFT_POINTS) == null) {
            style.addLayer(
                CircleLayer(LAYER_SELECTION_DRAFT_POINTS, SRC_SELECTION_DRAFT).withProperties(
                    PropertyFactory.circleRadius(6.5f),
                    PropertyFactory.circleColor("#C47D27"),
                    PropertyFactory.circleStrokeColor("#FFFFFF"),
                    PropertyFactory.circleStrokeWidth(2.2f)
                )
            )
        }

        if (style.getSource(SRC_TERRAIN) == null) {
            val demTileSet = TileSet("2.2.0", MapProviderConstants.TERRAIN_DEM_URL).apply {
                minZoom = 0f
                maxZoom = 14f
                encoding = "terrarium"
            }
            style.addSource(RasterDemSource(SRC_TERRAIN, demTileSet, 256))
        }
        if (style.getLayer(LAYER_HILLSHADE) == null) {
            style.addLayer(
                HillshadeLayer(LAYER_HILLSHADE, SRC_TERRAIN).withProperties(
                    PropertyFactory.hillshadeExaggeration(0.45f),
                    PropertyFactory.visibility(
                        if (selectedLayer == MapLayerType.TERRAIN) Property.VISIBLE else Property.NONE
                    )
                )
            )
        }

        if (style.getSource(SRC_ROUTE) == null) {
            style.addSource(GeoJsonSource(SRC_ROUTE, EMPTY_FEATURE_COLLECTION))
        }
        if (style.getLayer(LAYER_ROUTE_CASING) == null) {
            style.addLayer(
                LineLayer(LAYER_ROUTE_CASING, SRC_ROUTE).withProperties(
                    PropertyFactory.lineColor("#FFFFFF"),
                    PropertyFactory.lineWidth(6.5f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
                )
            )
        }
        if (style.getLayer(LAYER_ROUTE_LINE) == null) {
            style.addLayer(
                LineLayer(LAYER_ROUTE_LINE, SRC_ROUTE).withProperties(
                    PropertyFactory.lineColor("#183D32"),
                    PropertyFactory.lineWidth(4.0f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
                )
            )
        }

        if (style.getSource(SRC_POIS) == null) {
            style.addSource(GeoJsonSource(SRC_POIS, EMPTY_FEATURE_COLLECTION))
        }
        if (style.getLayer(LAYER_POIS_CIRCLE) == null) {
            style.addLayer(
                CircleLayer(LAYER_POIS_CIRCLE, SRC_POIS).withProperties(
                    PropertyFactory.circleRadius(
                        Expression.interpolate(
                            Expression.linear(),
                            Expression.zoom(),
                            Expression.stop(7, 4f),
                            Expression.stop(13, 6.5f)
                        )
                    ),
                    PropertyFactory.circleColor(
                        Expression.match(
                            Expression.get("isNature"),
                            Expression.literal(true),
                            Expression.color(android.graphics.Color.parseColor("#2A6F4E")),
                            Expression.color(android.graphics.Color.parseColor("#7D6B52"))
                        )
                    ),
                    PropertyFactory.circleStrokeColor("#FFFFFF"),
                    PropertyFactory.circleStrokeWidth(1.5f),
                    PropertyFactory.visibility(if (showPois) Property.VISIBLE else Property.NONE)
                )
            )
        }
        if (style.getLayer(LAYER_POIS_LABEL) == null) {
            style.addLayer(
                SymbolLayer(LAYER_POIS_LABEL, SRC_POIS).withProperties(
                    PropertyFactory.textField(Expression.get("name")),
                    PropertyFactory.textSize(11f),
                    PropertyFactory.textOffset(arrayOf(0f, 1.35f)),
                    PropertyFactory.textColor(if (darkTheme) "#EEF2EE" else "#232B24"),
                    PropertyFactory.textHaloColor(if (darkTheme) "#141A16" else "#F7F5ED"),
                    PropertyFactory.textHaloWidth(1.3f),
                    PropertyFactory.textOptional(true),
                    PropertyFactory.visibility(if (showPois) Property.VISIBLE else Property.NONE)
                )
            )
        }

        if (style.getSource(SRC_SAVED) == null) {
            style.addSource(GeoJsonSource(SRC_SAVED, EMPTY_FEATURE_COLLECTION))
        }
        if (style.getLayer(LAYER_SAVED_CIRCLE) == null) {
            style.addLayer(
                CircleLayer(LAYER_SAVED_CIRCLE, SRC_SAVED).withProperties(
                    PropertyFactory.circleRadius(7f),
                    PropertyFactory.circleColor("#C47D27"),
                    PropertyFactory.circleStrokeColor("#FFFFFF"),
                    PropertyFactory.circleStrokeWidth(2f)
                )
            )
        }

        if (style.getSource(SRC_MARKERS) == null) {
            style.addSource(GeoJsonSource(SRC_MARKERS, EMPTY_FEATURE_COLLECTION))
        }
        if (style.getLayer(LAYER_MARKERS_CIRCLE) == null) {
            style.addLayer(
                CircleLayer(LAYER_MARKERS_CIRCLE, SRC_MARKERS).withProperties(
                    PropertyFactory.circleRadius(7.5f),
                    PropertyFactory.circleColor("#183D32"),
                    PropertyFactory.circleStrokeColor("#F7F5ED"),
                    PropertyFactory.circleStrokeWidth(2.2f)
                )
            )
        }

        if (style.getSource(SRC_SELECTED) == null) {
            style.addSource(GeoJsonSource(SRC_SELECTED, EMPTY_FEATURE_COLLECTION))
        }
        if (style.getLayer(LAYER_SELECTED_RING) == null) {
            style.addLayer(
                CircleLayer(LAYER_SELECTED_RING, SRC_SELECTED).withProperties(
                    PropertyFactory.circleRadius(14f),
                    PropertyFactory.circleColor("#183D32"),
                    PropertyFactory.circleOpacity(0.22f),
                    PropertyFactory.circleStrokeColor("#183D32"),
                    PropertyFactory.circleStrokeWidth(2f)
                )
            )
        }
        if (style.getLayer(LAYER_SELECTED_DOT) == null) {
            style.addLayer(
                CircleLayer(LAYER_SELECTED_DOT, SRC_SELECTED).withProperties(
                    PropertyFactory.circleRadius(6.5f),
                    PropertyFactory.circleColor("#C84B31"),
                    PropertyFactory.circleStrokeColor("#FFFFFF"),
                    PropertyFactory.circleStrokeWidth(2f)
                )
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun activateLocationComponent(map: MapLibreMap, style: Style) {
        if (!hasLocationPermission) return
        runCatching {
            val component = map.locationComponent
            if (!component.isLocationComponentActivated) {
                val options = LocationComponentOptions.builder(context)
                    .pulseEnabled(false)
                    .accuracyAlpha(0.18f)
                    .build()
                val activation = LocationComponentActivationOptions.builder(context, style)
                    .useDefaultLocationEngine(false)
                    .locationComponentOptions(options)
                    .build()
                component.activateLocationComponent(activation)
            }
            component.isLocationComponentEnabled = true
            component.renderMode = RenderMode.COMPASS
        }
    }

    // Initialize MapLibreMap once
    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            mapRef = map
            map.uiSettings.apply {
                isCompassEnabled = false
                isLogoEnabled = false
                isAttributionEnabled = false
                isRotateGesturesEnabled = true
                isTiltGesturesEnabled = true
            }
            val startLat = locationState.latitude ?: 30.4886
            val startLon = locationState.longitude ?: 79.2169
            val startZoom = if (locationState.hasCoordinates) 11.5 else 7.5
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(startLat, startLon))
                .zoom(startZoom)
                .build()

            map.addOnMapClickListener { latLng ->
                latestTap(GeoPoint(latLng.latitude, latLng.longitude))
                true
            }
            map.addOnMapLongClickListener { latLng ->
                latestLongPress(GeoPoint(latLng.latitude, latLng.longitude))
                true
            }
            map.addOnCameraIdleListener {
                val visible = map.projection.visibleRegion.latLngBounds
                val pos = map.cameraPosition
                pos.target?.let { cameraCenter = GeoPoint(it.latitude, it.longitude) }
                latestCameraIdle(
                    BoundingBox(
                        north = visible.latitudeNorth,
                        south = visible.latitudeSouth,
                        east = visible.longitudeEast,
                        west = visible.longitudeWest
                    ),
                    pos.zoom,
                    pos.bearing.toFloat()
                )
            }

        }
    }

    var offlineCameraFramed by remember { mutableStateOf(false) }
    LaunchedEffect(online, mapRef, installedRegions, cameraCommand) {
        val map = mapRef ?: return@LaunchedEffect
        val firstRegion = installedRegions.firstOrNull() ?: return@LaunchedEffect
        if (online || offlineCameraFramed) return@LaunchedEffect
        offlineCameraFramed = true
        if (cameraCommand != null) return@LaunchedEffect
        val center = map.cameraPosition.target
        if (center != null && installedRegions.any { it.bounds.contains(center.latitude, center.longitude) }) {
            return@LaunchedEffect
        }
        map.cameraPosition = CameraPosition.Builder()
            .target(LatLng(firstRegion.bounds.centerLat, firstRegion.bounds.centerLon))
            .zoom(11.0.coerceIn(firstRegion.minZoom, firstRegion.maxZoom))
            .build()
        cameraCenter = GeoPoint(firstRegion.bounds.centerLat, firstRegion.bounds.centerLon)
    }

    LaunchedEffect(styleUrl, mapRef) {
        val map = mapRef ?: return@LaunchedEffect
        styleReady = false
        map.setStyle(Style.Builder().fromUri(styleUrl)) { style ->
            ensureOverlaySourcesAndLayers(style)
            activateLocationComponent(map, style)
            styleReady = true
        }
    }

    // Fallback offline empty grid style if remote style fails on cold offline launch
    DisposableEffect(mapView, mapRef, styleUrl, installedStyle) {
        val listener = MapView.OnDidFailLoadingMapListener {
            val map = mapRef ?: return@OnDidFailLoadingMapListener
            if (!styleReady && !fallbackUsed) {
                fallbackUsed = true
                val fallback = if (installedStyle != null && installedStyle != styleUrl) {
                    Style.Builder().fromUri(installedStyle)
                } else {
                    Style.Builder().fromJson(OFFLINE_FALLBACK_STYLE_JSON)
                }
                map.setStyle(fallback) { style ->
                    ensureOverlaySourcesAndLayers(style)
                    activateLocationComponent(map, style)
                    styleReady = true
                }
            }
        }
        mapView.addOnDidFailLoadingMapListener(listener)
        onDispose {
            mapView.removeOnDidFailLoadingMapListener(listener)
        }
    }

    // Toggle terrain hillshade & POI layer visibility
    LaunchedEffect(styleReady, selectedLayer, showPois) {
        if (!styleReady) return@LaunchedEffect
        val style = mapRef?.style ?: return@LaunchedEffect
        style.getLayer(LAYER_HILLSHADE)?.setProperties(
            PropertyFactory.visibility(
                if (selectedLayer == MapLayerType.TERRAIN) Property.VISIBLE else Property.NONE
            )
        )
        val poiVisibility = if (showPois) Property.VISIBLE else Property.NONE
        style.getLayer(LAYER_POIS_CIRCLE)?.setProperties(PropertyFactory.visibility(poiVisibility))
        style.getLayer(LAYER_POIS_LABEL)?.setProperties(PropertyFactory.visibility(poiVisibility))
    }

    // Update GeoJSON sources reactively
    LaunchedEffect(styleReady, regions) {
        if (!styleReady) return@LaunchedEffect
        val source = mapRef?.style?.getSourceAs<GeoJsonSource>(SRC_REGIONS) ?: return@LaunchedEffect
        source.setGeoJson(buildRegionsGeoJson(regions.filter { it.isMapUsableOffline }))
    }

    LaunchedEffect(styleReady, pois) {
        if (!styleReady) return@LaunchedEffect
        val source = mapRef?.style?.getSourceAs<GeoJsonSource>(SRC_POIS) ?: return@LaunchedEffect
        source.setGeoJson(buildPoisGeoJson(pois))
    }

    LaunchedEffect(styleReady, savedDestinations) {
        if (!styleReady) return@LaunchedEffect
        val source = mapRef?.style?.getSourceAs<GeoJsonSource>(SRC_SAVED) ?: return@LaunchedEffect
        source.setGeoJson(buildSavedGeoJson(savedDestinations))
    }

    LaunchedEffect(styleReady, userMarkers) {
        if (!styleReady) return@LaunchedEffect
        val source = mapRef?.style?.getSourceAs<GeoJsonSource>(SRC_MARKERS) ?: return@LaunchedEffect
        source.setGeoJson(buildMarkersGeoJson(userMarkers))
    }

    LaunchedEffect(styleReady, selectedPlace) {
        if (!styleReady) return@LaunchedEffect
        val source = mapRef?.style?.getSourceAs<GeoJsonSource>(SRC_SELECTED) ?: return@LaunchedEffect
        source.setGeoJson(buildSelectedGeoJson(selectedPlace))
    }

    LaunchedEffect(styleReady, routeResult) {
        if (!styleReady) return@LaunchedEffect
        val source = mapRef?.style?.getSourceAs<GeoJsonSource>(SRC_ROUTE) ?: return@LaunchedEffect
        source.setGeoJson(buildRouteGeoJson(routeResult))
    }

    LaunchedEffect(styleReady, selectionPolygon) {
        if (!styleReady) return@LaunchedEffect
        val source = mapRef?.style?.getSourceAs<GeoJsonSource>(SRC_SELECTION_POLY) ?: return@LaunchedEffect
        source.setGeoJson(buildSelectionPolygonGeoJson(selectionPolygon))
    }

    LaunchedEffect(styleReady, selectionDraftVertices, selectionDraftCenter) {
        if (!styleReady) return@LaunchedEffect
        val source = mapRef?.style?.getSourceAs<GeoJsonSource>(SRC_SELECTION_DRAFT) ?: return@LaunchedEffect
        source.setGeoJson(buildSelectionDraftGeoJson(selectionDraftVertices, selectionDraftCenter))
    }

    // Push real Location updates to MapLibre LocationComponent
    LaunchedEffect(styleReady, locationState, hasLocationPermission) {
        val map = mapRef ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        if (!styleReady || !hasLocationPermission) return@LaunchedEffect
        activateLocationComponent(map, style)
        val lat = locationState.latitude
        val lon = locationState.longitude
        if (lat != null && lon != null &&
            locationState.status != LocationFixStatus.PERMISSION_DENIED
        ) {
            val androidLoc = Location("aranya_gnss").apply {
                latitude = lat
                longitude = lon
                accuracy = locationState.accuracyMeters ?: 25f
                locationState.altitudeMeters?.let { altitude = it }
                locationState.bearingDegrees?.let { bearing = it }
                time = locationState.timestampMs ?: System.currentTimeMillis()
            }
            runCatching {
                map.locationComponent.forceLocationUpdate(listOf(androidLoc), false)
            }
        }
    }

    // Execute camera commands
    LaunchedEffect(cameraCommand, mapRef) {
        val cmd = cameraCommand ?: return@LaunchedEffect
        val map = mapRef ?: return@LaunchedEffect
        when {
            cmd.resetNorth -> {
                val updated = CameraPosition.Builder(map.cameraPosition).bearing(0.0).tilt(0.0).build()
                map.animateCamera(CameraUpdateFactory.newCameraPosition(updated), 300)
            }
            cmd.zoomDelta != null -> {
                val targetZoom = (map.cameraPosition.zoom + cmd.zoomDelta).coerceIn(3.0, 17.0)
                map.animateCamera(CameraUpdateFactory.zoomTo(targetZoom), 240)
            }
            cmd.bounds != null -> {
                val b = LatLngBounds.from(
                    cmd.bounds.north.coerceAtMost(85.0),
                    cmd.bounds.east.coerceAtMost(180.0),
                    cmd.bounds.south.coerceAtLeast(-85.0),
                    cmd.bounds.west.coerceAtLeast(-180.0)
                )
                map.animateCamera(CameraUpdateFactory.newLatLngBounds(b, 96), 450)
            }
            cmd.center != null -> {
                val builder = CameraPosition.Builder()
                    .target(LatLng(cmd.center.latitude, cmd.center.longitude))
                if (cmd.zoom != null) {
                    builder.zoom(cmd.zoom.coerceIn(3.0, 17.0))
                }
                map.animateCamera(CameraUpdateFactory.newCameraPosition(builder.build()), 400)
            }
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier.fillMaxSize()
    )
}

@Composable
private fun MapPreviewPlaceholder(modifier: Modifier = Modifier) {
    val bg = MaterialTheme.aranyaColors.sandTintSoft
    val contourColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
    val roadColor = MaterialTheme.aranyaColors.brandGreen.copy(alpha = 0.6f)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            for (i in 1..6) {
                val y = h * (i / 7f)
                val path = Path().apply {
                    moveTo(0f, y)
                    cubicTo(w * 0.3f, y - 34f, w * 0.7f, y + 36f, w, y - 10f)
                }
                drawPath(path, contourColor, style = Stroke(width = 2f))
            }
            val trailPath = Path().apply {
                moveTo(w * 0.18f, h * 0.72f)
                cubicTo(w * 0.35f, h * 0.52f, w * 0.56f, h * 0.55f, w * 0.74f, h * 0.36f)
            }
            drawPath(trailPath, roadColor, style = Stroke(width = 5f))
            drawCircle(color = Color(0xFF183D32), radius = 14f, center = Offset(w * 0.48f, h * 0.54f))
            drawCircle(color = Color(0xFFC84B31), radius = 11f, center = Offset(w * 0.74f, h * 0.36f))
        }
        Text(
            text = "MapLibre Offline Canvas Preview",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
        )
    }
}

private fun buildRegionsGeoJson(regions: List<OfflineMapRegion>): String {
    val features = JSONArray()
    regions.forEach { r ->
        val poly = r.effectivePolygon
        if (poly.size < 3) return@forEach
        val ring = JSONArray()
        poly.forEach { pt -> ring.put(JSONArray().put(pt.longitude).put(pt.latitude)) }
        ring.put(JSONArray().put(poly.first().longitude).put(poly.first().latitude))
        val geometry = JSONObject().apply {
            put("type", "Polygon")
            put("coordinates", JSONArray().put(ring))
        }
        val props = JSONObject().apply {
            put("id", r.id)
            put("name", r.name)
        }
        features.put(
            JSONObject().apply {
                put("type", "Feature")
                put("geometry", geometry)
                put("properties", props)
            }
        )
    }
    return JSONObject().apply {
        put("type", "FeatureCollection")
        put("features", features)
    }.toString()
}

private fun buildSelectionPolygonGeoJson(polygon: List<GeoPoint>): String {
    if (polygon.size < 3) return EMPTY_FEATURE_COLLECTION
    val ring = JSONArray()
    polygon.forEach { pt -> ring.put(JSONArray().put(pt.longitude).put(pt.latitude)) }
    ring.put(JSONArray().put(polygon.first().longitude).put(polygon.first().latitude))
    val geometry = JSONObject().apply {
        put("type", "Polygon")
        put("coordinates", JSONArray().put(ring))
    }
    val feature = JSONObject().apply {
        put("type", "Feature")
        put("geometry", geometry)
        put("properties", JSONObject())
    }
    return JSONObject().apply {
        put("type", "FeatureCollection")
        put("features", JSONArray().put(feature))
    }.toString()
}

private fun buildSelectionDraftGeoJson(
    vertices: List<GeoPoint>,
    centerPoint: GeoPoint?
): String {
    val features = JSONArray()
    if (vertices.size >= 2) {
        val lineCoords = JSONArray()
        vertices.forEach { pt -> lineCoords.put(JSONArray().put(pt.longitude).put(pt.latitude)) }
        features.put(
            JSONObject().apply {
                put("type", "Feature")
                put(
                    "geometry",
                    JSONObject().apply {
                        put("type", "LineString")
                        put("coordinates", lineCoords)
                    }
                )
                put("properties", JSONObject())
            }
        )
    }
    vertices.forEach { pt ->
        features.put(
            JSONObject().apply {
                put("type", "Feature")
                put(
                    "geometry",
                    JSONObject().apply {
                        put("type", "Point")
                        put("coordinates", JSONArray().put(pt.longitude).put(pt.latitude))
                    }
                )
                put("properties", JSONObject())
            }
        )
    }
    if (centerPoint != null) {
        features.put(
            JSONObject().apply {
                put("type", "Feature")
                put(
                    "geometry",
                    JSONObject().apply {
                        put("type", "Point")
                        put("coordinates", JSONArray().put(centerPoint.longitude).put(centerPoint.latitude))
                    }
                )
                put("properties", JSONObject())
            }
        )
    }
    return JSONObject().apply {
        put("type", "FeatureCollection")
        put("features", features)
    }.toString()
}

private fun buildPoisGeoJson(pois: List<OfflinePoi>): String {
    val features = JSONArray()
    pois.forEach { p ->
        val geometry = JSONObject().apply {
            put("type", "Point")
            put("coordinates", JSONArray().put(p.longitude).put(p.latitude))
        }
        val props = JSONObject().apply {
            put("id", p.id)
            put("name", p.name)
            put("category", p.category.label)
            put("isNature", p.category.isNatureOrTrekking)
        }
        features.put(
            JSONObject().apply {
                put("type", "Feature")
                put("geometry", geometry)
                put("properties", props)
            }
        )
    }
    return JSONObject().apply {
        put("type", "FeatureCollection")
        put("features", features)
    }.toString()
}

private fun buildSavedGeoJson(saved: List<SavedDestination>): String {
    val features = JSONArray()
    saved.forEach { s ->
        val geometry = JSONObject().apply {
            put("type", "Point")
            put("coordinates", JSONArray().put(s.longitude).put(s.latitude))
        }
        val props = JSONObject().apply {
            put("id", s.id)
            put("name", s.name)
        }
        features.put(
            JSONObject().apply {
                put("type", "Feature")
                put("geometry", geometry)
                put("properties", props)
            }
        )
    }
    return JSONObject().apply {
        put("type", "FeatureCollection")
        put("features", features)
    }.toString()
}

private fun buildMarkersGeoJson(markers: List<UserMarker>): String {
    val features = JSONArray()
    markers.forEach { m ->
        val geometry = JSONObject().apply {
            put("type", "Point")
            put("coordinates", JSONArray().put(m.longitude).put(m.latitude))
        }
        val props = JSONObject().apply {
            put("id", m.id)
            put("name", m.title)
        }
        features.put(
            JSONObject().apply {
                put("type", "Feature")
                put("geometry", geometry)
                put("properties", props)
            }
        )
    }
    return JSONObject().apply {
        put("type", "FeatureCollection")
        put("features", features)
    }.toString()
}

private fun buildSelectedGeoJson(selected: SelectedMapPlace?): String {
    if (selected == null) return EMPTY_FEATURE_COLLECTION
    val geometry = JSONObject().apply {
        put("type", "Point")
        put("coordinates", JSONArray().put(selected.point.longitude).put(selected.point.latitude))
    }
    val feature = JSONObject().apply {
        put("type", "Feature")
        put("geometry", geometry)
        put("properties", JSONObject().put("name", selected.name))
    }
    return JSONObject().apply {
        put("type", "FeatureCollection")
        put("features", JSONArray().put(feature))
    }.toString()
}

private fun buildRouteGeoJson(route: OfflineRouteResult?): String {
    val success = route as? OfflineRouteResult.Success ?: return EMPTY_FEATURE_COLLECTION
    if (success.points.size < 2) return EMPTY_FEATURE_COLLECTION
    val coords = JSONArray()
    success.points.forEach { pt ->
        coords.put(JSONArray().put(pt.longitude).put(pt.latitude))
    }
    val geometry = JSONObject().apply {
        put("type", "LineString")
        put("coordinates", coords)
    }
    val feature = JSONObject().apply {
        put("type", "Feature")
        put("geometry", geometry)
        put("properties", JSONObject().put("mode", success.mode.label))
    }
    return JSONObject().apply {
        put("type", "FeatureCollection")
        put("features", JSONArray().put(feature))
    }.toString()
}

private const val EMPTY_FEATURE_COLLECTION = """{"type":"FeatureCollection","features":[]}"""

private const val OFFLINE_FALLBACK_STYLE_JSON = """
{
  "version": 8,
  "name": "Aranya Offline Fallback",
  "sources": {},
  "layers": [
    {
      "id": "background",
      "type": "background",
      "paint": {
        "background-color": "#EFECE2"
      }
    }
  ]
}
"""
