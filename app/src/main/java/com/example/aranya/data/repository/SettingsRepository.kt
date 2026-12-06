package com.example.aranya.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.os.StatFs
import androidx.core.content.edit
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

class MockSettingsRepository(context: Context? = null) : SettingsRepository {

    private val prefs: SharedPreferences? =
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(
        UserSettings(
            wifiOnlyDownloads = prefs?.getBoolean(KEY_WIFI_ONLY, true) ?: true,
            selectedLanguage = prefs?.getString(KEY_LANGUAGE, "English") ?: "English",
            downloadPreference = prefs?.getString(KEY_DOWNLOAD_PREF, "Ask before large downloads")
                ?: "Ask before large downloads",
            storageUsedMb = 308,
            deviceFreeGb = readDeviceFreeGb(context),
            locationPermissionEnabled = prefs?.getBoolean(KEY_LOCATION_ENABLED, false) ?: false,
            themeMode = prefs?.getString(KEY_THEME_MODE, DEFAULT_THEME_MODE) ?: DEFAULT_THEME_MODE
        )
    )
    override val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    override fun setWifiOnly(enabled: Boolean) {
        prefs?.edit { putBoolean(KEY_WIFI_ONLY, enabled) }
        _settings.update { it.copy(wifiOnlyDownloads = enabled) }
    }

    override fun setLanguage(lang: String) {
        prefs?.edit { putString(KEY_LANGUAGE, lang) }
        _settings.update { it.copy(selectedLanguage = lang) }
    }

    override fun setDownloadPreference(pref: String) {
        prefs?.edit { putString(KEY_DOWNLOAD_PREF, pref) }
        _settings.update { it.copy(downloadPreference = pref) }
    }

    override fun toggleLocationPermission(enabled: Boolean) {
        prefs?.edit { putBoolean(KEY_LOCATION_ENABLED, enabled) }
        _settings.update { it.copy(locationPermissionEnabled = enabled) }
    }

    override fun setThemeMode(mode: String) {
        prefs?.edit { putString(KEY_THEME_MODE, mode) }
        _settings.update { it.copy(themeMode = mode) }
    }

    override fun clearCache() {
        // TODO: Delete temporary unpacked tile caches in app cache directory
        _settings.update { it.copy(storageUsedMb = 0) }
    }

    private companion object {
        const val PREFS_NAME = "aranya_user_settings"
        const val KEY_WIFI_ONLY = "wifi_only_downloads"
        const val KEY_LANGUAGE = "selected_language"
        const val KEY_DOWNLOAD_PREF = "download_preference"
        const val KEY_LOCATION_ENABLED = "location_permission_enabled"
        const val KEY_THEME_MODE = "theme_mode"
        const val DEFAULT_THEME_MODE = "System default"

        fun readDeviceFreeGb(context: Context?): Float {
            if (context == null) return 12.4f
            return try {
                val bytes = StatFs(context.filesDir.path).availableBytes
                ((bytes / (1024f * 1024f * 1024f)) * 10f).toInt() / 10f
            } catch (_: Exception) {
                12.4f
            }
        }
    }
}
