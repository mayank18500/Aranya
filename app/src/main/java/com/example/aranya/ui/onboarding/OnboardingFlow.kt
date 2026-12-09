package com.example.aranya.ui.onboarding

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import com.example.aranya.data.model.OnboardingStep
import com.example.aranya.data.repository.AssistantRepository
import com.example.aranya.data.repository.AuthRepository
import com.example.aranya.data.repository.DeviceCompatibilityChecker
import com.example.aranya.data.repository.ModelRepository
import com.example.aranya.data.repository.OnboardingRepository
import com.example.aranya.data.repository.SettingsRepository
import com.example.aranya.data.repository.TravelPackRepository
import com.example.aranya.ui.theme.aranyaColors
import java.util.Locale

@Composable
fun OnboardingFlow(
    authRepository: AuthRepository,
    onboardingRepository: OnboardingRepository,
    settingsRepository: SettingsRepository,
    modelRepository: ModelRepository,
    travelPackRepository: TravelPackRepository,
    assistantRepository: AssistantRepository,
    deviceCompatibilityChecker: DeviceCompatibilityChecker,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val viewModel = remember(
        authRepository,
        onboardingRepository,
        settingsRepository,
        modelRepository,
        travelPackRepository,
        assistantRepository,
        deviceCompatibilityChecker
    ) {
        val owner = context as? ViewModelStoreOwner
        if (owner != null) {
            ViewModelProvider(
                owner,
                OnboardingViewModelFactory(
                    authRepository = authRepository,
                    onboardingRepository = onboardingRepository,
                    settingsRepository = settingsRepository,
                    modelRepository = modelRepository,
                    travelPackRepository = travelPackRepository,
                    assistantRepository = assistantRepository,
                    deviceCompatibilityChecker = deviceCompatibilityChecker
                )
            )[OnboardingViewModel::class.java]
        } else {
            OnboardingViewModel(
                authRepository = authRepository,
                onboardingRepository = onboardingRepository,
                settingsRepository = settingsRepository,
                modelRepository = modelRepository,
                travelPackRepository = travelPackRepository,
                assistantRepository = assistantRepository,
                deviceCompatibilityChecker = deviceCompatibilityChecker
            )
        }
    }

    val onboardingState by viewModel.onboardingState.collectAsState()
    val currentAccount by viewModel.currentAccount.collectAsState()
    val authForm by viewModel.authForm.collectAsState()
    val report by viewModel.compatibilityReport.collectAsState()
    val models by viewModel.models.collectAsState()
    val deviceFreeGb by viewModel.deviceFreeGb.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val preferencesDraft by viewModel.preferencesDraft.collectAsState()
    val packs by viewModel.travelPacks.collectAsState()
    val selectedPackIds by viewModel.selectedPackIds.collectAsState()
    val packProgress by viewModel.packDownloadProgress.collectAsState()
    val failedPacks by viewModel.failedPackDownloads.collectAsState()
    val downloadFilter by viewModel.downloadFilter.collectAsState()
    val wifiConfirmModel by viewModel.wifiConfirmModel.collectAsState()
    val storageWarning by viewModel.storageWarningMessage.collectAsState()

    var pendingDownloadModelId by remember { mutableStateOf<String?>(null) }
    var askedNotificationPermission by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        val pendingId = pendingDownloadModelId
        pendingDownloadModelId = null
        if (pendingId != null) {
            viewModel.startModelDownload(pendingId)
        }
    }

    fun triggerModelDownload(modelId: String) {
        val shouldAskNotification = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !askedNotificationPermission &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (shouldAskNotification) {
            askedNotificationPermission = true
            pendingDownloadModelId = modelId
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.startModelDownload(modelId)
        }
    }

    BackHandler(enabled = onboardingState.currentStep != OnboardingStep.AUTH) {
        viewModel.goBack()
    }

    AnimatedContent(
        targetState = onboardingState.currentStep,
        modifier = modifier.fillMaxSize(),
        transitionSpec = {
            if (targetState.ordinal >= initialState.ordinal) {
                (slideInHorizontally(tween(260)) { it / 8 } + fadeIn(tween(220)))
                    .togetherWith(fadeOut(tween(150)))
            } else {
                (slideInHorizontally(tween(240)) { -it / 8 } + fadeIn(tween(200)))
                    .togetherWith(slideOutHorizontally(tween(220)) { it / 8 } + fadeOut(tween(150)))
            }
        },
        label = "AranyaOnboardingStep"
    ) { step ->
        when (step) {
            OnboardingStep.AUTH -> OnboardingAuthScreen(
                formState = authForm,
                onModeChange = viewModel::setAuthMode,
                onDisplayNameChange = viewModel::onDisplayNameChange,
                onEmailChange = viewModel::onEmailChange,
                onPasswordChange = viewModel::onPasswordChange,
                onSubmit = viewModel::submitAuth,
                onContinueWithoutAccount = viewModel::continueAsGuest
            )
            OnboardingStep.WELCOME -> OnboardingWelcomeScreen(
                accountName = currentAccount?.displayName,
                onGetStarted = { viewModel.goToStep(OnboardingStep.LANGUAGE) },
                onBack = viewModel::goBack
            )
            OnboardingStep.LANGUAGE -> OnboardingLanguageScreen(
                selectedLanguage = onboardingState.selectedLanguage,
                onSelectLanguage = viewModel::selectLanguage,
                onContinue = { viewModel.goToStep(OnboardingStep.DEVICE_CHECK) },
                onBack = viewModel::goBack
            )
            OnboardingStep.DEVICE_CHECK -> OnboardingDeviceCheckScreen(
                report = report,
                onRefreshCheck = viewModel::refreshCompatibility,
                onContinueToModelSetup = { viewModel.goToStep(OnboardingStep.MODEL_SETUP) },
                onBack = viewModel::goBack
            )
            OnboardingStep.MODEL_SETUP -> OnboardingModelSetupScreen(
                report = report,
                models = models,
                selectedCategory = selectedCategory,
                onSelectCategory = viewModel::selectCategory,
                onDownloadModel = ::triggerModelDownload,
                onPauseModel = viewModel::pauseModelDownload,
                onCancelModel = viewModel::cancelModelDownload,
                onDeleteModel = viewModel::deleteModel,
                onContinue = { viewModel.goToStep(OnboardingStep.TRAVELLER_PREFERENCES) },
                onSkipLater = viewModel::deferModelSetupAndContinue,
                onOpenDownloadManager = { viewModel.goToStep(OnboardingStep.DOWNLOAD_MANAGER) },
                onBack = viewModel::goBack
            )
            OnboardingStep.TRAVELLER_PREFERENCES -> OnboardingTravellerPreferencesScreen(
                preferences = preferencesDraft,
                onSelectTravellerType = viewModel::setTravellerType,
                onToggleInterest = viewModel::toggleInterest,
                onSelectTravelStyle = viewModel::setTravelStyle,
                onSelectTravelPace = viewModel::setTravelPace,
                onContinue = viewModel::savePreferencesAndContinue,
                onSkip = viewModel::skipPreferencesAndContinue,
                onBack = viewModel::goBack
            )
            OnboardingStep.KNOWLEDGE_PACKS -> OnboardingKnowledgePacksScreen(
                packs = packs,
                selectedPackIds = selectedPackIds,
                onTogglePack = viewModel::togglePackSelection,
                onDownloadAndContinue = { viewModel.downloadSelectedPacksAndContinue(openDownloadManager = false) },
                onOpenDownloadManager = { viewModel.goToStep(OnboardingStep.DOWNLOAD_MANAGER) },
                onSkip = viewModel::skipPacksAndContinue,
                onBack = viewModel::goBack
            )
            OnboardingStep.DOWNLOAD_MANAGER -> UnifiedDownloadManagerScreen(
                models = models,
                packs = packs,
                packProgress = packProgress,
                failedPacks = failedPacks,
                deviceFreeGb = deviceFreeGb,
                selectedFilter = downloadFilter,
                onSelectFilter = viewModel::setDownloadFilter,
                onStartModel = ::triggerModelDownload,
                onPauseModel = viewModel::pauseModelDownload,
                onCancelModel = viewModel::cancelModelDownload,
                onDeleteModel = viewModel::deleteModel,
                onStartPack = viewModel::startPackDownload,
                onRemovePack = viewModel::removePack,
                onBack = viewModel::goBack,
                modifier = Modifier
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                primaryContinueLabel = "Continue to Summary",
                onPrimaryContinue = { viewModel.goToStep(OnboardingStep.COMPLETION) }
            )
            OnboardingStep.COMPLETION -> OnboardingCompletionScreen(
                selectedLanguage = onboardingState.selectedLanguage,
                models = models,
                selectedModelId = onboardingState.selectedModelId,
                packs = packs,
                packProgress = packProgress,
                preferences = onboardingState.travellerPreferences,
                onExploreAranya = viewModel::completeOnboarding,
                onOpenDownloadManager = { viewModel.goToStep(OnboardingStep.DOWNLOAD_MANAGER) },
                onBack = viewModel::goBack
            )
        }
    }

    wifiConfirmModel?.let { target ->
        val sizeLabel = if (target.spec.approxSizeMb >= 1024) {
            String.format(Locale.US, "%.1f GB", target.spec.approxSizeMb / 1024f)
        } else {
            "${target.spec.approxSizeMb} MB"
        }
        AlertDialog(
            onDismissRequest = viewModel::dismissWifiConfirm,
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
                TextButton(onClick = viewModel::confirmWifiDownload) {
                    Text(
                        text = "Download anyway",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissWifiConfirm) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    storageWarning?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::dismissStorageWarning,
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.aranyaColors.headingColor,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text(
                    text = "Not enough storage",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Text(message, style = MaterialTheme.typography.bodyMedium)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.dismissStorageWarning()
                        viewModel.goToStep(OnboardingStep.DOWNLOAD_MANAGER)
                    }
                ) {
                    Text("Manage downloads", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissStorageWarning) {
                    Text("Close", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }
}
