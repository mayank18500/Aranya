package com.example.aranya.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import com.example.aranya.data.maps.LocationRepository
import com.example.aranya.data.maps.MapRepository
import com.example.aranya.data.maps.PreviewLocationRepository
import com.example.aranya.data.maps.PreviewMapRepository
import com.example.aranya.data.model.OnDeviceModelUiState
import com.example.aranya.data.model.OnboardingStep
import com.example.aranya.data.repository.AssistantRepository
import com.example.aranya.data.repository.AuthRepository
import com.example.aranya.data.repository.DeviceCompatibilityChecker
import com.example.aranya.data.repository.DownloadTriggerResult
import com.example.aranya.data.repository.LocalAuthRepository
import com.example.aranya.data.repository.LocalOnboardingRepository
import com.example.aranya.data.repository.ModelRepository
import com.example.aranya.data.repository.OnboardingRepository
import com.example.aranya.data.repository.SafetyRepository
import com.example.aranya.data.repository.SettingsRepository
import com.example.aranya.data.repository.TravelPackRepository
import com.example.aranya.ui.components.AranyaBottomBar
import com.example.aranya.ui.maps.ExploreMapScreen
import com.example.aranya.ui.maps.OfflineMapsScreen
import com.example.aranya.ui.onboarding.DownloadManagerFilter
import com.example.aranya.ui.onboarding.OnboardingFlow
import com.example.aranya.ui.onboarding.OnboardingTravellerPreferencesScreen
import com.example.aranya.ui.onboarding.UnifiedDownloadManagerScreen
import com.example.aranya.ui.screens.AssistantScreen
import com.example.aranya.ui.screens.ExploreScreen
import com.example.aranya.ui.screens.HomeScreen
import com.example.aranya.ui.screens.OfflineReadinessScreen
import com.example.aranya.ui.screens.PackDetailScreen
import com.example.aranya.ui.screens.SafetyScreen
import com.example.aranya.ui.screens.SettingsScreen
import com.example.aranya.ui.theme.aranyaColors
import kotlinx.coroutines.launch
import java.util.Locale

sealed class Screen {
    data class Main(val tab: Int = 0) : Screen()
    data class PackDetail(val packId: String) : Screen()
    object OfflineReadiness : Screen()
    object OfflineMaps : Screen()
    object Settings : Screen()
    object DownloadManager : Screen()
    object TravellerPreferences : Screen()
}

private data class NavDestination(
    val screen: Screen,
    val tab: Int
)

@Composable
fun AranyaApp(
    packRepository: TravelPackRepository,
    safetyRepository: SafetyRepository,
    assistantRepository: AssistantRepository,
    settingsRepository: SettingsRepository,
    modelRepository: ModelRepository,
    modifier: Modifier = Modifier,
    locationRepository: LocationRepository = remember { PreviewLocationRepository() },
    mapRepository: MapRepository = remember { PreviewMapRepository() },
    authRepository: AuthRepository = remember { LocalAuthRepository() },
    onboardingRepository: OnboardingRepository = remember {
        LocalOnboardingRepository().apply { completeOnboarding() }
    },
    deviceCompatibilityChecker: DeviceCompatibilityChecker = remember { DeviceCompatibilityChecker() }
) {
    val currentAccount by authRepository.currentAccount.collectAsState()
    val onboardingState by onboardingRepository.state.collectAsState()

    LaunchedEffect(currentAccount?.id) {
        onboardingRepository.setAccountScope(currentAccount?.id)
    }

    if (!onboardingState.isCompleted) {
        OnboardingFlow(
            authRepository = authRepository,
            onboardingRepository = onboardingRepository,
            settingsRepository = settingsRepository,
            modelRepository = modelRepository,
            travelPackRepository = packRepository,
            assistantRepository = assistantRepository,
            deviceCompatibilityChecker = deviceCompatibilityChecker,
            modifier = modifier
        )
        return
    }

    var currentTab by remember { mutableIntStateOf(0) }
    val screenStack = remember { mutableStateListOf<Screen>(Screen.Main(0)) }

    // Cross-screen contextual state
    var exploreCategory by remember { mutableStateOf("All") }
    var exploreSearchQuery by remember { mutableStateOf("") }
    var assistantRegion by remember { mutableStateOf("Himalayas") }
    var assistantPendingPrompt by remember { mutableStateOf<String?>(null) }
    var openAreaSelectorOnMap by remember { mutableStateOf(false) }

    val currentScreen = screenStack.lastOrNull() ?: Screen.Main(currentTab)

    BackHandler(enabled = screenStack.size > 1 || currentTab != 0) {
        if (screenStack.size > 1) {
            screenStack.removeAt(screenStack.size - 1)
        } else if (currentTab != 0) {
            currentTab = 0
        }
    }

    val isMainScreen = currentScreen is Screen.Main
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val showBottomBar = isMainScreen && !(currentTab == 3 && isImeVisible)

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically(tween(200)) { it } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(160)) { it } + fadeOut(tween(140))
            ) {
                AranyaBottomBar(
                    currentTab = currentTab,
                    onTabSelected = { tabIndex ->
                        currentTab = tabIndex
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            val destination = NavDestination(
                screen = currentScreen,
                tab = if (currentScreen is Screen.Main) currentTab else -1
            )

            AnimatedContent(
                targetState = destination,
                transitionSpec = {
                    val enteringDetail =
                        targetState.screen !is Screen.Main && initialState.screen is Screen.Main
                    val leavingDetail =
                        targetState.screen is Screen.Main && initialState.screen !is Screen.Main
                    when {
                        enteringDetail -> {
                            (slideInHorizontally(tween(240)) { it / 6 } + fadeIn(tween(220)))
                                .togetherWith(fadeOut(tween(160)))
                        }
                        leavingDetail -> {
                            fadeIn(tween(200))
                                .togetherWith(
                                    slideOutHorizontally(tween(220)) { it / 6 } + fadeOut(tween(180))
                                )
                        }
                        else -> {
                            fadeIn(tween(180)).togetherWith(fadeOut(tween(140)))
                        }
                    }
                },
                label = "AranyaScreenTransition"
            ) { dest ->
                when (val screen = dest.screen) {
                    is Screen.Main -> {
                        when (dest.tab) {
                            0 -> HomeScreen(
                                packRepository = packRepository,
                                onNavigateToReadiness = {
                                    screenStack.add(Screen.OfflineReadiness)
                                },
                                onNavigateToPackDetail = { packId ->
                                    screenStack.add(Screen.PackDetail(packId))
                                },
                                onNavigateToExplore = { category, query ->
                                    exploreCategory = category
                                    exploreSearchQuery = query
                                    currentTab = 1
                                },
                                onNavigateToAssistant = { region, prompt ->
                                    if (region != null) {
                                        assistantRegion = region
                                    }
                                    if (prompt != null) {
                                        assistantPendingPrompt = prompt
                                    }
                                    currentTab = 3
                                },
                                onNavigateToSettings = {
                                    screenStack.add(Screen.Settings)
                                },
                                accountName = currentAccount?.displayName
                            )
                            1 -> ExploreScreen(
                                packRepository = packRepository,
                                selectedCategory = exploreCategory,
                                onCategoryChange = { exploreCategory = it },
                                searchQuery = exploreSearchQuery,
                                onSearchQueryChange = { exploreSearchQuery = it },
                                onNavigateToPackDetail = { packId ->
                                    screenStack.add(Screen.PackDetail(packId))
                                },
                                onNavigateToReadiness = {
                                    screenStack.add(Screen.OfflineReadiness)
                                },
                                onNavigateToSettings = {
                                    screenStack.add(Screen.Settings)
                                }
                            )
                            2 -> ExploreMapScreen(
                                mapRepository = mapRepository,
                                locationRepository = locationRepository,
                                onNavigateToOfflineMaps = {
                                    screenStack.add(Screen.OfflineMaps)
                                },
                                onNavigateToSettings = {
                                    screenStack.add(Screen.Settings)
                                },
                                openAreaSelectorInitially = openAreaSelectorOnMap,
                                onConsumedInitialAreaSelector = { openAreaSelectorOnMap = false }
                            )
                            3 -> AssistantScreen(
                                assistantRepository = assistantRepository,
                                onNavigateToSettings = {
                                    screenStack.add(Screen.Settings)
                                },
                                modelRepository = modelRepository,
                                onNavigateToOfflineModels = {
                                    screenStack.add(Screen.OfflineReadiness)
                                },
                                initialRegion = assistantRegion,
                                pendingPrompt = assistantPendingPrompt,
                                onConsumePendingPrompt = { assistantPendingPrompt = null }
                            )
                            4 -> SafetyScreen(
                                safetyRepository = safetyRepository,
                                settingsRepository = settingsRepository,
                                packRepository = packRepository,
                                onNavigateToReadiness = {
                                    screenStack.add(Screen.OfflineReadiness)
                                },
                                onNavigateToSettings = {
                                    screenStack.add(Screen.Settings)
                                },
                                locationRepository = locationRepository,
                                mapRepository = mapRepository,
                                onOpenOfflineMaps = {
                                    screenStack.add(Screen.OfflineMaps)
                                }
                            )
                        }
                    }
                    is Screen.PackDetail -> {
                        PackDetailScreen(
                            packId = screen.packId,
                            packRepository = packRepository,
                            onBackClick = {
                                if (screenStack.size > 1) screenStack.removeAt(screenStack.size - 1)
                            },
                            onAskAssistant = { regionName ->
                                assistantRegion = regionName
                                while (screenStack.size > 1) {
                                    screenStack.removeAt(screenStack.size - 1)
                                }
                                currentTab = 3
                            }
                        )
                    }
                    is Screen.OfflineReadiness -> {
                        OfflineReadinessScreen(
                            packRepository = packRepository,
                            modelRepository = modelRepository,
                            onBackClick = {
                                if (screenStack.size > 1) screenStack.removeAt(screenStack.size - 1)
                            },
                            onOpenPackDetail = { packId ->
                                screenStack.add(Screen.PackDetail(packId))
                            },
                            onOpenDownloadManager = {
                                screenStack.add(Screen.DownloadManager)
                            },
                            onOpenOfflineMaps = {
                                screenStack.add(Screen.OfflineMaps)
                            }
                        )
                    }
                    is Screen.OfflineMaps -> {
                        OfflineMapsScreen(
                            mapRepository = mapRepository,
                            onBackClick = {
                                if (screenStack.size > 1) screenStack.removeAt(screenStack.size - 1)
                            },
                            onOpenExploreMap = {
                                while (screenStack.size > 1) {
                                    screenStack.removeAt(screenStack.size - 1)
                                }
                                currentTab = 2
                            },
                            onSelectCustomArea = {
                                openAreaSelectorOnMap = true
                                while (screenStack.size > 1) {
                                    screenStack.removeAt(screenStack.size - 1)
                                }
                                currentTab = 2
                            }
                        )
                    }
                    is Screen.Settings -> {
                        SettingsScreen(
                            settingsRepository = settingsRepository,
                            onBackClick = {
                                if (screenStack.size > 1) screenStack.removeAt(screenStack.size - 1)
                            },
                            authRepository = authRepository,
                            onboardingRepository = onboardingRepository,
                            onOpenDownloadManager = {
                                screenStack.add(Screen.DownloadManager)
                            },
                            onOpenOfflineMaps = {
                                screenStack.add(Screen.OfflineMaps)
                            },
                            onEditTravellerPreferences = {
                                screenStack.add(Screen.TravellerPreferences)
                            },
                            onRerunOnboarding = {
                                while (screenStack.size > 1) {
                                    screenStack.removeAt(screenStack.size - 1)
                                }
                                onboardingRepository.resetOnboarding(OnboardingStep.WELCOME)
                            },
                            onSignOutOrSwitchAccount = {
                                while (screenStack.size > 1) {
                                    screenStack.removeAt(screenStack.size - 1)
                                }
                                authRepository.signOut()
                                onboardingRepository.setAccountScope(null)
                                onboardingRepository.resetOnboarding(OnboardingStep.AUTH)
                            }
                        )
                    }
                    is Screen.DownloadManager -> {
                        DownloadManagerRoute(
                            modelRepository = modelRepository,
                            packRepository = packRepository,
                            onBack = {
                                if (screenStack.size > 1) screenStack.removeAt(screenStack.size - 1)
                            }
                        )
                    }
                    is Screen.TravellerPreferences -> {
                        var draft by remember(onboardingState.travellerPreferences) {
                            mutableStateOf(onboardingState.travellerPreferences)
                        }
                        OnboardingTravellerPreferencesScreen(
                            preferences = draft,
                            onSelectTravellerType = { type ->
                                draft = draft.copy(
                                    travellerType = if (draft.travellerType == type) null else type
                                )
                            },
                            onToggleInterest = { interest ->
                                val next = if (interest in draft.interests) {
                                    draft.interests - interest
                                } else {
                                    draft.interests + interest
                                }
                                draft = draft.copy(interests = next)
                            },
                            onSelectTravelStyle = { style ->
                                draft = draft.copy(
                                    travelStyle = if (draft.travelStyle == style) null else style
                                )
                            },
                            onSelectTravelPace = { pace ->
                                draft = draft.copy(
                                    travelPace = if (draft.travelPace == pace) null else pace
                                )
                            },
                            onContinue = {
                                onboardingRepository.saveTravellerPreferences(draft)
                                if (assistantRepository.conversation.value.isEmpty()) {
                                    assistantRepository.clearChat()
                                }
                                if (screenStack.size > 1) screenStack.removeAt(screenStack.size - 1)
                            },
                            onSkip = {
                                if (screenStack.size > 1) screenStack.removeAt(screenStack.size - 1)
                            },
                            onBack = {
                                if (screenStack.size > 1) screenStack.removeAt(screenStack.size - 1)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadManagerRoute(
    modelRepository: ModelRepository,
    packRepository: TravelPackRepository,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val models by modelRepository.models.collectAsState()
    val deviceFreeGb by modelRepository.deviceFreeGb.collectAsState()
    val packs by packRepository.travelPacks.collectAsState()
    val packProgress by packRepository.downloadProgress.collectAsState()
    val failedPacks by packRepository.failedPackDownloads.collectAsState()

    var filter by remember { mutableStateOf(DownloadManagerFilter.ALL) }
    var wifiConfirmModel by remember { mutableStateOf<OnDeviceModelUiState?>(null) }
    var pendingModelId by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var askedNotification by remember { mutableStateOf(false) }

    fun startNow(modelId: String, bypassWifi: Boolean) {
        when (modelRepository.startDownload(modelId, bypassWifiCheck = bypassWifi)) {
            DownloadTriggerResult.STARTED -> Unit
            DownloadTriggerResult.NEEDS_WIFI_CONFIRMATION -> {
                wifiConfirmModel = models.firstOrNull { it.spec.id == modelId }
            }
            DownloadTriggerResult.INSUFFICIENT_STORAGE -> {
                Toast.makeText(
                    context,
                    "Not enough free storage on this device.",
                    Toast.LENGTH_LONG
                ).show()
            }
            DownloadTriggerResult.ALREADY_DOWNLOADING -> Unit
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        val pending = pendingModelId
        pendingModelId = null
        if (pending != null) {
            startNow(pending.first, pending.second)
        }
    }

    fun triggerModelDownload(modelId: String, bypassWifi: Boolean = false) {
        val shouldAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !askedNotification &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (shouldAsk) {
            askedNotification = true
            pendingModelId = modelId to bypassWifi
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startNow(modelId, bypassWifi)
        }
    }

    UnifiedDownloadManagerScreen(
        models = models,
        packs = packs,
        packProgress = packProgress,
        failedPacks = failedPacks,
        deviceFreeGb = deviceFreeGb,
        selectedFilter = filter,
        onSelectFilter = { filter = it },
        onStartModel = { triggerModelDownload(it, bypassWifi = false) },
        onPauseModel = { modelRepository.pauseDownload(it) },
        onCancelModel = { modelRepository.cancelDownload(it) },
        onDeleteModel = { id -> scope.launch { modelRepository.deleteModel(id) } },
        onStartPack = { id -> scope.launch { packRepository.downloadPack(id) } },
        onRemovePack = { id -> scope.launch { packRepository.removePack(id) } },
        onBack = onBack
    )

    wifiConfirmModel?.let { target ->
        val sizeLabel = if (target.spec.approxSizeMb >= 1024) {
            String.format(Locale.US, "%.1f GB", target.spec.approxSizeMb / 1024f)
        } else {
            "${target.spec.approxSizeMb} MB"
        }
        AlertDialog(
            onDismissRequest = { wifiConfirmModel = null },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.aranyaColors.headingColor,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text(
                    text = "Download on mobile data?",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Text(
                    text = "Wi-Fi-only downloads are enabled in Settings. ${target.spec.title} is about $sizeLabel.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        wifiConfirmModel = null
                        triggerModelDownload(target.spec.id, bypassWifi = true)
                    }
                ) {
                    Text(
                        text = "Download anyway",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { wifiConfirmModel = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }
}
