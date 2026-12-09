package com.example.aranya.data.maps

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.PriorityQueue
import kotlin.math.abs

interface RoutingGraphDataSource {
    fun loadRoutingNodesForRegions(regionIds: List<String>): Map<Long, GeoPoint>
    fun loadRoutingAdjacencyForRegions(
        regionIds: List<String>,
        mode: RouteTravelMode
    ): Map<Long, List<AranyaMapDatabaseHelper.RoutingEdgeRecord>>
}

class OfflineRoutingRepository(
    private val db: RoutingGraphDataSource
) {
    /**
     * Calculates an offline route using A* over locally stored OpenStreetMap highway/trail edges.
     * Never hits the network and never fabricates routes if routing data is missing or disconnected.
     */
    suspend fun calculateOfflineRoute(
        origin: GeoPoint,
        destination: GeoPoint,
        destinationName: String,
        mode: RouteTravelMode,
        allRegions: List<OfflineMapRegion>
    ): OfflineRouteResult = withContext(Dispatchers.Default) {
        val routedRegions = allRegions.filter { it.hasRoutingOffline }
        if (routedRegions.isEmpty()) {
            return@withContext OfflineRouteResult.Unavailable(
                reason = "Offline routing data is not downloaded for any region.",
                missingCoverageHint = "Open Offline Maps → tap \"Download Routing\" on a region to enable offline turn-by-turn navigation."
            )
        }

        // Find regions that contain or overlap the origin/destination corridor
        val minLat = minOf(origin.latitude, destination.latitude) - 0.15
        val maxLat = maxOf(origin.latitude, destination.latitude) + 0.15
        val minLon = minOf(origin.longitude, destination.longitude) - 0.15
        val maxLon = maxOf(origin.longitude, destination.longitude) + 0.15
        val corridor = BoundingBox(maxLat, minLat, maxLon, minLon)

        val candidateRegions = routedRegions.filter { it.bounds.overlaps(corridor) }
        if (candidateRegions.isEmpty()) {
            val mapTilesCoverOriginOrDest = allRegions.any {
                it.isMapUsableOffline && (it.bounds.contains(origin.latitude, origin.longitude) ||
                    it.bounds.contains(destination.latitude, destination.longitude))
            }
            return@withContext OfflineRouteResult.Unavailable(
                reason = if (mapTilesCoverOriginOrDest) {
                    "Visual map tiles are installed, but offline routing data has not been downloaded for this area."
                } else {
                    "Origin or destination is outside your downloaded offline routing coverage."
                },
                missingCoverageHint = "Download offline routing data for this region in Map Storage Manager."
            )
        }

        val regionIds = candidateRegions.map { it.id }
        val nodes = db.loadRoutingNodesForRegions(regionIds)
        val adjacency = db.loadRoutingAdjacencyForRegions(regionIds, mode)

        if (nodes.isEmpty() || adjacency.isEmpty()) {
            return@withContext OfflineRouteResult.Unavailable(
                reason = "No ${mode.label.lowercase()} segments exist in the downloaded routing graph for this region.",
                missingCoverageHint = "Try switching travel mode (e.g., Trek vs Drive) or updating the region's routing graph."
            )
        }

        val startNode = findNearestConnectedNode(
            target = origin,
            nodes = nodes,
            candidateNodeIds = adjacency.keys,
            maxSnapMeters = MAX_SNAP_METERS
        ) ?: return@withContext OfflineRouteResult.Unavailable(
            reason = "Starting point is too far (> 3 km) from any downloaded ${mode.label.lowercase()} road or trail.",
            missingCoverageHint = "Move closer to a mapped road/trail or download the region covering your starting coordinates."
        )

        val reachableTargets = buildSet {
            addAll(adjacency.keys)
            adjacency.values.forEach { edges -> edges.forEach { add(it.toNode) } }
        }
        val endNode = findNearestConnectedNode(
            target = destination,
            nodes = nodes,
            candidateNodeIds = reachableTargets,
            maxSnapMeters = MAX_SNAP_METERS
        ) ?: return@withContext OfflineRouteResult.Unavailable(
            reason = "Destination is outside downloaded ${mode.label.lowercase()} road/trail coverage (> 3 km from nearest segment).",
            missingCoverageHint = "Download the region covering $destinationName with routing enabled."
        )

        if (startNode == endNode) {
            val pts = listOf(origin, nodes[startNode] ?: destination, destination)
            val dist = origin.distanceMetersTo(destination)
            return@withContext OfflineRouteResult.Success(
                mode = mode,
                origin = origin,
                destination = destination,
                destinationName = destinationName,
                points = pts,
                distanceMeters = dist,
                durationSeconds = (dist / mode.speedMetersPerSec).toLong().coerceAtLeast(15L),
                maneuvers = listOf(
                    RouteManeuver(
                        instruction = "Proceed directly to $destinationName",
                        streetOrTrailName = "Local access",
                        distanceMeters = dist,
                        latitude = destination.latitude,
                        longitude = destination.longitude
                    )
                ),
                usedRegionNames = candidateRegions.map { it.name },
                note = "Destination is adjacent to your starting position."
            )
        }

        val goalPoint = nodes.getValue(endNode)
        val gScore = HashMap<Long, Double>()
        val cameFromNode = HashMap<Long, Long>()
        val cameFromEdge = HashMap<Long, AranyaMapDatabaseHelper.RoutingEdgeRecord>()
        val closed = HashSet<Long>()

        data class QueueEntry(val nodeId: Long, val fScore: Double)
        val open = PriorityQueue<QueueEntry>(compareBy { it.fScore })

        gScore[startNode] = 0.0
        open.add(QueueEntry(startNode, nodes.getValue(startNode).distanceMetersTo(goalPoint)))

        var found = false
        var expansions = 0
        while (open.isNotEmpty() && expansions < MAX_EXPANSIONS) {
            val current = open.poll()?.nodeId ?: break
            if (!closed.add(current)) continue
            if (current == endNode) {
                found = true
                break
            }
            expansions++
            val currentG = gScore[current] ?: Double.MAX_VALUE
            val edges = adjacency[current].orEmpty()
            for (edge in edges) {
                val next = edge.toNode
                if (next in closed) continue
                val nextPoint = nodes[next] ?: continue
                val tentativeG = currentG + edge.distanceMeters
                if (tentativeG < (gScore[next] ?: Double.MAX_VALUE)) {
                    gScore[next] = tentativeG
                    cameFromNode[next] = current
                    cameFromEdge[next] = edge
                    val f = tentativeG + nextPoint.distanceMetersTo(goalPoint)
                    open.add(QueueEntry(next, f))
                }
            }
        }

        if (!found) {
            return@withContext OfflineRouteResult.Unavailable(
                reason = "No connected ${mode.label.lowercase()} route found between these points in the downloaded dataset.",
                missingCoverageHint = "The road or trail network may be disconnected between these valleys or require another travel mode."
            )
        }

        // Reconstruct path
        val pathEdges = ArrayList<AranyaMapDatabaseHelper.RoutingEdgeRecord>()
        val pathNodes = ArrayList<GeoPoint>()
        var cursor: Long? = endNode
        while (cursor != null) {
            nodes[cursor]?.let { pathNodes.add(it) }
            val edge = cameFromEdge[cursor]
            if (edge != null) pathEdges.add(edge)
            cursor = cameFromNode[cursor]
        }
        pathNodes.reverse()
        pathEdges.reverse()

        val graphDistance = pathEdges.sumOf { it.distanceMeters }
        val durationSeconds = (graphDistance / mode.speedMetersPerSec).toLong().coerceAtLeast(30L)
        val maneuvers = buildTurnByTurnManeuvers(pathNodes, pathEdges, destinationName)

        return@withContext OfflineRouteResult.Success(
            mode = mode,
            origin = origin,
            destination = destination,
            destinationName = destinationName,
            points = pathNodes,
            distanceMeters = graphDistance,
            durationSeconds = durationSeconds,
            maneuvers = maneuvers,
            usedRegionNames = candidateRegions.map { it.name },
            note = if (candidateRegions.any { it.bounds.latSpan > 0.45 || it.bounds.lonSpan > 0.45 }) {
                "Calculated offline using regional arterial roads & trails."
            } else null
        )
    }

    private fun findNearestConnectedNode(
        target: GeoPoint,
        nodes: Map<Long, GeoPoint>,
        candidateNodeIds: Set<Long>,
        maxSnapMeters: Double
    ): Long? {
        var bestId: Long? = null
        var bestDist = maxSnapMeters
        for (id in candidateNodeIds) {
            val pt = nodes[id] ?: continue
            // Fast bounding-box pre-filter (~0.035 deg ≈ 3.8 km)
            if (abs(pt.latitude - target.latitude) > 0.04 ||
                abs(pt.longitude - target.longitude) > 0.04
            ) continue
            val dist = target.distanceMetersTo(pt)
            if (dist < bestDist) {
                bestDist = dist
                bestId = id
            }
        }
        return bestId
    }

    private fun buildTurnByTurnManeuvers(
        nodes: List<GeoPoint>,
        edges: List<AranyaMapDatabaseHelper.RoutingEdgeRecord>,
        destinationName: String
    ): List<RouteManeuver> {
        if (edges.isEmpty() || nodes.size < 2) return emptyList()
        val maneuvers = mutableListOf<RouteManeuver>()

        var currentStreet = edges.first().name
        var currentSegmentDist = 0.0
        var segmentStart = nodes.first()
        var prevBearing: Double? = null

        for (i in edges.indices) {
            val edge = edges[i]
            val p1 = nodes.getOrNull(i) ?: continue
            val p2 = nodes.getOrNull(i + 1) ?: continue
            val bearing = p1.bearingDegreesTo(p2)

            if (i == 0) {
                maneuvers.add(
                    RouteManeuver(
                        instruction = "Start on ${edge.name}",
                        streetOrTrailName = edge.name,
                        distanceMeters = edge.distanceMeters,
                        latitude = p1.latitude,
                        longitude = p1.longitude
                    )
                )
                currentStreet = edge.name
                currentSegmentDist = edge.distanceMeters
                segmentStart = p1
                prevBearing = bearing
                continue
            }

            val delta = prevBearing?.let { normalizeAngleDelta(bearing - it) } ?: 0.0
            val streetChanged = !edge.name.equals(currentStreet, ignoreCase = true)
            val sharpTurn = abs(delta) >= 42.0

            if (streetChanged || sharpTurn) {
                // Update distance on previous maneuver
                val lastIdx = maneuvers.lastIndex
                if (lastIdx >= 0) {
                    maneuvers[lastIdx] = maneuvers[lastIdx].copy(distanceMeters = currentSegmentDist)
                }
                val turnWord = when {
                    delta in 42.0..125.0 -> "Turn right"
                    delta > 125.0 -> "Sharp right"
                    delta in -125.0..-42.0 -> "Turn left"
                    delta < -125.0 -> "Sharp left"
                    delta in 18.0..42.0 -> "Keep right"
                    delta in -42.0..-18.0 -> "Keep left"
                    else -> "Continue"
                }
                maneuvers.add(
                    RouteManeuver(
                        instruction = "$turnWord onto ${edge.name}",
                        streetOrTrailName = edge.name,
                        distanceMeters = edge.distanceMeters,
                        latitude = p1.latitude,
                        longitude = p1.longitude
                    )
                )
                currentStreet = edge.name
                currentSegmentDist = edge.distanceMeters
                segmentStart = p1
            } else {
                currentSegmentDist += edge.distanceMeters
            }
            prevBearing = bearing
        }

        if (maneuvers.isNotEmpty()) {
            val lastIdx = maneuvers.lastIndex
            maneuvers[lastIdx] = maneuvers[lastIdx].copy(distanceMeters = currentSegmentDist)
        }
        val endPt = nodes.last()
        maneuvers.add(
            RouteManeuver(
                instruction = "Arrive at $destinationName",
                streetOrTrailName = currentStreet,
                distanceMeters = 0.0,
                latitude = endPt.latitude,
                longitude = endPt.longitude
            )
        )
        return maneuvers
    }

    private fun normalizeAngleDelta(deg: Double): Double {
        var d = deg % 360.0
        if (d > 180.0) d -= 360.0
        if (d < -180.0) d += 360.0
        return d
    }

    private companion object {
        const val MAX_SNAP_METERS = 3_000.0
        const val MAX_EXPANSIONS = 120_000
    }
}
