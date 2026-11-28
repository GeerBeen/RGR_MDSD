package com.example.rgr.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.rgr.ui.screens.AlertsSettingsScreen
import com.example.rgr.ui.screens.AnalyticsScreen
import com.example.rgr.ui.screens.DashboardScreen
import com.example.rgr.ui.screens.StationsScreen
import com.example.rgr.ui.viewmodel.AlertsSettingsViewModel
import com.example.rgr.ui.viewmodel.AnalyticsViewModel
import com.example.rgr.ui.viewmodel.DashboardViewModel
import com.example.rgr.ui.viewmodel.RgrViewModelFactory
import com.example.rgr.ui.viewmodel.StationsViewModel

@Composable
fun AppNavHost(factory: RgrViewModelFactory) {
    val navController = rememberNavController()
    val dashboardVm: DashboardViewModel = viewModel(factory = factory)
    val stationsVm: StationsViewModel = viewModel(factory = factory)
    val analyticsVm: AnalyticsViewModel = viewModel(factory = factory)
    val alertsSettingsVm: AlertsSettingsViewModel = viewModel(factory = factory)

    val dashboardState by dashboardVm.uiState.collectAsState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                AppScreen.entries.forEach { screen ->
                    NavigationBarItem(
                        selected = currentRoute == screen.route,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(screen.icon, contentDescription = screen.label) },
                        label = { Text(screen.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppScreen.DASHBOARD.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AppScreen.DASHBOARD.route) {
                DashboardScreen(viewModel = dashboardVm)
            }
            composable(AppScreen.STATIONS.route) {
                StationsScreen(viewModel = stationsVm)
            }
            composable(AppScreen.ANALYTICS.route) {
                AnalyticsScreen(viewModel = analyticsVm)
            }
            composable(AppScreen.ALERTS_SETTINGS.route) {
                AlertsSettingsScreen(
                    viewModel = alertsSettingsVm,
                    activeStationId = dashboardState.activeStation?.id ?: 1
                )
            }
        }
    }
}
