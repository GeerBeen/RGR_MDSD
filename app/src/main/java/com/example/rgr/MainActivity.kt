package com.example.rgr

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.rgr.data.local.AppDatabase
import com.example.rgr.data.local.SettingsPreferences
import com.example.rgr.data.remote.RetrofitClient
import com.example.rgr.data.repository.EnergyRepository
import com.example.rgr.ui.navigation.AppNavHost
import com.example.rgr.ui.theme.RGRTheme
import com.example.rgr.ui.viewmodel.RgrViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getInstance(applicationContext)
        val settingsPreferences = SettingsPreferences(applicationContext)
        val repository = EnergyRepository(
            stationDao = database.stationDao(),
            measurementDao = database.measurementDao(),
            alertDao = database.alertDao(),
            apiProvider = { RetrofitClient.getApi(settingsPreferences.settings.value.serverUrl) },
            overloadThresholdRatioProvider = {
                settingsPreferences.settings.value.overloadThresholdPercent / 100.0
            }
        )
        val factory = RgrViewModelFactory(repository, settingsPreferences)

        setContent {
            val settings by settingsPreferences.settings.collectAsState()
            RGRTheme(darkTheme = settings.darkTheme) {
                AppNavHost(factory = factory)
            }
        }
    }
}
