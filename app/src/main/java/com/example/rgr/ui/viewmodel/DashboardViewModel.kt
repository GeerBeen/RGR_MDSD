package com.example.rgr.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rgr.data.local.SettingsPreferences
import com.example.rgr.data.local.entity.MeasurementEntity
import com.example.rgr.data.local.entity.StationEntity
import com.example.rgr.data.repository.EnergyRepository
import com.example.rgr.domain.calculator.ElectricalCalculator
import com.example.rgr.domain.calculator.LoadMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class DashboardUiState(
    val activeStation: StationEntity? = null,
    val latestMeasurement: MeasurementEntity? = null,
    val loadMode: LoadMode = LoadMode.NORMAL,
    val isOnline: Boolean = false,
    val isSyncing: Boolean = false,
    val statusMessage: String = "Очікування даних..."
)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val repository: EnergyRepository,
    private val settingsPreferences: SettingsPreferences,
    private val calculator: ElectricalCalculator = ElectricalCalculator(),
    private val enableAutoPolling: Boolean = true
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeedStations()
        }

        viewModelScope.launch {
            repository.observeActiveStation().collect { station ->
                _uiState.update { state ->
                    val mode = station?.let { LoadMode.fromString(it.mode) } ?: LoadMode.NORMAL
                    state.copy(activeStation = station, loadMode = mode)
                }
            }
        }

        viewModelScope.launch {
            repository.observeActiveStation()
                .flatMapLatest { station ->
                    if (station == null) flowOf(null)
                    else repository.observeLatestMeasurement(station.id)
                }
                .collect { measurement ->
                    _uiState.update { state ->
                        val nominal = state.activeStation?.nominalPowerKw ?: 200.0
                        val threshold = settingsPreferences.settings.value.overloadThresholdPercent / 100.0
                        val computedMode = when {
                            state.activeStation?.mode == "OFF" -> LoadMode.OFF
                            measurement != null -> calculator.determineLoadMode(measurement.powerKw, nominal, threshold)
                            else -> state.loadMode
                        }
                        state.copy(latestMeasurement = measurement, loadMode = computedMode)
                    }
                }
        }

        if (enableAutoPolling) {
            startTelemetryPolling()
        }
    }

    private fun startTelemetryPolling() {
        viewModelScope.launch {
            while (isActive) {
                val stationId = _uiState.value.activeStation?.id
                if (stationId != null) {
                    syncOnce(stationId)
                }
                val intervalMs = settingsPreferences.settings.value.pollingIntervalSec * 1000L
                delay(intervalMs.coerceAtLeast(1000L))
            }
        }
    }

    fun refreshNow() {
        val stationId = _uiState.value.activeStation?.id ?: return
        viewModelScope.launch {
            syncOnce(stationId)
        }
    }

    fun setStationMode(mode: String) {
        val stationId = _uiState.value.activeStation?.id ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true) }
            val result = repository.changeStationMode(stationId, mode)
            if (result.isSuccess) {
                syncOnce(stationId)
            } else {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        isOnline = false,
                        statusMessage = "Режим змінено локально (сервер недоступний)"
                    )
                }
            }
        }
    }

    private suspend fun syncOnce(stationId: Int) {
        _uiState.update { it.copy(isSyncing = true) }
        val result = repository.syncTelemetry(stationId)
        _uiState.update { state ->
            if (result.isSuccess) {
                state.copy(
                    isSyncing = false,
                    isOnline = true,
                    statusMessage = "Онлайн • ${settingsPreferences.settings.value.serverUrl}"
                )
            } else {
                state.copy(
                    isSyncing = false,
                    isOnline = false,
                    statusMessage = "Офлайн-кеш (Room) • сервер недоступний"
                )
            }
        }
    }
}
