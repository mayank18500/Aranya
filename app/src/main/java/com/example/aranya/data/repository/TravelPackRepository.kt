package com.example.aranya.data.repository

import com.example.aranya.data.model.CapabilityStatus
import com.example.aranya.data.model.OfflineCapability
import com.example.aranya.data.model.PackModule
import com.example.aranya.data.model.TravelPack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Interface defining contract for regional travel packs.
 * Backend-ready: can be swapped from MockTravelPackRepository to ApiTravelPackRepository.
 */
interface TravelPackRepository {
    val travelPacks: StateFlow<List<TravelPack>>
    fun getPackById(id: String): TravelPack?
    fun toggleModule(packId: String, moduleId: String)
    suspend fun downloadPack(packId: String)
    suspend fun removePack(packId: String)
    fun getCapabilities(packId: String): List<OfflineCapability>
    fun searchPacks(query: String, category: String): List<TravelPack>
}

class MockTravelPackRepository : TravelPackRepository {

    private val defaultModules = listOf(
        PackModule(
            id = "mod_maps",
            title = "Maps & navigation",
            description = "Offline map resources and trail context",
            sizeMb = 184,
            isCore = false,
            isSelected = true
        ),
        PackModule(
            id = "mod_knowledge",
            title = "Local knowledge",
            description = "Landmarks, places and regional context",
            sizeMb = 48,
            isCore = false,
            isSelected = true
        ),
        PackModule(
            id = "mod_language",
            title = "Language & culture",
            description = "Common phrases, etiquette and guidance",
            sizeMb = 26,
            isCore = false,
            isSelected = true
        ),
        PackModule(
            id = "mod_safety",
            title = "Safety essentials",
            description = "Reviewed guidance and preparedness",
            sizeMb = 0,
            isCore = true,
            isSelected = true
        ),
        PackModule(
            id = "mod_nature",
            title = "Nature guide",
            description = "Terrain, wildlife and environment",
            sizeMb = 32,
            isCore = false,
            isSelected = true
        )
    )

    private val initialPacks = listOf(
        TravelPack(
            id = "himalayas",
            name = "Himalayas",
            subtitle = "Mountain trails",
            countryRegion = "Northern India • Nepal",
            tag = "Sample pack",
            category = "Mountains",
            description = "A practical field pack for mountain travel, with regional context that stays useful beyond the signal.",
            languages = "English • Hindi",
            sampleReviewed = "18 Apr 2025",
            storageNeeded = "332 MB free",
            isDownloaded = true,
            isSamplePack = true,
            modules = defaultModules
        ),
        TravelPack(
            id = "western_ghats",
            name = "Western Ghats",
            subtitle = "Forest escapes",
            countryRegion = "India",
            tag = "Not downloaded",
            category = "Forests",
            description = "Dense rainforest reserves, biodiversity corridors, monsoon ridge trails, and remote shola grass safety maps.",
            languages = "English • Marathi • Kannada",
            sampleReviewed = "12 Apr 2025",
            storageNeeded = "285 MB free",
            isDownloaded = false,
            isSamplePack = false,
            modules = defaultModules.map {
                if (it.id == "mod_maps") it.copy(sizeMb = 160) else it
            }
        ),
        TravelPack(
            id = "rajasthan",
            name = "Thar Desert",
            subtitle = "Historic trails",
            countryRegion = "India",
            tag = "Not downloaded",
            category = "Culture",
            description = "Arid navigation, oasis water point checkpoints, sand terrain navigation, and village dialect guides.",
            languages = "English • Hindi • Marwari",
            sampleReviewed = "02 Mar 2025",
            storageNeeded = "210 MB free",
            isDownloaded = false,
            isSamplePack = false,
            modules = defaultModules.map {
                if (it.id == "mod_maps") it.copy(sizeMb = 120) else it
            }
        ),
        TravelPack(
            id = "andaman",
            name = "Andaman Islands",
            subtitle = "Coastal sanctuaries",
            countryRegion = "India",
            tag = "Not downloaded",
            category = "Coastal",
            description = "Island archipelago trails, marine protected zones, tidal warning tables, and offline coast guard VHF frequencies.",
            languages = "English • Hindi • Bengali",
            sampleReviewed = "24 Feb 2025",
            storageNeeded = "195 MB free",
            isDownloaded = false,
            isSamplePack = false,
            modules = defaultModules.map {
                if (it.id == "mod_maps") it.copy(sizeMb = 110) else it
            }
        )
    )

    private val _travelPacks = MutableStateFlow(initialPacks)
    override val travelPacks: StateFlow<List<TravelPack>> = _travelPacks.asStateFlow()

    override fun getPackById(id: String): TravelPack? {
        return _travelPacks.value.find { it.id == id }
    }

    override fun toggleModule(packId: String, moduleId: String) {
        _travelPacks.update { packs ->
            packs.map { pack ->
                if (pack.id == packId) {
                    val updatedModules = pack.modules.map { module ->
                        if (module.id == moduleId && !module.isCore) {
                            module.copy(isSelected = !module.isSelected)
                        } else module
                    }
                    pack.copy(modules = updatedModules)
                } else pack
            }
        }
    }

    override suspend fun downloadPack(packId: String) {
        // TODO: Connect to backend API to download real .aranya regional pack archive
        // TODO: Stream download progress and verify cryptographic SHA256 integrity hash
        _travelPacks.update { packs ->
            packs.map { pack ->
                if (pack.id == packId) {
                    pack.copy(isDownloaded = true, tag = "Downloaded")
                } else pack
            }
        }
    }

    override suspend fun removePack(packId: String) {
        // TODO: Call local storage manager to unmount and delete .aranya PMTiles and SQLite files
        _travelPacks.update { packs ->
            packs.map { pack ->
                if (pack.id == packId) {
                    pack.copy(isDownloaded = false, tag = "Not downloaded")
                } else pack
            }
        }
    }

    override fun getCapabilities(packId: String): List<OfflineCapability> {
        // Returns the deterministic capabilities installed for the pack (shown on Offline Readiness screen)
        return listOf(
            OfflineCapability("cap_1", "Regional knowledge", CapabilityStatus.READY, "Ready"),
            OfflineCapability("cap_2", "Local search", CapabilityStatus.READY, "Ready"),
            OfflineCapability("cap_3", "AI model", CapabilityStatus.PARTIALLY_AVAILABLE, "Partially available"),
            OfflineCapability("cap_4", "Map data", CapabilityStatus.READY, "Ready"),
            OfflineCapability("cap_5", "Offline routing", CapabilityStatus.NEEDS_DOWNLOAD, "Needs download"),
            OfflineCapability("cap_6", "Safety guidance", CapabilityStatus.READY, "Ready"),
            OfflineCapability("cap_7", "Language phrases", CapabilityStatus.READY, "Ready")
        )
    }

    override fun searchPacks(query: String, category: String): List<TravelPack> {
        return _travelPacks.value.filter { pack ->
            val matchesCategory = (category == "All") || pack.category.equals(category, ignoreCase = true)
            val matchesQuery = query.isBlank() ||
                    pack.name.contains(query, ignoreCase = true) ||
                    pack.countryRegion.contains(query, ignoreCase = true) ||
                    pack.subtitle.contains(query, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }
}
