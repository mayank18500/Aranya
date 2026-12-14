package com.example.aranya.ui.maps

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.aranya.data.maps.GeoGeometry
import com.example.aranya.data.maps.IndiaMacroRegion
import com.example.aranya.data.maps.MapDetailLevel
import com.example.aranya.data.maps.MapDownloadStartResult
import com.example.aranya.data.maps.MapDownloadStatus
import com.example.aranya.data.maps.MapProviderConstants
import com.example.aranya.data.maps.MapRepository
import com.example.aranya.data.maps.MapStorageManager
import com.example.aranya.data.maps.OfflineMapRegion
import com.example.aranya.data.maps.RoutingDataStatus
import com.example.aranya.data.maps.estimateRegionBytes
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.AranyaTopBar
import com.example.aranya.ui.theme.aranyaColors

private enum class RegionFilterTab(val label: String, val macro: IndiaMacroRegion? = null) {
    ALL("All"),
    DOWNLOADED("Downloaded"),
    CUSTOM("Custom"),
    NORTHERN(IndiaMacroRegion.NORTHERN_INDIA.title, IndiaMacroRegion.NORTHERN_INDIA),
    SOUTHERN(IndiaMacroRegion.SOUTHERN_INDIA.title, IndiaMacroRegion.SOUTHERN_INDIA),
    EASTERN(IndiaMacroRegion.EASTERN_INDIA.title, IndiaMacroRegion.EASTERN_INDIA),
    WESTERN(IndiaMacroRegion.WESTERN_INDIA.title, IndiaMacroRegion.WESTERN_INDIA),
    CENTRAL(IndiaMacroRegion.CENTRAL_INDIA.title, IndiaMacroRegion.CENTRAL_INDIA),
    NORTHEASTERN(IndiaMacroRegion.NORTHEASTERN_INDIA.title, IndiaMacroRegion.NORTHEASTERN_INDIA)
}

@Composable
fun OfflineMapsScreen(
    mapRepository: MapRepository,
    onBackClick: () -> Unit,
    onOpenExploreMap: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onSelectCustomArea: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val regions by mapRepository.regions.collectAsState()
    val storageSummary by mapRepository.storageSummary.collectAsState()

    var selectedTab by remember { mutableStateOf(RegionFilterTab.ALL) }
    var regionToDelete by remember { mutableStateOf<OfflineMapRegion?>(null) }
    var pendingDownloadAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        pendingDownloadAction?.invoke()
        pendingDownloadAction = null
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        val needAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needAsk) {
            pendingDownloadAction = action
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val filteredRegions = remember(regions, selectedTab) {
        when (selectedTab) {
            RegionFilterTab.ALL -> regions
            RegionFilterTab.DOWNLOADED -> regions.filter {
                it.isMapUsableOffline || it.status.isActiveTransfer || it.status == MapDownloadStatus.PAUSED
            }
            RegionFilterTab.CUSTOM -> regions.filter { it.isCustomArea }
            else -> regions.filter { it.macroGroup == selectedTab.macro }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        AranyaTopBar(
            title = "Offline maps",
            showBackButton = true,
            onBackClick = onBackClick,
            showSettingsButton = false,
            extraActions = {
                if (onOpenExploreMap != null) {
                    TextButton(onClick = onOpenExploreMap) {
                        Text(
                            text = "Open Map",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "MAP & ROUTING STORAGE",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.aranyaColors.textMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "${MapStorageManager.formatBytes(storageSummary.totalUsedBytes)} used",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.aranyaColors.headingColor
                    )
                    Text(
                        text = "${MapStorageManager.formatBytes(storageSummary.availableDeviceBytes)} free",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                val denom = (storageSummary.totalUsedBytes + storageSummary.availableDeviceBytes)
                    .coerceAtLeast(1L)
                val fraction = (storageSummary.totalUsedBytes.toFloat() / denom.toFloat())
                    .coerceIn(0.02f, 1f)
                LinearProgressIndicator(
                    progress = { fraction },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.aranyaColors.sandTint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Tiles: ${MapStorageManager.formatBytes(storageSummary.totalTileBytes)} · " +
                        "Routing: ${MapStorageManager.formatBytes(storageSummary.totalRoutingBytes)} · " +
                        "POIs & DB: ${MapStorageManager.formatBytes(storageSummary.databaseBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (storageSummary.deduplicatedSavedBytes > 0L) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Shared tile cache saved ~${MapStorageManager.formatBytes(storageSummary.deduplicatedSavedBytes)} across overlapping areas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.aranyaColors.success
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Saved destinations (${storageSummary.savedDestinationCount}) & custom markers (${storageSummary.userMarkerCount}) remain preserved if you delete a downloaded map.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.aranyaColors.textMuted
                )

                if (onSelectCustomArea != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.aranyaColors.brandGreen.copy(alpha = 0.09f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onSelectCustomArea)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Select Custom Area on Map",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.aranyaColors.headingColor
                                )
                                Text(
                                    text = "Any State, City / District, Radius or Draw Polygon",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = AranyaIcons.ArrowForward,
                                contentDescription = "Open area selector",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Macro Region Filter Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RegionFilterTab.entries.forEach { tab ->
                        val active = selectedTab == tab
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.aranyaColors.sandTintSoft,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedTab = tab }
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
            }

            if (filteredRegions.isEmpty()) {
                item {
                    Text(
                        text = "No regions in this view yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            } else {
                items(filteredRegions, key = { it.id }) { region ->
                    OfflineMapRegionRow(
                        region = region,
                        onDownload = { detailLevel, includeRouting ->
                            runWithNotificationPermission {
                                val res = mapRepository.startPredefinedDownload(
                                    regionId = region.id,
                                    includeRouting = includeRouting,
                                    detailLevelOverride = detailLevel
                                )
                                handleDownloadResult(context, res)
                            }
                        },
                        onPause = { mapRepository.pauseRegionDownload(region.id) },
                        onResumeOrRetry = { includeRouting ->
                            runWithNotificationPermission {
                                val res = mapRepository.resumeRegionDownload(region.id, includeRouting)
                                handleDownloadResult(context, res)
                            }
                        },
                        onCancel = { mapRepository.cancelRegionDownload(region.id) },
                        onUpdate = {
                            runWithNotificationPermission {
                                val res = mapRepository.updateRegion(region.id)
                                handleDownloadResult(context, res)
                            }
                        },
                        onDelete = { regionToDelete = region },
                        onDownloadRouting = {
                            runWithNotificationPermission {
                                val res = mapRepository.downloadRoutingData(region.id)
                                handleDownloadResult(context, res)
                            }
                        },
                        onDeleteRouting = {
                            mapRepository.deleteRoutingData(region.id)
                            Toast.makeText(
                                context,
                                "Routing data removed for ${region.name}.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    regionToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { regionToDelete = null },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.aranyaColors.headingColor,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text(
                    text = "Delete ${target.name}?",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Text(
                    text = "Offline vector tiles, POIs, and routing data for ${target.name} will be removed. Your Saved Destinations and Custom Markers will be kept.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        mapRepository.deleteRegion(target.id)
                        regionToDelete = null
                        Toast.makeText(context, "${target.name} deleted.", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.aranyaColors.danger,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { regionToDelete = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }
}

@Composable
private fun OfflineMapRegionRow(
    region: OfflineMapRegion,
    onDownload: (MapDetailLevel, Boolean) -> Unit,
    onPause: () -> Unit,
    onResumeOrRetry: (Boolean) -> Unit,
    onCancel: () -> Unit,
    onUpdate: () -> Unit,
    onDelete: () -> Unit,
    onDownloadRouting: () -> Unit,
    onDeleteRouting: () -> Unit
) {
    var selectedDetail by remember(region.id, region.detailLevel) {
        mutableStateOf(region.detailLevel)
    }
    val routingSupported = region.effectiveAreaKm2 <= MapProviderConstants.MAX_SINGLE_PASS_ROUTING_AREA_KM2
    var routingSelected by rememberSaveable(region.id) { mutableStateOf(true) }
    val includeRouting = routingSupported && routingSelected
    val previewStats = remember(region.id, selectedDetail, region.status, includeRouting) {
        if (region.status == MapDownloadStatus.NOT_DOWNLOADED) {
            val stats = GeoGeometry.computeExactPolygonTileStats(
                polygon = region.effectivePolygon,
                minZoom = selectedDetail.minZoom,
                maxZoom = selectedDetail.maxZoom
            )
            stats.totalTilesNeeded to estimateRegionBytes(
                tileCount = stats.totalTilesNeeded,
                detailLevel = selectedDetail,
                includeRouting = includeRouting
            )
        } else {
            region.estimatedTileCount to region.estimatedTotalBytes
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = region.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.aranyaColors.headingColor
                )
                Text(
                    text = buildString {
                        region.macroGroup?.let { append("${it.title} · ") }
                        if (region.isCustomArea) append("${region.selectionMethod.shortLabel} · ")
                        append(region.subtitle)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = region.coverageDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.aranyaColors.textMuted
                )
                Spacer(modifier = Modifier.height(4.dp))
                val sizeText = if (region.actualDownloadedBytes > 0L) {
                    MapStorageManager.formatBytes(region.actualDownloadedBytes)
                } else {
                    "~${MapStorageManager.formatBytes(previewStats.second)}"
                }
                val reusedSuffix = if (region.reusedTileCount > 0L) {
                    " · ${region.reusedTileCount} cached tiles reused"
                } else {
                    ""
                }
                val statusText = when (region.status) {
                    MapDownloadStatus.NOT_DOWNLOADED ->
                        "${selectedDetail.shortName} · ${previewStats.first} tiles · $sizeText"
                    MapDownloadStatus.QUEUED -> "Queued (${region.detailLevel.shortName})…"
                    MapDownloadStatus.DOWNLOADING_TILES -> {
                        val pct = (region.tileProgressFraction * 100).toInt()
                        if (region.errorMessage != null) {
                            "Downloading ${region.detailLevel.shortName} tiles · $pct% · ${region.errorMessage}"
                        } else {
                            "Downloading ${region.detailLevel.shortName} tiles · $pct% ($sizeText)"
                        }
                    }
                    MapDownloadStatus.DOWNLOADING_POIS -> "Indexing offline POIs & landmarks…"
                    MapDownloadStatus.DOWNLOADING_ROUTING -> "Downloading road & trail routing graph…"
                    MapDownloadStatus.PAUSED ->
                        "Paused · ${(region.tileProgressFraction * 100).toInt()}%"
                    MapDownloadStatus.VERIFYING -> "Verifying offline map integrity…"
                    MapDownloadStatus.INSTALLED ->
                        "Map tiles ready (${region.detailLevel.shortName}) · $sizeText · ${region.poiCount} POIs$reusedSuffix"
                    MapDownloadStatus.UPDATE_AVAILABLE ->
                        "Update available (v${region.availableVersion}) · $sizeText"
                    MapDownloadStatus.ERROR ->
                        region.errorMessage ?: "Download failed"
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = when (region.status) {
                        MapDownloadStatus.INSTALLED -> MaterialTheme.aranyaColors.success
                        MapDownloadStatus.ERROR -> MaterialTheme.aranyaColors.danger
                        MapDownloadStatus.PAUSED,
                        MapDownloadStatus.UPDATE_AVAILABLE -> MaterialTheme.aranyaColors.warning
                        MapDownloadStatus.NOT_DOWNLOADED -> MaterialTheme.aranyaColors.textMuted
                        else -> MaterialTheme.colorScheme.primary
                    }
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            when (region.status) {
                MapDownloadStatus.NOT_DOWNLOADED -> {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onDownload(selectedDetail, includeRouting) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AranyaIcons.Download,
                            contentDescription = "Download ${region.name}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Download",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                MapDownloadStatus.QUEUED,
                MapDownloadStatus.DOWNLOADING_TILES,
                MapDownloadStatus.DOWNLOADING_POIS,
                MapDownloadStatus.DOWNLOADING_ROUTING,
                MapDownloadStatus.VERIFYING -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (region.status == MapDownloadStatus.DOWNLOADING_TILES) {
                            TextButton(onClick = onPause) {
                                Text("Pause", color = MaterialTheme.colorScheme.primary)
                            }
                        } else {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        }
                        TextButton(onClick = onCancel) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                MapDownloadStatus.PAUSED -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { onResumeOrRetry(includeRouting) }) {
                            Text("Resume", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(onClick = onCancel) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                MapDownloadStatus.ERROR -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { onResumeOrRetry(includeRouting) }) {
                            Text("Retry", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(onClick = onDelete) {
                            Text("Clear", color = MaterialTheme.aranyaColors.danger)
                        }
                    }
                }
                MapDownloadStatus.UPDATE_AVAILABLE -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onUpdate) {
                            Text("Update", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(onClick = onDelete) {
                            Text("Delete", color = MaterialTheme.aranyaColors.danger)
                        }
                    }
                }
                MapDownloadStatus.INSTALLED -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onUpdate) {
                            Text("Refresh", color = MaterialTheme.colorScheme.primary)
                        }
                        TextButton(onClick = onDelete) {
                            Text("Delete", color = MaterialTheme.aranyaColors.danger)
                        }
                    }
                }
            }
        }

        if (region.status == MapDownloadStatus.NOT_DOWNLOADED ||
            region.status == MapDownloadStatus.PAUSED || region.status == MapDownloadStatus.ERROR
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = includeRouting, enabled = routingSupported, onCheckedChange = { routingSelected = it })
                Text("Include offline road and trail routing")
            }
        }

        if (region.status == MapDownloadStatus.NOT_DOWNLOADED) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MapDetailLevel.entries.forEach { level ->
                    val active = selectedDetail == level
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.aranyaColors.sandTintSoft,
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .clickable { selectedDetail = level }
                    ) {
                        Text(
                            text = level.shortName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (region.status.isActiveTransfer || region.status == MapDownloadStatus.PAUSED) {
            Spacer(modifier = Modifier.height(8.dp))
            if (region.status == MapDownloadStatus.DOWNLOADING_TILES || region.status == MapDownloadStatus.PAUSED) {
                LinearProgressIndicator(
                    progress = { region.tileProgressFraction },
                    color = if (region.status == MapDownloadStatus.PAUSED) {
                        MaterialTheme.aranyaColors.warning
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    trackColor = MaterialTheme.aranyaColors.sandTint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            } else {
                LinearProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.aranyaColors.sandTint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }
        }

        // Independent Offline Routing Data section
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.aranyaColors.sandTintSoft)
                .padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (region.routingStatus) {
                            RoutingDataStatus.INSTALLED ->
                                "Offline routing ready · ${region.routingEdgeCount} segments (${MapStorageManager.formatBytes(region.routingBytes)})"
                            RoutingDataStatus.DOWNLOADING -> "Downloading road & trail graph…"
                            RoutingDataStatus.ERROR -> "Routing download failed"
                            RoutingDataStatus.UNAVAILABLE -> "Routing unavailable in this bounding area"
                            RoutingDataStatus.NOT_DOWNLOADED -> if (routingSupported) "Routing not downloaded" else "Select a smaller area for offline routing"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = when (region.routingStatus) {
                            RoutingDataStatus.INSTALLED -> MaterialTheme.aranyaColors.success
                            RoutingDataStatus.ERROR -> MaterialTheme.aranyaColors.danger
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                when (region.routingStatus) {
                    RoutingDataStatus.NOT_DOWNLOADED,
                    RoutingDataStatus.ERROR -> if (routingSupported) {
                        Text(
                            text = if (region.routingStatus == RoutingDataStatus.ERROR) "Retry routing" else "Add routing",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onDownloadRouting)
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    RoutingDataStatus.DOWNLOADING -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp
                        )
                    }
                    RoutingDataStatus.INSTALLED -> {
                        Text(
                            text = "Remove",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.aranyaColors.danger,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onDeleteRouting)
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    RoutingDataStatus.UNAVAILABLE -> Unit
                }
            }
        }
    }
}

private fun handleDownloadResult(context: android.content.Context, result: MapDownloadStartResult) {
    handleDownloadStartFeedback(context, result)
}
