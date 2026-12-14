package com.example.aranya.ui.maps

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.aranya.data.maps.AreaSelectionMethod
import com.example.aranya.data.maps.GeoPoint
import com.example.aranya.data.maps.LocationFixStatus
import com.example.aranya.data.maps.LocationRepository
import com.example.aranya.data.maps.LocationState
import com.example.aranya.data.maps.MapDetailLevel
import com.example.aranya.data.maps.MapDownloadStartResult
import com.example.aranya.data.maps.MapLayerType
import com.example.aranya.data.maps.MapRepository
import com.example.aranya.data.maps.MapStorageManager
import com.example.aranya.data.maps.OfflinePoiCategory
import com.example.aranya.data.maps.OfflineRouteResult
import com.example.aranya.data.maps.RouteTravelMode
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.theme.aranyaColors
import java.util.Locale

@Composable
fun ExploreMapScreen(
    mapRepository: MapRepository,
    locationRepository: LocationRepository,
    onNavigateToOfflineMaps: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
    openAreaSelectorInitially: Boolean = false,
    onConsumedInitialAreaSelector: () -> Unit = {}
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val scope = rememberCoroutineScope()

    val controller = remember(mapRepository, locationRepository) {
        MapStateController(
            mapRepository = mapRepository,
            locationRepository = locationRepository,
            scope = scope
        )
    }

    val regions by mapRepository.regions.collectAsState()
    val visiblePois by mapRepository.visiblePois.collectAsState()
    val savedDestinations by mapRepository.savedDestinations.collectAsState()
    val userMarkers by mapRepository.userMarkers.collectAsState()
    val locationState by locationRepository.locationState.collectAsState()

    var showLayerSheet by remember { mutableStateOf(false) }
    var showSavedSheet by remember { mutableStateOf(false) }
    var showAddMarkerDialog by remember { mutableStateOf(false) }
    var showManeuvers by remember { mutableStateOf(false) }
    var customAreaName by remember { mutableStateOf("") }

    var hasLocationPermission by remember {
        mutableStateOf(locationRepository.hasLocationPermission())
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        locationRepository.onPermissionResult(granted)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        val name = customAreaName.ifBlank { controller.suggestedCustomAreaName }
        handleDownloadStartFeedback(context, controller.startCustomAreaDownload(name))
    }

    LaunchedEffect(openAreaSelectorInitially) {
        if (openAreaSelectorInitially) {
            customAreaName = ""
            controller.enterCustomAreaSelection()
            onConsumedInitialAreaSelector()
        }
    }

    DisposableEffect(locationRepository) {
        if (!isPreview) {
            locationRepository.startTracking()
        }
        onDispose {
            if (!isPreview) {
                locationRepository.stopTracking()
            }
        }
    }

    LaunchedEffect(controller.feedbackBanner) {
        val msg = controller.feedbackBanner ?: return@LaunchedEffect
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        controller.clearFeedback()
    }

    val installedCount = regions.count { it.isMapUsableOffline }
    val activeDownloadCount = regions.count { it.status.isActiveTransfer }

    Box(modifier = modifier.fillMaxSize()) {
        // Full-bleed MapLibre surface with polygon & draft area highlights
        MapLibreComposeView(
            selectedLayer = controller.selectedLayer,
            showPois = controller.showPoisOverlay,
            regions = regions,
            pois = visiblePois,
            savedDestinations = savedDestinations,
            userMarkers = userMarkers,
            selectedPlace = controller.selectedPlace,
            routeResult = controller.routeResult,
            locationState = locationState,
            hasLocationPermission = hasLocationPermission,
            cameraCommand = controller.cameraCommand,
            onMapTap = { pt -> controller.handleMapTap(pt) },
            onMapLongPress = { pt -> controller.handleMapLongPress(pt) },
            onCameraIdle = { bounds, zoom, bearing ->
                controller.onCameraIdle(bounds, zoom, bearing)
            },
            selectionPolygon = controller.activeSelectionPolygon,
            selectionDraftVertices = if (
                controller.isSelectingCustomArea &&
                controller.areaSelectionMethod == AreaSelectionMethod.POLYGON
            ) {
                controller.drawnPolygonVertices
            } else {
                emptyList()
            },
            selectionDraftCenter = if (
                controller.isSelectingCustomArea &&
                controller.areaSelectionMethod == AreaSelectionMethod.RADIUS
            ) {
                controller.radiusCenter
            } else {
                null
            },
            modifier = Modifier.fillMaxSize()
        )

        // Top area selection header (when active) OR standard search bar & status pills
        if (controller.isSelectingCustomArea) {
            CustomAreaSelectionTopBar(
                controller = controller,
                onRequestLocationPermission = {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                },
                onClose = {
                    customAreaName = ""
                    controller.exitCustomAreaSelection()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )
        } else {
            // Top search bar, status pills & search results
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AranyaIcons.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (controller.searchQuery.isEmpty()) {
                            Text(
                                text = "Search offline peaks, trails, towns…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.aranyaColors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = controller.searchQuery,
                            onValueChange = { controller.updateSearchQuery(it) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { controller.updateSearchExpanded(true) }
                        )
                    }
                    if (controller.searchQuery.isNotEmpty() || controller.isSearchExpanded) {
                        IconButton(
                            onClick = {
                                controller.updateSearchQuery("")
                                controller.updateSearchExpanded(false)
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = AranyaIcons.Close,
                                contentDescription = "Close search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onNavigateToOfflineMaps,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = AranyaIcons.Download,
                                contentDescription = "Offline Maps",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = onNavigateToSettings,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = AranyaIcons.SettingsGear,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Compact GPS & Offline coverage chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GpsStatusPill(
                    locationState = locationState,
                    onClick = {
                        when (locationState.status) {
                            LocationFixStatus.PERMISSION_DENIED -> {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                            LocationFixStatus.GPS_DISABLED -> {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            }
                            else -> controller.recenterOnUserLocation()
                        }
                    }
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onNavigateToOfflineMaps)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AranyaIcons.MapFold,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                activeDownloadCount > 0 -> "Downloading ($activeDownloadCount)"
                                installedCount > 0 -> "$installedCount offline"
                                else -> "Get offline maps"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Layer notice banner (e.g., honest Satellite unavailability notice)
            controller.layerNoticeMessage?.let { notice ->
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { controller.clearFeedback() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = AranyaIcons.Close,
                                contentDescription = "Dismiss",
                                tint = MaterialTheme.aranyaColors.textMuted,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // Search Dropdown Drawer (local offline SQLite search)
            AnimatedVisibility(visible = controller.isSearchExpanded) {
                OfflineSearchDropdown(
                    controller = controller,
                    locationState = locationState,
                    onNavigateToOfflineMaps = onNavigateToOfflineMaps
                )
            }
            }
        }

        // Right-edge floating map controls (keep zoom controls accessible in area selection too)
        if (controller.isSelectingCustomArea) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 205.dp, end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
                    shadowElevation = 2.dp
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { controller.zoomBy(1.0) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = AranyaIcons.Plus,
                                contentDescription = "Zoom in",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        HorizontalDivider(
                            color = MaterialTheme.aranyaColors.divider,
                            modifier = Modifier.width(22.dp)
                        )
                        IconButton(
                            onClick = { controller.zoomBy(-1.0) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = AranyaIcons.Minus,
                                contentDescription = "Zoom out",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }

        // Right-edge floating map controls
        if (!controller.isSearchExpanded && !controller.isSelectingCustomArea) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MapControlButton(
                    icon = AranyaIcons.Compass,
                    contentDescription = "Reset north",
                    iconRotation = -controller.currentBearing,
                    onClick = { controller.resetNorth() }
                )
                MapControlButton(
                    icon = AranyaIcons.Crosshair,
                    contentDescription = "My location",
                    onClick = {
                        if (!hasLocationPermission) {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        } else if (!locationRepository.isGpsProviderEnabled()) {
                            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                        } else {
                            controller.recenterOnUserLocation()
                        }
                    }
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
                    shadowElevation = 2.dp
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { controller.zoomBy(1.0) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = AranyaIcons.Plus,
                                contentDescription = "Zoom in",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        HorizontalDivider(
                            color = MaterialTheme.aranyaColors.divider,
                            modifier = Modifier.width(24.dp)
                        )
                        IconButton(
                            onClick = { controller.zoomBy(-1.0) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = AranyaIcons.Minus,
                                contentDescription = "Zoom out",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                MapControlButton(
                    icon = AranyaIcons.Layers,
                    contentDescription = "Map layers",
                    onClick = { showLayerSheet = !showLayerSheet }
                )
                MapControlButton(
                    icon = AranyaIcons.Download,
                    contentDescription = "Select custom offline area",
                    onClick = { controller.enterCustomAreaSelection() }
                )
                MapControlButton(
                    icon = AranyaIcons.LocationOn,
                    contentDescription = "Add waypoint marker",
                    onClick = { showAddMarkerDialog = true }
                )
            }
        }

        // Bottom-left Saved & Pins pill when no sheet is open
        if (!controller.isSelectingCustomArea && controller.selectedPlace == null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 14.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showSavedSheet = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AranyaIcons.BookmarkFilled,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Saved (${savedDestinations.size}) · Pins (${userMarkers.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Layer selector floating card
        if (showLayerSheet) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(14.dp)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Map Layers",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.aranyaColors.headingColor
                        )
                        IconButton(
                            onClick = { showLayerSheet = false },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = AranyaIcons.Close,
                                contentDescription = "Close layers",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    MapLayerType.entries.forEach { layer ->
                        val isActive = when (layer) {
                            MapLayerType.POINTS_OF_INTEREST -> controller.showPoisOverlay
                            else -> controller.selectedLayer == layer
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isActive) MaterialTheme.aranyaColors.sandTintSoft
                                    else Color.Transparent
                                )
                                .clickable {
                                    controller.selectLayer(layer)
                                    if (layer != MapLayerType.SATELLITE) {
                                        showLayerSheet = false
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = layer.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (layer == MapLayerType.SATELLITE) {
                                        MaterialTheme.aranyaColors.textMuted
                                    } else {
                                        MaterialTheme.aranyaColors.headingColor
                                    }
                                )
                                Text(
                                    text = layer.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isActive) {
                                Icon(
                                    imageVector = AranyaIcons.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Custom Area Selection Bottom Panel
        if (controller.isSelectingCustomArea) {
            CustomAreaDownloadSheet(
                controller = controller,
                areaName = customAreaName,
                onAreaNameChange = { customAreaName = it },
                onStartDownload = {
                    val finalName = customAreaName.ifBlank { controller.suggestedCustomAreaName }
                    val needNotif = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    if (needNotif) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        handleDownloadStartFeedback(context, controller.startCustomAreaDownload(finalName))
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
            )
        }

        // Selected Place & Offline Route Sheet
        controller.selectedPlace?.let { place ->
            if (!controller.isSelectingCustomArea && !showLayerSheet) {
                SelectedPlaceSheet(
                    place = place,
                    isSaved = mapRepository.isDestinationSaved(place.id),
                    locationState = locationState,
                    routeMode = controller.routeMode,
                    routeResult = controller.routeResult,
                    isComputingRoute = controller.isComputingRoute,
                    showManeuvers = showManeuvers,
                    onToggleManeuvers = { showManeuvers = !showManeuvers },
                    onToggleSave = { controller.toggleSaveSelectedPlace() },
                    onDeleteMarker = { id -> controller.deleteUserMarker(id) },
                    onRouteModeChange = { mode -> controller.computeRouteToSelected(mode) },
                    onStartRoute = { controller.computeRouteToSelected(fromMarker = false) },
                    routeStart = controller.routeStart,
                    onSetStart = controller::setSelectedMarkerAsRouteStart,
                    onClearStart = controller::clearRouteStart,
                    onRouteFromStart = { controller.computeRouteToSelected(fromMarker = true) },
                    onClearRoute = { controller.clearRoute() },
                    onOpenOfflineMaps = onNavigateToOfflineMaps,
                    onDismiss = {
                        showManeuvers = false
                        controller.clearSelection()
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                )
            }
        }

        // Saved Destinations & User Markers Sheet
        if (showSavedSheet) {
            SavedAndMarkersSheet(
                savedDestinations = savedDestinations,
                userMarkers = userMarkers,
                onSelectSaved = {
                    showSavedSheet = false
                    controller.selectSavedDestination(it)
                },
                onDeleteSaved = { mapRepository.deleteSavedDestination(it) },
                onSelectMarker = {
                    showSavedSheet = false
                    controller.selectUserMarker(it)
                },
                onDeleteMarker = { controller.deleteUserMarker(it) },
                onDismiss = { showSavedSheet = false },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
            )
        }
    }

    if (showAddMarkerDialog) {
        AddWaypointDialog(
            defaultPoint = if (locationState.hasCoordinates) {
                GeoPoint(locationState.latitude!!, locationState.longitude!!)
            } else {
                GeoPoint(
                    controller.currentVisibleBounds.centerLat,
                    controller.currentVisibleBounds.centerLon
                )
            },
            hasGps = locationState.hasCoordinates,
            onConfirm = { title, note, pt ->
                controller.addCustomMarker(title, note, pt)
                showAddMarkerDialog = false
            },
            onDismiss = { showAddMarkerDialog = false }
        )
    }
}

@Composable
private fun GpsStatusPill(
    locationState: LocationState,
    onClick: () -> Unit
) {
    val dotColor = when (locationState.status) {
        LocationFixStatus.LIVE_GPS -> MaterialTheme.aranyaColors.success
        LocationFixStatus.LAST_KNOWN,
        LocationFixStatus.ACQUIRING -> MaterialTheme.aranyaColors.warning
        LocationFixStatus.PERMISSION_DENIED,
        LocationFixStatus.GPS_DISABLED,
        LocationFixStatus.UNAVAILABLE -> MaterialTheme.aranyaColors.danger
    }
    val label = when (locationState.status) {
        LocationFixStatus.LIVE_GPS -> {
            val acc = locationState.accuracyMeters?.let { " · ±${it.toInt()} m" } ?: ""
            "Live GPS$acc"
        }
        LocationFixStatus.LAST_KNOWN -> "Last known"
        LocationFixStatus.ACQUIRING -> "Acquiring GPS…"
        LocationFixStatus.PERMISSION_DENIED -> "Grant GPS"
        LocationFixStatus.GPS_DISABLED -> "GPS off"
        LocationFixStatus.UNAVAILABLE -> "GPS unavailable"
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun MapControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    iconRotation: Float = 0f
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
        shadowElevation = 2.dp
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(iconRotation)
            )
        }
    }
}

@Composable
private fun OfflineSearchDropdown(
    controller: MapStateController,
    locationState: LocationState,
    onNavigateToOfflineMaps: () -> Unit
) {
    val result = controller.searchResult
    val userPoint = if (locationState.hasCoordinates) {
        GeoPoint(locationState.latitude!!, locationState.longitude!!)
    } else null

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .heightIn(max = 360.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            val quickCategories = listOf(
                OfflinePoiCategory.PEAK,
                OfflinePoiCategory.WATERFALL,
                OfflinePoiCategory.LAKE,
                OfflinePoiCategory.TRAIL,
                OfflinePoiCategory.CAMPSITE,
                OfflinePoiCategory.TOWN
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickCategories.forEach { cat ->
                    val selected = controller.searchCategoryFilter == cat
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.aranyaColors.sandTintSoft,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { controller.selectSearchCategory(cat) }
                    ) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            val matches = result?.matches.orEmpty()
            if (matches.isEmpty()) {
                Column(modifier = Modifier.padding(vertical = 12.dp)) {
                    Text(
                        text = if ((result?.downloadedRegionCount ?: 0) == 0) {
                            "No offline regions downloaded yet."
                        } else {
                            "No matching destinations in downloaded regions."
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.aranyaColors.headingColor
                    )
                    result?.missingRegionHint?.let { hint ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = onNavigateToOfflineMaps) {
                        Text(
                            text = "Open Offline Maps →",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                LazyColumn {
                    items(matches, key = { it.id }) { match ->
                        val distText = match.distanceMeters?.let { d ->
                            val km = d / 1000.0
                            val dir = if (userPoint != null) {
                                " ${bearingToCardinal(userPoint.bearingDegreesTo(GeoPoint(match.latitude, match.longitude)))}"
                            } else ""
                            if (km >= 1.0) String.format(Locale.US, "%.1f km%s", km, dir)
                            else "${d.toInt()} m$dir"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { controller.selectSearchMatch(match) }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = match.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.aranyaColors.headingColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(match.category.label)
                                        match.elevationMeters?.let { elev -> append(" · $elev m") }
                                        if (match.regionName.isNotBlank()) append(" · ${match.regionName}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (distText != null) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = distText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomAreaSelectionTopBar(
    controller: MapStateController,
    onRequestLocationPermission: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
        shadowElevation = 4.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Select Offline Map Area",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.aranyaColors.headingColor
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = AranyaIcons.Close,
                        contentDescription = "Exit area selection",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 4 selection modes
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AreaSelectionMethod.entries.forEach { method ->
                    val active = controller.areaSelectionMethod == method
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.aranyaColors.sandTintSoft,
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { controller.selectAreaMethod(method) }
                    ) {
                        Text(
                            text = method.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (controller.areaSelectionMethod) {
                AreaSelectionMethod.STATE,
                AreaSelectionMethod.CITY_OR_DISTRICT -> {
                    val hint = if (controller.areaSelectionMethod == AreaSelectionMethod.STATE) {
                        "Search any Indian state (e.g. Jharkhand, Sikkim)…"
                    } else {
                        "Search any city or district (e.g. Ranchi, Netarhat)…"
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.aranyaColors.sandTintSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AranyaIcons.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (controller.adminSearchQuery.isEmpty()) {
                                    Text(
                                        text = hint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.aranyaColors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = controller.adminSearchQuery,
                                    onValueChange = { controller.updateAdminSearchQuery(it) },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (controller.isSearchingAdmin) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp
                                )
                            } else if (controller.adminSearchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { controller.updateAdminSearchQuery("") },
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Icon(
                                        imageVector = AranyaIcons.Close,
                                        contentDescription = "Clear search",
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        controller.adminSearchResults.forEach { area ->
                            val selected = controller.selectedAdminArea?.id == area.id
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) {
                                    MaterialTheme.aranyaColors.brandGreen.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.aranyaColors.sandTintSoft
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.aranyaColors.brandGreen
                                    } else {
                                        MaterialTheme.aranyaColors.divider
                                    }
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { controller.selectAdminArea(area) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = if (area.isFromOnlineLookup) "${area.name} · OSM" else area.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = MaterialTheme.aranyaColors.headingColor
                                    )
                                    Text(
                                        text = area.subtitle.substringBefore(" ·"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.aranyaColors.textMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                AreaSelectionMethod.RADIUS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tap map to place center · ${controller.radiusKm.toInt()} km radius",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.aranyaColors.sandTintSoft,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onRequestLocationPermission()
                                        controller.setRadiusCenterToGpsOrMap(useGps = true)
                                    }
                            ) {
                                Text(
                                    text = "Use GPS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.aranyaColors.sandTintSoft,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { controller.setRadiusCenterToGpsOrMap(useGps = false) }
                            ) {
                                Text(
                                    text = "Center",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    Slider(
                        value = controller.radiusKm,
                        onValueChange = { controller.updateRadiusKm(it) },
                        valueRange = 2f..60f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.aranyaColors.brandGreen,
                            activeTrackColor = MaterialTheme.aranyaColors.brandGreen
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                AreaSelectionMethod.POLYGON -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val count = controller.drawnPolygonVertices.size
                        Text(
                            text = when {
                                count == 0 -> "Tap map corners to draw your polygon (min 3 points)."
                                count < 3 -> "$count/3 points placed — tap ${3 - count} more point(s)."
                                controller.isPolygonClosed -> "Polygon closed ($count vertices). Tap map to redraw."
                                else -> "$count points placed — tap more or Close Shape."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { controller.undoPolygonVertex() },
                            enabled = controller.drawnPolygonVertices.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("Undo", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { controller.closeDrawnPolygon() },
                            enabled = controller.drawnPolygonVertices.size >= 3 && !controller.isPolygonClosed,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("Close Shape", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { controller.clearPolygonVertices() },
                            enabled = controller.drawnPolygonVertices.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("Clear", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomAreaDownloadSheet(
    controller: MapStateController,
    areaName: String,
    onAreaNameChange: (String) -> Unit,
    onStartDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val estimate = controller.customAreaEstimate
    var isExpanded by remember { mutableStateOf(true) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = if (isExpanded) 380.dp else 110.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = controller.suggestedCustomAreaName.ifBlank { "Offline Area Package" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.aranyaColors.headingColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (estimate != null) {
                        Text(
                            text = String.format(
                                Locale.US,
                                "%.0f km² · %s · %s",
                                estimate.areaKm2,
                                estimate.detailLevel.shortName,
                                MapStorageManager.formatBytes(estimate.totalEstimatedBytes)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (estimate.isDownloadable) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.aranyaColors.danger
                            }
                        )
                    } else {
                        Text(
                            text = "Place at least 3 points on the map to estimate download size.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.aranyaColors.textMuted
                        )
                    }
                }
                TextButton(
                    onClick = { isExpanded = !isExpanded },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (isExpanded) "Minimize" else "Configure",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = areaName,
                    onValueChange = onAreaNameChange,
                    label = { Text("Package name") },
                    placeholder = {
                        Text(controller.suggestedCustomAreaName.ifBlank { "Custom offline region" })
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "DOWNLOAD QUALITY PROFILE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.aranyaColors.textMuted
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MapDetailLevel.entries.forEach { level ->
                        val active = controller.customDetailLevel == level
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.aranyaColors.sandTintSoft,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { controller.updateCustomDetailLevel(level) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = level.shortName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = controller.customDetailLevel.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Include offline road & trail routing",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Supported directly for areas ≤ 14,000 km²",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.aranyaColors.textMuted
                        )
                    }
                    Switch(
                        checked = controller.customIncludeRouting,
                        onCheckedChange = { controller.updateCustomIncludeRouting(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = MaterialTheme.aranyaColors.brandGreen
                        )
                    )
                }

                if (estimate != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.aranyaColors.sandTintSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Tiles (${estimate.detailLevel.minZoom.toInt()}–${estimate.detailLevel.maxZoom.toInt()})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (estimate.reusedExistingTiles > 0L) {
                                        "${estimate.netNewTiles} new · ${estimate.reusedExistingTiles} reused"
                                    } else {
                                        "${estimate.tileCount} tiles"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Map & style + POIs" + if (estimate.estimatedRoutingBytes > 0L) " + Routing" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${MapStorageManager.formatBytes(estimate.totalEstimatedBytes)} (${MapStorageManager.formatBytes(estimate.availableDeviceBytes)} free)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (estimate.reusedBytesSaved > 0L) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Overlap savings: ~${MapStorageManager.formatBytes(estimate.reusedBytesSaved)} reused from downloaded maps",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.aranyaColors.success
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            estimate.expectedContentsSummary.forEach { bullet ->
                                Text(
                                    text = "• $bullet",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    estimate.largeAreaAdvisory?.let { advisory ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = advisory,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (!estimate.withinProviderTileLimit || !estimate.withinProviderSizeLimit) {
                                MaterialTheme.aranyaColors.danger
                            } else {
                                MaterialTheme.aranyaColors.warning
                            }
                        )
                    }
                    if (!estimate.hasEnoughStorage) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Insufficient free device storage for this selection.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.aranyaColors.danger
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onStartDownload,
                enabled = estimate?.isDownloadable == true,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.aranyaColors.brandGreen),
                modifier = Modifier.fillMaxWidth()
            ) {
                val ctaLabel = if (estimate != null) {
                    "Download Offline Map (${MapStorageManager.formatBytes(estimate.totalEstimatedBytes)})"
                } else {
                    "Select Area to Download"
                }
                Text(ctaLabel)
            }
        }
    }
}

@Composable
private fun SelectedPlaceSheet(
    place: SelectedMapPlace,
    isSaved: Boolean,
    locationState: LocationState,
    routeMode: RouteTravelMode,
    routeResult: OfflineRouteResult?,
    isComputingRoute: Boolean,
    showManeuvers: Boolean,
    onToggleManeuvers: () -> Unit,
    onToggleSave: () -> Unit,
    onDeleteMarker: (String) -> Unit,
    onRouteModeChange: (RouteTravelMode) -> Unit,
    onStartRoute: () -> Unit,
    routeStart: SelectedMapPlace.MarkerPlace?,
    onSetStart: () -> Unit,
    onClearStart: () -> Unit,
    onRouteFromStart: () -> Unit,
    onClearRoute: () -> Unit,
    onOpenOfflineMaps: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val userPoint = if (locationState.hasCoordinates) {
        GeoPoint(locationState.latitude!!, locationState.longitude!!)
    } else null

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 380.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.aranyaColors.headingColor
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append(place.subtitle)
                            if (userPoint != null) {
                                val distKm = userPoint.distanceMetersTo(place.point) / 1000.0
                                val dir = bearingToCardinal(userPoint.bearingDegreesTo(place.point))
                                append(String.format(Locale.US, " · %.1f km %s", distKm, dir))
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "%.4f°N, %.4f°E",
                            place.point.latitude,
                            place.point.longitude
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.aranyaColors.textMuted
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = AranyaIcons.Close,
                        contentDescription = "Close",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleSave,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (isSaved) AranyaIcons.BookmarkFilled else AranyaIcons.Bookmark,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isSaved) "Saved" else "Save")
                }

                Button(
                    onClick = onStartRoute,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.aranyaColors.brandGreen),
                    modifier = Modifier.weight(1.3f),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = AranyaIcons.RouteArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("From my location")
                }
            }

            if (routeStart != null) {
                Text("Route start: ${routeStart.name}", style = MaterialTheme.typography.bodySmall)
                Row {
                    if (routeStart.id != place.id) {
                        TextButton(onClick = onRouteFromStart) { Text("Route from start") }
                    }
                    TextButton(onClick = onClearStart) { Text("Clear start") }
                }
            }
            if (place is SelectedMapPlace.MarkerPlace && routeStart?.id != place.id) {
                TextButton(onClick = onSetStart) { Text("Set as start") }
            }

            if (place is SelectedMapPlace.MarkerPlace) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = { onDeleteMarker(place.id) },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Delete marker", color = MaterialTheme.aranyaColors.danger)
                }
            }

            if (isComputingRoute) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Computing offline route…",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            routeResult?.let { route ->
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                Spacer(modifier = Modifier.height(10.dp))

                // Travel mode selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RouteTravelMode.entries.forEach { mode ->
                        val active = routeMode == mode
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.aranyaColors.sandTintSoft,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onRouteModeChange(mode) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 7.dp)
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                when (route) {
                    is OfflineRouteResult.Success -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${formatDistance(route.distanceMeters)} · ${formatDuration(route.durationSeconds)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.aranyaColors.headingColor
                                )
                                Text(
                                    text = route.note ?: "Offline A* route · ${route.usedRegionNames.joinToString()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = onClearRoute) {
                                Text("Clear", color = MaterialTheme.aranyaColors.textMuted)
                            }
                        }

                        if (route.maneuvers.isNotEmpty()) {
                            TextButton(onClick = onToggleManeuvers) {
                                Text(
                                    text = if (showManeuvers) "Hide turn-by-turn (${route.maneuvers.size})"
                                    else "Show turn-by-turn (${route.maneuvers.size})",
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (showManeuvers) {
                                route.maneuvers.forEachIndexed { idx, step ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${idx + 1}. ${step.instruction} · ${step.streetOrTrailName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = formatDistance(step.distanceMeters),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.aranyaColors.textMuted
                                        )
                                    }
                                    HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                                }
                            }
                        }
                    }

                    is OfflineRouteResult.Unavailable -> {
                        Text(
                            text = "Offline route unavailable",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.aranyaColors.danger
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = route.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        route.missingCoverageHint?.let { hint ->
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(onClick = onOpenOfflineMaps) {
                            Text(
                                text = "Download routing data in Offline Maps →",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedAndMarkersSheet(
    savedDestinations: List<com.example.aranya.data.maps.SavedDestination>,
    userMarkers: List<com.example.aranya.data.maps.UserMarker>,
    onSelectSaved: (com.example.aranya.data.maps.SavedDestination) -> Unit,
    onDeleteSaved: (String) -> Unit,
    onSelectMarker: (com.example.aranya.data.maps.UserMarker) -> Unit,
    onDeleteMarker: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Saved Destinations & Pins",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.aranyaColors.headingColor
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(AranyaIcons.Close, contentDescription = "Close", modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = "Stored independently — preserved even if map regions are deleted.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (savedDestinations.isEmpty() && userMarkers.isEmpty()) {
                Text(
                    text = "Tap any POI or long-press the map to save a destination or drop a marker.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn {
                    if (savedDestinations.isNotEmpty()) {
                        item {
                            Text(
                                text = "SAVED DESTINATIONS",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.aranyaColors.textMuted
                            )
                        }
                        items(savedDestinations, key = { "s_${it.id}" }) { saved ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectSaved(saved) }
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = saved.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.aranyaColors.headingColor
                                    )
                                    Text(
                                        text = saved.categoryLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { onDeleteSaved(saved.id) }) {
                                    Text("Remove", color = MaterialTheme.aranyaColors.danger)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                        }
                    }

                    if (userMarkers.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "CUSTOM MARKERS",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.aranyaColors.textMuted
                            )
                        }
                        items(userMarkers, key = { "m_${it.id}" }) { marker ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectMarker(marker) }
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = marker.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.aranyaColors.headingColor
                                    )
                                    Text(
                                        text = marker.note.ifBlank {
                                            String.format(
                                                Locale.US,
                                                "%.4f°, %.4f°",
                                                marker.latitude,
                                                marker.longitude
                                            )
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { onDeleteMarker(marker.id) }) {
                                    Text("Delete", color = MaterialTheme.aranyaColors.danger)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddWaypointDialog(
    defaultPoint: GeoPoint,
    hasGps: Boolean,
    onConfirm: (String, String, GeoPoint) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.aranyaColors.headingColor,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = {
            Text(
                text = "Drop Waypoint Marker",
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (hasGps) {
                        String.format(
                            Locale.US,
                            "At current GPS position (%.4f°N, %.4f°E)",
                            defaultPoint.latitude,
                            defaultPoint.longitude
                        )
                    } else {
                        String.format(
                            Locale.US,
                            "At map center (%.4f°N, %.4f°E)",
                            defaultPoint.latitude,
                            defaultPoint.longitude
                        )
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Marker title") },
                    placeholder = { Text("Water source, campsite, ridge fork…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Field note (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(title, note, defaultPoint) }) {
                Text("Save Marker", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
            }
        }
    )
}

internal fun handleDownloadStartFeedback(context: android.content.Context, result: MapDownloadStartResult) {
    val msg = when (result) {
        MapDownloadStartResult.STARTED -> "Download started in background."
        MapDownloadStartResult.ALREADY_ACTIVE -> "Download is already in progress."
        MapDownloadStartResult.INSUFFICIENT_STORAGE -> "Insufficient device storage for this download."
        MapDownloadStartResult.NO_NETWORK -> "Internet connection required to start downloading map tiles."
        MapDownloadStartResult.EXCEEDS_PROVIDER_LIMIT -> "Area exceeds the 45,000-tile / 750 MB per-package download limit. Try Standard detail or a smaller area."
        MapDownloadStartResult.REGION_NOT_FOUND -> "Map region not found."
    }
    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
}

private fun bearingToCardinal(deg: Double): String {
    val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val index = (((deg + 22.5) % 360.0) / 45.0).toInt().coerceIn(0, 7)
    return dirs[index]
}

private fun formatDistance(meters: Double): String {
    return if (meters >= 1000.0) {
        String.format(Locale.US, "%.1f km", meters / 1000.0)
    } else {
        "${meters.toInt()} m"
    }
}

private fun formatDuration(seconds: Long): String {
    val totalMin = (seconds / 60L).coerceAtLeast(1L)
    val hrs = totalMin / 60L
    val mins = totalMin % 60L
    return if (hrs > 0L) "${hrs}h ${mins}m" else "${mins} min"
}
