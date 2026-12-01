package com.escapebranch.unfilter.feature.apps.presentation.details

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.theme.AppMotion
import com.escapebranch.unfilter.engine.AppUsagePoint
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val TIME_RANGES = listOf("1W", "1M", "3M", "6M", "1Y")

@Composable
fun UsageChart(
    history: List<AppUsagePoint>,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var selectedRange by remember { mutableStateOf("1Y") }
    var touchedIndex by remember { mutableStateOf<Int?>(null) }

    val chartPoints = remember(history, selectedRange) {
        if (history.isEmpty()) return@remember emptyList()
        val days = when (selectedRange) {
            "1W" -> 7L
            "1M" -> 30L
            "3M" -> 90L
            "6M" -> 180L
            else -> 365L
        }
        val cutoff = System.currentTimeMillis() - days * 24L * 60L * 60L * 1000L
        val filtered = history.filter { it.dateMillis > cutoff }
        if (filtered.size > 60) groupByWeek(filtered) else filtered
    }

    if (chartPoints.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.no_data_for_period))
        }
        return
    }

    val maxMinutes = remember(chartPoints) {
        val rawMax = chartPoints.maxOfOrNull { it.usageMillis / 60_000f } ?: 0f
        maxOf(rawMax * 1.2f, 60f)
    }

    val isHovering = touchedIndex != null && touchedIndex!! in chartPoints.indices
    val focusedPoint = if (isHovering) {
        chartPoints[touchedIndex!!]
    } else {
        val totalMins = chartPoints.sumOf { it.usageMillis / 60_000L }
        val avgMins = if (chartPoints.isNotEmpty()) totalMins / chartPoints.size else 0L
        AppUsagePoint(dateMillis = System.currentTimeMillis(), usageMillis = avgMins * 60_000L)
    }

    val mins = focusedPoint.usageMillis / 60_000L
    val timeStr = if (mins >= 60L) {
        String.format(Locale.US, "%.1fh", mins / 60.0)
    } else {
        "${mins}m"
    }

    val label = when {
        isHovering && (selectedRange == "6M" || selectedRange == "1Y") ->
            stringResource(R.string.avg_usage_week)
        isHovering -> stringResource(R.string.usage_on_this_day)
        else -> stringResource(R.string.daily_average)
    }
    val dateStr = if (isHovering) {
        val date = Instant.ofEpochMilli(focusedPoint.dateMillis).atZone(ZoneId.systemDefault())
        DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()).format(date)
    } else {
        stringResource(R.string.past_range, selectedRange)
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val outlineColor = MaterialTheme.colorScheme.outline

    val transitionProgress = remember { Animatable(1f) }
    LaunchedEffect(selectedRange, chartPoints) {
        transitionProgress.snapTo(0f)
        transitionProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 300, easing = AppMotion.EaseOutCubic),
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = timeStr,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 32.sp,
                ),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.padding(bottom = 6.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = primaryColor,
                        letterSpacing = 0.5.sp,
                    ),
                )
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(chartPoints) {
                    detectTapGestures(
                        onPress = { offset ->
                            val idx = indexFromX(offset.x, size.width.toFloat(), chartPoints.size)
                            touchedIndex = idx
                            tryAwaitRelease()
                            touchedIndex = null
                        },
                    )
                }
                .pointerInput(chartPoints) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            touchedIndex = indexFromX(offset.x, size.width.toFloat(), chartPoints.size)
                        },
                        onHorizontalDrag = { change, _ ->
                            touchedIndex = indexFromX(change.position.x, size.width.toFloat(), chartPoints.size)
                        },
                        onDragEnd = { touchedIndex = null },
                        onDragCancel = { touchedIndex = null },
                    )
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val n = chartPoints.size
                if (n == 0) return@Canvas
                val w = size.width
                val h = size.height
                val anim = transitionProgress.value
                val baseLineY = h - 6f

                val points = if (n == 1) {
                    val yRatio = ((chartPoints[0].usageMillis / 60_000f) / maxMinutes).coerceIn(0f, 1f)
                    val targetY = h - (yRatio * (h - 12f)) - 6f
                    val y = baseLineY + (targetY - baseLineY) * anim
                    listOf(Offset(0f, y), Offset(w, y))
                } else {
                    val stepX = w / (n - 1).coerceAtLeast(1)
                    chartPoints.mapIndexed { i, p ->
                        val yRatio = ((p.usageMillis / 60_000f) / maxMinutes).coerceIn(0f, 1f)
                        val targetY = h - (yRatio * (h - 12f)) - 6f
                        val y = baseLineY + (targetY - baseLineY) * anim
                        Offset(x = i * stepX, y = y)
                    }
                }

                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        val prev = points[i - 1]
                        val cur = points[i]
                        val cx = (prev.x + cur.x) / 2f
                        cubicTo(cx, prev.y, cx, cur.y, cur.x, cur.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(points.last().x, h)
                    lineTo(points.first().x, h)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.40f),
                            primaryColor.copy(alpha = 0.0f),
                        ),
                    ),
                )

                drawPath(
                    path = linePath,
                    brush = Brush.horizontalGradient(listOf(primaryColor, tertiaryColor)),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )

                val idx = touchedIndex
                if (idx != null) {
                    val pt = if (n == 1) Offset(w / 2f, points.first().y) else points.getOrNull(idx)
                    if (pt != null) {
                        drawLine(
                            color = outlineColor.copy(alpha = 0.20f),
                            start = Offset(pt.x, 0f),
                            end = Offset(pt.x, h),
                            strokeWidth = 1.dp.toPx(),
                        )
                        drawCircle(
                            color = primaryColor,
                            radius = 7.5.dp.toPx(),
                            center = pt,
                        )
                        drawCircle(
                            color = surfaceColor,
                            radius = 4.5.dp.toPx(),
                            center = pt,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TIME_RANGES.forEach { range ->
                val selected = range == selectedRange
                val pillBg by animateColorAsState(
                    targetValue = if (selected) primaryColor.copy(alpha = 0.1f) else Color.Transparent,
                    animationSpec = tween(durationMillis = 200),
                    label = "range_bg",
                )
                val pillBorder by animateColorAsState(
                    targetValue = if (selected) primaryColor.copy(alpha = 0.20f) else Color.Transparent,
                    animationSpec = tween(durationMillis = 200),
                    label = "range_border",
                )
                val pillText by animateColorAsState(
                    targetValue = if (selected) {
                        primaryColor
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    },
                    animationSpec = tween(durationMillis = 200),
                    label = "range_text",
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(pillBg)
                        .border(1.dp, pillBorder, RoundedCornerShape(12.dp))
                        .clickable {
                            selectedRange = range
                            touchedIndex = null
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = range,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = pillText,
                        ),
                    )
                }
            }
        }
    }
}

private fun indexFromX(x: Float, width: Float, count: Int): Int {
    if (count <= 1 || width <= 0f) return 0
    val ratio = (x / width).coerceIn(0f, 1f)
    return (ratio * (count - 1)).roundToInt().coerceIn(0, count - 1)
}

private fun groupByWeek(points: List<AppUsagePoint>): List<AppUsagePoint> {
    val grouped = mutableListOf<AppUsagePoint>()
    var i = 0
    while (i < points.size) {
        var count = 0
        var sumMillis = 0L
        val firstDate = points[i].dateMillis
        while (i < points.size && count < 7) {
            sumMillis += points[i].usageMillis
            count++
            i++
        }
        if (count > 0) {
            grouped.add(AppUsagePoint(dateMillis = firstDate, usageMillis = sumMillis / count))
        }
    }
    return grouped
}
