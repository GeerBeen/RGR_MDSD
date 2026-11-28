package com.example.rgr.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rgr.data.local.entity.MeasurementEntity
import com.example.rgr.data.local.entity.StationEntity
import com.example.rgr.data.remote.dto.ForecastPointDto
import com.example.rgr.data.repository.EnergyRepository
import com.example.rgr.domain.calculator.ElectricalCalculator
import com.example.rgr.domain.calculator.PowerCalculationResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AnalyticsUiState(
    val activeStation: StationEntity? = null,
    val history: List<MeasurementEntity> = emptyList(),
    val minPowerKw: Double = 0.0,
    val maxPowerKw: Double = 0.0,
    val avgPowerKw: Double = 0.0,
    val forecast: List<ForecastPointDto> = emptyList(),
    val forecastStatus: String? = null,
    val isLoadingForecast: Boolean = false,
    // Калькулятор
    val voltageInput: String = "220",
    val currentInput: String = "450",
    val cosPhiInput: String = "0.92",
    val threePhase: Boolean = true,
    val calcError: String? = null,
    val calcResult: PowerCalculationResult? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsViewModel(
    private val repository: EnergyRepository,
    private val calculator: ElectricalCalculator = ElectricalCalculator()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeActiveStation().collect { station ->
                _uiState.update { it.copy(activeStation = station) }
                if (station != null) {
                    loadForecast(station.id)
                }
            }
        }

        viewModelScope.launch {
            repository.observeActiveStation()
                .flatMapLatest { station ->
                    if (station == null) flowOf(emptyList())
                    else repository.observeRecentMeasurements(station.id, limit = 25)
                }
                .collect { list ->
                    val chronological = list.reversed()
                    val powers = chronological.map { it.powerKw }
                    _uiState.update {
                        it.copy(
                            history = chronological,
                            minPowerKw = powers.minOrNull() ?: 0.0,
                            maxPowerKw = powers.maxOrNull() ?: 0.0,
                            avgPowerKw = if (powers.isNotEmpty()) powers.average() else 0.0
                        )
                    }
                }
        }
        calculate()
    }

    fun loadForecast(stationId: Int = _uiState.value.activeStation?.id ?: 1) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingForecast = true, forecastStatus = null) }
            val result = repository.fetchForecast(stationId)
            _uiState.update { state ->
                if (result.isSuccess) {
                    state.copy(
                        isLoadingForecast = false,
                        forecast = result.getOrDefault(emptyList()),
                        forecastStatus = null
                    )
                } else {
                    state.copy(
                        isLoadingForecast = false,
                        forecastStatus = "Прогноз недоступний (сервер офлайн)"
                    )
                }
            }
        }
    }

    fun onVoltageChanged(value: String) {
        _uiState.update { it.copy(voltageInput = value, calcError = null) }
    }

    fun onCurrentChanged(value: String) {
        _uiState.update { it.copy(currentInput = value, calcError = null) }
    }

    fun onCosPhiChanged(value: String) {
        _uiState.update { it.copy(cosPhiInput = value, calcError = null) }
    }

    fun onThreePhaseChanged(enabled: Boolean) {
        _uiState.update { it.copy(threePhase = enabled) }
        calculate()
    }

    fun calculate() {
        val s = _uiState.value
        val u = s.voltageInput.replace(',', '.').toDoubleOrNull()
        val i = s.currentInput.replace(',', '.').toDoubleOrNull()
        val pf = s.cosPhiInput.replace(',', '.').toDoubleOrNull()

        val error = calculator.validateInput(u, i, pf)
        if (error != null) {
            _uiState.update { it.copy(calcError = error, calcResult = null) }
            return
        }

        val nominal = s.activeStation?.nominalPowerKw ?: 400.0
        val result = calculator.calculateFull(
            voltage = u!!,
            current = i!!,
            powerFactor = pf!!,
            nominalPowerKw = nominal,
            threePhase = s.threePhase
        )
        _uiState.update { it.copy(calcError = null, calcResult = result) }
    }
}
