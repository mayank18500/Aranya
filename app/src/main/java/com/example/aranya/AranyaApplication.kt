package com.example.aranya

import android.app.Application
import com.example.aranya.data.maps.AndroidLocationRepository
import com.example.aranya.data.maps.LocalMapRepository
import com.example.aranya.data.maps.LocationRepository
import com.example.aranya.data.maps.MapRepository
import com.example.aranya.data.repository.DeviceCompatibilityChecker
import com.example.aranya.data.repository.LiteRTAssistantRepository
import com.example.aranya.data.repository.LocalAuthRepository
import com.example.aranya.data.repository.LocalModelRepository
import com.example.aranya.data.repository.LocalOnboardingRepository
import com.example.aranya.data.repository.MockSafetyRepository
import com.example.aranya.data.repository.MockSettingsRepository
import com.example.aranya.data.repository.MockTravelPackRepository
import com.example.aranya.data.sos.SosOutbox

class AranyaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        SosOutbox(this).resume()
    }

    val authRepository by lazy { LocalAuthRepository(applicationContext) }
    val onboardingRepository by lazy {
        LocalOnboardingRepository(applicationContext).apply {
            setAccountScope(authRepository.currentAccount.value?.id)
        }
    }
    val deviceCompatibilityChecker by lazy { DeviceCompatibilityChecker(applicationContext) }
    val travelPackRepository by lazy { MockTravelPackRepository(applicationContext) }
    val safetyRepository by lazy { MockSafetyRepository() }
    val settingsRepository by lazy { MockSettingsRepository(applicationContext) }
    val locationRepository: LocationRepository by lazy {
        AndroidLocationRepository(
            context = applicationContext,
            settingsRepository = settingsRepository
        )
    }
    val mapRepository: MapRepository by lazy {
        LocalMapRepository(applicationContext)
    }
    val assistantRepository by lazy {
        LiteRTAssistantRepository(
            context = applicationContext,
            settingsRepository = settingsRepository,
            onboardingRepository = onboardingRepository
        )
    }
    val modelRepository by lazy {
        LocalModelRepository(
            context = applicationContext,
            settingsRepository = settingsRepository,
            onModelInstalled = { isVision -> assistantRepository.verifyAndLoadModel(isVision) },
            onBeforeModelDeleted = { isVision -> assistantRepository.releaseModelForDeletion(isVision) }
        )
    }
}
