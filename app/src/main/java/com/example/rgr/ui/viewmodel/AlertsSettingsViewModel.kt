package com.example.rgr.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rgr.data.local.AppSettings
import com.example.rgr.data.local.SettingsPreferences
import com.example.rgr.data.local.entity.AlertEntity
import com.example.rgr.data.repository.EnergyRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class AlertsSettingsUiState(
    val alerts: List<AlertEntity> = emptyList(),
    val criticalOnly: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val serverUrlInput: String = AppSettings.DEFAULT_SERVER_URL,
    val exportMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class AlertsSettingsViewModel(
    private val repository: EnergyRepository,
    private val settingsPreferences: SettingsPreferences
) : ViewModel() {

    private val criticalFilter = MutableStateFlow(false)

    private val _uiState = MutableStateFlow(
        AlertsSettingsUiState(
            settings = settingsPreferences.settings.value,
            serverUrlInput = settingsPreferences.settings.value.serverUrl
        )
    )
    val uiState: StateFlow<AlertsSettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            criticalFilter
                .flatMapLatest { criticalOnly -> repository.observeAlerts(criticalOnly) }
                .collect { alerts ->
                    _uiState.update { it.copy(alerts = alerts) }
                }
        }
        viewModelScope.launch {
            settingsPreferences.settings.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
    }

    fun toggleCriticalOnly(enabled: Boolean) {
        criticalFilter.value = enabled
        _uiState.update { it.copy(criticalOnly = enabled) }
    }

    fun acknowledgeAlert(alertId: Long) {
        viewModelScope.launch {
            repository.acknowledgeAlert(alertId)
        }
    }

    fun clearAllAlerts() {
        viewModelScope.launch {
            repository.clearAlerts()
        }
    }

    fun onServerUrlInputChange(value: String) {
        _uiState.update { it.copy(serverUrlInput = value) }
    }

    fun saveServerUrl() {
        settingsPreferences.updateServerUrl(_uiState.value.serverUrlInput)
        _uiState.update {
            it.copy(
                serverUrlInput = settingsPreferences.settings.value.serverUrl,
                exportMessage = "URL сервера збережено: ${settingsPreferences.settings.value.serverUrl}"
            )
        }
    }

    fun updateOverloadThreshold(percent: Int) {
        settingsPreferences.updateOverloadThreshold(percent)
    }

    fun updatePollingInterval(seconds: Int) {
        settingsPreferences.updatePollingInterval(seconds)
    }

    fun updateDarkTheme(enabled: Boolean) {
        settingsPreferences.updateDarkTheme(enabled)
    }

    fun exportCsv(context: Context, stationId: Int) {
        viewModelScope.launch {
            runCatching {
                val csv = repository.exportMeasurementsCsv(stationId)
                val outDir = context.getExternalFilesDir(null) ?: context.filesDir
                val file = File(outDir, "industrial_telemetry_station_${stationId}.csv")
                file.writeText(csv, Charsets.UTF_8)
                file.absolutePath
            }.onSuccess { path ->
                _uiState.update { it.copy(exportMessage = "Експортовано CSV:\n$path") }
            }.onFailure { err ->
                _uiState.update { it.copy(exportMessage = "Помилка експорту: ${err.message}") }
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(exportMessage = null) }
    }
}
