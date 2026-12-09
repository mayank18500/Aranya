package com.example.aranya

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.aranya.data.maps.PreviewLocationRepository
import com.example.aranya.data.maps.PreviewMapRepository
import com.example.aranya.data.model.ModelInstallState
import com.example.aranya.data.repository.MockAssistantRepository
import com.example.aranya.data.repository.MockModelRepository
import com.example.aranya.data.repository.MockSafetyRepository
import com.example.aranya.data.repository.MockSettingsRepository
import com.example.aranya.data.repository.MockTravelPackRepository
import com.example.aranya.ui.maps.ExploreMapScreen
import com.example.aranya.ui.maps.OfflineMapsScreen
import com.example.aranya.ui.navigation.AranyaApp
import com.example.aranya.ui.onboarding.DownloadManagerFilter
import com.example.aranya.ui.onboarding.OnboardingWelcomeScreen
import com.example.aranya.ui.onboarding.UnifiedDownloadManagerScreen
import com.example.aranya.ui.screens.ExploreScreen
import com.example.aranya.ui.screens.PackDetailScreen
import com.example.aranya.ui.theme.AranyaTheme

class MainActivity : ComponentActivity() {

    private val app get() = application as AranyaApplication

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by app.settingsRepository.settings.collectAsState()
            val darkTheme = when (settings.themeMode) {
                "Dark" -> true
                "Light" -> false
                else -> isSystemInDarkTheme()
            }
            AranyaTheme(darkTheme = darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AranyaApp(
                        packRepository = app.travelPackRepository,
                        safetyRepository = app.safetyRepository,
                        assistantRepository = app.assistantRepository,
                        settingsRepository = app.settingsRepository,
                        modelRepository = app.modelRepository,
                        locationRepository = app.locationRepository,
                        mapRepository = app.mapRepository,
                        authRepository = app.authRepository,
                        onboardingRepository = app.onboardingRepository,
                        deviceCompatibilityChecker = app.deviceCompatibilityChecker
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Light")
@Composable
fun AranyaAppPreview() {
    val travelPackRepository = remember { MockTravelPackRepository() }
    val safetyRepository = remember { MockSafetyRepository() }
    val assistantRepository = remember { MockAssistantRepository() }
    val settingsRepository = remember { MockSettingsRepository() }
    val modelRepository = remember { MockModelRepository() }

    AranyaTheme(darkTheme = false) {
        AranyaApp(
            packRepository = travelPackRepository,
            safetyRepository = safetyRepository,
            assistantRepository = assistantRepository,
            settingsRepository = settingsRepository,
            modelRepository = modelRepository
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Dark")
@Composable
fun AranyaAppDarkPreview() {
    val travelPackRepository = remember { MockTravelPackRepository() }
    val safetyRepository = remember { MockSafetyRepository() }
    val assistantRepository = remember { MockAssistantRepository() }
    val settingsRepository = remember { MockSettingsRepository() }
    val modelRepository = remember { MockModelRepository() }

    AranyaTheme(darkTheme = true) {
        AranyaApp(
            packRepository = travelPackRepository,
            safetyRepository = safetyRepository,
            assistantRepository = assistantRepository,
            settingsRepository = settingsRepository,
            modelRepository = modelRepository
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Welcome")
@Composable
fun WelcomeScreenPreview() {
    AranyaTheme(darkTheme = false) {
        OnboardingWelcomeScreen(
            accountName = "Aarav",
            onGetStarted = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Explore")
@Composable
fun ExploreScreenPreview() {
    val packRepository = remember { MockTravelPackRepository() }
    AranyaTheme(darkTheme = false) {
        ExploreScreen(
            packRepository = packRepository,
            selectedCategory = "All",
            onCategoryChange = {},
            searchQuery = "",
            onSearchQueryChange = {},
            onNavigateToPackDetail = {},
            onNavigateToReadiness = {},
            onNavigateToSettings = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "ExploreMap")
@Composable
fun ExploreMapScreenPreview() {
    val mapRepository = remember { PreviewMapRepository() }
    val locationRepository = remember { PreviewLocationRepository() }
    AranyaTheme(darkTheme = false) {
        ExploreMapScreen(
            mapRepository = mapRepository,
            locationRepository = locationRepository,
            onNavigateToOfflineMaps = {},
            onNavigateToSettings = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "OfflineMaps")
@Composable
fun OfflineMapsScreenPreview() {
    val mapRepository = remember { PreviewMapRepository() }
    AranyaTheme(darkTheme = false) {
        OfflineMapsScreen(
            mapRepository = mapRepository,
            onBackClick = {},
            onOpenExploreMap = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "PackDetail")
@Composable
fun PackDetailScreenPreview() {
    val packRepository = remember { MockTravelPackRepository() }
    AranyaTheme(darkTheme = false) {
        PackDetailScreen(
            packId = "himalayas",
            packRepository = packRepository,
            onBackClick = {},
            onAskAssistant = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Downloads")
@Composable
fun DownloadManagerScreenPreview() {
    val packRepository = remember { MockTravelPackRepository() }
    val modelRepository = remember { MockModelRepository() }
    val packs = remember { packRepository.travelPacks.value }
    val baseModels = remember { modelRepository.models.value }
    val sampleModels = remember(baseModels) {
        baseModels.mapIndexed { index, item ->
            if (index == 0) {
                item.copy(
                    status = ModelInstallState.DOWNLOADING,
                    downloadedBytes = 380L * 1024L * 1024L,
                    totalBytes = 585L * 1024L * 1024L
                )
            } else {
                item.copy(
                    status = ModelInstallState.PAUSED,
                    downloadedBytes = 640L * 1024L * 1024L,
                    totalBytes = 2500L * 1024L * 1024L
                )
            }
        }
    }
    AranyaTheme(darkTheme = false) {
        UnifiedDownloadManagerScreen(
            models = sampleModels,
            packs = packs,
            packProgress = mapOf("western_ghats" to 0.42f),
            failedPacks = emptyMap(),
            deviceFreeGb = 12.4f,
            selectedFilter = DownloadManagerFilter.ALL,
            onSelectFilter = {},
            onStartModel = {},
            onPauseModel = {},
            onCancelModel = {},
            onDeleteModel = {},
            onStartPack = {},
            onRemovePack = {},
            onBack = {}
        )
    }
}
