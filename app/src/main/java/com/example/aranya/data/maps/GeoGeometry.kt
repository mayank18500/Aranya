package com.example.aranya.data.maps

import org.json.JSONArray
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan

enum class AreaSelectionMethod(
    val label: String,
    val shortLabel: String
) {
    STATE("Entire State", "State"),
    CITY_OR_DISTRICT("City / District", "City / District"),
    RADIUS("Radius Around Point", "Radius"),
    POLYGON("Custom Polygon", "Draw Polygon")
}

data class PolygonTileCoverage(
    val polygon: List<GeoPoint>,
    val bounds: BoundingBox,
    val minZoom: Double,
    val maxZoom: Double
)

data class PolygonTileStats(
    val totalTilesNeeded: Long,
    val reusedExistingTiles: Long,
    val netNewTiles: Long
)

object GeoGeometry {

    private const val EARTH_RADIUS_KM = 6_371.0

    fun createBoundingBoxPolygon(bounds: BoundingBox): List<GeoPoint> {
        return listOf(
            GeoPoint(bounds.north, bounds.west),
            GeoPoint(bounds.north, bounds.east),
            GeoPoint(bounds.south, bounds.east),
            GeoPoint(bounds.south, bounds.west)
        )
    }

    /**
     * Generates a geodesic circle polygon around [center] with radius [radiusKm].
     */
    fun createCirclePolygon(
        center: GeoPoint,
        radiusKm: Double,
        segments: Int = 48
    ): List<GeoPoint> {
        val clampedRadius = radiusKm.coerceIn(0.5, 250.0)
        val angularDist = clampedRadius / EARTH_RADIUS_KM
        val lat1 = Math.toRadians(center.latitude)
        val lon1 = Math.toRadians(center.longitude)
        val points = ArrayList<GeoPoint>(segments)

        for (i in 0 until segments) {
            val bearing = 2.0 * PI * i / segments
            val sinLat1 = sin(lat1)
            val cosLat1 = cos(lat1)
            val sinAng = sin(angularDist)
            val cosAng = cos(angularDist)

            val lat2 = asin(
                (sinLat1 * cosAng + cosLat1 * sinAng * cos(bearing)).coerceIn(-1.0, 1.0)
            )
            val lon2 = lon1 + atan2(
                sin(bearing) * sinAng * cosLat1,
                cosAng - sinLat1 * sin(lat2)
            )
            points.add(
                GeoPoint(
                    latitude = Math.toDegrees(lat2).coerceIn(-85.0, 85.0),
                    longitude = ((Math.toDegrees(lon2) + 540.0) % 360.0) - 180.0
                )
            )
        }
        return points
    }

    fun computePolygonBounds(vertices: List<GeoPoint>): BoundingBox {
        if (vertices.isEmpty()) {
            return BoundingBox(north = 0.0, south = 0.0, east = 0.0, west = 0.0)
        }
        var north = -90.0
        var south = 90.0
        var east = -180.0
        var west = 180.0
        for (p in vertices) {
            if (p.latitude > north) north = p.latitude
            if (p.latitude < south) south = p.latitude
            if (p.longitude > east) east = p.longitude
            if (p.longitude < west) west = p.longitude
        }
        return BoundingBox(
            north = north.coerceIn(-85.05, 85.05),
            south = south.coerceIn(-85.05, 85.05),
            east = east.coerceIn(-180.0, 180.0),
            west = west.coerceIn(-180.0, 180.0)
        )
    }

    /**
     * Computes spherical excess / geodesic polygon area in square kilometers.
     */
    fun computePolygonAreaKm2(vertices: List<GeoPoint>): Double {
        if (vertices.size < 3) return 0.0
        var sum = 0.0
        val count = vertices.size
        for (i in 0 until count) {
            val p1 = vertices[i]
            val p2 = vertices[(i + 1) % count]
            val dLon = Math.toRadians(p2.longitude - p1.longitude)
            val lat1 = Math.toRadians(p1.latitude)
            val lat2 = Math.toRadians(p2.latitude)
            sum += dLon * (2.0 + sin(lat1) + sin(lat2))
        }
        val area = abs(sum * EARTH_RADIUS_KM * EARTH_RADIUS_KM / 2.0)
        return area.coerceAtLeast(0.05)
    }

    fun isPointInPolygon(lat: Double, lon: Double, polygon: List<GeoPoint>): Boolean {
        if (polygon.size < 3) return false
        var inside = false
        var j = polygon.size - 1
        for (i in polygon.indices) {
            val yi = polygon[i].latitude
            val xi = polygon[i].longitude
            val yj = polygon[j].latitude
            val xj = polygon[j].longitude

            val intersects = ((yi > lat) != (yj > lat)) &&
                (lon < (xj - xi) * (lat - yi) / ((yj - yi).let { if (abs(it) < 1e-12) 1e-12 else it }) + xi)
            if (intersects) inside = !inside
            j = i
        }
        return inside
    }

    /**
     * Checks if an axis-aligned lat/lon rectangle intersects [polygon].
     */
    fun doesRectIntersectPolygon(
        north: Double,
        south: Double,
        east: Double,
        west: Double,
        polygon: List<GeoPoint>
    ): Boolean {
        if (polygon.size < 3) return false
        // 1. Any polygon vertex inside the rect
        for (v in polygon) {
            if (v.latitude in south..north && v.longitude in west..east) return true
        }
        // 2. Any rect corner or center inside the polygon
        val centerLat = (north + south) * 0.5
        val centerLon = (east + west) * 0.5
        if (isPointInPolygon(centerLat, centerLon, polygon) ||
            isPointInPolygon(north, west, polygon) ||
            isPointInPolygon(north, east, polygon) ||
            isPointInPolygon(south, west, polygon) ||
            isPointInPolygon(south, east, polygon)
        ) {
            return true
        }
        // 3. Any polygon edge crosses any rect edge
        val n = polygon.size
        for (i in 0 until n) {
            val a = polygon[i]
            val b = polygon[(i + 1) % n]
            val eMinLat = min(a.latitude, b.latitude)
            val eMaxLat = max(a.latitude, b.latitude)
            val eMinLon = min(a.longitude, b.longitude)
            val eMaxLon = max(a.longitude, b.longitude)
            if (eMaxLat < south || eMinLat > north || eMaxLon < west || eMinLon > east) continue

            if (segmentsIntersect(a.longitude, a.latitude, b.longitude, b.latitude, west, south, east, south) ||
                segmentsIntersect(a.longitude, a.latitude, b.longitude, b.latitude, east, south, east, north) ||
                segmentsIntersect(a.longitude, a.latitude, b.longitude, b.latitude, east, north, west, north) ||
                segmentsIntersect(a.longitude, a.latitude, b.longitude, b.latitude, west, north, west, south)
            ) {
                return true
            }
        }
        return false
    }

    /**
     * Fast scanline + intersection calculation of Web Mercator tiles intersecting [polygon],
     * also counting how many tiles are already covered by [existingCoverages] for overlap deduplication.
     */
    fun computeExactPolygonTileStats(
        polygon: List<GeoPoint>,
        minZoom: Double,
        maxZoom: Double,
        existingCoverages: List<PolygonTileCoverage> = emptyList()
    ): PolygonTileStats {
        if (polygon.size < 3) return PolygonTileStats(0L, 0L, 0L)
        val bounds = computePolygonBounds(polygon)
        val minZ = minZoom.toInt().coerceIn(0, 18)
        val maxZ = maxZoom.toInt().coerceIn(minZ, 18)

        val candidateExisting = existingCoverages.filter { cov ->
            cov.bounds.overlaps(bounds) &&
                cov.maxZoom >= minZ &&
                cov.minZoom <= maxZ
        }

        var totalTiles = 0L
        var reusedTiles = 0L

        for (z in minZ..maxZ) {
            val n = 2.0.pow(z).toInt()
            val xMin = lonToTileX(bounds.west, n).coerceIn(0, n - 1)
            val xMax = lonToTileX(bounds.east, n).coerceIn(0, n - 1)
            val yMin = latToTileY(bounds.north, n).coerceIn(0, n - 1)
            val yMax = latToTileY(bounds.south, n).coerceIn(0, n - 1)

            val rowCount = yMax - yMin + 1
            val colCount = xMax - xMin + 1
            // If zoom slice is very small, check every tile directly; otherwise use horizontal scanline
            // across row bands + edge bounding expansion for exact and fast counting.
            val checkDirectly = (rowCount.toLong() * colCount.toLong()) <= 60_000L

            if (checkDirectly) {
                for (y in yMin..yMax) {
                    val tileNorth = tileYToLat(y, n)
                    val tileSouth = tileYToLat(y + 1, n)
                    for (x in xMin..xMax) {
                        val tileWest = tileXToLon(x, n)
                        val tileEast = tileXToLon(x + 1, n)
                        if (doesRectIntersectPolygon(tileNorth, tileSouth, tileEast, tileWest, polygon)) {
                            totalTiles++
                            if (isTileCoveredByAny(
                                    z = z,
                                    north = tileNorth,
                                    south = tileSouth,
                                    east = tileEast,
                                    west = tileWest,
                                    existing = candidateExisting
                                )
                            ) {
                                reusedTiles++
                            }
                        }
                    }
                }
            } else {
                // Fast row-interval scanline per tile row
                for (y in yMin..yMax) {
                    val tileNorth = tileYToLat(y, n)
                    val tileSouth = tileYToLat(y + 1, n)
                    val midLat = (tileNorth + tileSouth) * 0.5
                    val xCovered = BooleanArray(colCount)

                    // Scanline fill at top, middle, and bottom of tile row
                    val scanLats = doubleArrayOf(
                        tileSouth + (tileNorth - tileSouth) * 0.15,
                        midLat,
                        tileNorth - (tileNorth - tileSouth) * 0.15
                    )
                    for (scanLat in scanLats) {
                        val xs = scanlineIntersections(scanLat, polygon)
                        var idx = 0
                        while (idx + 1 < xs.size) {
                            val startCol = (lonToTileX(xs[idx], n) - xMin).coerceIn(0, colCount - 1)
                            val endCol = (lonToTileX(xs[idx + 1], n) - xMin).coerceIn(0, colCount - 1)
                            for (c in startCol..endCol) {
                                xCovered[c] = true
                            }
                            idx += 2
                        }
                    }

                    // Mark tiles intersected by polygon boundary edges crossing this row
                    for (i in polygon.indices) {
                        val a = polygon[i]
                        val b = polygon[(i + 1) % polygon.size]
                        val eMinLat = min(a.latitude, b.latitude)
                        val eMaxLat = max(a.latitude, b.latitude)
                        if (eMaxLat < tileSouth || eMinLat > tileNorth) continue
                        val cStart = (lonToTileX(min(a.longitude, b.longitude), n) - xMin).coerceIn(0, colCount - 1)
                        val cEnd = (lonToTileX(max(a.longitude, b.longitude), n) - xMin).coerceIn(0, colCount - 1)
                        for (c in cStart..cEnd) {
                            xCovered[c] = true
                        }
                    }

                    for (c in 0 until colCount) {
                        if (!xCovered[c]) continue
                        totalTiles++
                        if (candidateExisting.isNotEmpty()) {
                            val x = xMin + c
                            val tileWest = tileXToLon(x, n)
                            val tileEast = tileXToLon(x + 1, n)
                            if (isTileCoveredByAny(
                                    z = z,
                                    north = tileNorth,
                                    south = tileSouth,
                                    east = tileEast,
                                    west = tileWest,
                                    existing = candidateExisting
                                )
                            ) {
                                reusedTiles++
                            }
                        }
                    }
                }
            }
        }

        val clampedReused = reusedTiles.coerceAtMost(totalTiles)
        return PolygonTileStats(
            totalTilesNeeded = totalTiles,
            reusedExistingTiles = clampedReused,
            netNewTiles = (totalTiles - clampedReused).coerceAtLeast(0L)
        )
    }

    private fun isTileCoveredByAny(
        z: Int,
        north: Double,
        south: Double,
        east: Double,
        west: Double,
        existing: List<PolygonTileCoverage>
    ): Boolean {
        if (existing.isEmpty()) return false
        val cLat = (north + south) * 0.5
        val cLon = (east + west) * 0.5
        for (cov in existing) {
            if (z < cov.minZoom.toInt() || z > cov.maxZoom.toInt()) continue
            if (!cov.bounds.contains(cLat, cLon)) continue
            if (cov.polygon.size >= 3) {
                if (isPointInPolygon(cLat, cLon, cov.polygon)) return true
            } else {
                return true
            }
        }
        return false
    }

    private fun scanlineIntersections(lat: Double, polygon: List<GeoPoint>): List<Double> {
        val xs = ArrayList<Double>()
        var j = polygon.size - 1
        for (i in polygon.indices) {
            val yi = polygon[i].latitude
            val xi = polygon[i].longitude
            val yj = polygon[j].latitude
            val xj = polygon[j].longitude
            if ((yi > lat) != (yj > lat)) {
                val denom = (yj - yi).let { if (abs(it) < 1e-12) 1e-12 else it }
                xs.add(xi + (lat - yi) * (xj - xi) / denom)
            }
            j = i
        }
        xs.sort()
        return xs
    }

    private fun segmentsIntersect(
        ax: Double, ay: Double, bx: Double, by: Double,
        cx: Double, cy: Double, dx: Double, dy: Double
    ): Boolean {
        val d1 = cross(cx, cy, dx, dy, ax, ay)
        val d2 = cross(cx, cy, dx, dy, bx, by)
        val d3 = cross(ax, ay, bx, by, cx, cy)
        val d4 = cross(ax, ay, bx, by, dx, dy)
        if (((d1 > 0 && d2 < 0) || (d1 < 0 && d2 > 0)) &&
            ((d3 > 0 && d4 < 0) || (d3 < 0 && d4 > 0))
        ) {
            return true
        }
        return (abs(d1) < 1e-12 && onSegment(cx, cy, dx, dy, ax, ay)) ||
            (abs(d2) < 1e-12 && onSegment(cx, cy, dx, dy, bx, by)) ||
            (abs(d3) < 1e-12 && onSegment(ax, ay, bx, by, cx, cy)) ||
            (abs(d4) < 1e-12 && onSegment(ax, ay, bx, by, dx, dy))
    }

    private fun cross(ax: Double, ay: Double, bx: Double, by: Double, cx: Double, cy: Double): Double {
        return (bx - ax) * (cy - ay) - (by - ay) * (cx - ax)
    }

    private fun onSegment(ax: Double, ay: Double, bx: Double, by: Double, px: Double, py: Double): Boolean {
        return px in min(ax, bx)..max(ax, bx) && py in min(ay, by)..max(ay, by)
    }

    fun simplifyPolygon(points: List<GeoPoint>, maxPoints: Int = 96): List<GeoPoint> {
        if (points.size <= maxPoints) return points
        var tolerance = 0.002
        var current = points
        while (current.size > maxPoints && tolerance < 0.5) {
            current = douglasPeucker(current, tolerance)
            tolerance *= 1.6
        }
        return if (current.size >= 3) current else points.take(maxPoints)
    }

    private fun douglasPeucker(points: List<GeoPoint>, epsilon: Double): List<GeoPoint> {
        if (points.size < 3) return points
        var maxDist = 0.0
        var index = 0
        val start = points.first()
        val end = points.last()
        for (i in 1 until points.size - 1) {
            val d = perpendicularDistance(points[i], start, end)
            if (d > maxDist) {
                index = i
                maxDist = d
            }
        }
        return if (maxDist > epsilon) {
            val left = douglasPeucker(points.subList(0, index + 1), epsilon)
            val right = douglasPeucker(points.subList(index, points.size), epsilon)
            left.dropLast(1) + right
        } else {
            listOf(start, end)
        }
    }

    private fun perpendicularDistance(p: GeoPoint, a: GeoPoint, b: GeoPoint): Double {
        val dx = b.longitude - a.longitude
        val dy = b.latitude - a.latitude
        if (dx == 0.0 && dy == 0.0) {
            return sqrt((p.longitude - a.longitude).pow(2) + (p.latitude - a.latitude).pow(2))
        }
        val t = (((p.longitude - a.longitude) * dx + (p.latitude - a.latitude) * dy) / (dx * dx + dy * dy))
            .coerceIn(0.0, 1.0)
        val projLon = a.longitude + t * dx
        val projLat = a.latitude + t * dy
        return sqrt((p.longitude - projLon).pow(2) + (p.latitude - projLat).pow(2))
    }

    fun toMapLibrePolygon(vertices: List<GeoPoint>): Polygon {
        val ring = ArrayList<Point>(vertices.size + 1)
        for (v in vertices) {
            ring.add(Point.fromLngLat(v.longitude, v.latitude))
        }
        if (vertices.isNotEmpty() &&
            (vertices.first().latitude != vertices.last().latitude ||
                vertices.first().longitude != vertices.last().longitude)
        ) {
            ring.add(Point.fromLngLat(vertices.first().longitude, vertices.first().latitude))
        }
        return Polygon.fromLngLats(listOf(ring))
    }

    fun serializePolygon(vertices: List<GeoPoint>): String? {
        if (vertices.isEmpty()) return null
        val arr = JSONArray()
        for (v in vertices) {
            arr.put(JSONArray().put(v.latitude).put(v.longitude))
        }
        return arr.toString()
    }

    fun deserializePolygon(json: String?): List<GeoPoint> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            val out = ArrayList<GeoPoint>(arr.length())
            for (i in 0 until arr.length()) {
                val pt = arr.optJSONArray(i) ?: continue
                val lat = pt.optDouble(0, Double.NaN)
                val lon = pt.optDouble(1, Double.NaN)
                if (!lat.isNaN() && !lon.isNaN()) {
                    out.add(GeoPoint(lat, lon))
                }
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun lonToTileX(lon: Double, n: Int): Int =
        floor((lon + 180.0) / 360.0 * n).toInt()

    private fun latToTileY(lat: Double, n: Int): Int {
        val clamped = lat.coerceIn(-85.0511, 85.0511)
        val rad = Math.toRadians(clamped)
        return floor((1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * n).toInt()
    }

    private fun tileXToLon(x: Int, n: Int): Double =
        x.toDouble() / n.toDouble() * 360.0 - 180.0

    private fun tileYToLat(y: Int, n: Int): Double {
        val r = PI * (1.0 - 2.0 * y.toDouble() / n.toDouble())
        return Math.toDegrees(atan(sinh(r)))
    }
}
