package com.example.rgr.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.rgr.data.local.entity.MeasurementEntity
import com.example.rgr.ui.theme.IndustrialRed

@Composable
fun PowerTrendChart(
    measurements: List<MeasurementEntity>,
    nominalPowerKw: Double,
    modifier: Modifier = Modifier
) {
    if (measurements.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(170.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Недостатньо даних для графіка (очікування вимірювань...)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
    ) {
        val padLeft = 16f
        val padRight = 16f
        val padTop = 18f
        val padBottom = 18f
        val chartW = size.width - padLeft - padRight
        val chartH = size.height - padTop - padBottom

        val maxVal = maxOf(
            measurements.maxOf { it.powerKw },
            nominalPowerKw * 1.15,
            10.0
        )

        // Горизонтальна сітка (4 рівні)
        for (i in 0..3) {
            val y = padTop + chartH * (i / 3f)
            drawLine(
                color = gridColor,
                start = Offset(padLeft, y),
                end = Offset(size.width - padRight, y),
                strokeWidth = 1.5f
            )
        }

        // Пунктирна лінія номінальної потужності
        val nomY = padTop + chartH * (1f - (nominalPowerKw / maxVal).toFloat()).coerceIn(0f, 1f)
        drawLine(
            color = IndustrialRed.copy(alpha = 0.7f),
            start = Offset(padLeft, nomY),
            end = Offset(size.width - padRight, nomY),
            strokeWidth = 2.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
        )

        val stepX = chartW / (measurements.size - 1).coerceAtLeast(1)
        val points = measurements.mapIndexed { idx, m ->
            val x = padLeft + idx * stepX
            val y = padTop + chartH * (1f - (m.powerKw / maxVal).toFloat()).coerceIn(0f, 1f)
            Offset(x, y)
        }

        val linePath = Path().apply {
            points.forEachIndexed { idx, pt ->
                if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, padTop + chartH)
            lineTo(points.first().x, padTop + chartH)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f)),
                startY = padTop,
                endY = padTop + chartH
            )
        )

        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 4.5f, cap = StrokeCap.Round)
        )

        points.forEach { pt ->
            drawCircle(color = lineColor, radius = 5f, center = pt)
        }
    }
}
