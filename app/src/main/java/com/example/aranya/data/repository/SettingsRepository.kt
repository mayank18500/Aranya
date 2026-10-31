package com.example.aranya.data.repository

import com.example.aranya.data.model.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

interface SettingsRepository {
    val settings: StateFlow<UserSettings>
    fun setWifiOnly(enabled: Boolean)
    fun setLanguage(lang: String)
    fun setDownloadPreference(pref: String)
    fun toggleLocationPermission(enabled: Boolean)
    fun setThemeMode(mode: String)
    fun clearCache()
}

class MockSettingsRepository : SettingsRepository {

    private val _settings = MutableStateFlow(
        UserSettings(
            wifiOnlyDownloads = true,
            selectedLanguage = "English",
            downloadPreference = "Ask before large downloads",
            storageUsedMb = 308,
            deviceFreeGb = 12.4f,
            locationPermissionEnabled = false,
            themeMode = "Light"
        )
    )
    override val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    override fun setWifiOnly(enabled: Boolean) {
        // TODO: Persist setting to DataStore and configure WorkManager network constraints
        _settings.update { it.copy(wifiOnlyDownloads = enabled) }
    }

    override fun setLanguage(lang: String) {
        // TODO: Sync language setting with Android AppCompatDelegate per-app language APIs
        _settings.update { it.copy(selectedLanguage = lang) }
    }

    override fun setDownloadPreference(pref: String) {
        // TODO: Persist download size threshold preferences
        _settings.update { it.copy(downloadPreference = pref) }
    }

    override fun toggleLocationPermission(enabled: Boolean) {
        // TODO: Request Android runtime permission ACCESS_FINE_LOCATION
        _settings.update { it.copy(locationPermissionEnabled = enabled) }
    }

    override fun setThemeMode(mode: String) {
        _settings.update { it.copy(themeMode = mode) }
    }

    override fun clearCache() {
        // TODO: Delete temporary unpacked tile caches in app cache directory
        _settings.update { it.copy(storageUsedMb = 0) }
    }
}
