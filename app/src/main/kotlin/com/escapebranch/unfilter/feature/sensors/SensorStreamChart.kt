package com.escapebranch.unfilter.feature.sensors

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.escapebranch.unfilter.engine.SensorInfo
import java.util.Locale
import kotlin.math.sqrt

@Composable
fun SensorStreamChartSection(
    uiState: SensorDetailUiState,
    unit: String,
    modifier: Modifier = Modifier,
) {
    if (uiState.error != null) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f))
                .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Sensor Initialization / Stream Message",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                    ),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = uiState.error,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    lineHeight = 1.4.em,
                ),
            )
        }
        return
    }

    val category = SensorUtils.getSensorCategory(uiState.sensorType)

    if (uiState.currentValues.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!uiState.isWaitingForData) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
            } else {
                Icon(
                    imageVector = Icons.Rounded.Sensors,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Awaiting Hardware Sensor Stream...",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (category == SensorCategory.PEDOMETER) {
                    "Step counter sensors fire on physical movement. Move device or trigger motion."
                } else {
                    "On-Change sensors (Light, Temp, Proximity) fire when the physical state changes."
                },
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    lineHeight = 19.sp,
                ),
            )
        }
        return
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Accuracy badge
        val accuracyLabel = when (uiState.accuracy) {
            3 -> "High"
            2 -> "Medium"
            1 -> "Low"
            else -> "Uncalibrated"
        }
        val accuracyColor = if (uiState.accuracy == 3) Color(0xFF4CAF50) else Color(0xFFFF9800)

        Row(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accuracyColor.copy(alpha = 0.08f))
                .border(1.dp, accuracyColor.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "ACCURACY: ",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    letterSpacing = 0.5.sp,
                ),
            )
            Text(
                text = accuracyLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = accuracyColor,
                ),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (category) {
            SensorCategory.PEDOMETER -> PedometerStreamView(uiState)
            SensorCategory.PROXIMITY -> ProximityStreamView(uiState)
            SensorCategory.ENVIRONMENT_1D -> EnvironmentalStreamView(uiState, unit)
            else -> MultiAxisStreamView(uiState, unit)
        }
    }
}

@Composable
private fun PedometerStreamView(uiState: SensorDetailUiState) {
    val barColor = MaterialTheme.colorScheme.primary
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(barColor.copy(alpha = 0.05f))
                .border(1.dp, barColor.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                contentDescription = null,
                tint = barColor,
                modifier = Modifier.size(32.dp),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = "CUMULATIVE STEPS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        letterSpacing = 1.sp,
                    ),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${uiState.stepCount} steps",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        val maxStep = (uiState.stepHistory.maxOrNull() ?: 1).coerceAtLeast(1)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp),
        ) {
            val count = uiState.stepHistory.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = 6.dp.toPx().coerceAtMost(slotW * 0.7f)
            uiState.stepHistory.forEachIndexed { idx, value ->
                if (value > 0) {
                    val ratio = (value.toFloat() / maxStep.toFloat()).coerceIn(0f, 1f)
                    val barH = (ratio * size.height).coerceAtLeast(2.dp.toPx())
                    val x = idx * slotW + (slotW - barW) / 2f
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, size.height - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProximityStreamView(uiState: SensorDetailUiState) {
    val dist = uiState.currentValues.firstOrNull() ?: 0.0
    val isNear = dist < 2.0
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (isNear) primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isNear) Icons.Rounded.Sensors else Icons.Rounded.SensorsOff,
                contentDescription = null,
                tint = if (isNear) primary else onSurface.copy(alpha = 0.4f),
                modifier = Modifier.size(32.dp),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = "PROXIMITY STATE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = onSurface.copy(alpha = 0.5f),
                        letterSpacing = 1.sp,
                    ),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isNear) {
                        "NEAR (Object Detected)"
                    } else {
                        String.format(Locale.US, "FAR (%.1f cm)", dist)
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isNear) primary else onSurface,
                    ),
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        SensorLineGraphCanvas(history = uiState.history, fillGradient = true)
    }
}

@Composable
private fun EnvironmentalStreamView(uiState: SensorDetailUiState, unit: String) {
    val current = uiState.currentValues.firstOrNull() ?: 0.0
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            EnvStatBadge("CURRENT", String.format(Locale.US, "%.1f %s", current, unit))
            EnvStatBadge("MIN", String.format(Locale.US, "%.1f %s", uiState.minVal ?: 0.0, unit))
            EnvStatBadge("MAX", String.format(Locale.US, "%.1f %s", uiState.maxVal ?: 0.0, unit))
            EnvStatBadge("AVG", String.format(Locale.US, "%.1f %s", uiState.avgVal, unit))
        }
        Spacer(modifier = Modifier.height(16.dp))
        SensorLineGraphCanvas(history = uiState.history, fillGradient = true)
    }
}

@Composable
private fun EnvStatBadge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                letterSpacing = 0.8.sp,
            ),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MultiAxisStreamView(uiState: SensorDetailUiState, unit: String) {
    val axisColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.secondary,
        Color(0xFFFF9800),
        Color(0xFF9C27B0),
        Color(0xFF009688),
    )

    val values = uiState.currentValues
    val magnitude = if (values.size == 3) {
        sqrt(values[0] * values[0] + values[1] * values[1] + values[2] * values[2])
    } else {
        null
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            values.forEachIndexed { idx, value ->
                val color = axisColors[idx % axisColors.size]
                val label = when {
                    values.size == 3 && idx == 0 -> "X Axis"
                    values.size == 3 && idx == 1 -> "Y Axis"
                    values.size == 3 && idx == 2 -> "Z Axis"
                    else -> "Axis $idx"
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(color),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                ),
                            ) {
                                append("$label: ")
                            }
                            withStyle(
                                SpanStyle(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                ),
                            ) {
                                append(String.format(Locale.US, "%.3f %s", value, unit))
                            }
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    )
                }
            }

            if (magnitude != null) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            ),
                        ) {
                            append("Magnitude: ")
                        }
                        withStyle(
                            SpanStyle(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary,
                            ),
                        ) {
                            append(String.format(Locale.US, "%.3f %s", magnitude, unit))
                        }
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        SensorLineGraphCanvas(history = uiState.history, fillGradient = false)
    }
}

@Composable
private fun SensorLineGraphCanvas(
    history: List<List<Double>>,
    fillGradient: Boolean,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.10f)
    val axisColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.secondary,
        Color(0xFFFF9800),
        Color(0xFF9C27B0),
        Color(0xFF009688),
    )

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp),
    ) {
        if (history.isEmpty()) return@Canvas

        // Horizontal grid lines
        for (g in 0..3) {
            val y = size.height * (g / 3f)
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        var minVal = Double.POSITIVE_INFINITY
        var maxVal = Double.NEGATIVE_INFINITY
        history.forEach { sample ->
            sample.forEach { v ->
                if (v.isFinite()) {
                    if (v < minVal) minVal = v
                    if (v > maxVal) maxVal = v
                }
            }
        }
        if (!minVal.isFinite() || !maxVal.isFinite()) return@Canvas
        val paddedMin: Double
        val paddedMax: Double
        if ((maxVal - minVal) < 0.001) {
            paddedMin = minVal - 1.0
            paddedMax = maxVal + 1.0
        } else {
            paddedMin = minVal - (kotlin.math.abs(minVal) * 0.1 + 0.1)
            paddedMax = maxVal + (kotlin.math.abs(maxVal) * 0.1 + 0.1)
        }
        val span = (paddedMax - paddedMin).coerceAtLeast(0.001)
        val numSeries = history.firstOrNull()?.size ?: return@Canvas
        val sampleCount = history.size.coerceAtLeast(2)

        for (seriesIdx in 0 until numSeries) {
            val color = axisColors[seriesIdx % axisColors.size]
            val pts = ArrayList<Offset>(history.size)
            history.forEachIndexed { idx, sample ->
                val v = sample.getOrNull(seriesIdx) ?: return@forEachIndexed
                if (!v.isFinite()) return@forEachIndexed
                val x = (idx.toFloat() / (sampleCount - 1).toFloat()) * size.width
                val normY = ((v - paddedMin) / span).toFloat().coerceIn(0f, 1f)
                val y = size.height - normY * size.height
                pts.add(Offset(x, y))
            }
            if (pts.size < 2) continue

            val path = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 0 until pts.size - 1) {
                    val p0 = pts[i]
                    val p1 = pts[i + 1]
                    val cx = (p0.x + p1.x) / 2f
                    cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                }
            }

            if (fillGradient && seriesIdx == 0) {
                val fillPath = Path().apply {
                    addPath(path)
                    lineTo(pts.last().x, size.height)
                    lineTo(pts.first().x, size.height)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(color.copy(alpha = 0.2f), color.copy(alpha = 0f)),
                        startY = 0f,
                        endY = size.height,
                    ),
                )
            }

            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = 1.8.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}

@Composable
fun SensorSpecsGrid(
    sensor: SensorInfo,
    modifier: Modifier = Modifier,
) {
    val formattedMode = sensor.reportingMode.replace('_', ' ').uppercase()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SpecPairRow(
            "POWER",
            String.format(Locale.US, "%.3f mA", sensor.power),
            "RESOLUTION",
            String.format(Locale.US, "%.4g", sensor.resolution),
        )
        SpecPairRow(
            "MAX RANGE",
            String.format(Locale.US, "%.4g", sensor.maximumRange),
            "TYPE ID",
            sensor.type.toString(),
        )
        SpecPairRow(
            "REPORTING MODE",
            formattedMode,
            "WAKE-UP SENSOR",
            if (sensor.isWakeUp) "YES" else "NO",
        )
        SpecPairRow(
            "MIN DELAY",
            if (sensor.minDelay > 0) "${sensor.minDelay} µs" else "Dynamic / 0 µs",
            "FIFO BUFFER",
            if (sensor.fifoMaxEventCount > 0) "${sensor.fifoMaxEventCount} events" else "None",
        )
    }
}

@Composable
private fun SpecPairRow(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SpecCell(leftLabel, leftValue, Modifier.weight(1f))
        SpecCell(rightLabel, rightValue, Modifier.weight(1f))
    }
}

@Composable
private fun SpecCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
            ),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
