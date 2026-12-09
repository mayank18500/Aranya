package com.example.aranya.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aranya.data.model.DeviceCompatibilityReport
import com.example.aranya.data.model.ModelCategory
import com.example.aranya.data.model.OnboardingState
import com.example.aranya.data.model.OnboardingStep
import com.example.aranya.data.model.OnDeviceModelUiState
import com.example.aranya.data.model.TravelInterest
import com.example.aranya.data.model.TravelPack
import com.example.aranya.data.model.TravelPace
import com.example.aranya.data.model.TravelStyle
import com.example.aranya.data.model.TravellerPreferences
import com.example.aranya.data.model.TravellerType
import com.example.aranya.data.model.UserAccount
import com.example.aranya.data.repository.AssistantRepository
import com.example.aranya.data.repository.AuthRepository
import com.example.aranya.data.repository.DeviceCompatibilityChecker
import com.example.aranya.data.repository.DownloadTriggerResult
import com.example.aranya.data.repository.ModelRepository
import com.example.aranya.data.repository.OnboardingRepository
import com.example.aranya.data.repository.SettingsRepository
import com.example.aranya.data.repository.TravelPackRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthFormState(
    val isSignUpMode: Boolean = false,
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

enum class DownloadManagerFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    INSTALLED("Installed"),
    ATTENTION("Paused & Issues")
}

class OnboardingViewModel(
    private val authRepository: AuthRepository,
    private val onboardingRepository: OnboardingRepository,
    private val settingsRepository: SettingsRepository,
    private val modelRepository: ModelRepository,
    private val travelPackRepository: TravelPackRepository,
    private val assistantRepository: AssistantRepository,
    private val deviceCompatibilityChecker: DeviceCompatibilityChecker
) : ViewModel() {

    val onboardingState: StateFlow<OnboardingState> = onboardingRepository.state
    val currentAccount: StateFlow<UserAccount?> = authRepository.currentAccount
    val models: StateFlow<List<OnDeviceModelUiState>> = modelRepository.models
    val deviceFreeGb: StateFlow<Float> = modelRepository.deviceFreeGb
    val travelPacks: StateFlow<List<TravelPack>> = travelPackRepository.travelPacks
    val packDownloadProgress: StateFlow<Map<String, Float>> = travelPackRepository.downloadProgress
    val failedPackDownloads: StateFlow<Map<String, String>> = travelPackRepository.failedPackDownloads

    private val _compatibilityReport = MutableStateFlow(deviceCompatibilityChecker.inspectDevice())
    val compatibilityReport: StateFlow<DeviceCompatibilityReport> = _compatibilityReport.asStateFlow()

    private val _authForm = MutableStateFlow(AuthFormState())
    val authForm: StateFlow<AuthFormState> = _authForm.asStateFlow()

    private val _selectedCategory = MutableStateFlow(
        initialCategoryFromState(
            onboardingRepository.state.value,
            _compatibilityReport.value
        )
    )
    val selectedCategory: StateFlow<ModelCategory> = _selectedCategory.asStateFlow()

    private val _preferencesDraft = MutableStateFlow(onboardingRepository.state.value.travellerPreferences)
    val preferencesDraft: StateFlow<TravellerPreferences> = _preferencesDraft.asStateFlow()

    private val _selectedPackIds = MutableStateFlow(
        onboardingRepository.state.value.selectedPackIds.ifEmpty { setOf("himalayas") }
    )
    val selectedPackIds: StateFlow<Set<String>> = _selectedPackIds.asStateFlow()

    private val _wifiConfirmModel = MutableStateFlow<OnDeviceModelUiState?>(null)
    val wifiConfirmModel: StateFlow<OnDeviceModelUiState?> = _wifiConfirmModel.asStateFlow()

    private val _storageWarningMessage = MutableStateFlow<String?>(null)
    val storageWarningMessage: StateFlow<String?> = _storageWarningMessage.asStateFlow()

    private val _downloadFilter = MutableStateFlow(DownloadManagerFilter.ALL)
    val downloadFilter: StateFlow<DownloadManagerFilter> = _downloadFilter.asStateFlow()

    private var returnFromDownloadManagerStep: OnboardingStep = OnboardingStep.KNOWLEDGE_PACKS

    init {
        viewModelScope.launch {
            authRepository.currentAccount.collect { account ->
                onboardingRepository.setAccountScope(account?.id)
                val nextState = onboardingRepository.state.value
                _preferencesDraft.value = nextState.travellerPreferences
                _selectedPackIds.value = nextState.selectedPackIds.ifEmpty { setOf("himalayas") }
                _selectedCategory.value = initialCategoryFromState(nextState, _compatibilityReport.value)
                if (account != null && !nextState.isCompleted && nextState.currentStep == OnboardingStep.AUTH) {
                    onboardingRepository.setStep(OnboardingStep.WELCOME)
                }
            }
        }
    }

    fun setAuthMode(signUp: Boolean) {
        _authForm.update { it.copy(isSignUpMode = signUp, errorMessage = null) }
    }

    fun onDisplayNameChange(value: String) {
        _authForm.update { it.copy(displayName = value, errorMessage = null) }
    }

    fun onEmailChange(value: String) {
        _authForm.update { it.copy(email = value, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _authForm.update { it.copy(password = value, errorMessage = null) }
    }

    fun submitAuth() {
        val form = _authForm.value
        if (form.isLoading) return
        viewModelScope.launch {
            _authForm.update { it.copy(isLoading = true, errorMessage = null) }
            val result = if (form.isSignUpMode) {
                authRepository.signUp(form.displayName, form.email, form.password)
            } else {
                authRepository.signIn(form.email, form.password)
            }
            result.fold(
                onSuccess = { account ->
                    onboardingRepository.setAccountScope(account.id)
                    _authForm.update { it.copy(isLoading = false, password = "", errorMessage = null) }
                    if (!onboardingRepository.state.value.isCompleted) {
                        onboardingRepository.setStep(OnboardingStep.WELCOME)
                    }
                },
                onFailure = { error ->
                    _authForm.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Unable to continue. Please check your details."
                        )
                    }
                }
            )
        }
    }

    fun continueAsGuest() {
        val account = authRepository.continueOfflineGuest()
        onboardingRepository.setAccountScope(account.id)
        if (!onboardingRepository.state.value.isCompleted) {
            onboardingRepository.setStep(OnboardingStep.WELCOME)
        }
    }

    fun goToStep(step: OnboardingStep) {
        if (step == OnboardingStep.DOWNLOAD_MANAGER &&
            onboardingState.value.currentStep != OnboardingStep.DOWNLOAD_MANAGER
        ) {
            returnFromDownloadManagerStep = onboardingState.value.currentStep
        }
        onboardingRepository.setStep(step)
    }

    fun goBack() {
        val current = onboardingState.value.currentStep
        val previous = when (current) {
            OnboardingStep.AUTH -> null
            OnboardingStep.WELCOME -> OnboardingStep.AUTH
            OnboardingStep.LANGUAGE -> OnboardingStep.WELCOME
            OnboardingStep.DEVICE_CHECK -> OnboardingStep.LANGUAGE
            OnboardingStep.MODEL_SETUP -> OnboardingStep.DEVICE_CHECK
            OnboardingStep.TRAVELLER_PREFERENCES -> OnboardingStep.MODEL_SETUP
            OnboardingStep.KNOWLEDGE_PACKS -> OnboardingStep.TRAVELLER_PREFERENCES
            OnboardingStep.DOWNLOAD_MANAGER -> returnFromDownloadManagerStep
            OnboardingStep.COMPLETION -> OnboardingStep.KNOWLEDGE_PACKS
        }
        if (previous != null) {
            onboardingRepository.setStep(previous)
        }
    }

    fun selectLanguage(languageEnglishName: String) {
        onboardingRepository.setLanguage(languageEnglishName)
        settingsRepository.setLanguage(languageEnglishName)
        if (assistantRepository.conversation.value.isEmpty()) {
            assistantRepository.clearChat()
        }
    }

    fun refreshCompatibility() {
        val report = deviceCompatibilityChecker.inspectDevice()
        _compatibilityReport.value = report
        if (onboardingState.value.selectedModelId == null) {
            _selectedCategory.value = report.recommendedCategory
            report.recommendedModelId?.let { onboardingRepository.setSelectedModel(it, skipped = false) }
        }
    }

    fun selectCategory(category: ModelCategory) {
        _selectedCategory.value = category
        val assessment = _compatibilityReport.value.assessments.firstOrNull { it.category == category }
        assessment?.spec?.id?.let { modelId ->
            onboardingRepository.setSelectedModel(modelId, skipped = false)
        }
    }

    fun startModelDownload(modelId: String, bypassWifiCheck: Boolean = false) {
        onboardingRepository.setSelectedModel(modelId, skipped = false)
        when (modelRepository.startDownload(modelId, bypassWifiCheck = bypassWifiCheck)) {
            DownloadTriggerResult.STARTED -> Unit
            DownloadTriggerResult.NEEDS_WIFI_CONFIRMATION -> {
                _wifiConfirmModel.value = models.value.firstOrNull { it.spec.id == modelId }
            }
            DownloadTriggerResult.INSUFFICIENT_STORAGE -> {
                val model = models.value.firstOrNull { it.spec.id == modelId }
                _storageWarningMessage.value =
                    "Not enough free device storage to download ${model?.spec?.title ?: "this model"}."
            }
            DownloadTriggerResult.ALREADY_DOWNLOADING -> Unit
        }
    }

    fun pauseModelDownload(modelId: String) {
        modelRepository.pauseDownload(modelId)
    }

    fun cancelModelDownload(modelId: String) {
        modelRepository.cancelDownload(modelId)
    }

    fun deleteModel(modelId: String) {
        viewModelScope.launch {
            modelRepository.deleteModel(modelId)
        }
    }

    fun confirmWifiDownload() {
        val target = _wifiConfirmModel.value ?: return
        _wifiConfirmModel.value = null
        startModelDownload(target.spec.id, bypassWifiCheck = true)
    }

    fun dismissWifiConfirm() {
        _wifiConfirmModel.value = null
    }

    fun dismissStorageWarning() {
        _storageWarningMessage.value = null
    }

    fun deferModelSetupAndContinue() {
        val selectedId = _compatibilityReport.value.assessments
            .firstOrNull { it.category == _selectedCategory.value }
            ?.spec?.id
        val anyReadyOrActive = models.value.any {
            it.status == com.example.aranya.data.model.ModelInstallState.INSTALLED ||
                it.status.isActiveTransfer
        }
        onboardingRepository.setSelectedModel(selectedId, skipped = !anyReadyOrActive)
        onboardingRepository.setStep(OnboardingStep.TRAVELLER_PREFERENCES)
    }

    fun setTravellerType(type: TravellerType) {
        _preferencesDraft.update { current ->
            current.copy(travellerType = if (current.travellerType == type) null else type)
        }
    }

    fun toggleInterest(interest: TravelInterest) {
        _preferencesDraft.update { current ->
            val next = if (interest in current.interests) {
                current.interests - interest
            } else {
                current.interests + interest
            }
            current.copy(interests = next)
        }
    }

    fun setTravelStyle(style: TravelStyle) {
        _preferencesDraft.update { current ->
            current.copy(travelStyle = if (current.travelStyle == style) null else style)
        }
    }

    fun setTravelPace(pace: TravelPace) {
        _preferencesDraft.update { current ->
            current.copy(travelPace = if (current.travelPace == pace) null else pace)
        }
    }

    fun savePreferencesAndContinue() {
        onboardingRepository.saveTravellerPreferences(_preferencesDraft.value)
        if (assistantRepository.conversation.value.isEmpty()) {
            assistantRepository.clearChat()
        }
        onboardingRepository.setStep(OnboardingStep.KNOWLEDGE_PACKS)
    }

    fun skipPreferencesAndContinue() {
        onboardingRepository.skipTravellerPreferences()
        onboardingRepository.setStep(OnboardingStep.KNOWLEDGE_PACKS)
    }

    fun togglePackSelection(packId: String) {
        _selectedPackIds.update { current ->
            if (packId in current) current - packId else current + packId
        }
    }

    fun downloadSelectedPacksAndContinue(openDownloadManager: Boolean = false) {
        val selected = _selectedPackIds.value
        onboardingRepository.setPackSelection(selected, skipped = selected.isEmpty())
        val alreadyDownloadedIds = travelPacks.value.filter { it.isDownloaded }.map { it.id }.toSet()
        val toDownload = selected - alreadyDownloadedIds
        toDownload.forEach { packId ->
            viewModelScope.launch {
                travelPackRepository.downloadPack(packId)
            }
        }
        if (openDownloadManager) {
            returnFromDownloadManagerStep = OnboardingStep.KNOWLEDGE_PACKS
            onboardingRepository.setStep(OnboardingStep.DOWNLOAD_MANAGER)
        } else {
            onboardingRepository.setStep(OnboardingStep.COMPLETION)
        }
    }

    fun skipPacksAndContinue() {
        onboardingRepository.setPackSelection(emptySet(), skipped = true)
        onboardingRepository.setStep(OnboardingStep.COMPLETION)
    }

    fun startPackDownload(packId: String) {
        viewModelScope.launch {
            travelPackRepository.downloadPack(packId)
        }
    }

    fun removePack(packId: String) {
        viewModelScope.launch {
            travelPackRepository.removePack(packId)
        }
    }

    fun setDownloadFilter(filter: DownloadManagerFilter) {
        _downloadFilter.value = filter
    }

    fun completeOnboarding() {
        onboardingRepository.completeOnboarding()
    }

    private companion object {
        fun initialCategoryFromState(
            state: OnboardingState,
            report: DeviceCompatibilityReport
        ): ModelCategory {
            val savedModelId = state.selectedModelId ?: return report.recommendedCategory
            return report.assessments.firstOrNull { it.spec?.id == savedModelId }?.category
                ?: report.recommendedCategory
        }
    }
}

class OnboardingViewModelFactory(
    private val authRepository: AuthRepository,
    private val onboardingRepository: OnboardingRepository,
    private val settingsRepository: SettingsRepository,
    private val modelRepository: ModelRepository,
    private val travelPackRepository: TravelPackRepository,
    private val assistantRepository: AssistantRepository,
    private val deviceCompatibilityChecker: DeviceCompatibilityChecker
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return OnboardingViewModel(
            authRepository = authRepository,
            onboardingRepository = onboardingRepository,
            settingsRepository = settingsRepository,
            modelRepository = modelRepository,
            travelPackRepository = travelPackRepository,
            assistantRepository = assistantRepository,
            deviceCompatibilityChecker = deviceCompatibilityChecker
        ) as T
    }
}
