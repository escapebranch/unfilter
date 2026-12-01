package com.escapebranch.unfilter.feature.taskmanager.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object TaskManagerIntensityPalette {
    val Colors = listOf(
        Color(0xFF4CAF50),
        Color(0xFF8BC34A),
        Color(0xFFFFC107),
        Color(0xFFFF9800),
        Color(0xFFF44336),
    )

    fun colorForLevel(level: Int): Color = Colors[level.coerceIn(0, Colors.lastIndex)]
}

@Composable
fun SparklineChart(
    data: List<Double>,
    lineColor: Color,
    fillColor: Color = lineColor.copy(alpha = 0.2f),
    width: Dp = 70.dp,
    height: Dp = 24.dp,
    lineWidth: Dp = 1.5.dp,
    modifier: Modifier = Modifier,
) {
    if (data.isEmpty()) {
        Spacer(modifier = modifier.width(width).height(height))
        return
    }

    val displayData = if (data.size < 2) listOf(data.first(), data.first()) else data

    Canvas(
        modifier = modifier
            .width(width)
            .height(height),
    ) {
        var minVal = displayData[0]
        var maxVal = displayData[0]
        for (i in 1 until displayData.size) {
            val v = displayData[i]
            if (v < minVal) minVal = v
            if (v > maxVal) maxVal = v
        }

        minVal = minVal.coerceIn(0.0, 100.0)
        maxVal = maxVal.coerceIn(1.0, 100.0)
        val range = (maxVal - minVal).coerceIn(1.0, 100.0)

        val padding = 2.dp.toPx()
        val drawWidth = (size.width - padding * 2f).coerceAtLeast(1f)
        val drawHeight = (size.height - padding * 2f).coerceAtLeast(1f)
        val lastIdx = (displayData.size - 1).coerceAtLeast(1)

        val points = displayData.mapIndexed { index, raw ->
            val x = padding + (index.toFloat() / lastIdx.toFloat()) * drawWidth
            val norm = ((raw.coerceIn(0.0, 100.0) - minVal) / range).toFloat()
            val y = padding + drawHeight - (norm * drawHeight)
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(fillColor, fillColor.copy(alpha = 0f)),
                startY = 0f,
                endY = size.height,
            ),
        )

        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(
                width = lineWidth.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

        drawCircle(
            color = lineColor,
            radius = 2.dp.toPx(),
            center = points.last(),
        )
    }
}
