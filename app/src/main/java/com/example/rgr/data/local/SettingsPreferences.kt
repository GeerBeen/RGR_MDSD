package com.example.rgr.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val serverUrl: String = DEFAULT_SERVER_URL,
    val overloadThresholdPercent: Int = 95,
    val pollingIntervalSec: Int = 3,
    val darkTheme: Boolean = false
) {
    companion object {
        const val DEFAULT_SERVER_URL = "http://10.0.2.2:8080/"
    }
}

class SettingsPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("rgr_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings {
        return AppSettings(
            serverUrl = prefs.getString(KEY_SERVER_URL, AppSettings.DEFAULT_SERVER_URL)
                ?: AppSettings.DEFAULT_SERVER_URL,
            overloadThresholdPercent = prefs.getInt(KEY_OVERLOAD_PERCENT, 95).coerceIn(70, 120),
            pollingIntervalSec = prefs.getInt(KEY_POLLING_SEC, 3).coerceIn(1, 30),
            darkTheme = prefs.getBoolean(KEY_DARK_THEME, false)
        )
    }

    fun updateServerUrl(url: String) {
        val normalized = normalizeUrl(url)
        prefs.edit().putString(KEY_SERVER_URL, normalized).apply()
        _settings.value = _settings.value.copy(serverUrl = normalized)
    }

    fun updateOverloadThreshold(percent: Int) {
        val clamped = percent.coerceIn(70, 120)
        prefs.edit().putInt(KEY_OVERLOAD_PERCENT, clamped).apply()
        _settings.value = _settings.value.copy(overloadThresholdPercent = clamped)
    }

    fun updatePollingInterval(seconds: Int) {
        val clamped = seconds.coerceIn(1, 30)
        prefs.edit().putInt(KEY_POLLING_SEC, clamped).apply()
        _settings.value = _settings.value.copy(pollingIntervalSec = clamped)
    }

    fun updateDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, enabled).apply()
        _settings.value = _settings.value.copy(darkTheme = enabled)
    }

    private fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim().ifEmpty { AppSettings.DEFAULT_SERVER_URL }
        val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }
        return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
    }

    companion object {
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_OVERLOAD_PERCENT = "overload_percent"
        private const val KEY_POLLING_SEC = "polling_sec"
        private const val KEY_DARK_THEME = "dark_theme"
    }
}
