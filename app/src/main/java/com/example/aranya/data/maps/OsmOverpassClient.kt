package com.example.aranya.data.maps

import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

data class RoutingGraphDownloadResult(
    val nodes: List<AranyaMapDatabaseHelper.RoutingNodeRecord>,
    val edges: List<AranyaMapDatabaseHelper.RoutingEdgeRecord>,
    val rawPayloadBytes: Long,
    val coverageNote: String
)

class OsmOverpassClient(
    private val endpoints: List<String> = MapProviderConstants.OVERPASS_ENDPOINTS,
    private val sleepBeforeRetryMs: (Long) -> Unit = { Thread.sleep(it) },
    customClient: OkHttpClient? = null
) {

    private val client = customClient ?: OkHttpClient.Builder()
        .connectionPool(ConnectionPool(4, 2, TimeUnit.MINUTES))
        .retryOnConnectionFailure(true)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(22, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .callTimeout(28, TimeUnit.SECONDS)
        .build()

    /**
     * Queries OpenStreetMap Overpass API for named destinations, settlements, nature,
     * waterways, trails, peaks, campsites, and landmarks within [bounds] (and filtered by [polygon]).
     */
    fun fetchRegionPois(
        regionId: String,
        bounds: BoundingBox,
        polygon: List<GeoPoint> = emptyList()
    ): List<OfflinePoi> {
        val bbox = String.format(
            Locale.US,
            "%.5f,%.5f,%.5f,%.5f",
            bounds.south,
            bounds.west,
            bounds.north,
            bounds.east
        )
        val areaKm2 = if (polygon.size >= 3) {
            GeoGeometry.computePolygonAreaKm2(polygon)
        } else {
            bounds.approximateAreaKm2()
        }
        val query = if (areaKm2 > MapProviderConstants.MAX_SINGLE_PASS_ROUTING_AREA_KM2) {
            // State-sized region: restrict to fast indexed node & protected-area queries so Overpass responds in <5s
            """
            [out:json][timeout:20];
            (
              node["place"~"city|town"]["name"]($bbox);
              node["natural"~"peak|waterfall"]["name"]($bbox);
              node["waterway"="waterfall"]["name"]($bbox);
              nwr["boundary"="national_park"]["name"]($bbox);
              nwr["leisure"="nature_reserve"]["name"]($bbox);
              node["tourism"~"viewpoint|camp_site|attraction"]["name"]($bbox);
            );
            out center 500;
            """.trimIndent()
        } else {
            """
            [out:json][timeout:20];
            (
              node["place"~"city|town|village"]["name"]($bbox);
              node["natural"~"peak|waterfall|spring|ridge|saddle|wood"]["name"]($bbox);
              way["natural"~"forest|wood|water|peak"]["name"]($bbox);
              way["waterway"~"river|waterfall|stream"]["name"]($bbox);
              node["waterway"="waterfall"]["name"]($bbox);
              node["tourism"~"camp_site|viewpoint|alpine_hut|wilderness_hut|attraction"]["name"]($bbox);
              way["tourism"~"camp_site|viewpoint|attraction"]["name"]($bbox);
              node["leisure"~"park|nature_reserve"]["name"]($bbox);
              way["leisure"~"park|nature_reserve"]["name"]($bbox);
              way["boundary"="national_park"]["name"]($bbox);
              way["highway"~"path|track|footway|bridleway"]["name"]($bbox);
            );
            out center 500;
            """.trimIndent()
        }

        val jsonStr = executeOverpassQuery(query)
        val root = JSONObject(jsonStr)
        val elements = root.optJSONArray("elements") ?: return emptyList()

        val result = ArrayList<OfflinePoi>(elements.length())
        val seenKeys = HashSet<String>()

        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            val tags = el.optJSONObject("tags") ?: continue
            val name = tags.optString("name").trim()
            if (name.isEmpty()) continue

            val center = el.optJSONObject("center")
            val lat = when {
                el.has("lat") -> el.optDouble("lat", Double.NaN)
                center != null -> center.optDouble("lat", Double.NaN)
                else -> Double.NaN
            }
            val lon = when {
                el.has("lon") -> el.optDouble("lon", Double.NaN)
                center != null -> center.optDouble("lon", Double.NaN)
                else -> Double.NaN
            }
            if (lat.isNaN() || lon.isNaN()) continue
            if (polygon.size >= 3 && !GeoGeometry.isPointInPolygon(lat, lon, polygon)) continue

            val category = classifyOsmPoiCategory(tags)
            val dedupKey = "${name.lowercase(Locale.US)}:${category.name}"
            if (!seenKeys.add(dedupKey)) continue

            val eleStr = tags.optString("ele").trim()
            val elevation = eleStr.replace("m", "", ignoreCase = true)
                .trim()
                .toDoubleOrNull()
                ?.toInt()

            val tagSummary = buildList {
                tags.optString("natural").takeIf { it.isNotBlank() }?.let { add(it) }
                tags.optString("waterway").takeIf { it.isNotBlank() }?.let { add(it) }
                tags.optString("tourism").takeIf { it.isNotBlank() }?.let { add(it) }
                tags.optString("leisure").takeIf { it.isNotBlank() }?.let { add(it) }
                tags.optString("place").takeIf { it.isNotBlank() }?.let { add(it) }
                tags.optString("highway").takeIf { it.isNotBlank() }?.let { add("trail:$it") }
                tags.optString("sac_scale").takeIf { it.isNotBlank() }?.let { add(it) }
            }.joinToString(" · ")

            val desc = buildString {
                append(category.label)
                if (elevation != null) append(" · $elevation m")
                val extra = tags.optString("description").ifBlank {
                    tags.optString("note")
                }
                if (extra.isNotBlank()) {
                    append(" — $extra")
                }
            }

            result.add(
                OfflinePoi(
                    id = "${regionId}_osm_${el.optString("type")}_${el.optLong("id")}",
                    regionId = regionId,
                    name = name,
                    category = category,
                    latitude = lat,
                    longitude = lon,
                    elevationMeters = elevation,
                    description = desc,
                    osmTags = tagSummary,
                    source = "OpenStreetMap (ODbL)"
                )
            )
        }
        return result
    }

    /**
     * Fetches real OpenStreetMap highway segments (roads, paths, tracks, cycleways)
     * inside [bounds] and compiles them into topological graph nodes and edges.
     */
    fun fetchRegionRoutingGraph(bounds: BoundingBox): RoutingGraphDownloadResult {
        val bbox = String.format(
            Locale.US,
            "%.5f,%.5f,%.5f,%.5f",
            bounds.south,
            bounds.west,
            bounds.north,
            bounds.east
        )
        val maxSpan = maxOf(bounds.latSpan, bounds.lonSpan)
        val highwayFilter = if (maxSpan > 0.45) {
            "motorway|trunk|primary|secondary|tertiary|unclassified|track|path|footway|bridleway"
        } else {
            "motorway|trunk|primary|secondary|tertiary|unclassified|residential|living_street|service|track|path|footway|cycleway|bridleway|steps"
        }
        val coverageNote = if (maxSpan > 0.45) {
            "Arterial roads & named trails (regional corridor)"
        } else {
            "Full local roads, streets & trekking trails"
        }

        val query = """
            [out:json][timeout:22];
            (
              way["highway"~"$highwayFilter"]($bbox);
            );
            out body;
            >;
            out skel qt;
        """.trimIndent()

        val jsonStr = executeOverpassQuery(query)
        val root = JSONObject(jsonStr)
        val elements = root.optJSONArray("elements")
            ?: throw IOException("Empty routing response from Overpass")

        val nodeMap = HashMap<Long, AranyaMapDatabaseHelper.RoutingNodeRecord>()
        val edges = ArrayList<AranyaMapDatabaseHelper.RoutingEdgeRecord>()

        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            if (el.optString("type") == "node") {
                val id = el.optLong("id", -1L)
                val lat = el.optDouble("lat", Double.NaN)
                val lon = el.optDouble("lon", Double.NaN)
                if (id > 0L && !lat.isNaN() && !lon.isNaN()) {
                    nodeMap[id] = AranyaMapDatabaseHelper.RoutingNodeRecord(id, lat, lon)
                }
            }
        }

        val referencedNodeIds = HashSet<Long>()
        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            if (el.optString("type") != "way") continue
            val tags = el.optJSONObject("tags") ?: continue
            val highway = tags.optString("highway").trim()
            if (highway.isEmpty()) continue

            val wayName = tags.optString("name").ifBlank {
                highway.replace('_', ' ').replaceFirstChar { it.uppercase() }
            }
            val oneway = tags.optString("oneway").equals("yes", ignoreCase = true) ||
                tags.optString("oneway") == "1"
            val reverseOneway = tags.optString("oneway") == "-1"
            val accessDenied = tags.optString("access").equals("private", ignoreCase = true) ||
                tags.optString("access").equals("no", ignoreCase = true)
            if (accessDenied) continue

            val (walk, trek, cycle, drive) = permissionsForHighway(highway, tags)
            if (!walk && !trek && !cycle && !drive) continue

            val nds = el.optJSONArray("nodes") ?: continue
            if (nds.length() < 2) continue

            for (idx in 0 until nds.length() - 1) {
                val fromId = nds.optLong(idx, -1L)
                val toId = nds.optLong(idx + 1, -1L)
                val fromNode = nodeMap[fromId] ?: continue
                val toNode = nodeMap[toId] ?: continue

                val dist = GeoPoint(fromNode.lat, fromNode.lon)
                    .distanceMetersTo(GeoPoint(toNode.lat, toNode.lon))
                if (dist <= 0.1) continue

                referencedNodeIds.add(fromId)
                referencedNodeIds.add(toId)

                if (!reverseOneway) {
                    edges.add(
                        AranyaMapDatabaseHelper.RoutingEdgeRecord(
                            fromNode = fromId,
                            toNode = toId,
                            name = wayName,
                            highway = highway,
                            distanceMeters = dist,
                            allowWalk = walk,
                            allowTrek = trek,
                            allowCycle = cycle,
                            allowDrive = drive
                        )
                    )
                }
                if (!oneway || reverseOneway) {
                    edges.add(
                        AranyaMapDatabaseHelper.RoutingEdgeRecord(
                            fromNode = toId,
                            toNode = fromId,
                            name = wayName,
                            highway = highway,
                            distanceMeters = dist,
                            allowWalk = walk,
                            allowTrek = trek,
                            allowCycle = cycle,
                            allowDrive = drive || reverseOneway
                        )
                    )
                } else {
                    // Pedestrians/trekkers/cyclists can still travel both ways on most non-motorway roads
                    if (walk || trek) {
                        edges.add(
                            AranyaMapDatabaseHelper.RoutingEdgeRecord(
                                fromNode = toId,
                                toNode = fromId,
                                name = wayName,
                                highway = highway,
                                distanceMeters = dist,
                                allowWalk = walk,
                                allowTrek = trek,
                                allowCycle = false,
                                allowDrive = false
                            )
                        )
                    }
                }
            }
        }

        val usedNodes = referencedNodeIds.mapNotNull { nodeMap[it] }
        return RoutingGraphDownloadResult(
            nodes = usedNodes,
            edges = edges,
            rawPayloadBytes = jsonStr.toByteArray(Charsets.UTF_8).size.toLong(),
            coverageNote = coverageNote
        )
    }

    internal fun executeOverpassQuery(query: String): String {
        val targets = if (endpoints.size >= 2) endpoints else (endpoints + endpoints)
        val bodyMediaType = "text/plain; charset=utf-8".toMediaType()
        var lastError: IOException? = null

        for ((index, endpoint) in targets.withIndex()) {
            if (index > 0) {
                runCatching { sleepBeforeRetryMs(450L * index) }
            }
            val request = Request.Builder()
                .url(endpoint)
                .header("User-Agent", MapProviderConstants.USER_AGENT)
                .post(query.toRequestBody(bodyMediaType))
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    val code = response.code
                    val rawBody = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val isRetryable = code == 408 || code == 429 || code in 500..599
                        val err = IOException("Overpass API ($endpoint) returned HTTP $code")
                        lastError = err
                        if (!isRetryable) throw err
                        return@use
                    }
                    val trimmed = rawBody.trimStart()
                    if (trimmed.isBlank()) {
                        lastError = IOException("Empty response body from $endpoint")
                        return@use
                    }
                    if (!trimmed.startsWith("{")) {
                        lastError = IOException("Non-JSON Overpass response from $endpoint")
                        return@use
                    }
                    // Overpass can return HTTP 200 with a JSON "remark" and empty "elements" on server timeout
                    if (trimmed.length < 4096 &&
                        trimmed.contains("\"remark\"") &&
                        EMPTY_ELEMENTS_REGEX.containsMatchIn(trimmed) &&
                        (trimmed.contains("timed out", ignoreCase = true) ||
                            trimmed.contains("runtime error", ignoreCase = true) ||
                            trimmed.contains("busy", ignoreCase = true))
                    ) {
                        lastError = IOException("Overpass ($endpoint) reported server timeout/busy")
                        return@use
                    }
                    return rawBody
                }
            } catch (ioe: IOException) {
                lastError = ioe
            }
        }
        throw lastError ?: IOException("Overpass API request failed across all mirrors")
    }

    private companion object {
        val EMPTY_ELEMENTS_REGEX = Regex("\"elements\"\\s*:\\s*\\[\\s*]")
    }

    private fun classifyOsmPoiCategory(tags: JSONObject): OfflinePoiCategory {
        val place = tags.optString("place")
        val natural = tags.optString("natural")
        val waterway = tags.optString("waterway")
        val tourism = tags.optString("tourism")
        val leisure = tags.optString("leisure")
        val boundary = tags.optString("boundary")
        val highway = tags.optString("highway")

        return when {
            waterway == "waterfall" || natural == "waterfall" -> OfflinePoiCategory.WATERFALL
            natural == "peak" -> OfflinePoiCategory.PEAK
            natural == "water" -> OfflinePoiCategory.LAKE
            waterway == "river" || waterway == "stream" -> OfflinePoiCategory.RIVER
            boundary == "national_park" -> OfflinePoiCategory.NATIONAL_PARK
            natural == "wood" || natural == "forest" || leisure == "nature_reserve" -> OfflinePoiCategory.FOREST
            tourism == "camp_site" -> OfflinePoiCategory.CAMPSITE
            tourism == "alpine_hut" || tourism == "wilderness_hut" -> OfflinePoiCategory.SHELTER
            tourism == "viewpoint" -> OfflinePoiCategory.VIEWPOINT
            highway in setOf("path", "track", "footway", "bridleway") -> OfflinePoiCategory.TRAIL
            place == "city" -> OfflinePoiCategory.CITY
            place == "town" -> OfflinePoiCategory.TOWN
            place == "village" -> OfflinePoiCategory.VILLAGE
            leisure == "park" -> OfflinePoiCategory.NATIONAL_PARK
            else -> OfflinePoiCategory.LANDMARK
        }
    }

    private data class ModePermissions(
        val walk: Boolean,
        val trek: Boolean,
        val cycle: Boolean,
        val drive: Boolean
    )

    private fun permissionsForHighway(highway: String, tags: JSONObject): ModePermissions {
        val footTag = tags.optString("foot")
        val motorTag = tags.optString("motor_vehicle")
        val bicycleTag = tags.optString("bicycle")

        val isMotorway = highway in setOf("motorway", "motorway_link", "trunk", "trunk_link")
        val isRoad = highway in setOf(
            "primary", "primary_link", "secondary", "secondary_link",
            "tertiary", "tertiary_link", "unclassified", "residential",
            "living_street", "service"
        )
        val isTrack = highway == "track"
        val isPath = highway in setOf("path", "footway", "bridleway", "steps", "pedestrian")
        val isCycleway = highway == "cycleway"

        val walk = (!isMotorway || footTag == "yes") && footTag != "no" && (isRoad || isTrack || isPath || isCycleway)
        val trek = (isPath || isTrack || highway == "unclassified" || highway == "tertiary") && footTag != "no"
        val cycle = (!isMotorway && highway != "steps" && bicycleTag != "no") && (isRoad || isTrack || isCycleway || (isPath && bicycleTag == "yes"))
        val drive = (isMotorway || isRoad || (isTrack && motorTag != "no")) && motorTag != "no"
        return ModePermissions(walk = walk, trek = trek, cycle = cycle, drive = drive)
    }
}
