package com.example.aranya

import android.app.Application
import com.example.aranya.data.repository.LiteRTAssistantRepository
import com.example.aranya.data.repository.LocalModelRepository
import com.example.aranya.data.repository.MockSafetyRepository
import com.example.aranya.data.repository.MockSettingsRepository
import com.example.aranya.data.repository.MockTravelPackRepository

class AranyaApplication : Application() {
    val travelPackRepository by lazy { MockTravelPackRepository() }
    val safetyRepository by lazy { MockSafetyRepository() }
    val settingsRepository by lazy { MockSettingsRepository(applicationContext) }
    val assistantRepository by lazy { LiteRTAssistantRepository(applicationContext) }
    val modelRepository by lazy {
        LocalModelRepository(
            context = applicationContext,
            settingsRepository = settingsRepository,
            onModelInstalled = { _ -> assistantRepository.reloadModels() },
            onBeforeModelDeleted = { isVision -> assistantRepository.releaseModelForDeletion(isVision) }
        )
    }
}
