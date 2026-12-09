package com.example.aranya

import com.example.aranya.data.model.ModelCategory
import com.example.aranya.data.model.ModelInstallState
import com.example.aranya.data.model.OnboardingStep
import com.example.aranya.data.model.TravelInterest
import com.example.aranya.data.model.TravelPace
import com.example.aranya.data.model.TravelStyle
import com.example.aranya.data.model.TravellerPreferences
import com.example.aranya.data.model.TravellerType
import com.example.aranya.data.repository.AranyaModelCatalog
import com.example.aranya.data.repository.DeviceCompatibilityChecker
import com.example.aranya.data.repository.LocalAuthRepository
import com.example.aranya.data.repository.LocalOnboardingRepository
import com.example.aranya.data.repository.MockModelRepository
import com.example.aranya.data.repository.MockTravelPackRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingUnitTest {

    @Test
    fun `auth repository validates email and password and supports guest mode`() = runBlocking {
        val auth = LocalAuthRepository(context = null)

        val badEmail = auth.signUp("Aarav", "not-an-email", "secret123")
        assertTrue(badEmail.isFailure)

        val shortPassword = auth.signUp("Aarav", "aarav@example.com", "123")
        assertTrue(shortPassword.isFailure)

        val validSignUp = auth.signUp("Aarav", "aarav@example.com", "secret123")
        assertTrue(validSignUp.isSuccess)
        assertEquals("Aarav", auth.currentAccount.value?.displayName)
        assertFalse(auth.currentAccount.value?.isGuest ?: true)

        auth.signOut()
        assertNull(auth.currentAccount.value)

        val guest = auth.continueOfflineGuest()
        assertTrue(guest.isGuest)
        assertEquals("Traveler", auth.currentAccount.value?.displayName)
    }

    @Test
    fun `onboarding repository tracks steps preferences and completion`() {
        val repo = LocalOnboardingRepository(context = null)
        assertFalse(repo.state.value.isCompleted)
        assertEquals(OnboardingStep.AUTH, repo.state.value.currentStep)

        repo.setStep(OnboardingStep.LANGUAGE)
        repo.setLanguage("Hindi")
        assertEquals(OnboardingStep.LANGUAGE, repo.state.value.currentStep)
        assertEquals("Hindi", repo.state.value.selectedLanguage)

        repo.setSelectedModel(AranyaModelCatalog.TEXT_MODEL_ID, skipped = false)
        assertEquals(AranyaModelCatalog.TEXT_MODEL_ID, repo.state.value.selectedModelId)
        assertFalse(repo.state.value.skippedModelSetup)

        val prefs = TravellerPreferences(
            travellerType = TravellerType.SOLO_EXPLORER,
            interests = setOf(TravelInterest.NATURE_AND_TREKKING, TravelInterest.WILDLIFE_AND_BIODIVERSITY),
            travelStyle = TravelStyle.BALANCED,
            travelPace = TravelPace.SLOW_AND_PEACEFUL
        )
        repo.saveTravellerPreferences(prefs)
        assertEquals(TravellerType.SOLO_EXPLORER, repo.state.value.travellerPreferences.travellerType)
        assertTrue(repo.state.value.travellerPreferences.hasAnyPreference)

        repo.setPackSelection(setOf("himalayas", "western_ghats"), skipped = false)
        assertEquals(setOf("himalayas", "western_ghats"), repo.state.value.selectedPackIds)

        repo.completeOnboarding()
        assertTrue(repo.state.value.isCompleted)

        repo.resetOnboarding(OnboardingStep.WELCOME)
        assertFalse(repo.state.value.isCompleted)
        assertEquals(OnboardingStep.WELCOME, repo.state.value.currentStep)
    }

    @Test
    fun `device compatibility checker assesses all three model tiers`() {
        val checker = DeviceCompatibilityChecker(context = null)
        val report = checker.inspectDevice()

        assertEquals(3, report.assessments.size)
        val essential = report.assessments.first { it.category == ModelCategory.ESSENTIAL }
        val balanced = report.assessments.first { it.category == ModelCategory.BALANCED }
        val advanced = report.assessments.first { it.category == ModelCategory.ADVANCED }

        assertNotNull(essential.spec)
        assertNotNull(balanced.spec)
        assertNull(advanced.spec)
        assertFalse(advanced.isAvailableInCatalog)
    }

    @Test
    fun `mock model and travel pack repositories handle install and removal`() = runBlocking {
        val models = MockModelRepository()
        models.startDownload(AranyaModelCatalog.VISION_MODEL_ID)
        val vision = models.models.value.first { it.spec.id == AranyaModelCatalog.VISION_MODEL_ID }
        assertEquals(ModelInstallState.INSTALLED, vision.status)

        assertTrue(models.deleteModel(AranyaModelCatalog.VISION_MODEL_ID))
        val visionAfter = models.models.value.first { it.spec.id == AranyaModelCatalog.VISION_MODEL_ID }
        assertEquals(ModelInstallState.NOT_INSTALLED, visionAfter.status)

        val packs = MockTravelPackRepository(context = null)
        packs.downloadPack("western_ghats")
        assertTrue(packs.getPackById("western_ghats")?.isDownloaded == true)
        packs.removePack("western_ghats")
        assertFalse(packs.getPackById("western_ghats")?.isDownloaded == true)
    }
}
