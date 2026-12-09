package com.example.aranya.data.maps

import android.content.Context
import android.os.StatFs
import java.io.File

data class MapStorageSummary(
    val totalTileBytes: Long = 0L,
    val totalRoutingBytes: Long = 0L,
    val databaseBytes: Long = 0L,
    val totalUsedBytes: Long = 0L,
    val availableDeviceBytes: Long = 0L,
    val deduplicatedSavedBytes: Long = 0L,
    val installedRegionCount: Int = 0,
    val routedRegionCount: Int = 0,
    val savedDestinationCount: Int = 0,
    val userMarkerCount: Int = 0
)

class MapStorageManager(
    private val context: Context,
    private val db: AranyaMapDatabaseHelper
) {
    fun computeSummary(
        regions: List<OfflineMapRegion>,
        savedDestinations: List<SavedDestination>,
        userMarkers: List<UserMarker>
    ): MapStorageSummary {
        val installed = regions.filter { it.isMapUsableOffline }
        val tileBytesFromRegions = installed.sumOf { it.actualDownloadedBytes }
        val mbglDbBytes = File(context.filesDir, "mbgl-offline.db").let {
            if (it.exists()) it.length() else 0L
        }
        // MapLibre shares tiles in mbgl-offline.db across overlapping regions, so disk footprint is authoritative when > 0
        val totalTileBytes = if (mbglDbBytes > 0L) mbglDbBytes else tileBytesFromRegions
        val routingBytes = regions
            .filter { it.hasRoutingOffline }
            .sumOf { it.routingBytes }
        val dbBytes = db.estimateDatabaseSizeBytes()
        val availableBytes = runCatching {
            StatFs(context.filesDir.path).availableBytes
        }.getOrDefault(0L)
        val tileReuseEstimate = installed.sumOf { it.reusedTileCount * it.detailLevel.avgBytesPerTile }
        val actualDiskDedup = if (mbglDbBytes > 0L && tileBytesFromRegions > mbglDbBytes) {
            tileBytesFromRegions - mbglDbBytes
        } else 0L

        return MapStorageSummary(
            totalTileBytes = totalTileBytes,
            totalRoutingBytes = routingBytes,
            databaseBytes = dbBytes,
            totalUsedBytes = totalTileBytes + dbBytes,
            availableDeviceBytes = availableBytes,
            deduplicatedSavedBytes = maxOf(tileReuseEstimate, actualDiskDedup),
            installedRegionCount = installed.size,
            routedRegionCount = regions.count { it.hasRoutingOffline },
            savedDestinationCount = savedDestinations.size,
            userMarkerCount = userMarkers.size
        )
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 MB"
            val mb = bytes / (1024.0 * 1024.0)
            return if (mb >= 1024.0) {
                String.format(java.util.Locale.US, "%.2f GB", mb / 1024.0)
            } else if (mb >= 1.0) {
                String.format(java.util.Locale.US, "%.1f MB", mb)
            } else {
                val kb = (bytes / 1024.0).coerceAtLeast(1.0)
                String.format(java.util.Locale.US, "%.0f KB", kb)
            }
        }
    }
}
