package com.example.rgr.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.rgr.ui.theme.IndustrialAmber
import com.example.rgr.ui.theme.IndustrialGreen
import com.example.rgr.ui.theme.IndustrialRed
import com.example.rgr.ui.theme.IndustrialTeal

@Composable
fun PowerGauge(
    powerKw: Double,
    nominalPowerKw: Double,
    modifier: Modifier = Modifier
) {
    val safeNominal = nominalPowerKw.coerceAtLeast(1.0)
    val rawRatio = (powerKw / safeNominal).toFloat()
    val clampedRatio by animateFloatAsState(
        targetValue = rawRatio.coerceIn(0f, 1.2f) / 1.2f,
        animationSpec = tween(durationMillis = 500),
        label = "gauge_ratio"
    )
    val loadPercent = (rawRatio * 100f).toInt()

    val arcColor = when {
        rawRatio > 0.95f -> IndustrialRed
        rawRatio > 0.80f -> IndustrialAmber
        rawRatio > 0.45f -> IndustrialGreen
        else -> IndustrialTeal
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = modifier.size(210.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(200.dp)) {
            val strokeWidth = 18.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            // Фонова дуга (240 градусів)
            drawArc(
                color = trackColor,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Активна дуга навантаження
            drawArc(
                color = arcColor,
                startAngle = 150f,
                sweepAngle = 240f * clampedRatio,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = String.format("%.1f", powerKw),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "кВт",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$loadPercent% від ${nominalPowerKw.toInt()} кВт",
                style = MaterialTheme.typography.labelMedium,
                color = arcColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
