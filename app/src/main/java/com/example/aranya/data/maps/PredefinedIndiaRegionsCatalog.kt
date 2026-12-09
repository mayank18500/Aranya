package com.example.aranya.data.maps

object PredefinedIndiaRegionsCatalog {

    val regions: List<PredefinedMapRegion> = listOf(
        // EASTERN INDIA (Featuring Jharkhand & Ranchi Benchmark Packages)
        PredefinedMapRegion(
            id = "reg_jharkhand_state",
            name = "Jharkhand (Full State)",
            macroGroup = IndiaMacroRegion.EASTERN_INDIA,
            subtitle = "Eastern India · Full state benchmark: Chotanagpur plateau, forests & falls",
            coverageDescription = "Covers Ranchi, Jamshedpur, Dhanbad, Netarhat, Betla National Park, Hazaribagh, Parasnath & Deoghar (~79,700 km²)",
            bounds = GeoGeometry.computePolygonBounds(IndiaGeographyCatalog.jharkhandPolygon),
            detailLevel = MapDetailLevel.DETAILED,
            polygon = IndiaGeographyCatalog.jharkhandPolygon,
            selectionMethod = AreaSelectionMethod.STATE
        ),
        PredefinedMapRegion(
            id = "reg_ranchi_city",
            name = "Ranchi & Plateau Waterfalls",
            macroGroup = IndiaMacroRegion.EASTERN_INDIA,
            subtitle = "Jharkhand · Ranchi city, Hundru, Jonha, Dassam & Patratu Valley",
            coverageDescription = "Covers Ranchi urban streets, Kanke, Patratu, Jonha, Hundru & Dassam Falls corridor",
            bounds = GeoGeometry.computePolygonBounds(IndiaGeographyCatalog.ranchiPolygon),
            detailLevel = MapDetailLevel.DETAILED,
            polygon = IndiaGeographyCatalog.ranchiPolygon,
            selectionMethod = AreaSelectionMethod.CITY_OR_DISTRICT
        ),
        PredefinedMapRegion(
            id = "reg_darjeeling_singalila",
            name = "Darjeeling & Singalila Ridge",
            macroGroup = IndiaMacroRegion.EASTERN_INDIA,
            subtitle = "West Bengal · Sandakphu ridge, tea hills & foothill passes",
            coverageDescription = "Covers Darjeeling, Manebhanjan, Sandakphu, Kurseong & Kalimpong (~60 × 60 km)",
            bounds = BoundingBox(north = 27.25, south = 26.82, east = 88.55, west = 87.95),
            detailLevel = MapDetailLevel.MAXIMUM_DETAIL
        ),
        PredefinedMapRegion(
            id = "reg_andaman_havelock",
            name = "South Andaman & Havelock",
            macroGroup = IndiaMacroRegion.EASTERN_INDIA,
            subtitle = "Andaman · Port Blair, Swaraj Dweep & Shaheed Dweep",
            coverageDescription = "Covers Port Blair, Wandoor, Havelock (Radhanagar) & Neil Island (~85 × 85 km)",
            bounds = BoundingBox(north = 12.15, south = 11.45, east = 93.15, west = 92.55),
            detailLevel = MapDetailLevel.DETAILED,
            linkedTravelPackId = "andaman"
        ),
        PredefinedMapRegion(
            id = "reg_chilika_puri",
            name = "Chilika Lagoon & Puri Coast",
            macroGroup = IndiaMacroRegion.EASTERN_INDIA,
            subtitle = "Odisha · Brackish wetlands, coastal dunes & heritage belt",
            coverageDescription = "Covers Chilika Lake, Satapada, Puri & Konark coastline (~85 × 65 km)",
            bounds = BoundingBox(north = 20.02, south = 19.45, east = 86.18, west = 85.15),
            detailLevel = MapDetailLevel.DETAILED
        ),

        // NORTHERN INDIA
        PredefinedMapRegion(
            id = "reg_garhwal_himalayas",
            name = "Garhwal Himalayas (Chopta–Kedarnath)",
            macroGroup = IndiaMacroRegion.NORTHERN_INDIA,
            subtitle = "Uttarakhand · Alpine ridges, deodar valleys & high shrines",
            coverageDescription = "Covers Chopta, Tungnath, Chandrashila, Sari, Ukhimath, Guptkashi & Rudraprayag corridor (~55 × 55 km)",
            bounds = BoundingBox(north = 30.80, south = 30.30, east = 79.35, west = 78.85),
            detailLevel = MapDetailLevel.MAXIMUM_DETAIL,
            linkedTravelPackId = "himalayas"
        ),
        PredefinedMapRegion(
            id = "reg_kangra_dhauladhar",
            name = "Kangra & Dhauladhar",
            macroGroup = IndiaMacroRegion.NORTHERN_INDIA,
            subtitle = "Himachal · McLeod Ganj, Triund ridge & Kangra valley",
            coverageDescription = "Covers Dharamshala, McLeod Ganj, Triund, Palampur & Bir Billing (~55 × 55 km)",
            bounds = BoundingBox(north = 32.45, south = 31.95, east = 76.78, west = 76.18),
            detailLevel = MapDetailLevel.MAXIMUM_DETAIL,
            linkedTravelPackId = "himalayas"
        ),
        PredefinedMapRegion(
            id = "reg_leh_indus",
            name = "Leh & Indus Valley",
            macroGroup = IndiaMacroRegion.NORTHERN_INDIA,
            subtitle = "Ladakh · High-altitude plateau, monasteries & passes",
            coverageDescription = "Covers Leh, Thiksey, Hemis, Khardung La approach & Alchi (~85 × 85 km)",
            bounds = BoundingBox(north = 34.45, south = 33.85, east = 77.95, west = 77.15),
            detailLevel = MapDetailLevel.DETAILED,
            linkedTravelPackId = "himalayas"
        ),
        PredefinedMapRegion(
            id = "reg_kullu_manali",
            name = "Kullu–Manali & Solang",
            macroGroup = IndiaMacroRegion.NORTHERN_INDIA,
            subtitle = "Himachal · Beas river valley, Solang & Atal Tunnel",
            coverageDescription = "Covers Manali, Solang Valley, Rohtang south approach & Naggar (~50 × 50 km)",
            bounds = BoundingBox(north = 32.48, south = 32.02, east = 77.42, west = 76.95),
            detailLevel = MapDetailLevel.MAXIMUM_DETAIL,
            linkedTravelPackId = "himalayas"
        ),

        // SOUTHERN INDIA
        PredefinedMapRegion(
            id = "reg_agumbe_kudremukh",
            name = "Agumbe & Kudremukh",
            macroGroup = IndiaMacroRegion.SOUTHERN_INDIA,
            subtitle = "Karnataka · Western Ghats rainforests & shola peaks",
            coverageDescription = "Covers Agumbe rainforest, Kudremukh National Park, Sringeri & Kalasa (~55 × 55 km)",
            bounds = BoundingBox(north = 13.65, south = 13.10, east = 75.45, west = 74.95),
            detailLevel = MapDetailLevel.MAXIMUM_DETAIL,
            linkedTravelPackId = "western_ghats"
        ),
        PredefinedMapRegion(
            id = "reg_nilgiris_ooty",
            name = "Nilgiris & Ooty Plateau",
            macroGroup = IndiaMacroRegion.SOUTHERN_INDIA,
            subtitle = "Tamil Nadu · Montane grasslands, Doddabetta & tea estates",
            coverageDescription = "Covers Udhagamandalam (Ooty), Coonoor, Kotagiri & Avalanche reserve (~55 × 55 km)",
            bounds = BoundingBox(north = 11.62, south = 11.18, east = 76.98, west = 76.48),
            detailLevel = MapDetailLevel.MAXIMUM_DETAIL,
            linkedTravelPackId = "western_ghats"
        ),
        PredefinedMapRegion(
            id = "reg_munnar_high_range",
            name = "Munnar & Anamudi",
            macroGroup = IndiaMacroRegion.SOUTHERN_INDIA,
            subtitle = "Kerala · Eravikulam National Park & cloud valleys",
            coverageDescription = "Covers Munnar, Eravikulam, Top Station & Marayoor (~50 × 50 km)",
            bounds = BoundingBox(north = 10.30, south = 9.90, east = 77.32, west = 76.90),
            detailLevel = MapDetailLevel.MAXIMUM_DETAIL,
            linkedTravelPackId = "western_ghats"
        ),

        // WESTERN INDIA
        PredefinedMapRegion(
            id = "reg_jaisalmer_thar",
            name = "Jaisalmer & Desert Sanctuary",
            macroGroup = IndiaMacroRegion.WESTERN_INDIA,
            subtitle = "Rajasthan · Thar dunes, sandstone forts & arid tracks",
            coverageDescription = "Covers Jaisalmer, Sam Sand Dunes, Khuri & Desert National Park (~80 × 70 km)",
            bounds = BoundingBox(north = 27.15, south = 26.52, east = 71.15, west = 70.35),
            detailLevel = MapDetailLevel.DETAILED,
            linkedTravelPackId = "rajasthan"
        ),
        PredefinedMapRegion(
            id = "reg_sahyadri_lonavala",
            name = "Sahyadri – Lonavala & Matheran",
            macroGroup = IndiaMacroRegion.WESTERN_INDIA,
            subtitle = "Maharashtra · Basalt plateaus, forts & monsoon gorges",
            coverageDescription = "Covers Lonavala, Khandala, Rajmachi, Bhimashankar & Matheran (~60 × 55 km)",
            bounds = BoundingBox(north = 19.15, south = 18.68, east = 73.65, west = 73.12),
            detailLevel = MapDetailLevel.MAXIMUM_DETAIL
        ),
        PredefinedMapRegion(
            id = "reg_udaipur_aravalli",
            name = "Udaipur & Kumbhalgarh",
            macroGroup = IndiaMacroRegion.WESTERN_INDIA,
            subtitle = "Rajasthan · Aravalli hills, lakes & sanctuary trails",
            coverageDescription = "Covers Udaipur lakes, Sajjangarh, Haldighati & Kumbhalgarh (~75 × 60 km)",
            bounds = BoundingBox(north = 25.25, south = 24.48, east = 73.92, west = 73.32),
            detailLevel = MapDetailLevel.DETAILED,
            linkedTravelPackId = "rajasthan"
        ),

        // CENTRAL INDIA
        PredefinedMapRegion(
            id = "reg_satpura_pachmarhi",
            name = "Satpura & Pachmarhi Plateau",
            macroGroup = IndiaMacroRegion.CENTRAL_INDIA,
            subtitle = "Madhya Pradesh · Sandstone canyons, waterfalls & forests",
            coverageDescription = "Covers Pachmarhi, Dhupgarh, Bori Reserve & Satpura Tiger Reserve (~60 × 55 km)",
            bounds = BoundingBox(north = 22.68, south = 22.25, east = 78.65, west = 78.15),
            detailLevel = MapDetailLevel.MAXIMUM_DETAIL
        ),
        PredefinedMapRegion(
            id = "reg_kanha_reserve",
            name = "Kanha Forest Corridor",
            macroGroup = IndiaMacroRegion.CENTRAL_INDIA,
            subtitle = "Madhya Pradesh · Sal forests, meadows & buffer villages",
            coverageDescription = "Covers Kanha National Park, Kisli, Mukki & Mandla buffer (~75 × 65 km)",
            bounds = BoundingBox(north = 22.52, south = 21.95, east = 81.02, west = 80.32),
            detailLevel = MapDetailLevel.DETAILED
        ),

        // NORTHEASTERN INDIA
        PredefinedMapRegion(
            id = "reg_khasi_cherrapunji",
            name = "Shillong & Cherrapunji (Sohra)",
            macroGroup = IndiaMacroRegion.NORTHEASTERN_INDIA,
            subtitle = "Meghalaya · Limestone gorges, waterfalls & living root trails",
            coverageDescription = "Covers Shillong, Sohra, Nongriat, Mawlynnong & Dawki (~65 × 55 km)",
            bounds = BoundingBox(north = 25.65, south = 25.12, east = 92.12, west = 91.52),
            detailLevel = MapDetailLevel.MAXIMUM_DETAIL
        ),
        PredefinedMapRegion(
            id = "reg_ziro_valley",
            name = "Ziro & Apatani Plateau",
            macroGroup = IndiaMacroRegion.NORTHEASTERN_INDIA,
            subtitle = "Arunachal · Pine hills, bamboo valleys & Talley reserve",
            coverageDescription = "Covers Ziro, Hapoli, Hong & Talley Valley Wildlife Sanctuary (~55 × 55 km)",
            bounds = BoundingBox(north = 27.78, south = 27.35, east = 94.12, west = 93.62),
            detailLevel = MapDetailLevel.DETAILED
        ),
        PredefinedMapRegion(
            id = "reg_tawang_highlands",
            name = "Tawang & Sela Pass",
            macroGroup = IndiaMacroRegion.NORTHEASTERN_INDIA,
            subtitle = "Arunachal · Eastern Himalayan alpine lakes & monasteries",
            coverageDescription = "Covers Tawang, Sela Pass, Madhuri Lake & Bum La approach (~65 × 55 km)",
            bounds = BoundingBox(north = 27.82, south = 27.38, east = 92.22, west = 91.68),
            detailLevel = MapDetailLevel.DETAILED
        )
    )

    fun toInitialOfflineRegions(): List<OfflineMapRegion> {
        return regions.map { def ->
            val effectivePoly = if (def.polygon.size >= 3) {
                def.polygon
            } else {
                GeoGeometry.createBoundingBoxPolygon(def.bounds)
            }
            val stats = GeoGeometry.computeExactPolygonTileStats(
                polygon = effectivePoly,
                minZoom = def.detailLevel.minZoom,
                maxZoom = def.detailLevel.maxZoom
            )
            OfflineMapRegion(
                id = def.id,
                name = def.name,
                macroGroup = def.macroGroup,
                subtitle = def.subtitle,
                coverageDescription = def.coverageDescription,
                bounds = def.bounds,
                minZoom = def.detailLevel.minZoom,
                maxZoom = def.detailLevel.maxZoom,
                detailLevel = def.detailLevel,
                polygon = def.polygon,
                selectionMethod = def.selectionMethod,
                isCustomArea = false,
                linkedTravelPackId = def.linkedTravelPackId,
                estimatedTileCount = stats.totalTilesNeeded,
                estimatedTotalBytes = estimateRegionBytes(
                    tileCount = stats.totalTilesNeeded,
                    detailLevel = def.detailLevel,
                    includeRouting = false
                )
            )
        }
    }

    fun calculateCustomAreaEstimate(
        bounds: BoundingBox,
        detailLevel: MapDetailLevel,
        includeRouting: Boolean,
        availableDeviceBytes: Long,
        polygon: List<GeoPoint> = emptyList(),
        selectionMethod: AreaSelectionMethod = AreaSelectionMethod.POLYGON,
        existingInstalledRegions: List<OfflineMapRegion> = emptyList(),
        radiusKm: Double? = null
    ): CustomAreaEstimate {
        val poly = if (polygon.size >= 3) polygon else GeoGeometry.createBoundingBoxPolygon(bounds)
        return IndiaGeographyCatalog.calculateIntelligentEstimate(
            selectionMethod = selectionMethod,
            polygon = poly,
            detailLevel = detailLevel,
            includeRouting = includeRouting,
            availableDeviceBytes = availableDeviceBytes,
            existingInstalledRegions = existingInstalledRegions,
            radiusKm = radiusKm
        )
    }
}
