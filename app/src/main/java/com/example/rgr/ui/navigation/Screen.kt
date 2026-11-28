package com.example.rgr.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppScreen(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    DASHBOARD("dashboard", "Моніторинг", Icons.Default.Bolt),
    STATIONS("stations", "Об'єкти", Icons.Default.Factory),
    ANALYTICS("analytics", "Аналітика", Icons.AutoMirrored.Filled.ShowChart),
    ALERTS_SETTINGS("alerts_settings", "Журнал", Icons.Default.NotificationsActive)
}
