package com.example.aranya.data.maps

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class OfflineSearchMatch(
    val id: String,
    val name: String,
    val category: OfflinePoiCategory,
    val latitude: Double,
    val longitude: Double,
    val regionId: String,
    val regionName: String,
    val elevationMeters: Int?,
    val description: String,
    val source: String,
    val distanceMeters: Double? = null,
    val isSaved: Boolean = false
)

data class OfflineSearchResult(
    val query: String,
    val matches: List<OfflineSearchMatch>,
    val downloadedRegionCount: Int,
    val missingRegionHint: String? = null
)

class OfflineSearchRepository(
    private val db: AranyaMapDatabaseHelper
) {
    /**
     * Purely local search over downloaded OpenStreetMap POIs, saved destinations,
     * and user markers. Never performs network requests.
     */
    suspend fun searchOffline(
        query: String,
        categoryFilter: OfflinePoiCategory? = null,
        referencePoint: GeoPoint? = null,
        downloadedRegions: List<OfflineMapRegion>
    ): OfflineSearchResult = withContext(Dispatchers.IO) {
        val usableRegions = downloadedRegions.filter { it.isMapUsableOffline }
        val regionNameById = downloadedRegions.associate { it.id to it.name }
        val savedIds = db.getAllSavedDestinations().map { it.id }.toSet()

        val poiMatches = db.searchPoisLocally(query, categoryFilter, limit = 100)
            .map { poi ->
                val point = GeoPoint(poi.latitude, poi.longitude)
                OfflineSearchMatch(
                    id = poi.id,
                    name = poi.name,
                    category = poi.category,
                    latitude = poi.latitude,
                    longitude = poi.longitude,
                    regionId = poi.regionId,
                    regionName = regionNameById[poi.regionId] ?: "Downloaded Region",
                    elevationMeters = poi.elevationMeters,
                    description = poi.description,
                    source = poi.source,
                    distanceMeters = referencePoint?.distanceMetersTo(point),
                    isSaved = poi.id in savedIds
                )
            }

        val sorted = if (referencePoint != null) {
            poiMatches.sortedWith(
                compareBy<OfflineSearchMatch> {
                    if (query.isNotBlank() && it.name.equals(query.trim(), ignoreCase = true)) 0
                    else if (query.isNotBlank() && it.name.startsWith(query.trim(), ignoreCase = true)) 1
                    else 2
                }.thenBy { it.distanceMeters ?: Double.MAX_VALUE }
            )
        } else {
            poiMatches
        }

        // If user searched for a place belonging to an undownloaded predefined region, tell them honestly
        val trimmed = query.trim()
        val missingHint = if (sorted.isEmpty() && trimmed.length >= 3) {
            val undownloadedMatch = downloadedRegions.firstOrNull { region ->
                !region.isMapUsableOffline && (
                    region.name.contains(trimmed, ignoreCase = true) ||
                        region.coverageDescription.contains(trimmed, ignoreCase = true) ||
                        region.subtitle.contains(trimmed, ignoreCase = true)
                    )
            }
            when {
                usableRegions.isEmpty() ->
                    "No offline map regions have been downloaded yet. Download a region in Offline Maps to search places offline."
                undownloadedMatch != null ->
                    "\"$trimmed\" appears to be in ${undownloadedMatch.name}, which has not been downloaded yet."
                else ->
                    "\"$trimmed\" was not found in your ${usableRegions.size} downloaded region(s). The area may not be downloaded yet."
            }
        } else {
            null
        }

        OfflineSearchResult(
            query = query,
            matches = sorted,
            downloadedRegionCount = usableRegions.size,
            missingRegionHint = missingHint
        )
    }

    suspend fun getNearbyDownloadedLandmarks(
        point: GeoPoint,
        limit: Int = 8
    ): List<OfflineSearchMatch> = withContext(Dispatchers.IO) {
        val allRegions = db.getAllRegions().associateBy { it.id }
        val savedIds = db.getAllSavedDestinations().map { it.id }.toSet()
        // Query a ~0.5 deg window first, or all downloaded POIs if sparse
        val window = BoundingBox(
            north = point.latitude + 0.5,
            south = point.latitude - 0.5,
            east = point.longitude + 0.5,
            west = point.longitude - 0.5
        )
        val candidates = db.getPoisInBounds(window, limit = 300)
            .ifEmpty { db.getPoisInBounds(null, limit = 300) }

        candidates.map { poi ->
            val target = GeoPoint(poi.latitude, poi.longitude)
            OfflineSearchMatch(
                id = poi.id,
                name = poi.name,
                category = poi.category,
                latitude = poi.latitude,
                longitude = poi.longitude,
                regionId = poi.regionId,
                regionName = allRegions[poi.regionId]?.name ?: "Offline Map",
                elevationMeters = poi.elevationMeters,
                description = poi.description,
                source = poi.source,
                distanceMeters = point.distanceMetersTo(target),
                isSaved = poi.id in savedIds
            )
        }
            .sortedBy { it.distanceMeters ?: Double.MAX_VALUE }
            .take(limit)
    }
}
