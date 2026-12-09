package com.example.aranya.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.aranya.data.model.OnboardingState
import com.example.aranya.data.model.OnboardingStep
import com.example.aranya.data.model.TravelInterest
import com.example.aranya.data.model.TravelPace
import com.example.aranya.data.model.TravelStyle
import com.example.aranya.data.model.TravellerPreferences
import com.example.aranya.data.model.TravellerType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

interface OnboardingRepository {
    val state: StateFlow<OnboardingState>
    fun setAccountScope(accountId: String?)
    fun setStep(step: OnboardingStep)
    fun setLanguage(language: String)
    fun setSelectedModel(modelId: String?, skipped: Boolean = false)
    fun saveTravellerPreferences(preferences: TravellerPreferences)
    fun skipTravellerPreferences()
    fun setPackSelection(packIds: Set<String>, skipped: Boolean = false)
    fun completeOnboarding()
    fun resetOnboarding(startAt: OnboardingStep = OnboardingStep.WELCOME)
}

class LocalOnboardingRepository(context: Context? = null) : OnboardingRepository {

    private val prefs: SharedPreferences? =
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private var activeAccountId: String = DEFAULT_SCOPE

    private val _state = MutableStateFlow(loadState(DEFAULT_SCOPE))
    override val state: StateFlow<OnboardingState> = _state.asStateFlow()

    override fun setAccountScope(accountId: String?) {
        val nextScope = accountId?.takeIf { it.isNotBlank() } ?: DEFAULT_SCOPE
        if (nextScope == activeAccountId) return
        activeAccountId = nextScope
        _state.value = loadState(nextScope)
    }

    override fun setStep(step: OnboardingStep) {
        updateAndPersist { it.copy(currentStep = step) }
    }

    override fun setLanguage(language: String) {
        updateAndPersist { it.copy(selectedLanguage = language) }
    }

    override fun setSelectedModel(modelId: String?, skipped: Boolean) {
        updateAndPersist {
            it.copy(
                selectedModelId = modelId,
                skippedModelSetup = skipped
            )
        }
    }

    override fun saveTravellerPreferences(preferences: TravellerPreferences) {
        updateAndPersist {
            it.copy(travellerPreferences = preferences.copy(skipped = false))
        }
    }

    override fun skipTravellerPreferences() {
        updateAndPersist {
            it.copy(travellerPreferences = it.travellerPreferences.copy(skipped = true))
        }
    }

    override fun setPackSelection(packIds: Set<String>, skipped: Boolean) {
        updateAndPersist {
            it.copy(selectedPackIds = packIds, skippedPacks = skipped)
        }
    }

    override fun completeOnboarding() {
        updateAndPersist {
            it.copy(isCompleted = true, currentStep = OnboardingStep.COMPLETION)
        }
    }

    override fun resetOnboarding(startAt: OnboardingStep) {
        updateAndPersist {
            it.copy(isCompleted = false, currentStep = startAt)
        }
    }

    private fun updateAndPersist(transform: (OnboardingState) -> OnboardingState) {
        _state.update { current ->
            val next = transform(current)
            saveState(activeAccountId, next)
            next
        }
    }

    private fun loadState(scope: String): OnboardingState {
        val p = prefs ?: return OnboardingState()
        val prefix = scopePrefix(scope)
        val stepName = p.getString("${prefix}step", OnboardingStep.AUTH.name)
        val step = runCatching { OnboardingStep.valueOf(stepName ?: OnboardingStep.AUTH.name) }
            .getOrDefault(OnboardingStep.AUTH)

        val travellerType = p.getString("${prefix}traveller_type", null)
            ?.let { name -> runCatching { TravellerType.valueOf(name) }.getOrNull() }
        val interests = p.getStringSet("${prefix}interests", emptySet())
            .orEmpty()
            .mapNotNull { name -> runCatching { TravelInterest.valueOf(name) }.getOrNull() }
            .toSet()
        val travelStyle = p.getString("${prefix}travel_style", null)
            ?.let { name -> runCatching { TravelStyle.valueOf(name) }.getOrNull() }
        val travelPace = p.getString("${prefix}travel_pace", null)
            ?.let { name -> runCatching { TravelPace.valueOf(name) }.getOrNull() }
        val prefSkipped = p.getBoolean("${prefix}pref_skipped", false)

        return OnboardingState(
            isCompleted = p.getBoolean("${prefix}completed", false),
            currentStep = step,
            selectedLanguage = p.getString("${prefix}language", "English") ?: "English",
            selectedModelId = p.getString("${prefix}model_id", null),
            skippedModelSetup = p.getBoolean("${prefix}skipped_model", false),
            travellerPreferences = TravellerPreferences(
                travellerType = travellerType,
                interests = interests,
                travelStyle = travelStyle,
                travelPace = travelPace,
                skipped = prefSkipped
            ),
            selectedPackIds = p.getStringSet("${prefix}selected_packs", emptySet()).orEmpty(),
            skippedPacks = p.getBoolean("${prefix}skipped_packs", false)
        )
    }

    private fun saveState(scope: String, state: OnboardingState) {
        val p = prefs ?: return
        val prefix = scopePrefix(scope)
        p.edit {
            putBoolean("${prefix}completed", state.isCompleted)
            putString("${prefix}step", state.currentStep.name)
            putString("${prefix}language", state.selectedLanguage)
            if (state.selectedModelId != null) {
                putString("${prefix}model_id", state.selectedModelId)
            } else {
                remove("${prefix}model_id")
            }
            putBoolean("${prefix}skipped_model", state.skippedModelSetup)

            val tp = state.travellerPreferences
            if (tp.travellerType != null) {
                putString("${prefix}traveller_type", tp.travellerType.name)
            } else {
                remove("${prefix}traveller_type")
            }
            putStringSet("${prefix}interests", tp.interests.map { it.name }.toSet())
            if (tp.travelStyle != null) {
                putString("${prefix}travel_style", tp.travelStyle.name)
            } else {
                remove("${prefix}travel_style")
            }
            if (tp.travelPace != null) {
                putString("${prefix}travel_pace", tp.travelPace.name)
            } else {
                remove("${prefix}travel_pace")
            }
            putBoolean("${prefix}pref_skipped", tp.skipped)
            putStringSet("${prefix}selected_packs", state.selectedPackIds)
            putBoolean("${prefix}skipped_packs", state.skippedPacks)
        }
    }

    private fun scopePrefix(scope: String): String = if (scope == DEFAULT_SCOPE) "" else "${scope}_"

    private companion object {
        const val PREFS_NAME = "aranya_onboarding"
        const val DEFAULT_SCOPE = "default"
    }
}
