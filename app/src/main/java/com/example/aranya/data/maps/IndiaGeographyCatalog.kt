package com.example.aranya.data.maps

import kotlin.math.roundToLong

data class PredefinedAdministrativeArea(
    val id: String,
    val name: String,
    val parentOrSubtitle: String,
    val method: AreaSelectionMethod,
    val macroGroup: IndiaMacroRegion,
    val polygon: List<GeoPoint>,
    val recommendedDetail: MapDetailLevel,
    val description: String
) {
    val bounds: BoundingBox get() = GeoGeometry.computePolygonBounds(polygon)
}

object IndiaGeographyCatalog {

    val jharkhandPolygon: List<GeoPoint> = listOf(
        GeoPoint(24.53, 83.35),
        GeoPoint(24.15, 83.48),
        GeoPoint(23.62, 83.85),
        GeoPoint(23.15, 84.10),
        GeoPoint(22.58, 84.12),
        GeoPoint(22.38, 84.52),
        GeoPoint(22.12, 85.15),
        GeoPoint(21.98, 85.85),
        GeoPoint(22.25, 86.45),
        GeoPoint(22.28, 86.88),
        GeoPoint(22.65, 86.78),
        GeoPoint(23.22, 86.65),
        GeoPoint(23.75, 86.82),
        GeoPoint(24.15, 87.35),
        GeoPoint(24.58, 87.85),
        GeoPoint(25.24, 87.82),
        GeoPoint(25.28, 87.45),
        GeoPoint(24.85, 87.15),
        GeoPoint(24.58, 86.55),
        GeoPoint(24.55, 85.62),
        GeoPoint(24.38, 84.72),
        GeoPoint(24.55, 83.92)
    )

    val ranchiPolygon: List<GeoPoint> = listOf(
        GeoPoint(23.68, 84.95),
        GeoPoint(23.52, 84.88),
        GeoPoint(23.25, 84.92),
        GeoPoint(23.02, 85.08),
        GeoPoint(22.95, 85.42),
        GeoPoint(23.08, 85.75),
        GeoPoint(23.38, 85.82),
        GeoPoint(23.62, 85.68),
        GeoPoint(23.70, 85.32)
    )

    val states: List<PredefinedAdministrativeArea> = listOf(
        PredefinedAdministrativeArea(
            id = "state_jharkhand",
            name = "Jharkhand",
            parentOrSubtitle = "Eastern India · Full State (Chotanagpur Plateau, forests & falls)",
            method = AreaSelectionMethod.STATE,
            macroGroup = IndiaMacroRegion.EASTERN_INDIA,
            polygon = jharkhandPolygon,
            recommendedDetail = MapDetailLevel.DETAILED,
            description = "Full Jharkhand boundary: Ranchi, Jamshedpur, Dhanbad, Netarhat, Betla NP, Parasnath, Hazaribagh & Deoghar"
        ),
        PredefinedAdministrativeArea(
            id = "state_uttarakhand",
            name = "Uttarakhand",
            parentOrSubtitle = "Northern India · Garhwal & Kumaon Himalayas",
            method = AreaSelectionMethod.STATE,
            macroGroup = IndiaMacroRegion.NORTHERN_INDIA,
            polygon = listOf(
                GeoPoint(31.42, 78.15), GeoPoint(30.98, 77.72), GeoPoint(30.35, 77.58),
                GeoPoint(29.85, 78.02), GeoPoint(29.35, 78.65), GeoPoint(28.88, 79.85),
                GeoPoint(29.22, 80.32), GeoPoint(30.18, 80.98), GeoPoint(30.78, 80.35),
                GeoPoint(31.05, 79.35)
            ),
            recommendedDetail = MapDetailLevel.DETAILED,
            description = "Covers Dehradun, Rishikesh, Chopta, Kedarnath, Badrinath, Nainital & Pithoragarh"
        ),
        PredefinedAdministrativeArea(
            id = "state_himachal",
            name = "Himachal Pradesh",
            parentOrSubtitle = "Northern India · Kangra, Kullu, Spiti & Kinnaur",
            method = AreaSelectionMethod.STATE,
            macroGroup = IndiaMacroRegion.NORTHERN_INDIA,
            polygon = listOf(
                GeoPoint(33.15, 76.12), GeoPoint(32.55, 75.78), GeoPoint(31.82, 75.95),
                GeoPoint(30.92, 76.68), GeoPoint(30.42, 77.52), GeoPoint(31.18, 78.55),
                GeoPoint(31.95, 78.95), GeoPoint(32.85, 78.12)
            ),
            recommendedDetail = MapDetailLevel.DETAILED,
            description = "Covers Shimla, Manali, Dharamshala, Spiti, Kinnaur & Chamba valleys"
        ),
        PredefinedAdministrativeArea(
            id = "state_meghalaya",
            name = "Meghalaya",
            parentOrSubtitle = "Northeastern India · Khasi, Jaintia & Garo Hills",
            method = AreaSelectionMethod.STATE,
            macroGroup = IndiaMacroRegion.NORTHEASTERN_INDIA,
            polygon = listOf(
                GeoPoint(26.10, 90.05), GeoPoint(25.55, 89.85), GeoPoint(25.15, 90.75),
                GeoPoint(25.12, 91.95), GeoPoint(25.42, 92.75), GeoPoint(25.95, 92.42),
                GeoPoint(26.02, 91.22)
            ),
            recommendedDetail = MapDetailLevel.DETAILED,
            description = "Covers Shillong, Sohra (Cherrapunji), Dawki, Mawlynnong & Tura"
        ),
        PredefinedAdministrativeArea(
            id = "state_sikkim",
            name = "Sikkim",
            parentOrSubtitle = "Northeastern India · Khangchendzonga & Eastern Himalaya",
            method = AreaSelectionMethod.STATE,
            macroGroup = IndiaMacroRegion.NORTHEASTERN_INDIA,
            polygon = listOf(
                GeoPoint(28.08, 88.18), GeoPoint(27.45, 88.02), GeoPoint(27.10, 88.42),
                GeoPoint(27.22, 88.88), GeoPoint(27.85, 88.82)
            ),
            recommendedDetail = MapDetailLevel.DETAILED,
            description = "Covers Gangtok, Pelling, Yuksom, Lachung, Yumthang & Gurudongmar"
        ),
        PredefinedAdministrativeArea(
            id = "state_goa",
            name = "Goa",
            parentOrSubtitle = "Western India · Konkan Coast & Sahyadri Wildlife Reserves",
            method = AreaSelectionMethod.STATE,
            macroGroup = IndiaMacroRegion.WESTERN_INDIA,
            polygon = listOf(
                GeoPoint(15.78, 73.68), GeoPoint(15.22, 73.85), GeoPoint(14.90, 74.05),
                GeoPoint(15.05, 74.32), GeoPoint(15.62, 74.22)
            ),
            recommendedDetail = MapDetailLevel.MAXIMUM_DETAIL,
            description = "Covers North & South Goa beaches, Panaji, Dudhsagar & Bhagwan Mahaveer Sanctuary"
        ),
        PredefinedAdministrativeArea(
            id = "state_kerala",
            name = "Kerala",
            parentOrSubtitle = "Southern India · Western Ghats, Backwaters & Wayanad",
            method = AreaSelectionMethod.STATE,
            macroGroup = IndiaMacroRegion.SOUTHERN_INDIA,
            polygon = listOf(
                GeoPoint(12.78, 74.88), GeoPoint(11.65, 75.55), GeoPoint(10.20, 76.12),
                GeoPoint(8.30, 77.08), GeoPoint(8.62, 77.35), GeoPoint(9.85, 77.25),
                GeoPoint(11.25, 76.55), GeoPoint(12.48, 75.38)
            ),
            recommendedDetail = MapDetailLevel.DETAILED,
            description = "Covers Kochi, Munnar, Wayanad, Alleppey, Thekkady & Thiruvananthapuram"
        ),
        PredefinedAdministrativeArea(
            id = "state_west_bengal",
            name = "West Bengal",
            parentOrSubtitle = "Eastern India · Darjeeling Himalaya to Sundarbans Delta",
            method = AreaSelectionMethod.STATE,
            macroGroup = IndiaMacroRegion.EASTERN_INDIA,
            polygon = listOf(
                GeoPoint(27.20, 88.02), GeoPoint(26.55, 88.12), GeoPoint(25.18, 87.82),
                GeoPoint(24.05, 87.35), GeoPoint(23.15, 86.25), GeoPoint(22.15, 86.85),
                GeoPoint(21.62, 87.52), GeoPoint(21.65, 88.95), GeoPoint(22.85, 88.92),
                GeoPoint(24.55, 88.78), GeoPoint(26.25, 89.78), GeoPoint(27.08, 88.85)
            ),
            recommendedDetail = MapDetailLevel.STANDARD,
            description = "Covers Darjeeling, Dooars, Kolkata, Purulia & Sundarbans"
        ),
        PredefinedAdministrativeArea(
            id = "state_odisha",
            name = "Odisha",
            parentOrSubtitle = "Eastern India · Similipal, Chilika & Eastern Ghats",
            method = AreaSelectionMethod.STATE,
            macroGroup = IndiaMacroRegion.EASTERN_INDIA,
            polygon = listOf(
                GeoPoint(22.48, 83.68), GeoPoint(21.15, 82.85), GeoPoint(19.35, 82.12),
                GeoPoint(17.85, 81.48), GeoPoint(19.12, 84.78), GeoPoint(19.85, 86.18),
                GeoPoint(21.55, 87.35), GeoPoint(22.42, 86.78), GeoPoint(22.12, 84.65)
            ),
            recommendedDetail = MapDetailLevel.STANDARD,
            description = "Covers Bhubaneswar, Puri, Chilika, Similipal, Koraput & Daringbadi"
        )
    )

    val citiesAndDistricts: List<PredefinedAdministrativeArea> = listOf(
        // Jharkhand Priority Cities & Districts
        PredefinedAdministrativeArea(
            id = "city_ranchi",
            name = "Ranchi (City & District)",
            parentOrSubtitle = "Jharkhand · Capital plateau, waterfalls & forest hills",
            method = AreaSelectionMethod.CITY_OR_DISTRICT,
            macroGroup = IndiaMacroRegion.EASTERN_INDIA,
            polygon = ranchiPolygon,
            recommendedDetail = MapDetailLevel.DETAILED,
            description = "Ranchi city, Hundru, Jonha & Dassam Falls, Tagore Hill, Patratu Valley & Kanke"
        ),
        PredefinedAdministrativeArea(
            id = "city_jamshedpur",
            name = "Jamshedpur & East Singhbhum",
            parentOrSubtitle = "Jharkhand · Dalma Wildlife Sanctuary & Subarnarekha basin",
            method = AreaSelectionMethod.CITY_OR_DISTRICT,
            macroGroup = IndiaMacroRegion.EASTERN_INDIA,
            polygon = listOf(
                GeoPoint(23.02, 85.95), GeoPoint(22.55, 86.02), GeoPoint(22.25, 86.42),
                GeoPoint(22.35, 86.88), GeoPoint(22.78, 86.78), GeoPoint(23.00, 86.38)
            ),
            recommendedDetail = MapDetailLevel.DETAILED,
            description = "Jamshedpur, Dalma Hills, Dimna Lake, Ghatshila & Galudih"
        ),
        PredefinedAdministrativeArea(
            id = "city_dhanbad",
            name = "Dhanbad & Topchanchi",
            parentOrSubtitle = "Jharkhand · Damodar valley, Maithon & Topchanchi reserve",
            method = AreaSelectionMethod.CITY_OR_DISTRICT,
            macroGroup = IndiaMacroRegion.EASTERN_INDIA,
            polygon = listOf(
                GeoPoint(24.08, 86.10), GeoPoint(23.70, 86.08), GeoPoint(23.60, 86.65),
                GeoPoint(23.88, 86.85), GeoPoint(24.05, 86.52)
            ),
            recommendedDetail = MapDetailLevel.DETAILED,
            description = "Dhanbad, Topchanchi Wildlife Sanctuary, Maithon & Panchet reservoirs"
        ),
        PredefinedAdministrativeArea(
            id = "city_netarhat_betla",
            name = "Netarhat & Betla (Latehar)",
            parentOrSubtitle = "Jharkhand · Chotanagpur Queen of Hills & Palamau Tiger Reserve",
            method = AreaSelectionMethod.CITY_OR_DISTRICT,
            macroGroup = IndiaMacroRegion.EASTERN_INDIA,
            polygon = listOf(
                GeoPoint(24.02, 83.95), GeoPoint(23.38, 84.02), GeoPoint(23.35, 84.55),
                GeoPoint(23.88, 84.72), GeoPoint(24.05, 84.35)
            ),
            recommendedDetail = MapDetailLevel.DETAILED,
            description = "Netarhat plateau, Magnolia Point, Lodh Falls & Betla National Park"
        ),
        PredefinedAdministrativeArea(
            id = "city_hazaribagh",
            name = "Hazaribagh & Canary Hills",
            parentOrSubtitle = "Jharkhand · Hazaribagh Wildlife Sanctuary & Konar basin",
            method = AreaSelectionMethod.CITY_OR_DISTRICT,
            macroGroup = IndiaMacroRegion.EASTERN_INDIA,
            polygon = listOf(
                GeoPoint(24.38, 85.08), GeoPoint(23.85, 85.08), GeoPoint(23.82, 85.75),
                GeoPoint(24.32, 85.82)
            ),
            recommendedDetail = MapDetailLevel.DETAILED,
            description = "Hazaribagh town, Wildlife Sanctuary, Tilaiya & Konar Dam"
        ),
        PredefinedAdministrativeArea(
            id = "city_parasnath_giridih",
            name = "Parasnath & Giridih",
            parentOrSubtitle = "Jharkhand · Shikharji (1,365 m) highest Jharkhand peak",
            method = AreaSelectionMethod.CITY_OR_DISTRICT,
            macroGroup = IndiaMacroRegion.EASTERN_INDIA,
            polygon = listOf(
                GeoPoint(24.35, 85.85), GeoPoint(23.88, 85.92), GeoPoint(23.88, 86.42),
                GeoPoint(24.35, 86.40)
            ),
            recommendedDetail = MapDetailLevel.DETAILED,
            description = "Parasnath Hill, Madhuban, Usri Falls & Giridih"
        ),
        PredefinedAdministrativeArea(
            id = "city_deoghar",
            name = "Deoghar & Trikut Hills",
            parentOrSubtitle = "Jharkhand · Sacred hills & Santhal Pargana",
            method = AreaSelectionMethod.CITY_OR_DISTRICT,
            macroGroup = IndiaMacroRegion.EASTERN_INDIA,
            polygon = listOf(
                GeoPoint(24.68, 86.45), GeoPoint(24.28, 86.48), GeoPoint(24.28, 86.95),
                GeoPoint(24.68, 86.95)
            ),
            recommendedDetail = MapDetailLevel.DETAILED,
            description = "Deoghar, Trikut Parvat, Tapovan Caves & Nandan Pahar"
        ),
        // Other Key Indian Travel Cities & Districts
        PredefinedAdministrativeArea(
            id = "city_manali",
            name = "Manali & Kullu Valley",
            parentOrSubtitle = "Himachal Pradesh · Solang, Beas & Rohtang approach",
            method = AreaSelectionMethod.CITY_OR_DISTRICT,
            macroGroup = IndiaMacroRegion.NORTHERN_INDIA,
            polygon = listOf(
                GeoPoint(32.45, 76.95), GeoPoint(32.02, 76.95), GeoPoint(32.02, 77.42), GeoPoint(32.45, 77.42)
            ),
            recommendedDetail = MapDetailLevel.MAXIMUM_DETAIL,
            description = "Manali, Old Manali, Solang Valley, Naggar & Atal Tunnel South"
        ),
        PredefinedAdministrativeArea(
            id = "city_dharamshala",
            name = "Dharamshala & McLeod Ganj",
            parentOrSubtitle = "Himachal Pradesh · Dhauladhar foothills & Triund trail",
            method = AreaSelectionMethod.CITY_OR_DISTRICT,
            macroGroup = IndiaMacroRegion.NORTHERN_INDIA,
            polygon = listOf(
                GeoPoint(32.38, 76.22), GeoPoint(32.08, 76.22), GeoPoint(32.08, 76.58), GeoPoint(32.38, 76.58)
            ),
            recommendedDetail = MapDetailLevel.MAXIMUM_DETAIL,
            description = "Dharamshala, McLeod Ganj, Bhagsu, Triund & Dharamkot"
        ),
        PredefinedAdministrativeArea(
            id = "city_leh",
            name = "Leh & Indus Basin",
            parentOrSubtitle = "Ladakh · Leh town, monasteries & Khardung La approach",
            method = AreaSelectionMethod.CITY_OR_DISTRICT,
            macroGroup = IndiaMacroRegion.NORTHERN_INDIA,
            polygon = listOf(
                GeoPoint(34.35, 77.32), GeoPoint(33.92, 77.32), GeoPoint(33.92, 77.88), GeoPoint(34.35, 77.88)
            ),
            recommendedDetail = MapDetailLevel.DETAILED,
            description = "Leh, Shanti Stupa, Thiksey, Hemis & Spituk"
        ),
        PredefinedAdministrativeArea(
            id = "city_darjeeling",
            name = "Darjeeling & Kurseong",
            parentOrSubtitle = "West Bengal · Singalila foothills & tea ridges",
            method = AreaSelectionMethod.CITY_OR_DISTRICT,
            macroGroup = IndiaMacroRegion.EASTERN_INDIA,
            polygon = listOf(
                GeoPoint(27.20, 88.02), GeoPoint(26.82, 88.02), GeoPoint(26.82, 88.45), GeoPoint(27.20, 88.45)
            ),
            recommendedDetail = MapDetailLevel.MAXIMUM_DETAIL,
            description = "Darjeeling, Tiger Hill, Manebhanjan, Sandakphu & Kurseong"
        ),
        PredefinedAdministrativeArea(
            id = "city_shillong",
            name = "Shillong & Sohra Plateau",
            parentOrSubtitle = "Meghalaya · East Khasi Hills & root bridge trails",
            method = AreaSelectionMethod.CITY_OR_DISTRICT,
            macroGroup = IndiaMacroRegion.NORTHEASTERN_INDIA,
            polygon = listOf(
                GeoPoint(25.68, 91.58), GeoPoint(25.18, 91.58), GeoPoint(25.18, 92.05), GeoPoint(25.68, 92.05)
            ),
            recommendedDetail = MapDetailLevel.DETAILED,
            description = "Shillong, Laitlum, Sohra (Cherrapunji), Nongriat & Mawlynnong"
        ),
        PredefinedAdministrativeArea(
            id = "city_ooty",
            name = "Ooty & Nilgiris District",
            parentOrSubtitle = "Tamil Nadu · Doddabetta, Coonoor & Mukurthi",
            method = AreaSelectionMethod.CITY_OR_DISTRICT,
            macroGroup = IndiaMacroRegion.SOUTHERN_INDIA,
            polygon = listOf(
                GeoPoint(11.60, 76.50), GeoPoint(11.20, 76.50), GeoPoint(11.20, 76.96), GeoPoint(11.60, 76.96)
            ),
            recommendedDetail = MapDetailLevel.DETAILED,
            description = "Ooty, Coonoor, Kotagiri, Mudumalai edge & Avalanche"
        ),
        PredefinedAdministrativeArea(
            id = "city_munnar",
            name = "Munnar & Eravikulam",
            parentOrSubtitle = "Kerala · High Range cloud sholas & tea valleys",
            method = AreaSelectionMethod.CITY_OR_DISTRICT,
            macroGroup = IndiaMacroRegion.SOUTHERN_INDIA,
            polygon = listOf(
                GeoPoint(10.26, 76.90), GeoPoint(9.92, 76.90), GeoPoint(9.92, 77.30), GeoPoint(10.26, 77.30)
            ),
            recommendedDetail = MapDetailLevel.MAXIMUM_DETAIL,
            description = "Munnar, Eravikulam NP, Anamudi, Top Station & Mattupetty"
        ),
        PredefinedAdministrativeArea(
            id = "city_udaipur",
            name = "Udaipur & Lakes",
            parentOrSubtitle = "Rajasthan · Aravalli hills & Pichola basin",
            method = AreaSelectionMethod.CITY_OR_DISTRICT,
            macroGroup = IndiaMacroRegion.WESTERN_INDIA,
            polygon = listOf(
                GeoPoint(24.75, 73.50), GeoPoint(24.42, 73.50), GeoPoint(24.42, 73.90), GeoPoint(24.75, 73.90)
            ),
            recommendedDetail = MapDetailLevel.DETAILED,
            description = "Udaipur, Lake Pichola, Fateh Sagar, Sajjangarh & Eklingji"
        ),
        PredefinedAdministrativeArea(
            id = "city_pachmarhi",
            name = "Pachmarhi & Satpura",
            parentOrSubtitle = "Madhya Pradesh · Mahadeo sandstone hills",
            method = AreaSelectionMethod.CITY_OR_DISTRICT,
            macroGroup = IndiaMacroRegion.CENTRAL_INDIA,
            polygon = listOf(
                GeoPoint(22.64, 78.22), GeoPoint(22.30, 78.22), GeoPoint(22.30, 78.62), GeoPoint(22.64, 78.62)
            ),
            recommendedDetail = MapDetailLevel.MAXIMUM_DETAIL,
            description = "Pachmarhi, Dhupgarh, Bee Falls & Satpura Tiger Reserve"
        )
    )

    fun calculateIntelligentEstimate(
        selectionMethod: AreaSelectionMethod,
        polygon: List<GeoPoint>,
        detailLevel: MapDetailLevel,
        includeRouting: Boolean,
        availableDeviceBytes: Long,
        existingInstalledRegions: List<OfflineMapRegion> = emptyList(),
        styleUrl: String = MapProviderConstants.STYLE_LIBERTY,
        radiusKm: Double? = null
    ): CustomAreaEstimate {
        val effectivePolygon = if (polygon.size >= 3) {
            polygon
        } else {
            listOf(
                GeoPoint(23.5, 85.2),
                GeoPoint(23.5, 85.5),
                GeoPoint(23.2, 85.5),
                GeoPoint(23.2, 85.2)
            )
        }
        val bounds = GeoGeometry.computePolygonBounds(effectivePolygon)
        val areaKm2 = GeoGeometry.computePolygonAreaKm2(effectivePolygon)

        val existingCoverages = existingInstalledRegions
            .filter { it.isMapUsableOffline }
            .map {
                PolygonTileCoverage(
                    polygon = it.effectivePolygon,
                    bounds = it.bounds,
                    minZoom = it.minZoom,
                    maxZoom = it.maxZoom
                )
            }

        val tileStats = GeoGeometry.computeExactPolygonTileStats(
            polygon = effectivePolygon,
            minZoom = detailLevel.minZoom,
            maxZoom = detailLevel.maxZoom,
            existingCoverages = existingCoverages
        )

        val sameStyleCached = existingInstalledRegions.any {
            it.isMapUsableOffline && it.styleUrl == styleUrl
        }
        val grossTileBytes = tileStats.totalTilesNeeded * detailLevel.avgBytesPerTile
        val netTileBytes = tileStats.netNewTiles * detailLevel.avgBytesPerTile
        val styleFontBytes = if (sameStyleCached) 0L else MapProviderConstants.STYLE_GLYPH_OVERHEAD_BYTES
        val poiBytes = (MapProviderConstants.BASE_POI_INDEX_BYTES * (areaKm2 / 3_500.0).coerceIn(0.6, 3.5)).roundToLong()

        val routingSupportedInSinglePass = areaKm2 <= MapProviderConstants.MAX_SINGLE_PASS_ROUTING_AREA_KM2
        val routingBytes = if (includeRouting && routingSupportedInSinglePass) {
            val scale = (areaKm2 / 2_500.0).coerceIn(0.4, 3.2)
            (MapProviderConstants.ROUTING_ESTIMATE_BYTES * scale).roundToLong()
        } else {
            0L
        }

        val grossTotal = grossTileBytes + MapProviderConstants.STYLE_GLYPH_OVERHEAD_BYTES + poiBytes + routingBytes
        val netTotal = (netTileBytes + styleFontBytes + poiBytes + routingBytes).coerceAtLeast(
            poiBytes + if (netTileBytes == 0L) 0L else 50_000L
        )
        val reusedSaved = (grossTotal - netTotal).coerceAtLeast(0L)

        val expectedContents = buildList {
            add("Vector tiles (${detailLevel.minZoom.toInt()}–${detailLevel.maxZoom.toInt()}): ${tileStats.totalTilesNeeded} tiles (${detailLevel.contentsBullet})")
            add(
                if (sameStyleCached) {
                    "Map style, fonts & icons: reused from existing offline cache (0 B extra)"
                } else {
                    "Map style, Noto fonts & landmark sprites (~${MapStorageManager.formatBytes(styleFontBytes)})"
                }
            )
            add("Offline OSM geographical index (peaks, rivers, forests, parks, settlements)")
            if (includeRouting && routingSupportedInSinglePass) {
                add("Offline A* road, street & trail routing graph (~${MapStorageManager.formatBytes(routingBytes)})")
            } else if (includeRouting) {
                add("Routing graph skipped for >14,000 km² state area (download per-city/corridor routing separately)")
            }
            if (tileStats.reusedExistingTiles > 0L) {
                add("Overlap deduplication: ${tileStats.reusedExistingTiles} tiles already stored locally")
            }
        }

        val advisory = when {
            tileStats.netNewTiles > MapProviderConstants.OPENFREEMAP_MAX_TILES_PER_DOWNLOAD ->
                "Selection requires ${tileStats.netNewTiles} tiles, exceeding the ${MapProviderConstants.OPENFREEMAP_MAX_TILES_PER_DOWNLOAD}-tile per-package limit. Choose Standard/Detailed detail or a smaller polygon/district."
            tileStats.netNewTiles > MapProviderConstants.ADVISORY_LARGE_TILE_THRESHOLD ->
                "Large package (${tileStats.netNewTiles} tiles). Recommended over Wi-Fi; you can pause and resume anytime."
            includeRouting && !routingSupportedInSinglePass ->
                "Full street/trail routing is disabled above 14,000 km²; vector map & POIs will download cleanly, and you can add routing per city/radius."
            else -> null
        }

        return CustomAreaEstimate(
            selectionMethod = selectionMethod,
            polygon = effectivePolygon,
            bounds = bounds,
            radiusKm = radiusKm,
            detailLevel = detailLevel,
            includeRouting = includeRouting && routingSupportedInSinglePass,
            tileCount = tileStats.totalTilesNeeded,
            reusedExistingTiles = tileStats.reusedExistingTiles,
            netNewTiles = tileStats.netNewTiles,
            areaKm2 = areaKm2,
            estimatedTileBytes = netTileBytes,
            estimatedStyleAndFontBytes = styleFontBytes,
            estimatedPoiBytes = poiBytes,
            estimatedRoutingBytes = routingBytes,
            reusedBytesSaved = reusedSaved,
            grossEstimatedBytes = grossTotal,
            totalEstimatedBytes = netTotal,
            availableDeviceBytes = availableDeviceBytes,
            expectedContentsSummary = expectedContents,
            withinProviderTileLimit = tileStats.netNewTiles <= MapProviderConstants.OPENFREEMAP_MAX_TILES_PER_DOWNLOAD,
            withinProviderSizeLimit = netTotal <= MapProviderConstants.OPENFREEMAP_MAX_BYTES_PER_DOWNLOAD,
            hasEnoughStorage = availableDeviceBytes >= netTotal + (50L * 1024L * 1024L),
            largeAreaAdvisory = advisory
        )
    }
}
