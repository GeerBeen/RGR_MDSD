package com.example.rgr.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = IndustrialBlueLight,
    secondary = IndustrialTealLight,
    tertiary = IndustrialAmber,
    error = Color(0xFFEF5350)
)

private val LightColorScheme = lightColorScheme(
    primary = IndustrialBluePrimary,
    secondary = IndustrialTeal,
    tertiary = IndustrialAmber,
    error = IndustrialRed
)

@Composable
fun RGRTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
