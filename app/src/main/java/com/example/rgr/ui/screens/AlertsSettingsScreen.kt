package com.example.rgr.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.rgr.ui.viewmodel.AlertsSettingsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AlertsSettingsScreen(
    viewModel: AlertsSettingsViewModel,
    activeStationId: Int,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Журнал тривог та налаштування",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        state.exportMessage?.let { msg ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { viewModel.clearMessage() }) { Text("OK") }
                }
            }
        }

        // Налаштування сервера та системи
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Налаштування підключення та теми",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = state.serverUrlInput,
                    onValueChange = viewModel::onServerUrlInputChange,
                    label = { Text("URL локального сервера (REST API)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.saveServerUrl() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Зберегти URL")
                    }
                    OutlinedButton(
                        onClick = { viewModel.exportCsv(context, activeStationId) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Text(" CSV")
                    }
                }

                Text(
                    text = "Поріг перевантаження: ${state.settings.overloadThresholdPercent}% від номіналу",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = state.settings.overloadThresholdPercent.toFloat(),
                    onValueChange = { viewModel.updateOverloadThreshold(it.toInt()) },
                    valueRange = 70f..120f
                )

                Text(
                    text = "Інтервал опитування телеметрії: ${state.settings.pollingIntervalSec} с",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = state.settings.pollingIntervalSec.toFloat(),
                    onValueChange = { viewModel.updatePollingInterval(it.toInt()) },
                    valueRange = 1f..15f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Темна тема інтерфейсу", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = state.settings.darkTheme,
                        onCheckedChange = viewModel::updateDarkTheme
                    )
                }
            }
        }

        // Журнал тривог (Room)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Журнал тривог (${state.alerts.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = { viewModel.clearAllAlerts() }) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Очистити журнал")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !state.criticalOnly,
                        onClick = { viewModel.toggleCriticalOnly(false) },
                        label = { Text("Усі події") }
                    )
                    FilterChip(
                        selected = state.criticalOnly,
                        onClick = { viewModel.toggleCriticalOnly(true) },
                        label = { Text("Лише критичні") }
                    )
                }

                if (state.alerts.isEmpty()) {
                    Text(
                        text = "Зафіксованих відхилень немає. Для перевірки увімкніть режим «Перевантаж.» на вкладці Моніторинг.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    state.alerts.take(20).forEach { alert ->
                        val isCritical = alert.severity == "CRITICAL"
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCritical && !alert.isAcknowledged) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (isCritical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${alert.severity} • ${timeFmt.format(Date(alert.timestamp))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = alert.message,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (!alert.isAcknowledged) {
                                    IconButton(onClick = { viewModel.acknowledgeAlert(alert.id) }) {
                                        Icon(Icons.Default.Check, contentDescription = "Підтвердити")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
