package com.escapebranch.unfilter.feature.analytics.presentation.usage

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.escapebranch.unfilter.core.ui.AppIconImage
import com.escapebranch.unfilter.engine.AppIconLoader
import com.escapebranch.unfilter.engine.DeviceApp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Immutable
private data class PieSliceData(
    val index: Int,
    val startAngleDeg: Float,
    val sweepAngleDeg: Float,
    val color: Color,
    val isTouched: Boolean,
    val radiusDp: Dp,
    val app: DeviceApp? = null,
    val isOthers: Boolean = false,
)

@Composable
fun AnalyticsPieChart(
    apps: List<DeviceApp>,
    total: Long,
    otherValue: Long,
    touchedIndex: Int,
    onSectionTouched: (Int) -> Unit,
    getValue: (DeviceApp) -> Long,
    formatTotal: (Long) -> String,
    iconLoader: AppIconLoader,
    centerLabel: String = "Total",
    modifier: Modifier = Modifier,
) {
    if (total <= 0L) return

    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val chartSize = 300.dp
    val centerSpaceRadius = 70.dp
    val defaultSectionWidth = 55.dp
    val touchedSectionWidth = 65.dp
    val otherSectionWidth = 50.dp
    val otherTouchedWidth = 60.dp

    val slices = remember(apps, total, otherValue, touchedIndex, primaryColor, onSurface) {
        val list = mutableListOf<PieSliceData>()
        var currentAngle = 0f
        val count = apps.size.coerceAtLeast(1)

        apps.forEachIndexed { index, app ->
            val value = getValue(app).coerceAtLeast(0L)
            val sweep = ((value.toDouble() / total.toDouble()) * 360.0).toFloat()
            val normalized = index.toFloat() / count.toFloat()
            val alpha = (0.9f - normalized * 0.7f).coerceIn(0.15f, 0.9f)
            val isTouched = index == touchedIndex
            list.add(
                PieSliceData(
                    index = index,
                    startAngleDeg = currentAngle,
                    sweepAngleDeg = sweep,
                    color = primaryColor.copy(alpha = alpha),
                    isTouched = isTouched,
                    radiusDp = if (isTouched) touchedSectionWidth else defaultSectionWidth,
                    app = app,
                ),
            )
            currentAngle += sweep
        }

        if (otherValue > 0L) {
            val idx = apps.size
            val sweep = ((otherValue.toDouble() / total.toDouble()) * 360.0).toFloat()
            val isTouched = idx == touchedIndex
            list.add(
                PieSliceData(
                    index = idx,
                    startAngleDeg = currentAngle,
                    sweepAngleDeg = sweep,
                    color = onSurface.copy(alpha = 0.10f),
                    isTouched = isTouched,
                    radiusDp = if (isTouched) otherTouchedWidth else otherSectionWidth,
                    isOthers = true,
                ),
            )
        }
        list
    }

    val (topText, bottomText) = remember(touchedIndex, apps, otherValue, total, centerLabel) {
        when {
            touchedIndex in apps.indices -> {
                val app = apps[touchedIndex]
                val pct = (getValue(app).toDouble() / total.toDouble()) * 100.0
                String.format(Locale.US, "%.1f%%", pct) to app.appName
            }
            touchedIndex == apps.size && otherValue > 0L -> {
                val pct = (otherValue.toDouble() / total.toDouble()) * 100.0
                String.format(Locale.US, "%.1f%%", pct) to "Others"
            }
            else -> centerLabel to formatTotal(total)
        }
    }

    val density = LocalDensity.current
    val chartSizePx = with(density) { chartSize.toPx() }
    val innerRadiusPx = with(density) { centerSpaceRadius.toPx() }
    val outerHitRadiusPx = with(density) { (centerSpaceRadius + touchedSectionWidth + 16.dp).toPx() }
    val showBadges = apps.size <= 25

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(chartSize),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(chartSize)
                .pointerInput(slices) {
                    detectTapGestures { tapOffset ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = tapOffset.x - cx
                        val dy = tapOffset.y - cy
                        val dist = hypot(dx, dy)
                        if (dist < innerRadiusPx || dist > outerHitRadiusPx) {
                            if (touchedIndex != -1) onSectionTouched(-1)
                            return@detectTapGestures
                        }
                        val deg = ((atan2(dy, dx) * 180f / PI.toFloat()) + 90f + 360f) % 360f
                        val hit = slices.firstOrNull { slice ->
                            deg >= slice.startAngleDeg && deg <= slice.startAngleDeg + slice.sweepAngleDeg
                        }
                        if (hit != null) {
                            onSectionTouched(if (touchedIndex == hit.index) -1 else hit.index)
                        } else if (touchedIndex != -1) {
                            onSectionTouched(-1)
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(chartSize)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val gapDegrees = 1.2f

                slices.forEach { slice ->
                    val strokePx = slice.radiusDp.toPx()
                    val midRadius = innerRadiusPx + strokePx / 2f
                    val arcDiameter = midRadius * 2f
                    val topLeft = Offset(center.x - midRadius, center.y - midRadius)
                    val sweep = (slice.sweepAngleDeg - gapDegrees).coerceAtLeast(0.5f)
                    val start = slice.startAngleDeg - 90f + gapDegrees / 2f

                    drawArc(
                        color = slice.color,
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(arcDiameter, arcDiameter),
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                    )

                    if (slice.isTouched) {
                        val borderRadius = innerRadiusPx + strokePx
                        drawArc(
                            color = surfaceColor,
                            startAngle = start,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(center.x - borderRadius, center.y - borderRadius),
                            size = Size(borderRadius * 2f, borderRadius * 2f),
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                }
            }

            if (showBadges) {
                slices.forEach { slice ->
                    val badgeSize = when {
                        slice.isOthers -> 24.dp
                        slice.isTouched -> 36.dp
                        apps.size > 10 -> 20.dp
                        else -> 28.dp
                    }
                    val badgeSizePx = with(density) { badgeSize.toPx() }
                    val strokePx = with(density) { slice.radiusDp.toPx() }
                    val badgeRadiusPx = innerRadiusPx + strokePx * 0.98f
                    val midRad = ((slice.startAngleDeg - 90f + slice.sweepAngleDeg / 2f) * PI / 180.0)
                    val bx = (chartSizePx / 2f + badgeRadiusPx * cos(midRad).toFloat() - badgeSizePx / 2f).roundToInt()
                    val by = (chartSizePx / 2f + badgeRadiusPx * sin(midRad).toFloat() - badgeSizePx / 2f).roundToInt()

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset { IntOffset(bx, by) }
                            .size(badgeSize),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (slice.app != null) {
                            Box(
                                modifier = Modifier
                                    .size(badgeSize)
                                    .clip(CircleShape)
                                    .background(surfaceColor, CircleShape)
                                    .border(
                                        width = 1.5.dp,
                                        color = surfaceColor,
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                AppIconImage(
                                    packageName = slice.app.packageName,
                                    iconLoader = iconLoader,
                                    size = badgeSize - 2.dp,
                                    cornerRadius = badgeSize / 2,
                                )
                            }
                        } else if (slice.isOthers) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "Others",
                                tint = onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = touchedIndex to (topText to bottomText),
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.9f)) togetherWith
                        fadeOut(tween(140))
                },
                label = "PieChartCenter",
            ) { (_, info) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .widthIn(max = 128.dp)
                        .padding(horizontal = 8.dp),
                ) {
                    Text(
                        text = info.first,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.8).sp,
                            color = onSurface,
                        ),
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = info.second,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = onSurface.copy(alpha = 0.6f),
                            fontWeight = FontWeight.SemiBold,
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
