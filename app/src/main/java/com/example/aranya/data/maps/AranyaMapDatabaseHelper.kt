package com.example.aranya.data.maps

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class AranyaMapDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION),
    RoutingGraphDataSource {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE map_regions (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                macro_group TEXT,
                subtitle TEXT NOT NULL,
                coverage_description TEXT NOT NULL,
                north REAL NOT NULL,
                south REAL NOT NULL,
                east REAL NOT NULL,
                west REAL NOT NULL,
                min_zoom REAL NOT NULL,
                max_zoom REAL NOT NULL,
                detail_level TEXT NOT NULL,
                is_custom_area INTEGER NOT NULL,
                linked_pack_id TEXT,
                maplibre_region_id INTEGER,
                style_url TEXT NOT NULL,
                estimated_tile_count INTEGER NOT NULL,
                estimated_total_bytes INTEGER NOT NULL,
                actual_downloaded_bytes INTEGER NOT NULL,
                completed_resources INTEGER NOT NULL,
                required_resources INTEGER NOT NULL,
                status TEXT NOT NULL,
                poi_count INTEGER NOT NULL,
                routing_status TEXT NOT NULL,
                routing_bytes INTEGER NOT NULL,
                routing_node_count INTEGER NOT NULL,
                routing_edge_count INTEGER NOT NULL,
                map_version INTEGER NOT NULL,
                available_version INTEGER NOT NULL,
                last_updated_ms INTEGER,
                error_message TEXT,
                selection_method TEXT NOT NULL DEFAULT 'POLYGON',
                polygon_json TEXT,
                radius_km REAL,
                reused_tile_count INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE offline_pois (
                id TEXT PRIMARY KEY,
                region_id TEXT NOT NULL,
                name TEXT NOT NULL,
                category TEXT NOT NULL,
                lat REAL NOT NULL,
                lon REAL NOT NULL,
                elevation_m INTEGER,
                description TEXT NOT NULL,
                osm_tags TEXT NOT NULL,
                source TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_pois_region ON offline_pois(region_id)")
        db.execSQL("CREATE INDEX idx_pois_name ON offline_pois(name COLLATE NOCASE)")
        db.execSQL("CREATE INDEX idx_pois_coords ON offline_pois(lat, lon)")

        db.execSQL(
            """
            CREATE TABLE saved_destinations (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                category_label TEXT NOT NULL,
                lat REAL NOT NULL,
                lon REAL NOT NULL,
                region_id TEXT,
                note TEXT NOT NULL,
                created_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE user_markers (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                note TEXT NOT NULL,
                lat REAL NOT NULL,
                lon REAL NOT NULL,
                created_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE routing_nodes (
                region_id TEXT NOT NULL,
                node_id INTEGER NOT NULL,
                lat REAL NOT NULL,
                lon REAL NOT NULL,
                PRIMARY KEY (region_id, node_id)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_routing_nodes_coords ON routing_nodes(region_id, lat, lon)")

        db.execSQL(
            """
            CREATE TABLE routing_edges (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                region_id TEXT NOT NULL,
                from_node INTEGER NOT NULL,
                to_node INTEGER NOT NULL,
                name TEXT NOT NULL,
                highway TEXT NOT NULL,
                distance_m REAL NOT NULL,
                allow_walk INTEGER NOT NULL,
                allow_trek INTEGER NOT NULL,
                allow_cycle INTEGER NOT NULL,
                allow_drive INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_routing_edges_from ON routing_edges(region_id, from_node)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            runCatching { db.execSQL("ALTER TABLE map_regions ADD COLUMN selection_method TEXT NOT NULL DEFAULT 'POLYGON'") }
            runCatching { db.execSQL("ALTER TABLE map_regions ADD COLUMN polygon_json TEXT") }
            runCatching { db.execSQL("ALTER TABLE map_regions ADD COLUMN radius_km REAL") }
            runCatching { db.execSQL("ALTER TABLE map_regions ADD COLUMN reused_tile_count INTEGER NOT NULL DEFAULT 0") }
        }
    }

    fun seedPredefinedRegionsIfMissing(defaults: List<OfflineMapRegion>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val existingIds = HashSet<String>()
            db.rawQuery("SELECT id FROM map_regions", null).use { cursor ->
                while (cursor.moveToNext()) {
                    existingIds.add(cursor.getString(0))
                }
            }
            for (region in defaults) {
                if (region.id !in existingIds) {
                    db.insertWithOnConflict(
                        "map_regions",
                        null,
                        region.toContentValues(),
                        SQLiteDatabase.CONFLICT_IGNORE
                    )
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getAllRegions(): List<OfflineMapRegion> {
        val list = mutableListOf<OfflineMapRegion>()
        readableDatabase.rawQuery(
            "SELECT * FROM map_regions ORDER BY is_custom_area ASC, name ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val macroStr = c.getString(c.getColumnIndexOrThrow("macro_group"))
                val macro = macroStr?.let { runCatching { IndiaMacroRegion.valueOf(it) }.getOrNull() }
                val detail = MapDetailLevel.fromStoredName(
                    c.getString(c.getColumnIndexOrThrow("detail_level"))
                )
                val status = runCatching {
                    MapDownloadStatus.valueOf(c.getString(c.getColumnIndexOrThrow("status")))
                }.getOrDefault(MapDownloadStatus.NOT_DOWNLOADED)
                val routingStatus = runCatching {
                    RoutingDataStatus.valueOf(c.getString(c.getColumnIndexOrThrow("routing_status")))
                }.getOrDefault(RoutingDataStatus.NOT_DOWNLOADED)
                val mlIdIdx = c.getColumnIndexOrThrow("maplibre_region_id")
                val updatedIdx = c.getColumnIndexOrThrow("last_updated_ms")
                val methodIdx = c.getColumnIndex("selection_method")
                val polyIdx = c.getColumnIndex("polygon_json")
                val radiusIdx = c.getColumnIndex("radius_km")
                val reusedIdx = c.getColumnIndex("reused_tile_count")
                val selectionMethod = if (methodIdx >= 0) {
                    runCatching {
                        AreaSelectionMethod.valueOf(c.getString(methodIdx))
                    }.getOrDefault(AreaSelectionMethod.POLYGON)
                } else AreaSelectionMethod.POLYGON
                val polygon = if (polyIdx >= 0 && !c.isNull(polyIdx)) {
                    GeoGeometry.deserializePolygon(c.getString(polyIdx))
                } else emptyList()
                val radiusKm = if (radiusIdx >= 0 && !c.isNull(radiusIdx)) c.getDouble(radiusIdx) else null
                val reusedTiles = if (reusedIdx >= 0 && !c.isNull(reusedIdx)) c.getLong(reusedIdx) else 0L

                list.add(
                    OfflineMapRegion(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        name = c.getString(c.getColumnIndexOrThrow("name")),
                        macroGroup = macro,
                        subtitle = c.getString(c.getColumnIndexOrThrow("subtitle")),
                        coverageDescription = c.getString(c.getColumnIndexOrThrow("coverage_description")),
                        bounds = BoundingBox(
                            north = c.getDouble(c.getColumnIndexOrThrow("north")),
                            south = c.getDouble(c.getColumnIndexOrThrow("south")),
                            east = c.getDouble(c.getColumnIndexOrThrow("east")),
                            west = c.getDouble(c.getColumnIndexOrThrow("west"))
                        ),
                        minZoom = c.getDouble(c.getColumnIndexOrThrow("min_zoom")),
                        maxZoom = c.getDouble(c.getColumnIndexOrThrow("max_zoom")),
                        detailLevel = detail,
                        polygon = polygon,
                        selectionMethod = selectionMethod,
                        radiusKm = radiusKm,
                        isCustomArea = c.getInt(c.getColumnIndexOrThrow("is_custom_area")) == 1,
                        linkedTravelPackId = c.getString(c.getColumnIndexOrThrow("linked_pack_id")),
                        mapLibreRegionId = if (c.isNull(mlIdIdx)) null else c.getLong(mlIdIdx),
                        styleUrl = c.getString(c.getColumnIndexOrThrow("style_url")),
                        estimatedTileCount = c.getLong(c.getColumnIndexOrThrow("estimated_tile_count")),
                        reusedTileCount = reusedTiles,
                        estimatedTotalBytes = c.getLong(c.getColumnIndexOrThrow("estimated_total_bytes")),
                        actualDownloadedBytes = c.getLong(c.getColumnIndexOrThrow("actual_downloaded_bytes")),
                        completedResources = c.getLong(c.getColumnIndexOrThrow("completed_resources")),
                        requiredResources = c.getLong(c.getColumnIndexOrThrow("required_resources")),
                        status = status,
                        poiCount = c.getInt(c.getColumnIndexOrThrow("poi_count")),
                        routingStatus = routingStatus,
                        routingBytes = c.getLong(c.getColumnIndexOrThrow("routing_bytes")),
                        routingNodeCount = c.getInt(c.getColumnIndexOrThrow("routing_node_count")),
                        routingEdgeCount = c.getInt(c.getColumnIndexOrThrow("routing_edge_count")),
                        mapVersion = c.getInt(c.getColumnIndexOrThrow("map_version")),
                        availableVersion = c.getInt(c.getColumnIndexOrThrow("available_version")),
                        lastUpdatedMs = if (c.isNull(updatedIdx)) null else c.getLong(updatedIdx),
                        errorMessage = c.getString(c.getColumnIndexOrThrow("error_message"))
                    )
                )
            }
        }
        return list
    }

    fun upsertRegion(region: OfflineMapRegion) {
        writableDatabase.insertWithOnConflict(
            "map_regions",
            null,
            region.toContentValues(),
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun deleteCustomRegionRow(regionId: String) {
        writableDatabase.delete("map_regions", "id = ? AND is_custom_area = 1", arrayOf(regionId))
    }

    fun replacePoisForRegion(regionId: String, pois: List<OfflinePoi>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("offline_pois", "region_id = ?", arrayOf(regionId))
            for (poi in pois) {
                val cv = ContentValues().apply {
                    put("id", poi.id)
                    put("region_id", regionId)
                    put("name", poi.name)
                    put("category", poi.category.name)
                    put("lat", poi.latitude)
                    put("lon", poi.longitude)
                    if (poi.elevationMeters != null) put("elevation_m", poi.elevationMeters) else putNull("elevation_m")
                    put("description", poi.description)
                    put("osm_tags", poi.osmTags)
                    put("source", poi.source)
                }
                db.insertWithOnConflict("offline_pois", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deletePoisForRegion(regionId: String) {
        writableDatabase.delete("offline_pois", "region_id = ?", arrayOf(regionId))
    }

    fun getPoisInBounds(bounds: BoundingBox?, limit: Int = 500): List<OfflinePoi> {
        val sql = if (bounds != null) {
            "SELECT * FROM offline_pois WHERE lat BETWEEN ? AND ? AND lon BETWEEN ? AND ? LIMIT ?"
        } else {
            "SELECT * FROM offline_pois LIMIT ?"
        }
        val args = if (bounds != null) {
            arrayOf(
                bounds.south.toString(),
                bounds.north.toString(),
                bounds.west.toString(),
                bounds.east.toString(),
                limit.toString()
            )
        } else {
            arrayOf(limit.toString())
        }
        return queryPois(sql, args)
    }

    fun searchPoisLocally(query: String, category: OfflinePoiCategory? = null, limit: Int = 80): List<OfflinePoi> {
        val trimmed = query.trim()
        val clauses = mutableListOf<String>()
        val args = mutableListOf<String>()
        if (trimmed.isNotEmpty()) {
            clauses.add("(name LIKE ? OR description LIKE ? OR osm_tags LIKE ?)")
            val pattern = "%$trimmed%"
            args.add(pattern)
            args.add(pattern)
            args.add(pattern)
        }
        if (category != null) {
            clauses.add("category = ?")
            args.add(category.name)
        }
        val where = if (clauses.isNotEmpty()) "WHERE ${clauses.joinToString(" AND ")}" else ""
        val sql = "SELECT * FROM offline_pois $where ORDER BY name COLLATE NOCASE ASC LIMIT ?"
        args.add(limit.toString())
        return queryPois(sql, args.toTypedArray())
    }

    private fun queryPois(sql: String, args: Array<String>): List<OfflinePoi> {
        val list = mutableListOf<OfflinePoi>()
        readableDatabase.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                val elevIdx = c.getColumnIndexOrThrow("elevation_m")
                val cat = runCatching {
                    OfflinePoiCategory.valueOf(c.getString(c.getColumnIndexOrThrow("category")))
                }.getOrDefault(OfflinePoiCategory.LANDMARK)
                list.add(
                    OfflinePoi(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        regionId = c.getString(c.getColumnIndexOrThrow("region_id")),
                        name = c.getString(c.getColumnIndexOrThrow("name")),
                        category = cat,
                        latitude = c.getDouble(c.getColumnIndexOrThrow("lat")),
                        longitude = c.getDouble(c.getColumnIndexOrThrow("lon")),
                        elevationMeters = if (c.isNull(elevIdx)) null else c.getInt(elevIdx),
                        description = c.getString(c.getColumnIndexOrThrow("description")),
                        osmTags = c.getString(c.getColumnIndexOrThrow("osm_tags")),
                        source = c.getString(c.getColumnIndexOrThrow("source"))
                    )
                )
            }
        }
        return list
    }

    // Saved Destinations (never removed when deleting map packages)
    fun getAllSavedDestinations(): List<SavedDestination> {
        val list = mutableListOf<SavedDestination>()
        readableDatabase.rawQuery(
            "SELECT * FROM saved_destinations ORDER BY created_at_ms DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    SavedDestination(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        name = c.getString(c.getColumnIndexOrThrow("name")),
                        categoryLabel = c.getString(c.getColumnIndexOrThrow("category_label")),
                        latitude = c.getDouble(c.getColumnIndexOrThrow("lat")),
                        longitude = c.getDouble(c.getColumnIndexOrThrow("lon")),
                        regionId = c.getString(c.getColumnIndexOrThrow("region_id")),
                        note = c.getString(c.getColumnIndexOrThrow("note")),
                        createdAtMs = c.getLong(c.getColumnIndexOrThrow("created_at_ms"))
                    )
                )
            }
        }
        return list
    }

    fun upsertSavedDestination(dest: SavedDestination) {
        val cv = ContentValues().apply {
            put("id", dest.id)
            put("name", dest.name)
            put("category_label", dest.categoryLabel)
            put("lat", dest.latitude)
            put("lon", dest.longitude)
            if (dest.regionId != null) put("region_id", dest.regionId) else putNull("region_id")
            put("note", dest.note)
            put("created_at_ms", dest.createdAtMs)
        }
        writableDatabase.insertWithOnConflict("saved_destinations", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteSavedDestination(id: String) {
        writableDatabase.delete("saved_destinations", "id = ?", arrayOf(id))
    }

    // User-created markers (never removed when deleting map packages)
    fun getAllUserMarkers(): List<UserMarker> {
        val list = mutableListOf<UserMarker>()
        readableDatabase.rawQuery(
            "SELECT * FROM user_markers ORDER BY created_at_ms DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    UserMarker(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        title = c.getString(c.getColumnIndexOrThrow("title")),
                        note = c.getString(c.getColumnIndexOrThrow("note")),
                        latitude = c.getDouble(c.getColumnIndexOrThrow("lat")),
                        longitude = c.getDouble(c.getColumnIndexOrThrow("lon")),
                        createdAtMs = c.getLong(c.getColumnIndexOrThrow("created_at_ms"))
                    )
                )
            }
        }
        return list
    }

    fun upsertUserMarker(marker: UserMarker) {
        val cv = ContentValues().apply {
            put("id", marker.id)
            put("title", marker.title)
            put("note", marker.note)
            put("lat", marker.latitude)
            put("lon", marker.longitude)
            put("created_at_ms", marker.createdAtMs)
        }
        writableDatabase.insertWithOnConflict("user_markers", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteUserMarker(id: String) {
        writableDatabase.delete("user_markers", "id = ?", arrayOf(id))
    }

    // Routing graph persistence (independently manageable from visual map tiles)
    data class RoutingNodeRecord(
        val nodeId: Long,
        val lat: Double,
        val lon: Double
    )

    data class RoutingEdgeRecord(
        val fromNode: Long,
        val toNode: Long,
        val name: String,
        val highway: String,
        val distanceMeters: Double,
        val allowWalk: Boolean,
        val allowTrek: Boolean,
        val allowCycle: Boolean,
        val allowDrive: Boolean
    )

    fun replaceRoutingGraphForRegion(
        regionId: String,
        nodes: List<RoutingNodeRecord>,
        edges: List<RoutingEdgeRecord>
    ) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("routing_edges", "region_id = ?", arrayOf(regionId))
            db.delete("routing_nodes", "region_id = ?", arrayOf(regionId))

            val nodeStmt = db.compileStatement(
                "INSERT OR REPLACE INTO routing_nodes (region_id, node_id, lat, lon) VALUES (?, ?, ?, ?)"
            )
            for (n in nodes) {
                nodeStmt.clearBindings()
                nodeStmt.bindString(1, regionId)
                nodeStmt.bindLong(2, n.nodeId)
                nodeStmt.bindDouble(3, n.lat)
                nodeStmt.bindDouble(4, n.lon)
                nodeStmt.executeInsert()
            }

            val edgeStmt = db.compileStatement(
                """
                INSERT INTO routing_edges
                (region_id, from_node, to_node, name, highway, distance_m, allow_walk, allow_trek, allow_cycle, allow_drive)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent()
            )
            for (e in edges) {
                edgeStmt.clearBindings()
                edgeStmt.bindString(1, regionId)
                edgeStmt.bindLong(2, e.fromNode)
                edgeStmt.bindLong(3, e.toNode)
                edgeStmt.bindString(4, e.name)
                edgeStmt.bindString(5, e.highway)
                edgeStmt.bindDouble(6, e.distanceMeters)
                edgeStmt.bindLong(7, if (e.allowWalk) 1L else 0L)
                edgeStmt.bindLong(8, if (e.allowTrek) 1L else 0L)
                edgeStmt.bindLong(9, if (e.allowCycle) 1L else 0L)
                edgeStmt.bindLong(10, if (e.allowDrive) 1L else 0L)
                edgeStmt.executeInsert()
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteRoutingGraphForRegion(regionId: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("routing_edges", "region_id = ?", arrayOf(regionId))
            db.delete("routing_nodes", "region_id = ?", arrayOf(regionId))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    override fun loadRoutingNodesForRegions(regionIds: List<String>): Map<Long, GeoPoint> {
        if (regionIds.isEmpty()) return emptyMap()
        val placeholders = regionIds.joinToString(",") { "?" }
        val result = HashMap<Long, GeoPoint>()
        readableDatabase.rawQuery(
            "SELECT node_id, lat, lon FROM routing_nodes WHERE region_id IN ($placeholders)",
            regionIds.toTypedArray()
        ).use { c ->
            while (c.moveToNext()) {
                result[c.getLong(0)] = GeoPoint(c.getDouble(1), c.getDouble(2))
            }
        }
        return result
    }

    override fun loadRoutingAdjacencyForRegions(
        regionIds: List<String>,
        mode: RouteTravelMode
    ): Map<Long, List<RoutingEdgeRecord>> {
        if (regionIds.isEmpty()) return emptyMap()
        val modeCol = when (mode) {
            RouteTravelMode.WALKING -> "allow_walk"
            RouteTravelMode.TREKKING -> "allow_trek"
            RouteTravelMode.CYCLING -> "allow_cycle"
            RouteTravelMode.DRIVING -> "allow_drive"
        }
        val placeholders = regionIds.joinToString(",") { "?" }
        val adj = HashMap<Long, MutableList<RoutingEdgeRecord>>()
        readableDatabase.rawQuery(
            """
            SELECT from_node, to_node, name, highway, distance_m, allow_walk, allow_trek, allow_cycle, allow_drive
            FROM routing_edges
            WHERE region_id IN ($placeholders) AND $modeCol = 1
            """.trimIndent(),
            regionIds.toTypedArray()
        ).use { c ->
            while (c.moveToNext()) {
                val rec = RoutingEdgeRecord(
                    fromNode = c.getLong(0),
                    toNode = c.getLong(1),
                    name = c.getString(2),
                    highway = c.getString(3),
                    distanceMeters = c.getDouble(4),
                    allowWalk = c.getInt(5) == 1,
                    allowTrek = c.getInt(6) == 1,
                    allowCycle = c.getInt(7) == 1,
                    allowDrive = c.getInt(8) == 1
                )
                adj.getOrPut(rec.fromNode) { mutableListOf() }.add(rec)
            }
        }
        return adj
    }

    fun estimateDatabaseSizeBytes(): Long {
        return readableDatabase.path?.let { java.io.File(it).length() } ?: 0L
    }

    private fun OfflineMapRegion.toContentValues(): ContentValues = ContentValues().apply {
        put("id", id)
        put("name", name)
        if (macroGroup != null) put("macro_group", macroGroup.name) else putNull("macro_group")
        put("subtitle", subtitle)
        put("coverage_description", coverageDescription)
        put("north", bounds.north)
        put("south", bounds.south)
        put("east", bounds.east)
        put("west", bounds.west)
        put("min_zoom", minZoom)
        put("max_zoom", maxZoom)
        put("detail_level", detailLevel.name)
        put("is_custom_area", if (isCustomArea) 1 else 0)
        if (linkedTravelPackId != null) put("linked_pack_id", linkedTravelPackId) else putNull("linked_pack_id")
        if (mapLibreRegionId != null) put("maplibre_region_id", mapLibreRegionId) else putNull("maplibre_region_id")
        put("style_url", styleUrl)
        put("estimated_tile_count", estimatedTileCount)
        put("estimated_total_bytes", estimatedTotalBytes)
        put("actual_downloaded_bytes", actualDownloadedBytes)
        put("completed_resources", completedResources)
        put("required_resources", requiredResources)
        put("status", status.name)
        put("poi_count", poiCount)
        put("routing_status", routingStatus.name)
        put("routing_bytes", routingBytes)
        put("routing_node_count", routingNodeCount)
        put("routing_edge_count", routingEdgeCount)
        put("map_version", mapVersion)
        put("available_version", availableVersion)
        if (lastUpdatedMs != null) put("last_updated_ms", lastUpdatedMs) else putNull("last_updated_ms")
        if (errorMessage != null) put("error_message", errorMessage) else putNull("error_message")
        put("selection_method", selectionMethod.name)
        val polyJson = GeoGeometry.serializePolygon(polygon)
        if (polyJson != null) put("polygon_json", polyJson) else putNull("polygon_json")
        if (radiusKm != null) put("radius_km", radiusKm) else putNull("radius_km")
        put("reused_tile_count", reusedTileCount)
    }

    companion object {
        private const val DB_NAME = "aranya_offline_maps.db"
        private const val DB_VERSION = 2
    }
}
