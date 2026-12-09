package com.example.aranya.data.maps

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class IndiaMacroRegion(
    val title: String,
    val subtitle: String
) {
    NORTHERN_INDIA(
        title = "Northern India",
        subtitle = "Himalayan passes, valleys & foothill trails"
    ),
    SOUTHERN_INDIA(
        title = "Southern India",
        subtitle = "Western Ghats rainforests, sholas & coastal hills"
    ),
    EASTERN_INDIA(
        title = "Eastern India",
        subtitle = "Singalila ridges, deltas, coasts & island coves"
    ),
    WESTERN_INDIA(
        title = "Western India",
        subtitle = "Thar dunes, Aravalli forts & Sahyadri escarpments"
    ),
    CENTRAL_INDIA(
        title = "Central India",
        subtitle = "Satpura plateaus, tiger reserves & teak forests"
    ),
    NORTHEASTERN_INDIA(
        title = "Northeastern India",
        subtitle = "Cloud forests, living root ridges & high passes"
    )
}

enum class MapDetailLevel(
    val label: String,
    val shortName: String,
    val minZoom: Double,
    val maxZoom: Double,
    val avgBytesPerTile: Long,
    val description: String,
    val contentsBullet: String
) {
    STANDARD(
        label = "Standard (z6–z11)",
        shortName = "Standard",
        minZoom = 6.0,
        maxZoom = 11.0,
        avgBytesPerTile = 16_500L,
        description = "Essential coverage: highways, district roads, towns, rivers, lakes, parks & forest boundaries",
        contentsBullet = "Highways, district roads, major waterways, lakes, forest/park boundaries & towns (z6–z11, overzooms to z15)"
    ),
    DETAILED(
        label = "Detailed (z6–z13)",
        shortName = "Detailed",
        minZoom = 6.0,
        maxZoom = 13.0,
        avgBytesPerTile = 14_500L,
        description = "Detailed streets, residential roads, walking paths, trekking trails, streams, forests & landmarks",
        contentsBullet = "Full road networks, residential streets, walking paths, trekking trails, streams, forests, parks & landmarks (z6–z13, overzooms to z18)"
    ),
    MAXIMUM_DETAIL(
        label = "Maximum detail (z7–z14)",
        shortName = "Maximum",
        minZoom = 7.0,
        maxZoom = 14.0,
        avgBytesPerTile = 16_000L,
        description = "Highest vector zoom (z14): building footprints, fine footpaths, dense streets & full POI labels",
        contentsBullet = "Maximum vector tile detail: all roads, footpaths, trails, building footprints, micro-streams, parks & dense labels (z7–z14, overzooms to z20)"
    );

    companion object {
        fun fromStoredName(raw: String?): MapDetailLevel {
            return when (raw?.uppercase()) {
                "STANDARD" -> STANDARD
                "OVERVIEW" -> STANDARD
                "DETAILED" -> DETAILED
                "MAXIMUM_DETAIL" -> MAXIMUM_DETAIL
                "TRAIL_DETAIL" -> MAXIMUM_DETAIL
                else -> DETAILED
            }
        }
    }
}

data class GeoPoint(
    val latitude: Double,
    val longitude: Double
) {
    fun distanceMetersTo(other: GeoPoint): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(other.latitude - latitude)
        val dLon = Math.toRadians(other.longitude - longitude)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(latitude)) * cos(Math.toRadians(other.latitude)) *
            sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }

    fun bearingDegreesTo(other: GeoPoint): Double {
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(other.latitude)
        val dLon = Math.toRadians(other.longitude - longitude)
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }
}

data class BoundingBox(
    val north: Double,
    val south: Double,
    val east: Double,
    val west: Double
) {
    val centerLat: Double get() = (north + south) / 2.0
    val centerLon: Double get() = (east + west) / 2.0
    val latSpan: Double get() = (north - south).coerceAtLeast(0.0)
    val lonSpan: Double get() = (east - west).coerceAtLeast(0.0)

    fun contains(lat: Double, lon: Double): Boolean {
        return lat in south..north && lon in west..east
    }

    fun overlaps(other: BoundingBox): Boolean {
        return west <= other.east && east >= other.west &&
            south <= other.north && north >= other.south
    }

    fun approximateAreaKm2(): Double {
        val heightKm = GeoPoint(south, centerLon).distanceMetersTo(GeoPoint(north, centerLon)) / 1000.0
        val widthKm = GeoPoint(centerLat, west).distanceMetersTo(GeoPoint(centerLat, east)) / 1000.0
        return (heightKm * widthKm).coerceAtLeast(0.1)
    }

    fun computeTileCount(minZoom: Double, maxZoom: Double): Long {
        val minZ = minZoom.toInt().coerceIn(0, 18)
        val maxZ = maxZoom.toInt().coerceIn(minZ, 18)
        var total = 0L
        for (z in minZ..maxZ) {
            val n = 2.0.pow(z).toInt()
            val xMin = lonToTileX(west, n).coerceIn(0, n - 1)
            val xMax = lonToTileX(east, n).coerceIn(0, n - 1)
            val yMin = latToTileY(north, n).coerceIn(0, n - 1)
            val yMax = latToTileY(south, n).coerceIn(0, n - 1)
            val cols = (xMax - xMin + 1).toLong().coerceAtLeast(1L)
            val rows = (yMax - yMin + 1).toLong().coerceAtLeast(1L)
            total += cols * rows
        }
        return total
    }

    private fun lonToTileX(lon: Double, n: Int): Int {
        return floor((lon + 180.0) / 360.0 * n).toInt()
    }

    private fun latToTileY(lat: Double, n: Int): Int {
        val clamped = lat.coerceIn(-85.0511, 85.0511)
        val rad = Math.toRadians(clamped)
        return floor((1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * n).toInt()
    }
}

enum class MapDownloadStatus {
    NOT_DOWNLOADED,
    QUEUED,
    DOWNLOADING_TILES,
    DOWNLOADING_POIS,
    DOWNLOADING_ROUTING,
    PAUSED,
    VERIFYING,
    INSTALLED,
    UPDATE_AVAILABLE,
    ERROR;

    val isActiveTransfer: Boolean
        get() = this == QUEUED ||
            this == DOWNLOADING_TILES ||
            this == DOWNLOADING_POIS ||
            this == DOWNLOADING_ROUTING ||
            this == VERIFYING
}

enum class RoutingDataStatus {
    NOT_DOWNLOADED,
    DOWNLOADING,
    INSTALLED,
    UNAVAILABLE,
    ERROR
}

enum class MapLayerType(
    val label: String,
    val subtitle: String
) {
    STANDARD(
        label = "Standard",
        subtitle = "OpenFreeMap vector roads, cities, parks & waterways"
    ),
    TERRAIN(
        label = "Terrain",
        subtitle = "Vector map with hillshade elevation relief"
    ),
    SATELLITE(
        label = "Satellite",
        subtitle = "Requires offline-licensed imagery dataset (unavailable)"
    ),
    POINTS_OF_INTEREST(
        label = "POIs & Trails",
        subtitle = "Overlay downloaded nature, peaks, waterfalls & landmarks"
    )
}

data class PredefinedMapRegion(
    val id: String,
    val name: String,
    val macroGroup: IndiaMacroRegion,
    val subtitle: String,
    val coverageDescription: String,
    val bounds: BoundingBox,
    val detailLevel: MapDetailLevel,
    val polygon: List<GeoPoint> = emptyList(),
    val selectionMethod: AreaSelectionMethod = AreaSelectionMethod.POLYGON,
    val linkedTravelPackId: String? = null
)

data class OfflineMapRegion(
    val id: String,
    val name: String,
    val macroGroup: IndiaMacroRegion?,
    val subtitle: String,
    val coverageDescription: String,
    val bounds: BoundingBox,
    val minZoom: Double,
    val maxZoom: Double,
    val detailLevel: MapDetailLevel,
    val polygon: List<GeoPoint> = emptyList(),
    val selectionMethod: AreaSelectionMethod = AreaSelectionMethod.POLYGON,
    val radiusKm: Double? = null,
    val isCustomArea: Boolean = false,
    val linkedTravelPackId: String? = null,
    val mapLibreRegionId: Long? = null,
    val styleUrl: String = MapProviderConstants.STYLE_LIBERTY,
    val estimatedTileCount: Long = bounds.computeTileCount(minZoom, maxZoom),
    val reusedTileCount: Long = 0L,
    val estimatedTotalBytes: Long = estimateRegionBytes(
        tileCount = bounds.computeTileCount(minZoom, maxZoom),
        detailLevel = detailLevel,
        includeRouting = false
    ),
    val actualDownloadedBytes: Long = 0L,
    val completedResources: Long = 0L,
    val requiredResources: Long = 0L,
    val status: MapDownloadStatus = MapDownloadStatus.NOT_DOWNLOADED,
    val poiCount: Int = 0,
    val routingStatus: RoutingDataStatus = RoutingDataStatus.NOT_DOWNLOADED,
    val routingBytes: Long = 0L,
    val routingNodeCount: Int = 0,
    val routingEdgeCount: Int = 0,
    val mapVersion: Int = 1,
    val availableVersion: Int = 1,
    val lastUpdatedMs: Long? = null,
    val errorMessage: String? = null,
    val attribution: String = MapProviderConstants.OSM_ATTRIBUTION
) {
    val effectivePolygon: List<GeoPoint>
        get() = if (polygon.size >= 3) polygon else GeoGeometry.createBoundingBoxPolygon(bounds)

    val effectiveAreaKm2: Double
        get() = if (polygon.size >= 3) {
            GeoGeometry.computePolygonAreaKm2(polygon)
        } else {
            bounds.approximateAreaKm2()
        }

    val tileProgressFraction: Float
        get() = when {
            status == MapDownloadStatus.INSTALLED || status == MapDownloadStatus.UPDATE_AVAILABLE -> 1f
            requiredResources > 0L -> (completedResources.toFloat() / requiredResources.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }

    val isMapUsableOffline: Boolean
        get() = status == MapDownloadStatus.INSTALLED || status == MapDownloadStatus.UPDATE_AVAILABLE

    val hasRoutingOffline: Boolean
        get() = routingStatus == RoutingDataStatus.INSTALLED && routingEdgeCount > 0
}

data class CustomAreaEstimate(
    val selectionMethod: AreaSelectionMethod,
    val polygon: List<GeoPoint>,
    val bounds: BoundingBox,
    val radiusKm: Double? = null,
    val detailLevel: MapDetailLevel,
    val includeRouting: Boolean,
    val tileCount: Long,
    val reusedExistingTiles: Long = 0L,
    val netNewTiles: Long = tileCount,
    val areaKm2: Double,
    val estimatedTileBytes: Long,
    val estimatedStyleAndFontBytes: Long,
    val estimatedPoiBytes: Long,
    val estimatedRoutingBytes: Long,
    val reusedBytesSaved: Long = 0L,
    val grossEstimatedBytes: Long,
    val totalEstimatedBytes: Long,
    val availableDeviceBytes: Long,
    val expectedContentsSummary: List<String>,
    val withinProviderTileLimit: Boolean,
    val withinProviderSizeLimit: Boolean,
    val hasEnoughStorage: Boolean,
    val largeAreaAdvisory: String? = null
) {
    val estimatedMapBytes: Long get() = estimatedTileBytes + estimatedStyleAndFontBytes
    val isDownloadable: Boolean
        get() = withinProviderTileLimit && withinProviderSizeLimit && hasEnoughStorage && tileCount > 0L
}

enum class OfflinePoiCategory(
    val label: String,
    val isNatureOrTrekking: Boolean
) {
    CITY("City", false),
    TOWN("Town", false),
    VILLAGE("Village", false),
    PEAK("Peak / Mountain", true),
    WATERFALL("Waterfall", true),
    LAKE("Lake", true),
    RIVER("River", true),
    FOREST("Forest / Reserve", true),
    NATIONAL_PARK("National Park", true),
    TRAIL("Trail / Path", true),
    CAMPSITE("Campsite", true),
    SHELTER("Shelter / Hut", true),
    VIEWPOINT("Viewpoint", true),
    LANDMARK("Landmark", false)
}

data class OfflinePoi(
    val id: String,
    val regionId: String,
    val name: String,
    val category: OfflinePoiCategory,
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Int? = null,
    val description: String = "",
    val osmTags: String = "",
    val source: String = "OpenStreetMap (ODbL)"
)

data class SavedDestination(
    val id: String,
    val name: String,
    val categoryLabel: String,
    val latitude: Double,
    val longitude: Double,
    val regionId: String?,
    val note: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

data class UserMarker(
    val id: String,
    val title: String,
    val note: String,
    val latitude: Double,
    val longitude: Double,
    val createdAtMs: Long = System.currentTimeMillis()
)

enum class RouteTravelMode(
    val label: String,
    val speedMetersPerSec: Double
) {
    WALKING("Walk", 1.35),
    TREKKING("Trek", 0.95),
    CYCLING("Cycle", 4.4),
    DRIVING("Drive", 11.1)
}

data class RouteManeuver(
    val instruction: String,
    val streetOrTrailName: String,
    val distanceMeters: Double,
    val latitude: Double,
    val longitude: Double
)

sealed class OfflineRouteResult {
    data class Success(
        val mode: RouteTravelMode,
        val origin: GeoPoint,
        val destination: GeoPoint,
        val destinationName: String,
        val points: List<GeoPoint>,
        val distanceMeters: Double,
        val durationSeconds: Long,
        val maneuvers: List<RouteManeuver>,
        val usedRegionNames: List<String>,
        val note: String? = null
    ) : OfflineRouteResult()

    data class Unavailable(
        val reason: String,
        val missingCoverageHint: String? = null
    ) : OfflineRouteResult()
}

enum class LocationFixStatus {
    LIVE_GPS,
    LAST_KNOWN,
    ACQUIRING,
    PERMISSION_DENIED,
    GPS_DISABLED,
    UNAVAILABLE
}

data class LocationState(
    val status: LocationFixStatus = LocationFixStatus.ACQUIRING,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyMeters: Float? = null,
    val altitudeMeters: Double? = null,
    val bearingDegrees: Float? = null,
    val speedMps: Float? = null,
    val timestampMs: Long? = null,
    val providerLabel: String = "GPS / GNSS",
    val statusMessage: String = "Waiting for satellite fix…"
) {
    val hasCoordinates: Boolean
        get() = latitude != null && longitude != null
}

object MapProviderConstants {
    const val STYLE_LIBERTY = "https://tiles.openfreemap.org/styles/liberty"
    const val STYLE_BRIGHT = "https://tiles.openfreemap.org/styles/bright"
    const val STYLE_DARK = "https://tiles.openfreemap.org/styles/dark"
    const val TERRAIN_DEM_URL = "https://s3.amazonaws.com/elevation-tiles-prod/terrarium/{z}/{x}/{y}.png"
    const val OVERPASS_ENDPOINT = "https://overpass-api.de/api/interpreter"
    val OVERPASS_ENDPOINTS = listOf(
        OVERPASS_ENDPOINT,
        "https://overpass.kumi.systems/api/interpreter",
        "https://maps.mail.ru/osm/tools/overpass/api/interpreter"
    )
    const val NOMINATIM_SEARCH_ENDPOINT = "https://nominatim.openstreetmap.org/search"
    const val USER_AGENT = "Aranya-Android/1.0 (Offline Travel Companion; OpenFreeMap-Compliant)"
    const val OSM_ATTRIBUTION = "© OpenFreeMap · © OpenStreetMap contributors (ODbL)"

    // Safety limits supporting state-level packages (e.g., Jharkhand Detailed) while respecting OpenFreeMap concurrency
    const val OPENFREEMAP_MAX_TILES_PER_DOWNLOAD = 45_000L
    const val OPENFREEMAP_MAX_BYTES_PER_DOWNLOAD = 750L * 1024L * 1024L
    const val ADVISORY_LARGE_TILE_THRESHOLD = 9_000L
    const val OPENFREEMAP_MAX_PARALLEL_REQUESTS = 16
    const val OPENFREEMAP_MAX_TOTAL_REQUESTS = 24

    // Base style + OpenSans/Noto glyphs + sprite sheet overhead (~2.1 MB, shared in mbgl-offline.db)
    const val STYLE_GLYPH_OVERHEAD_BYTES = 2_100_000L
    // Average offline POI spatial index size
    const val BASE_POI_INDEX_BYTES = 350_000L
    // Average regional routing graph overhead estimate (~1.5 MB for corridors/cities)
    const val ROUTING_ESTIMATE_BYTES = 1_500_000L
    // Maximum area where full street/trail routing graph is practical via Overpass in one pass
    const val MAX_SINGLE_PASS_ROUTING_AREA_KM2 = 14_000.0
}

fun estimateRegionBytes(
    tileCount: Long,
    detailLevel: MapDetailLevel,
    includeRouting: Boolean,
    styleAlreadyCached: Boolean = false
): Long {
    val tileBytes = tileCount * detailLevel.avgBytesPerTile
    val styleBytes = if (styleAlreadyCached) 0L else MapProviderConstants.STYLE_GLYPH_OVERHEAD_BYTES
    val routingBytes = if (includeRouting) MapProviderConstants.ROUTING_ESTIMATE_BYTES else 0L
    return tileBytes + styleBytes + MapProviderConstants.BASE_POI_INDEX_BYTES + routingBytes
}
