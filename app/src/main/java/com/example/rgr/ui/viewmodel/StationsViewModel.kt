package com.example.rgr.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rgr.data.local.entity.StationEntity
import com.example.rgr.data.repository.EnergyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StationsUiState(
    val stations: List<StationEntity> = emptyList(),
    val statusMessage: String? = null,
    val isSyncing: Boolean = false
)

class StationsViewModel(
    private val repository: EnergyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StationsUiState())
    val uiState: StateFlow<StationsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeedStations()
            repository.observeStations().collect { list ->
                _uiState.update { it.copy(stations = list) }
            }
        }
    }

    fun selectActive(stationId: Int) {
        viewModelScope.launch {
            repository.selectActiveStation(stationId)
            _uiState.update { it.copy(statusMessage = "Активну установку змінено") }
        }
    }

    fun changeMode(stationId: Int, mode: String) {
        viewModelScope.launch {
            val res = repository.changeStationMode(stationId, mode)
            _uiState.update {
                it.copy(
                    statusMessage = if (res.isSuccess) {
                        "Команду «$mode» надіслано на сервер"
                    } else {
                        "Режим «$mode» збережено локально (офлайн)"
                    }
                )
            }
        }
    }

    fun addStation(name: String, nominalText: String): String? {
        val trimmed = name.trim()
        val nominal = nominalText.replace(',', '.').toDoubleOrNull()
        if (trimmed.length < 2) return "Введіть назву установки (мінімум 2 символи)"
        if (nominal == null || nominal <= 0.0 || nominal > 10000.0) {
            return "Номінальна потужність має бути від 1 до 10000 кВт"
        }
        viewModelScope.launch {
            repository.addStation(trimmed, nominal)
            _uiState.update { it.copy(statusMessage = "Додано установку «$trimmed»") }
        }
        return null
    }

    fun deleteStation(station: StationEntity) {
        if (station.isActive) {
            _uiState.update { it.copy(statusMessage = "Неможливо видалити активну установку") }
            return
        }
        viewModelScope.launch {
            repository.deleteStation(station)
            _uiState.update { it.copy(statusMessage = "Видалено «${station.name}»") }
        }
    }

    fun syncWithServer() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true) }
            val res = repository.syncStationsFromServer()
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    statusMessage = if (res.isSuccess) {
                        "Список об'єктів синхронізовано з сервером"
                    } else {
                        "Не вдалося підключитися до сервера"
                    }
                )
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
