package com.example.aranya.data.maps

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class AdministrativeSearchResult(
    val id: String,
    val name: String,
    val subtitle: String,
    val method: AreaSelectionMethod,
    val polygon: List<GeoPoint>,
    val bounds: BoundingBox,
    val isFromOnlineLookup: Boolean
)

class OsmBoundarySearchClient {

    private val client = OkHttpClient.Builder()
        .retryOnConnectionFailure(true)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    /**
     * Searches offline built-in states/cities first; if online and query >= 2 chars,
     * also queries OSM Nominatim for real administrative boundary polygons.
     */
    fun searchAdministrativeAreas(
        query: String,
        methodFilter: AreaSelectionMethod,
        isOnline: Boolean
    ): List<AdministrativeSearchResult> {
        val trimmed = query.trim()
        val localSource = when (methodFilter) {
            AreaSelectionMethod.STATE -> IndiaGeographyCatalog.states
            AreaSelectionMethod.CITY_OR_DISTRICT -> IndiaGeographyCatalog.citiesAndDistricts
            else -> IndiaGeographyCatalog.states + IndiaGeographyCatalog.citiesAndDistricts
        }

        val localMatches = localSource
            .filter {
                trimmed.isEmpty() ||
                    it.name.contains(trimmed, ignoreCase = true) ||
                    it.parentOrSubtitle.contains(trimmed, ignoreCase = true) ||
                    it.description.contains(trimmed, ignoreCase = true)
            }
            .map { area ->
                AdministrativeSearchResult(
                    id = area.id,
                    name = area.name,
                    subtitle = area.parentOrSubtitle,
                    method = area.method,
                    polygon = area.polygon,
                    bounds = area.bounds,
                    isFromOnlineLookup = false
                )
            }

        if (!isOnline || trimmed.length < 2) {
            return localMatches
        }

        val onlineMatches = runCatching {
            queryNominatim(trimmed, methodFilter)
        }.getOrDefault(emptyList())

        val seenNames = localMatches.map { it.name.lowercase() }.toMutableSet()
        val combined = localMatches.toMutableList()
        for (item in onlineMatches) {
            if (seenNames.add(item.name.lowercase())) {
                combined.add(item)
            }
        }
        return combined
    }

    private fun queryNominatim(
        query: String,
        methodFilter: AreaSelectionMethod
    ): List<AdministrativeSearchResult> {
        val encoded = URLEncoder.encode("$query, India", "UTF-8")
        val url = "${MapProviderConstants.NOMINATIM_SEARCH_ENDPOINT}" +
            "?q=$encoded&format=jsonv2&polygon_geojson=1&polygon_threshold=0.005&limit=6&addressdetails=1"

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", MapProviderConstants.USER_AGENT)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val body = response.body?.string() ?: return emptyList()
            val arr = JSONArray(body)
            val results = ArrayList<AdministrativeSearchResult>()

            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val cls = obj.optString("class")
                val type = obj.optString("type")
                val addresstype = obj.optString("addresstype")

                if (methodFilter == AreaSelectionMethod.STATE &&
                    addresstype != "state" && type != "state" && type != "administrative"
                ) {
                    continue
                }

                val name = obj.optString("name").ifBlank {
                    obj.optString("display_name").substringBefore(",")
                }.trim()
                if (name.isEmpty()) continue

                val bboxArr = obj.optJSONArray("boundingbox")
                val parsedBbox = if (bboxArr != null && bboxArr.length() == 4) {
                    val south = bboxArr.optString(0).toDoubleOrNull()
                    val north = bboxArr.optString(1).toDoubleOrNull()
                    val west = bboxArr.optString(2).toDoubleOrNull()
                    val east = bboxArr.optString(3).toDoubleOrNull()
                    if (south != null && north != null && west != null && east != null) {
                        BoundingBox(north = north, south = south, east = east, west = west)
                    } else null
                } else null

                val geojson = obj.optJSONObject("geojson")
                var polygon = extractPolygonFromGeoJson(geojson)
                if (polygon.size < 3 && parsedBbox != null) {
                    polygon = GeoGeometry.createBoundingBoxPolygon(parsedBbox)
                }
                if (polygon.size < 3) continue

                val simplified = GeoGeometry.simplifyPolygon(polygon, maxPoints = 96)
                val bounds = parsedBbox ?: GeoGeometry.computePolygonBounds(simplified)
                val displaySub = obj.optString("display_name")
                    .split(",")
                    .drop(1)
                    .take(2)
                    .joinToString(",")
                    .trim()
                    .ifBlank { "${cls.ifBlank { "Boundary" }} · OSM" }

                results.add(
                    AdministrativeSearchResult(
                        id = "nom_${obj.optLong("osm_id", i.toLong())}",
                        name = name,
                        subtitle = displaySub,
                        method = methodFilter,
                        polygon = simplified,
                        bounds = bounds,
                        isFromOnlineLookup = true
                    )
                )
            }
            return results
        }
    }

    private fun extractPolygonFromGeoJson(geojson: JSONObject?): List<GeoPoint> {
        if (geojson == null) return emptyList()
        val type = geojson.optString("type")
        val coords = geojson.optJSONArray("coordinates") ?: return emptyList()

        return when (type) {
            "Polygon" -> {
                val outerRing = coords.optJSONArray(0) ?: return emptyList()
                parseRing(outerRing)
            }
            "MultiPolygon" -> {
                // Pick the largest ring by vertex count / bounding span
                var bestRing: List<GeoPoint> = emptyList()
                var bestArea = -1.0
                for (i in 0 until coords.length()) {
                    val poly = coords.optJSONArray(i) ?: continue
                    val outerRing = poly.optJSONArray(0) ?: continue
                    val pts = parseRing(outerRing)
                    if (pts.size >= 3) {
                        val area = GeoGeometry.computePolygonAreaKm2(pts)
                        if (area > bestArea) {
                            bestArea = area
                            bestRing = pts
                        }
                    }
                }
                bestRing
            }
            else -> emptyList()
        }
    }

    private fun parseRing(ring: JSONArray): List<GeoPoint> {
        val pts = ArrayList<GeoPoint>(ring.length())
        for (i in 0 until ring.length()) {
            val pair = ring.optJSONArray(i) ?: continue
            val lon = pair.optDouble(0, Double.NaN)
            val lat = pair.optDouble(1, Double.NaN)
            if (!lat.isNaN() && !lon.isNaN()) {
                pts.add(GeoPoint(lat, lon))
            }
        }
        return pts
    }
}
