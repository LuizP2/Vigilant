package com.vigilant.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.vigilant.core.designsystem.theme.Vigilant

/**
 * Line chart for [min]..[max] values. [gridLines] draws horizontal guides (details screen);
 * zero = bare sparkline (dashboard).
 */
@Composable
fun LineChart(
    values: List<Float>,
    color: Color,
    description: String,
    modifier: Modifier = Modifier,
    max: Float = 100f,
    gridLines: Int = 0,
    min: Float = 0f,
) {
    val grid = Vigilant.colors.outline
    Canvas(modifier.semantics { contentDescription = description }) {
        val stroke = 2.dp.toPx()
        repeat(gridLines) { i ->
            val y = size.height * (i + 1) / (gridLines + 1)
            drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        if (values.size < 2) return@Canvas
        val step = size.width / (values.size - 1)
        val usable = size.height - stroke
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = i * step
            val y = stroke / 2 + usable * (1f - ((v - min) / (max - min)).coerceIn(0f, 1f))
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** Vertical bars, e.g. foreground time per day. */
@Composable
fun BarChart(values: List<Float>, color: Color, description: String, modifier: Modifier = Modifier) {
    val maxValue = remember(values) { values.maxOrNull()?.takeIf { it > 0f } ?: 1f }
    val track = Vigilant.colors.surfaceRaised
    Canvas(modifier.semantics { contentDescription = description }) {
        if (values.isEmpty()) return@Canvas
        val gap = 8.dp.toPx()
        val barWidth = (size.width - gap * (values.size - 1)) / values.size
        val radius = CornerRadius(4.dp.toPx())
        values.forEachIndexed { i, v ->
            val x = i * (barWidth + gap)
            drawRoundRect(track, Offset(x, 0f), Size(barWidth, size.height), radius)
            val h = size.height * (v / maxValue)
            drawRoundRect(color, Offset(x, size.height - h), Size(barWidth, h), radius)
        }
    }
}

@Composable
fun AxisLabels(labels: List<String>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        labels.forEach { Text(it, style = MaterialTheme.typography.labelSmall, color = Vigilant.colors.textSecondary) }
    }
}
