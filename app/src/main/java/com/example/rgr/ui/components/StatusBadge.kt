package com.example.rgr.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.rgr.domain.calculator.LoadMode
import com.example.rgr.ui.theme.IndustrialAmber
import com.example.rgr.ui.theme.IndustrialGreen
import com.example.rgr.ui.theme.IndustrialRed
import com.example.rgr.ui.theme.IndustrialSlate
import com.example.rgr.ui.theme.IndustrialTeal

@Composable
fun StatusBadge(
    mode: LoadMode,
    modifier: Modifier = Modifier
) {
    val bgColor = when (mode) {
        LoadMode.NORMAL -> IndustrialGreen
        LoadMode.ECO -> IndustrialTeal
        LoadMode.OVERLOAD -> IndustrialRed
        LoadMode.IDLE -> IndustrialAmber
        LoadMode.OFF -> IndustrialSlate
    }

    Text(
        text = mode.displayName,
        color = Color.White,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
            .background(bgColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    )
}
