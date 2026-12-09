package com.example.aranya.data.model

data class NearbyPlace(
    val id: String,
    val name: String,
    val category: String,
    val detail: String,
    val distanceNote: String
)

data class TravelPack(
    val id: String,
    val name: String,
    val subtitle: String,
    val countryRegion: String,
    val tag: String,
    val category: String,
    val description: String,
    val languages: String = "English • Hindi",
    val sampleReviewed: String = "18 Apr 2025",
    val storageNeeded: String = "332 MB free",
    val climate: String = "Alpine · Cool & crisp",
    val terrain: String = "High ridges & valleys",
    val bestSeason: String = "Apr – Jun, Sep – Nov",
    val isDownloaded: Boolean = false,
    val isSaved: Boolean = false,
    val isSamplePack: Boolean = false,
    val modules: List<PackModule> = emptyList(),
    val nearbyPlaces: List<NearbyPlace> = emptyList()
) {
    val totalSelectedSizeMb: Int
        get() = modules.filter { it.isSelected }.sumOf { it.sizeMb }
}

data class PackModule(
    val id: String,
    val title: String,
    val description: String,
    val sizeMb: Int,
    val isCore: Boolean = false,
    val isSelected: Boolean = true
)

enum class CapabilityStatus {
    READY,
    PARTIALLY_AVAILABLE,
    NEEDS_DOWNLOAD
}

data class OfflineCapability(
    val id: String,
    val title: String,
    val status: CapabilityStatus,
    val statusLabel: String
)

enum class MessageSender {
    USER,
    ASSISTANT
}

data class CitationChunk(
    val section: String,
    val snippet: String,
    val packRef: String
)

data class ChatMessage(
    val id: String,
    val sender: MessageSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val citations: List<CitationChunk> = emptyList(),
    val attachmentUri: String? = null,
    val attachmentName: String? = null,
    val attachmentMimeType: String? = null
)

data class ChatAttachment(
    val uri: String,
    val displayName: String,
    val mimeType: String
)

data class EmergencyContact(
    val title: String,
    val number: String,
    val description: String,
    val instructions: String
)

data class ChecklistItem(
    val id: String,
    val title: String,
    val detail: String,
    val category: String,
    val isCompleted: Boolean = false
)

data class SafetyTopic(
    val id: String,
    val title: String,
    val subtitle: String,
    val summary: String,
    val guidelines: List<String>
)

data class UsefulPhrase(
    val id: String,
    val original: String,
    val script: String,
    val pronunciation: String,
    val meaning: String,
    val category: String
)

data class UserSettings(
    val wifiOnlyDownloads: Boolean = true,
    val selectedLanguage: String = "English",
    val downloadPreference: String = "Ask before large downloads",
    val storageUsedMb: Int = 308,
    val deviceFreeGb: Float = 12.4f,
    val locationPermissionEnabled: Boolean = false,
    val themeMode: String = "System default"
)

data class OnDeviceModelSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val capabilitySummary: String,
    val fileName: String,
    val downloadUrl: String,
    val approxSizeMb: Int,
    val minValidBytes: Long,
    val isVision: Boolean,
    val minRamGb: Float = 3.0f,
    val recommendedRamGb: Float = 4.0f,
    val estimatedStorageMb: Int = approxSizeMb + 140,
    val tierLabel: String = "Essential"
)

enum class ModelInstallState {
    NOT_INSTALLED,
    PREPARING,
    DOWNLOADING,
    PAUSED,
    VERIFYING,
    INITIALIZING,
    INSTALLED,
    ERROR;

    val isActiveTransfer: Boolean
        get() = this == PREPARING || this == DOWNLOADING || this == VERIFYING || this == INITIALIZING
}

data class OnDeviceModelUiState(
    val spec: OnDeviceModelSpec,
    val status: ModelInstallState = ModelInstallState.NOT_INSTALLED,
    val installedBytes: Long = 0L,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val errorMessage: String? = null,
    val fileNameOnDisk: String? = null
) {
    val progress: Float
        get() = if (totalBytes > 0L) {
            (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}
