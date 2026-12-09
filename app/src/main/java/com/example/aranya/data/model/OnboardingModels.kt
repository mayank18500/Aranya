package com.example.aranya.data.model

enum class OnboardingStep {
    AUTH,
    WELCOME,
    LANGUAGE,
    DEVICE_CHECK,
    MODEL_SETUP,
    TRAVELLER_PREFERENCES,
    KNOWLEDGE_PACKS,
    DOWNLOAD_MANAGER,
    COMPLETION
}

data class UserAccount(
    val id: String,
    val displayName: String,
    val email: String,
    val isGuest: Boolean = false
)

data class SupportedLanguage(
    val code: String,
    val englishName: String,
    val nativeName: String,
    val description: String
)

object SupportedLanguagesCatalog {
    val languages: List<SupportedLanguage> = listOf(
        SupportedLanguage(
            code = "en",
            englishName = "English",
            nativeName = "English",
            description = "Clear field guidance and assistant replies in English"
        ),
        SupportedLanguage(
            code = "hi",
            englishName = "Hindi",
            nativeName = "हिन्दी",
            description = "सहायक संवाद और यात्रा मार्गदर्शन हिन्दी में"
        ),
        SupportedLanguage(
            code = "bn",
            englishName = "Bengali",
            nativeName = "বাংলা",
            description = "অফলাইন সহায়তা ও ভ্রমণ নির্দেশিকা বাংলায়"
        )
    )
}

enum class ModelCategory(
    val title: String,
    val subtitle: String,
    val highlights: List<String>
) {
    ESSENTIAL(
        title = "Essential",
        subtitle = "For devices with limited resources",
        highlights = listOf(
            "Conversational offline travel assistance",
            "Lower storage requirements",
            "Fast inference on compatible devices"
        )
    ),
    BALANCED(
        title = "Balanced",
        subtitle = "Recommended for most compatible devices",
        highlights = listOf(
            "Stronger reasoning & deeper local explanations",
            "More detailed offline travel guidance",
            "Photo & trail sign understanding"
        )
    ),
    ADVANCED(
        title = "Advanced",
        subtitle = "For devices with higher memory & storage",
        highlights = listOf(
            "More demanding multi-step AI tasks",
            "Higher memory & storage footprint",
            "Reserved for larger on-device weights"
        )
    )
}

data class ModelCompatibilityAssessment(
    val category: ModelCategory,
    val spec: OnDeviceModelSpec?,
    val isAvailableInCatalog: Boolean,
    val isCompatible: Boolean,
    val isRecommended: Boolean,
    val compatibilityReason: String
)

data class DeviceCompatibilityReport(
    val totalRamGb: Float,
    val availableRamGb: Float,
    val availableStorageGb: Float,
    val androidVersionLabel: String,
    val apiLevel: Int,
    val supportedAbis: List<String>,
    val cpuCores: Int,
    val isEngineRuntimeSupported: Boolean,
    val runtimeStatusLabel: String,
    val recommendedCategory: ModelCategory,
    val recommendedModelId: String?,
    val assessments: List<ModelCompatibilityAssessment>
)

enum class TravellerType(val label: String, val subtitle: String) {
    SOLO_EXPLORER("Solo Explorer", "Independent routes & self-paced discovery"),
    TRAVELLING_WITH_FRIENDS("Travelling with Friends", "Shared trails, camps & group stops"),
    FAMILY_TRAVELLER("Family Traveller", "Accessible paths & calmer stops"),
    COUPLE("Couple", "Scenic stays & unhurried itineraries")
}

enum class TravelInterest(val label: String, val visualKey: String) {
    NATURE_AND_TREKKING("Nature and Trekking", "himalayas"),
    HISTORY_AND_CULTURE("History and Culture", "rajasthan"),
    ADVENTURE("Adventure", "himalayas"),
    FOOD_AND_LOCAL("Food and Local Experiences", "rajasthan"),
    PEACEFUL_GETAWAYS("Peaceful Getaways", "andaman"),
    WILDLIFE_AND_BIODIVERSITY("Wildlife and Biodiversity", "western_ghats")
}

enum class TravelStyle(val label: String) {
    BUDGET_FRIENDLY("Budget Friendly"),
    BALANCED("Balanced"),
    COMFORT_AND_LUXURY("Comfort and Luxury"),
    DEPENDS_ON_TRIP("Depends on the Trip")
}

enum class TravelPace(val label: String) {
    SLOW_AND_PEACEFUL("Slow and Peaceful"),
    BALANCED_EXPLORATION("Balanced Exploration"),
    PACKED_ADVENTURES("Packed Adventures"),
    LET_ARANYA_DECIDE("Let Aranya Decide")
}

data class TravellerPreferences(
    val travellerType: TravellerType? = null,
    val interests: Set<TravelInterest> = emptySet(),
    val travelStyle: TravelStyle? = null,
    val travelPace: TravelPace? = null,
    val skipped: Boolean = false
) {
    val hasAnyPreference: Boolean
        get() = travellerType != null || interests.isNotEmpty() || travelStyle != null || travelPace != null
}

data class IndiaRegionPackGroup(
    val id: String,
    val country: String,
    val regionName: String,
    val description: String,
    val availableCategories: List<String>,
    val mappedPackIds: List<String>,
    val isDatasetAvailable: Boolean
)

object IndiaRegionCatalog {
    val regions: List<IndiaRegionPackGroup> = listOf(
        IndiaRegionPackGroup(
            id = "india_north",
            country = "India",
            regionName = "Northern India",
            description = "High passes, alpine cedar valleys, acclimatization notes & mountain trails.",
            availableCategories = listOf("Mountains", "Maps & Navigation", "Safety Essentials", "Nature Guide"),
            mappedPackIds = listOf("himalayas"),
            isDatasetAvailable = true
        ),
        IndiaRegionPackGroup(
            id = "india_south",
            country = "India",
            regionName = "Southern India",
            description = "Western Ghats rainforest corridors, shola grasslands & biodiversity notes.",
            availableCategories = listOf("Forests", "Wildlife & Ecology", "Trail Notes", "Safety Essentials"),
            mappedPackIds = listOf("western_ghats"),
            isDatasetAvailable = true
        ),
        IndiaRegionPackGroup(
            id = "india_east",
            country = "India",
            regionName = "Eastern India",
            description = "Coastal Andaman archipelago coves, mangrove creeks & marine safety notes. Mainland eastern packs pending.",
            availableCategories = listOf("Coastal", "Marine Reserves", "Language & Culture"),
            mappedPackIds = listOf("andaman"),
            isDatasetAvailable = true
        ),
        IndiaRegionPackGroup(
            id = "india_west",
            country = "India",
            regionName = "Western India",
            description = "Thar Desert sandstone heritage, arid orientation & water checkpoint guidance.",
            availableCategories = listOf("Culture", "Desert Navigation", "Local Dialects"),
            mappedPackIds = listOf("rajasthan"),
            isDatasetAvailable = true
        ),
        IndiaRegionPackGroup(
            id = "india_central",
            country = "India",
            regionName = "Central India",
            description = "Satpura highlands, deciduous forests & heritage circuits. Dataset not yet published in offline catalog.",
            availableCategories = listOf("Forest Reserves", "Heritage"),
            mappedPackIds = emptyList(),
            isDatasetAvailable = false
        ),
        IndiaRegionPackGroup(
            id = "india_northeast",
            country = "India",
            regionName = "Northeastern India",
            description = "Cloud forests, foothill valleys & river basins. Dataset not yet published in offline catalog.",
            availableCategories = listOf("Cloud Forests", "Trekking"),
            mappedPackIds = emptyList(),
            isDatasetAvailable = false
        )
    )
}

data class OnboardingState(
    val isCompleted: Boolean = false,
    val currentStep: OnboardingStep = OnboardingStep.AUTH,
    val selectedLanguage: String = "English",
    val selectedModelId: String? = null,
    val skippedModelSetup: Boolean = false,
    val travellerPreferences: TravellerPreferences = TravellerPreferences(),
    val selectedPackIds: Set<String> = emptySet(),
    val skippedPacks: Boolean = false
)
