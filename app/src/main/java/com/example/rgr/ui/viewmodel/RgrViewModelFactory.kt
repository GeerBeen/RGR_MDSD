package com.example.rgr.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.rgr.data.local.SettingsPreferences
import com.example.rgr.data.repository.EnergyRepository

class RgrViewModelFactory(
    private val repository: EnergyRepository,
    private val settingsPreferences: SettingsPreferences
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(DashboardViewModel::class.java) ->
                DashboardViewModel(repository, settingsPreferences) as T
            modelClass.isAssignableFrom(StationsViewModel::class.java) ->
                StationsViewModel(repository) as T
            modelClass.isAssignableFrom(AnalyticsViewModel::class.java) ->
                AnalyticsViewModel(repository) as T
            modelClass.isAssignableFrom(AlertsSettingsViewModel::class.java) ->
                AlertsSettingsViewModel(repository, settingsPreferences) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
