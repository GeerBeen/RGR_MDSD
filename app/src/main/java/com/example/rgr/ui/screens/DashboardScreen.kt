package com.example.rgr.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.rgr.domain.calculator.ElectricalCalculator
import com.example.rgr.ui.components.ParameterCard
import com.example.rgr.ui.components.PowerGauge
import com.example.rgr.ui.components.StatusBadge
import com.example.rgr.ui.viewmodel.DashboardViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val station = state.activeStation
    val m = state.latestMeasurement

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Заголовок активної установки
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = station?.name ?: "Завантаження...",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                StatusBadge(mode = state.loadMode)
            }
            IconButton(onClick = { viewModel.refreshNow() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Оновити телеметрію")
            }
        }

        if (state.isSyncing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        // Статус зв'язку з сервером
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (state.isOnline) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                }
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (state.isOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
                    contentDescription = null
                )
                Text(
                    text = state.statusMessage,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // Векторний індикатор потужності
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Поточна активна потужність",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                PowerGauge(
                    powerKw = m?.powerKw ?: 0.0,
                    nominalPowerKw = station?.nominalPowerKw ?: 400.0
                )
            }
        }

        // Картки параметрів 2x2
        val voltageAlert = m != null && m.voltage > 0 &&
            (m.voltage < ElectricalCalculator.MIN_VOLTAGE_V || m.voltage > ElectricalCalculator.MAX_VOLTAGE_V)
        val freqAlert = m != null && m.frequency > 0 &&
            (m.frequency < ElectricalCalculator.MIN_FREQUENCY_HZ || m.frequency > ElectricalCalculator.MAX_FREQUENCY_HZ)
        val pfAlert = m != null && m.powerKw > 1.0 && m.powerFactor < ElectricalCalculator.MIN_RECOMMENDED_COS_PHI

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ParameterCard(
                title = "Напруга (U)",
                value = m?.let { String.format("%.1f", it.voltage) } ?: "—",
                unit = "В",
                subtitle = "Норма: 198–242 В",
                isAlert = voltageAlert,
                modifier = Modifier.weight(1f)
            )
            ParameterCard(
                title = "Струм (I)",
                value = m?.let { String.format("%.1f", it.current) } ?: "—",
                unit = "А",
                subtitle = "Фазний струм",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ParameterCard(
                title = "Частота (f)",
                value = m?.let { String.format("%.2f", it.frequency) } ?: "—",
                unit = "Гц",
                subtitle = "Норма: 49.5–50.5 Гц",
                isAlert = freqAlert,
                modifier = Modifier.weight(1f)
            )
            ParameterCard(
                title = "Коеф. потужності",
                value = m?.let { String.format("%.2f", it.powerFactor) } ?: "—",
                unit = "cos φ",
                subtitle = "Норма: ≥ 0.85",
                isAlert = pfAlert,
                modifier = Modifier.weight(1f)
            )
        }

        // Дистанційне керування режимом
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Дистанційне керування режимом (POST API)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                val modes = listOf(
                    "NORMAL" to "Нормальний",
                    "ECO" to "Еко",
                    "OVERLOAD" to "Перевантаж.",
                    "OFF" to "Вимкнено"
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    modes.forEach { (code, label) ->
                        FilterChip(
                            selected = station?.mode.equals(code, ignoreCase = true),
                            onClick = { viewModel.setStationMode(code) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    }
}
