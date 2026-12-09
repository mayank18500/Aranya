package com.example.aranya.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.aranya.data.model.CapabilityStatus
import com.example.aranya.data.model.NearbyPlace
import com.example.aranya.data.model.OfflineCapability
import com.example.aranya.data.model.PackModule
import com.example.aranya.data.model.TravelPack
import kotlinx.coroutines.delay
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
    val downloadProgress: StateFlow<Map<String, Float>>
    val failedPackDownloads: StateFlow<Map<String, String>>
    fun getPackById(id: String): TravelPack?
    fun toggleModule(packId: String, moduleId: String)
    fun toggleSavePack(packId: String)
    suspend fun downloadPack(packId: String)
    suspend fun removePack(packId: String)
    fun getCapabilities(packId: String): List<OfflineCapability>
    fun searchPacks(query: String, category: String): List<TravelPack>
}

class MockTravelPackRepository(context: Context? = null) : TravelPackRepository {

    private val prefs: SharedPreferences? =
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val defaultModules = listOf(
        PackModule(
            id = "mod_maps",
            title = "Maps & navigation",
            description = "Offline topographic maps and trail context",
            sizeMb = 184,
            isCore = false,
            isSelected = true
        ),
        PackModule(
            id = "mod_knowledge",
            title = "Local knowledge",
            description = "Landmarks, valleys, and regional context",
            sizeMb = 48,
            isCore = false,
            isSelected = true
        ),
        PackModule(
            id = "mod_language",
            title = "Language & culture",
            description = "Common phrases, etiquette, and guidance",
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
            description = "Terrain, wildlife, and local ecology",
            sizeMb = 32,
            isCore = false,
            isSelected = true
        )
    )

    private val initialPacks = listOf(
        TravelPack(
            id = "himalayas",
            name = "Himalayas",
            subtitle = "High passes & cedar valleys",
            countryRegion = "Northern India • Nepal",
            tag = "Sample pack",
            category = "Mountains",
            description = "A practical field guide for mountain travel, with regional context and terrain awareness that stays useful beyond cellular signal.",
            languages = "English • Hindi",
            sampleReviewed = "18 Apr 2025",
            storageNeeded = "332 MB free",
            climate = "Alpine · Cool & crisp",
            terrain = "High passes & cedar ridges",
            bestSeason = "Apr – Jun, Sep – Nov",
            isDownloaded = true,
            isSaved = true,
            isSamplePack = true,
            modules = defaultModules,
            nearbyPlaces = listOf(
                NearbyPlace(
                    id = "np_h1",
                    name = "Deoban Cedar Ridge",
                    category = "Trailhead",
                    detail = "Shaded old-growth deodar forest trail with panoramic snowline views.",
                    distanceNote = "2,850 m · 4.2 km trail"
                ),
                NearbyPlace(
                    id = "np_h2",
                    name = "Chandrashila Summit Route",
                    category = "Highland",
                    detail = "Steep alpine ascent above Tungnath; clear morning visibility before 11:00.",
                    distanceNote = "4,000 m · Steep scree"
                ),
                NearbyPlace(
                    id = "np_h3",
                    name = "Sari Village Base Shelter",
                    category = "Shelter & Water",
                    detail = "Reliable spring water source, homestays, and ranger check-in post.",
                    distanceNote = "2,010 m · Trailhead"
                )
            )
        ),
        TravelPack(
            id = "western_ghats",
            name = "Western Ghats",
            subtitle = "Shola forests & misty escarpments",
            countryRegion = "India",
            tag = "Not downloaded",
            category = "Forests",
            description = "Dense rainforest reserves, biodiversity corridors, monsoon ridge trails, and remote shola grassland safety guides.",
            languages = "English • Marathi • Kannada",
            sampleReviewed = "12 Apr 2025",
            storageNeeded = "285 MB free",
            climate = "Tropical · Misty & humid",
            terrain = "Rainforest & basalt plateaus",
            bestSeason = "Oct – Mar",
            isDownloaded = false,
            isSaved = false,
            isSamplePack = false,
            modules = defaultModules.map {
                if (it.id == "mod_maps") it.copy(sizeMb = 160) else it
            },
            nearbyPlaces = listOf(
                NearbyPlace(
                    id = "np_w1",
                    name = "Agumbe Rainforest Canopy",
                    category = "Reserve",
                    detail = "Evergreen wet forest corridor; carry leech socks after rainfall.",
                    distanceNote = "650 m · Boardwalk & trail"
                ),
                NearbyPlace(
                    id = "np_w2",
                    name = "Kudremukh Shola Valley",
                    category = "Grassland Ridge",
                    detail = "Rolling montane grasslands interspersed with stream-fed forest pockets.",
                    distanceNote = "1,890 m · 9 km loop"
                )
            )
        ),
        TravelPack(
            id = "rajasthan",
            name = "Thar Desert",
            subtitle = "Sandstone forts & dune trails",
            countryRegion = "India",
            tag = "Not downloaded",
            category = "Culture",
            description = "Arid navigation, oasis water point checkpoints, dune orientation, and local village dialect guides.",
            languages = "English • Hindi • Marwari",
            sampleReviewed = "02 Mar 2025",
            storageNeeded = "210 MB free",
            climate = "Arid · Warm days, cool nights",
            terrain = "Shifting dunes & scrubland",
            bestSeason = "Nov – Feb",
            isDownloaded = false,
            isSaved = false,
            isSamplePack = false,
            modules = defaultModules.map {
                if (it.id == "mod_maps") it.copy(sizeMb = 120) else it
            },
            nearbyPlaces = listOf(
                NearbyPlace(
                    id = "np_r1",
                    name = "Desert National Park Sanctuary",
                    category = "Wildlife",
                    detail = "Protected arid grassland habitat; early morning sighting hours.",
                    distanceNote = "240 m · Guided track"
                ),
                NearbyPlace(
                    id = "np_r2",
                    name = "Khuri Dune Perimeter",
                    category = "Dune Trail",
                    detail = "Quiet wind-carved dunes south of Jaisalmer with minimal light pollution.",
                    distanceNote = "230 m · Sunset ridge"
                )
            )
        ),
        TravelPack(
            id = "andaman",
            name = "Andaman Islands",
            subtitle = "Mangrove creeks & coral coves",
            countryRegion = "India",
            tag = "Not downloaded",
            category = "Coastal",
            description = "Island archipelago trails, marine protected zones, tidal tables, and offline coast guard VHF references.",
            languages = "English • Hindi • Bengali",
            sampleReviewed = "24 Feb 2025",
            storageNeeded = "195 MB free",
            climate = "Coastal · Warm & breezy",
            terrain = "Limestone coves & mangroves",
            bestSeason = "Nov – Apr",
            isDownloaded = false,
            isSaved = false,
            isSamplePack = false,
            modules = defaultModules.map {
                if (it.id == "mod_maps") it.copy(sizeMb = 110) else it
            },
            nearbyPlaces = listOf(
                NearbyPlace(
                    id = "np_a1",
                    name = "Radhanagar Forest Approach",
                    category = "Coastal Trail",
                    detail = "Littoral forest path opening onto sheltered western shoreline.",
                    distanceNote = "Sea level · 2.5 km path"
                ),
                NearbyPlace(
                    id = "np_a2",
                    name = "Baratang Mangrove Creek",
                    category = "Estuary",
                    detail = "Tidal limestone channels; check low-tide crossing windows.",
                    distanceNote = "Tidal · Boat access"
                )
            )
        )
    )

    private val persistedDownloadedIds: Set<String> =
        prefs?.getStringSet(KEY_DOWNLOADED_PACKS, null) ?: setOf("himalayas")
    private val persistedSavedIds: Set<String> =
        prefs?.getStringSet(KEY_SAVED_PACKS, null) ?: setOf("himalayas")

    private val _travelPacks = MutableStateFlow(
        initialPacks.map { pack ->
            val isDown = pack.id in persistedDownloadedIds
            val isSaved = pack.id in persistedSavedIds
            pack.copy(
                isDownloaded = isDown,
                isSaved = isSaved,
                tag = if (isDown) (if (pack.isSamplePack) "Sample pack" else "Available offline") else "Not downloaded"
            )
        }
    )
    override val travelPacks: StateFlow<List<TravelPack>> = _travelPacks.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    override val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    private val _failedPackDownloads = MutableStateFlow<Map<String, String>>(emptyMap())
    override val failedPackDownloads: StateFlow<Map<String, String>> = _failedPackDownloads.asStateFlow()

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

    override fun toggleSavePack(packId: String) {
        _travelPacks.update { packs ->
            val updated = packs.map { pack ->
                if (pack.id == packId) pack.copy(isSaved = !pack.isSaved) else pack
            }
            persistPackSets(updated)
            updated
        }
    }

    override suspend fun downloadPack(packId: String) {
        if (_downloadProgress.value.containsKey(packId)) return
        val target = getPackById(packId)
        if (target == null) {
            _failedPackDownloads.update { it + (packId to "Knowledge pack dataset is not available yet.") }
            return
        }
        _failedPackDownloads.update { it - packId }
        // Stream progress while activating bundled regional knowledge pack offline
        for (step in 1..10) {
            _downloadProgress.update { it + (packId to step / 10f) }
            delay(110)
        }
        _travelPacks.update { packs ->
            val updated = packs.map { pack ->
                if (pack.id == packId) {
                    pack.copy(isDownloaded = true, tag = "Available offline")
                } else pack
            }
            persistPackSets(updated)
            updated
        }
        _downloadProgress.update { it - packId }
    }

    override suspend fun removePack(packId: String) {
        _travelPacks.update { packs ->
            val updated = packs.map { pack ->
                if (pack.id == packId) {
                    pack.copy(isDownloaded = false, tag = "Not downloaded")
                } else pack
            }
            persistPackSets(updated)
            updated
        }
    }

    private fun persistPackSets(packs: List<TravelPack>) {
        prefs?.edit {
            putStringSet(KEY_DOWNLOADED_PACKS, packs.filter { it.isDownloaded }.map { it.id }.toSet())
            putStringSet(KEY_SAVED_PACKS, packs.filter { it.isSaved }.map { it.id }.toSet())
        }
    }

    private companion object {
        const val PREFS_NAME = "aranya_travel_packs"
        const val KEY_DOWNLOADED_PACKS = "downloaded_pack_ids"
        const val KEY_SAVED_PACKS = "saved_pack_ids"
    }

    override fun getCapabilities(packId: String): List<OfflineCapability> {
        return listOf(
            OfflineCapability("cap_1", "Regional knowledge", CapabilityStatus.READY, "Ready"),
            OfflineCapability("cap_2", "Local search", CapabilityStatus.READY, "Ready"),
            OfflineCapability("cap_3", "On-device assistant", CapabilityStatus.READY, "Ready"),
            OfflineCapability("cap_4", "Topographic map data", CapabilityStatus.READY, "Ready"),
            OfflineCapability("cap_5", "Offline trail routing", CapabilityStatus.NEEDS_DOWNLOAD, "Optional"),
            OfflineCapability("cap_6", "Safety guidance", CapabilityStatus.READY, "Ready"),
            OfflineCapability("cap_7", "Language phrases", CapabilityStatus.READY, "Ready")
        )
    }

    override fun searchPacks(query: String, category: String): List<TravelPack> {
        return _travelPacks.value.filter { pack ->
            val matchesCategory = when (category) {
                "All" -> true
                "Saved" -> pack.isSaved
                else -> pack.category.equals(category, ignoreCase = true)
            }
            val matchesQuery = query.isBlank() ||
                pack.name.contains(query, ignoreCase = true) ||
                pack.countryRegion.contains(query, ignoreCase = true) ||
                pack.subtitle.contains(query, ignoreCase = true) ||
                pack.terrain.contains(query, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }
}
