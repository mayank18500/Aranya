package com.example.aranya.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.aranya.data.repository.AssistantRepository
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
import com.example.aranya.ui.theme.AranyaBackground

sealed class Screen {
    data class Main(val tab: Int = 0) : Screen()
    data class PackDetail(val packId: String) : Screen()
    object OfflineReadiness : Screen()
    object Settings : Screen()
}

@Composable
fun AranyaApp(
    packRepository: TravelPackRepository,
    safetyRepository: SafetyRepository,
    assistantRepository: AssistantRepository,
    settingsRepository: SettingsRepository,
    modifier: Modifier = Modifier
) {
    var currentTab by remember { mutableIntStateOf(0) }
    val screenStack = remember { mutableStateListOf<Screen>(Screen.Main(0)) }

    val currentScreen = screenStack.lastOrNull() ?: Screen.Main(currentTab)

    // Handle back button press
    BackHandler(enabled = screenStack.size > 1 || currentTab != 0) {
        if (screenStack.size > 1) {
            screenStack.removeAt(screenStack.size - 1)
        } else if (currentTab != 0) {
            currentTab = 0
        }
    }

    val isMainScreen = currentScreen is Screen.Main

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(AranyaBackground),
        containerColor = AranyaBackground,
        bottomBar = {
            if (isMainScreen) {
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
        ) {
            when (currentScreen) {
                is Screen.Main -> {
                    when (currentTab) {
                        0 -> HomeScreen(
                            packRepository = packRepository,
                            onNavigateToReadiness = {
                                screenStack.add(Screen.OfflineReadiness)
                            },
                            onNavigateToPackDetail = { packId ->
                                screenStack.add(Screen.PackDetail(packId))
                            },
                            onNavigateToExplore = {
                                currentTab = 1
                            },
                            onNavigateToAssistant = {
                                currentTab = 2
                            },
                            onNavigateToSafety = {
                                currentTab = 3
                            },
                            onNavigateToSettings = {
                                screenStack.add(Screen.Settings)
                            }
                        )
                        1 -> ExploreScreen(
                            packRepository = packRepository,
                            onNavigateToPackDetail = { packId ->
                                screenStack.add(Screen.PackDetail(packId))
                            },
                            onNavigateToSettings = {
                                screenStack.add(Screen.Settings)
                            }
                        )
                        2 -> AssistantScreen(
                            assistantRepository = assistantRepository,
                            onNavigateToSettings = {
                                screenStack.add(Screen.Settings)
                            }
                        )
                        3 -> SafetyScreen(
                            safetyRepository = safetyRepository,
                            settingsRepository = settingsRepository,
                            onNavigateToSettings = {
                                screenStack.add(Screen.Settings)
                            }
                        )
                    }
                }
                is Screen.PackDetail -> {
                    PackDetailScreen(
                        packId = currentScreen.packId,
                        packRepository = packRepository,
                        onBackClick = {
                            if (screenStack.size > 1) screenStack.removeAt(screenStack.size - 1)
                        }
                    )
                }
                is Screen.OfflineReadiness -> {
                    OfflineReadinessScreen(
                        packRepository = packRepository,
                        onBackClick = {
                            if (screenStack.size > 1) screenStack.removeAt(screenStack.size - 1)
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
