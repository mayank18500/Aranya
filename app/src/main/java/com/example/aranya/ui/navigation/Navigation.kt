package com.example.aranya.ui.navigation

import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.example.aranya.data.repository.AssistantRepository
import com.example.aranya.data.repository.ModelRepository
import com.example.aranya.data.repository.SafetyRepository
import com.example.aranya.data.repository.SettingsRepository
import com.example.aranya.data.repository.TravelPackRepository
import com.example.aranya.ui.components.AranyaBottomBar
import com.example.aranya.ui.screens.AssistantScreen
import com.example.aranya.ui.screens.ExploreScreen
import com.example.aranya.ui.screens.HomeScreen
import com.example.aranya.ui.screens.OfflineReadinessScreen
import com.example.aranya.ui.screens.PackDetailScreen
import com.example.aranya.ui.screens.SafetyScreen
import com.example.aranya.ui.screens.SettingsScreen

sealed class Screen {
    data class Main(val tab: Int = 0) : Screen()
    data class PackDetail(val packId: String) : Screen()
    object OfflineReadiness : Screen()
    object Settings : Screen()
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
    modifier: Modifier = Modifier
) {
    var currentTab by remember { mutableIntStateOf(0) }
    val screenStack = remember { mutableStateListOf<Screen>(Screen.Main(0)) }

    // Cross-screen contextual state
    var exploreCategory by remember { mutableStateOf("All") }
    var exploreSearchQuery by remember { mutableStateOf("") }
    var assistantRegion by remember { mutableStateOf("Himalayas") }
    var assistantPendingPrompt by remember { mutableStateOf<String?>(null) }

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
    val showBottomBar = isMainScreen && !(currentTab == 2 && isImeVisible)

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
                                    currentTab = 2
                                },
                                onNavigateToSettings = {
                                    screenStack.add(Screen.Settings)
                                }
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
                            2 -> AssistantScreen(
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
                            3 -> SafetyScreen(
                                safetyRepository = safetyRepository,
                                settingsRepository = settingsRepository,
                                packRepository = packRepository,
                                onNavigateToReadiness = {
                                    screenStack.add(Screen.OfflineReadiness)
                                },
                                onNavigateToSettings = {
                                    screenStack.add(Screen.Settings)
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
                                currentTab = 2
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
                            }
                        )
                    }
                    is Screen.Settings -> {
                        SettingsScreen(
                            settingsRepository = settingsRepository,
                            onBackClick = {
                                if (screenStack.size > 1) screenStack.removeAt(screenStack.size - 1)
                            }
                        )
                    }
                }
            }
        }
    }
}
