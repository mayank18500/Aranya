package com.example.aranya

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.aranya.data.repository.LiteRTAssistantRepository
import com.example.aranya.data.repository.MockAssistantRepository
import com.example.aranya.data.repository.MockSafetyRepository
import com.example.aranya.data.repository.MockSettingsRepository
import com.example.aranya.data.repository.MockTravelPackRepository
import com.example.aranya.ui.navigation.AranyaApp
import com.example.aranya.ui.theme.AranyaBackground
import com.example.aranya.ui.theme.AranyaTheme

class MainActivity : ComponentActivity() {

    // Repositories initialized at activity level - backend ready for DI injection (Hilt/Koin)
    // TODO: Connect to dependency injection container (e.g. Hilt @AndroidEntryPoint)
    private val travelPackRepository = MockTravelPackRepository()
    private val safetyRepository = MockSafetyRepository()
    private val assistantRepository by lazy { LiteRTAssistantRepository(applicationContext) }
    private val settingsRepository = MockSettingsRepository()

    override fun onDestroy() {
        super.onDestroy()
        assistantRepository.close()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AranyaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = AranyaBackground
                ) {
                    AranyaApp(
                        packRepository = travelPackRepository,
                        safetyRepository = safetyRepository,
                        assistantRepository = assistantRepository,
                        settingsRepository = settingsRepository
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun AranyaAppPreview() {
    val travelPackRepository = remember { MockTravelPackRepository() }
    val safetyRepository = remember { MockSafetyRepository() }
    val assistantRepository = remember { MockAssistantRepository() }
    val settingsRepository = remember { MockSettingsRepository() }

    AranyaTheme {
        AranyaApp(
            packRepository = travelPackRepository,
            safetyRepository = safetyRepository,
            assistantRepository = assistantRepository,
            settingsRepository = settingsRepository
        )
    }
}
