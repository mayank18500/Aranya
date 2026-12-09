package com.example.aranya

import com.example.aranya.data.maps.AranyaMapDatabaseHelper
import com.example.aranya.data.maps.AreaSelectionMethod
import com.example.aranya.data.maps.BoundingBox
import com.example.aranya.data.maps.GeoGeometry
import com.example.aranya.data.maps.GeoPoint
import com.example.aranya.data.maps.IndiaGeographyCatalog
import com.example.aranya.data.maps.IndiaMacroRegion
import com.example.aranya.data.maps.MapDetailLevel
import com.example.aranya.data.maps.MapDownloadStatus
import com.example.aranya.data.maps.MapProviderConstants
import com.example.aranya.data.maps.OfflineRouteResult
import com.example.aranya.data.maps.OfflineRoutingRepository
import com.example.aranya.data.maps.OsmOverpassClient
import com.example.aranya.data.maps.PredefinedIndiaRegionsCatalog
import com.example.aranya.data.maps.RouteTravelMode
import com.example.aranya.data.maps.RoutingDataStatus
import com.example.aranya.data.maps.RoutingGraphDataSource
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException

class OfflineMapsUnitTest {

    @Test
    fun `all predefined India regions cover 6 macro groups and comply with OpenFreeMap limits`() {
        val regions = PredefinedIndiaRegionsCatalog.toInitialOfflineRegions()
        assertEquals(20, regions.size)

        val jharkhand = regions.firstOrNull { it.id == "reg_jharkhand_state" }
        val ranchi = regions.firstOrNull { it.id == "reg_ranchi_city" }
        assertTrue(jharkhand != null && jharkhand.polygon.size >= 3)
        assertTrue(ranchi != null && ranchi.polygon.size >= 3)

        val representedMacros = regions.mapNotNull { it.macroGroup }.toSet()
        assertEquals(IndiaMacroRegion.entries.toSet(), representedMacros)

        regions.forEach { region ->
            assertTrue(
                "${region.name} tileCount=${region.estimatedTileCount} exceeds limit",
                region.estimatedTileCount in 1..MapProviderConstants.OPENFREEMAP_MAX_TILES_PER_DOWNLOAD
            )
            assertTrue(
                "${region.name} bytes=${region.estimatedTotalBytes} exceeds limit",
                region.estimatedTotalBytes <= MapProviderConstants.OPENFREEMAP_MAX_BYTES_PER_DOWNLOAD
            )
        }
    }

    @Test
    fun `custom area estimate enforces tile size and storage bounds`() {
        val smallArea = BoundingBox(north = 30.55, south = 30.35, east = 79.30, west = 79.05)
        val okEstimate = PredefinedIndiaRegionsCatalog.calculateCustomAreaEstimate(
            bounds = smallArea,
            detailLevel = MapDetailLevel.STANDARD,
            includeRouting = true,
            availableDeviceBytes = 512L * 1024L * 1024L
        )
        assertTrue(okEstimate.isDownloadable)
        assertTrue(okEstimate.estimatedRoutingBytes > 0L)

        val lowStorageEstimate = PredefinedIndiaRegionsCatalog.calculateCustomAreaEstimate(
            bounds = smallArea,
            detailLevel = MapDetailLevel.STANDARD,
            includeRouting = true,
            availableDeviceBytes = 2L * 1024L * 1024L
        )
        assertFalse(lowStorageEstimate.hasEnoughStorage)
        assertFalse(lowStorageEstimate.isDownloadable)

        val oversizedArea = BoundingBox(north = 36.0, south = 8.0, east = 97.0, west = 68.0)
        val oversizedEstimate = PredefinedIndiaRegionsCatalog.calculateCustomAreaEstimate(
            bounds = oversizedArea,
            detailLevel = MapDetailLevel.MAXIMUM_DETAIL,
            includeRouting = false,
            availableDeviceBytes = 4L * 1024L * 1024L * 1024L
        )
        assertFalse(oversizedEstimate.withinProviderTileLimit)
        assertFalse(oversizedEstimate.isDownloadable)
    }

    @Test
    fun `jharkhand full state benchmark produces realistic detailed estimate around 80 MB`() {
        val standard = IndiaGeographyCatalog.calculateIntelligentEstimate(
            selectionMethod = AreaSelectionMethod.STATE,
            polygon = IndiaGeographyCatalog.jharkhandPolygon,
            detailLevel = MapDetailLevel.STANDARD,
            includeRouting = false,
            availableDeviceBytes = 4L * 1024L * 1024L * 1024L
        )
        val detailed = IndiaGeographyCatalog.calculateIntelligentEstimate(
            selectionMethod = AreaSelectionMethod.STATE,
            polygon = IndiaGeographyCatalog.jharkhandPolygon,
            detailLevel = MapDetailLevel.DETAILED,
            includeRouting = false,
            availableDeviceBytes = 4L * 1024L * 1024L * 1024L
        )
        val maxDetail = IndiaGeographyCatalog.calculateIntelligentEstimate(
            selectionMethod = AreaSelectionMethod.STATE,
            polygon = IndiaGeographyCatalog.jharkhandPolygon,
            detailLevel = MapDetailLevel.MAXIMUM_DETAIL,
            includeRouting = false,
            availableDeviceBytes = 4L * 1024L * 1024L * 1024L
        )

        assertTrue("Expected Jharkhand area ~79,700 km², got ${detailed.areaKm2}", detailed.areaKm2 in 65_000.0..95_000.0)
        assertTrue(detailed.isDownloadable)
        assertTrue(
            "Expected Jharkhand Detailed estimate ~60-115 MB, got ${detailed.totalEstimatedBytes}",
            detailed.totalEstimatedBytes in 55_000_000L..115_000_000L
        )
        assertTrue(standard.tileCount < detailed.tileCount)
        assertTrue(detailed.tileCount < maxDetail.tileCount)
        assertTrue(standard.totalEstimatedBytes < detailed.totalEstimatedBytes)
        assertTrue(detailed.totalEstimatedBytes < maxDetail.totalEstimatedBytes)
    }

    @Test
    fun `radius polygon custom polygon and overlap tile reuse work accurately`() {
        val ranchiCenter = GeoPoint(23.3441, 85.3096)
        val circle15Km = GeoGeometry.createCirclePolygon(ranchiCenter, radiusKm = 15.0)
        val circleArea = GeoGeometry.computePolygonAreaKm2(circle15Km)
        // pi * 15^2 = 706.86 km^2
        assertEquals(706.86, circleArea, 25.0)
        assertTrue(GeoGeometry.isPointInPolygon(ranchiCenter.latitude, ranchiCenter.longitude, circle15Km))
        assertFalse(GeoGeometry.isPointInPolygon(24.5, 86.5, circle15Km))

        val radiusEstimate = IndiaGeographyCatalog.calculateIntelligentEstimate(
            selectionMethod = AreaSelectionMethod.RADIUS,
            polygon = circle15Km,
            detailLevel = MapDetailLevel.DETAILED,
            includeRouting = true,
            availableDeviceBytes = 2L * 1024L * 1024L * 1024L,
            radiusKm = 15.0
        )
        assertTrue(radiusEstimate.isDownloadable)
        assertTrue(radiusEstimate.estimatedRoutingBytes > 0L)

        // Custom drawn 5-vertex polygon around Netarhat + GeoGeometry simplification
        val customPoly = listOf(
            GeoPoint(23.58, 84.18),
            GeoPoint(23.55, 84.38),
            GeoPoint(23.40, 84.42),
            GeoPoint(23.36, 84.22),
            GeoPoint(23.48, 84.14)
        )
        val polyBounds = GeoGeometry.computePolygonBounds(customPoly)
        assertEquals(23.58, polyBounds.north, 0.0001)
        assertEquals(84.14, polyBounds.west, 0.0001)
        val simplified = GeoGeometry.simplifyPolygon(circle15Km, maxPoints = 16)
        assertTrue(simplified.size in 3..16)

        // Overlap deduplication: Ranchi downloaded after Jharkhand reuses cached tiles
        val installedJharkhand = PredefinedIndiaRegionsCatalog.toInitialOfflineRegions()
            .first { it.id == "reg_jharkhand_state" }
            .copy(status = MapDownloadStatus.INSTALLED)
        val ranchiAfterJharkhand = IndiaGeographyCatalog.calculateIntelligentEstimate(
            selectionMethod = AreaSelectionMethod.CITY_OR_DISTRICT,
            polygon = IndiaGeographyCatalog.ranchiPolygon,
            detailLevel = MapDetailLevel.DETAILED,
            includeRouting = true,
            availableDeviceBytes = 2L * 1024L * 1024L * 1024L,
            existingInstalledRegions = listOf(installedJharkhand)
        )
        assertTrue(ranchiAfterJharkhand.reusedExistingTiles > 0L)
        assertTrue(ranchiAfterJharkhand.netNewTiles < ranchiAfterJharkhand.tileCount)
        assertTrue(ranchiAfterJharkhand.reusedBytesSaved > 0L)
        assertEquals(MapDetailLevel.STANDARD, MapDetailLevel.fromStoredName("OVERVIEW"))
        assertEquals(MapDetailLevel.MAXIMUM_DETAIL, MapDetailLevel.fromStoredName("TRAIL_DETAIL"))
    }

    @Test
    fun `offline routing computes shortest A-star path and respects travel mode and disconnection`() = runBlocking {
        // Synthetic Garhwal trail/road graph:
        // Node 1 (30.4800, 79.2100) --drive+trek--> Node 2 (30.4840, 79.2120)
        // Node 2 --trek only (~4.5 km)--> Node 3 (30.5200, 79.2300)
        // Node 3 --drive+trek--> Node 4 (30.5240, 79.2340)
        // Node 10 (30.5800, 79.2900) isolated node
        val nodes = mapOf(
            1L to GeoPoint(30.4800, 79.2100),
            2L to GeoPoint(30.4840, 79.2120),
            3L to GeoPoint(30.5200, 79.2300),
            4L to GeoPoint(30.5240, 79.2340),
            10L to GeoPoint(30.5800, 79.2900)
        )
        val e12 = AranyaMapDatabaseHelper.RoutingEdgeRecord(
            fromNode = 1L,
            toNode = 2L,
            name = "Chopta Road",
            highway = "secondary",
            distanceMeters = nodes.getValue(1L).distanceMetersTo(nodes.getValue(2L)),
            allowWalk = true,
            allowTrek = true,
            allowCycle = true,
            allowDrive = true
        )
        val e23 = AranyaMapDatabaseHelper.RoutingEdgeRecord(
            fromNode = 2L,
            toNode = 3L,
            name = "Tungnath Footpath",
            highway = "path",
            distanceMeters = nodes.getValue(2L).distanceMetersTo(nodes.getValue(3L)),
            allowWalk = true,
            allowTrek = true,
            allowCycle = false,
            allowDrive = false
        )
        val e34 = AranyaMapDatabaseHelper.RoutingEdgeRecord(
            fromNode = 3L,
            toNode = 4L,
            name = "Upper Ridge Track",
            highway = "unclassified",
            distanceMeters = nodes.getValue(3L).distanceMetersTo(nodes.getValue(4L)),
            allowWalk = true,
            allowTrek = true,
            allowCycle = true,
            allowDrive = true
        )

        val fakeDb = object : RoutingGraphDataSource {
            override fun loadRoutingNodesForRegions(regionIds: List<String>) = nodes
            override fun loadRoutingAdjacencyForRegions(
                regionIds: List<String>,
                mode: RouteTravelMode
            ): Map<Long, List<AranyaMapDatabaseHelper.RoutingEdgeRecord>> {
                val allowed = listOf(e12, e23, e34).filter {
                    when (mode) {
                        RouteTravelMode.WALKING -> it.allowWalk
                        RouteTravelMode.TREKKING -> it.allowTrek
                        RouteTravelMode.CYCLING -> it.allowCycle
                        RouteTravelMode.DRIVING -> it.allowDrive
                    }
                }
                return allowed.groupBy { it.fromNode }
            }
        }

        val repo = OfflineRoutingRepository(fakeDb)
        val baseRegion = PredefinedIndiaRegionsCatalog.toInitialOfflineRegions()
            .first { it.id == "reg_garhwal_himalayas" }

        // 1. Tiles installed, routing NOT installed -> Unavailable
        val noRoutingRegion = baseRegion.copy(
            status = MapDownloadStatus.INSTALLED,
            routingStatus = RoutingDataStatus.NOT_DOWNLOADED
        )
        val unavailableNoRouting = repo.calculateOfflineRoute(
            origin = GeoPoint(30.4801, 79.2101),
            destination = GeoPoint(30.5239, 79.2339),
            destinationName = "Upper Ridge",
            mode = RouteTravelMode.TREKKING,
            allRegions = listOf(noRoutingRegion)
        )
        assertTrue(unavailableNoRouting is OfflineRouteResult.Unavailable)

        // 2. Routing installed, TREKKING succeeds across Chopta Road + Tungnath Footpath + Upper Ridge Track
        val routedRegion = noRoutingRegion.copy(
            routingStatus = RoutingDataStatus.INSTALLED,
            routingEdgeCount = 3
        )
        val trekRoute = repo.calculateOfflineRoute(
            origin = GeoPoint(30.4801, 79.2101),
            destination = GeoPoint(30.5239, 79.2339),
            destinationName = "Upper Ridge",
            mode = RouteTravelMode.TREKKING,
            allRegions = listOf(routedRegion)
        )
        assertTrue(trekRoute is OfflineRouteResult.Success)
        val success = trekRoute as OfflineRouteResult.Success
        assertTrue(success.distanceMeters > 4_000.0)
        assertTrue(success.maneuvers.isNotEmpty())

        // 3. DRIVING cannot cross the footpath-only bridge between Node 2 and Node 3 -> Unavailable
        val driveRoute = repo.calculateOfflineRoute(
            origin = GeoPoint(30.4801, 79.2101),
            destination = GeoPoint(30.5239, 79.2339),
            destinationName = "Upper Ridge",
            mode = RouteTravelMode.DRIVING,
            allRegions = listOf(routedRegion)
        )
        assertTrue(driveRoute is OfflineRouteResult.Unavailable)

        // 4. Disconnected segment -> Unavailable (never fabricates straight line)
        val disconnected = repo.calculateOfflineRoute(
            origin = GeoPoint(30.4801, 79.2101),
            destination = GeoPoint(30.5800, 79.2900),
            destinationName = "Isolated Peak",
            mode = RouteTravelMode.TREKKING,
            allRegions = listOf(routedRegion)
        )
        assertTrue(disconnected is OfflineRouteResult.Unavailable)
    }

    @Test
    fun `geo point bearing and distance behave accurately`() {
        val south = GeoPoint(30.0, 79.0)
        val north = GeoPoint(31.0, 79.0)
        val bearingNorth = south.bearingDegreesTo(north)
        assertTrue(bearingNorth < 1.0 || bearingNorth > 359.0)

        val distKm = south.distanceMetersTo(north) / 1000.0
        assertEquals(111.19, distKm, 0.5)
    }

    @Test
    fun `overpass client rotates across mirrors on 504 timeout and runtime remark`() {
        val calledUrls = mutableListOf<String>()
        val fakeClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                val url = req.url.toString()
                calledUrls.add(url)
                when {
                    url.contains("mirror1") -> throw SocketTimeoutException("Read timed out")
                    url.contains("mirror2") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(504)
                        .message("Gateway Timeout")
                        .body("504 Gateway Time-out".toResponseBody("text/plain".toMediaType()))
                        .build()
                    url.contains("mirror3") -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(
                            """{"remark":"runtime error: Query timed out","elements":[]}"""
                                .toResponseBody("application/json".toMediaType())
                        )
                        .build()
                    else -> Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(
                            """
                            {
                              "elements": [
                                {
                                  "type": "node",
                                  "id": 1001,
                                  "lat": 23.3441,
                                  "lon": 85.3096,
                                  "tags": {"name": "Ranchi", "place": "city"}
                                }
                              ]
                            }
                            """.trimIndent().toResponseBody("application/json".toMediaType())
                        )
                        .build()
                }
            }
            .build()

        val client = OsmOverpassClient(
            endpoints = listOf(
                "https://mirror1.test/interpreter",
                "https://mirror2.test/interpreter",
                "https://mirror3.test/interpreter",
                "https://mirror4.test/interpreter"
            ),
            sleepBeforeRetryMs = { },
            customClient = fakeClient
        )

        val responseJson = client.executeOverpassQuery("[out:json][timeout:20];node(23,85,24,86);out;")
        assertEquals(4, calledUrls.size)
        assertTrue(responseJson.contains("\"Ranchi\""))
        assertEquals(16, MapProviderConstants.OPENFREEMAP_MAX_PARALLEL_REQUESTS)
        assertTrue(MapProviderConstants.OVERPASS_ENDPOINTS.size >= 3)
    }
}
