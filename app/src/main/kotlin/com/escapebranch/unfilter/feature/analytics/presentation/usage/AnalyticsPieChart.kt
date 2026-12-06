package com.escapebranch.unfilter.feature.analytics.presentation.usage

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.escapebranch.unfilter.core.theme.AnalyticsTokens
import com.escapebranch.unfilter.core.theme.AppMotion
import com.escapebranch.unfilter.core.ui.AppIconImage
import com.escapebranch.unfilter.core.ui.softShadow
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

    val chartSize = AnalyticsTokens.chartHeight
    val centerSpaceRadius = AnalyticsTokens.centerSpaceRadius
    val defaultSectionWidth = AnalyticsTokens.sectionRadius
    val touchedSectionWidth = AnalyticsTokens.sectionRadiusTouched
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

    val animatedRadii = slices.map { slice ->
        key(slice.index) {
            val anim by animateDpAsState(
                targetValue = slice.radiusDp,
                animationSpec = tween(durationMillis = 400, easing = AppMotion.EaseOutCubic),
                label = "pie_radius_${slice.index}",
            )
            anim
        }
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

    val currentTouchedIndex by rememberUpdatedState(touchedIndex)
    val currentOnSectionTouched by rememberUpdatedState(onSectionTouched)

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
                    fun hitTest(pos: Offset): Int? {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = pos.x - cx
                        val dy = pos.y - cy
                        val dist = hypot(dx, dy)
                        if (dist < innerRadiusPx || dist > outerHitRadiusPx) return null
                        val deg = ((atan2(dy, dx) * 180f / PI.toFloat()) + 360f) % 360f
                        return slices.firstOrNull { slice ->
                            deg >= slice.startAngleDeg && deg <= slice.startAngleDeg + slice.sweepAngleDeg
                        }?.index
                    }

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        var didMove = false
                        val startHit = hitTest(down.position)
                        val initialTouched = currentTouchedIndex
                        if (startHit != null && startHit != initialTouched) {
                            currentOnSectionTouched(startHit)
                        } else if (startHit == null && initialTouched != -1) {
                            currentOnSectionTouched(-1)
                        }

                        var currentIdx = startHit ?: -1
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull() ?: break
                            if (change.isConsumed) break
                            if (!change.pressed) {
                                if (!didMove && startHit != null && startHit == initialTouched) {
                                    currentOnSectionTouched(-1)
                                }
                                break
                            }
                            if ((change.position - down.position).getDistance() > 8f) {
                                didMove = true
                            }
                            if (didMove) {
                                val movedHit = hitTest(change.position)
                                if (movedHit != null && movedHit != currentIdx) {
                                    currentIdx = movedHit
                                    currentOnSectionTouched(movedHit)
                                }
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(chartSize)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val gapLinearPx = if (slices.size > 1) AnalyticsTokens.sectionsSpace.toPx() else 0f

                slices.forEachIndexed { i, slice ->
                    val strokePx = animatedRadii[i].toPx()
                    val midRadius = innerRadiusPx + strokePx / 2f
                    val arcDiameter = midRadius * 2f
                    val topLeft = Offset(center.x - midRadius, center.y - midRadius)
                    val gapDegrees = if (midRadius > 0f && gapLinearPx > 0f) {
                        ((gapLinearPx / midRadius) * 180f / PI.toFloat())
                    } else {
                        0f
                    }
                    val sweep = (slice.sweepAngleDeg - gapDegrees).coerceAtLeast(0.5f)
                    val start = slice.startAngleDeg + gapDegrees / 2f

                    drawArc(
                        color = slice.color,
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(arcDiameter, arcDiameter),
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                    )

                    if (slice.isTouched && !slice.isOthers) {
                        val borderWidth = 2.dp.toPx()
                        val outerR = innerRadiusPx + strokePx
                        val innerR = innerRadiusPx
                        val startRad = start * PI.toFloat() / 180f
                        val endRad = (start + sweep) * PI.toFloat() / 180f

                        // Outer & inner arcs
                        drawArc(
                            color = surfaceColor,
                            startAngle = start,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(center.x - outerR, center.y - outerR),
                            size = Size(outerR * 2f, outerR * 2f),
                            style = Stroke(width = borderWidth),
                        )
                        drawArc(
                            color = surfaceColor,
                            startAngle = start,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(center.x - innerR, center.y - innerR),
                            size = Size(innerR * 2f, innerR * 2f),
                            style = Stroke(width = borderWidth),
                        )
                        // Radial start & end edges (when full circle isn't 360°)
                        if (slices.size > 1) {
                            drawLine(
                                color = surfaceColor,
                                start = Offset(center.x + innerR * cos(startRad), center.y + innerR * sin(startRad)),
                                end = Offset(center.x + outerR * cos(startRad), center.y + outerR * sin(startRad)),
                                strokeWidth = borderWidth,
                            )
                            drawLine(
                                color = surfaceColor,
                                start = Offset(center.x + innerR * cos(endRad), center.y + innerR * sin(endRad)),
                                end = Offset(center.x + outerR * cos(endRad), center.y + outerR * sin(endRad)),
                                strokeWidth = borderWidth,
                            )
                        }
                    }
                }
            }

            slices.forEachIndexed { i, slice ->
                if (!showBadges && !slice.isOthers) return@forEachIndexed
                val targetBadgeSize = when {
                    slice.isOthers -> 24.dp
                    slice.isTouched -> AnalyticsTokens.badgeLg
                    apps.size > 10 -> AnalyticsTokens.badgeSm
                    else -> AnalyticsTokens.badgeMd
                }
                val badgeSize by key("badge_${slice.index}") {
                    animateDpAsState(
                        targetValue = targetBadgeSize,
                        animationSpec = tween(durationMillis = 400, easing = AppMotion.EaseOutCubic),
                        label = "badge_size_${slice.index}",
                    )
                }
                val badgeSizePx = with(density) { badgeSize.toPx() }
                val strokePx = with(density) { animatedRadii[i].toPx() }
                val badgeRadiusPx = innerRadiusPx + strokePx * AnalyticsTokens.BADGE_POSITION_OFFSET
                val midRad = ((slice.startAngleDeg + slice.sweepAngleDeg / 2f) * PI / 180.0)
                val bx = (chartSizePx / 2f + badgeRadiusPx * cos(midRad).toFloat() - badgeSizePx / 2f).roundToInt()
                val by = (chartSizePx / 2f + badgeRadiusPx * sin(midRad).toFloat() - badgeSizePx / 2f).roundToInt()

                if (slice.app != null && showBadges) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset { IntOffset(bx, by) }
                            .size(badgeSize)
                            .softShadow(
                                color = Color.Black.copy(alpha = 0.10f),
                                blurRadius = 4.dp,
                                offsetY = 2.dp,
                                isCircle = true,
                            )
                            .clip(CircleShape)
                            .background(Color.White, CircleShape)
                            .border(
                                width = 1.5.dp,
                                color = Color.White,
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        AppIconImage(
                            packageName = slice.app.packageName,
                            iconLoader = iconLoader,
                            size = badgeSize - 3.dp,
                            isCircular = true,
                            whiteBackdrop = true,
                        )
                    }
                } else if (slice.isOthers) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset { IntOffset(bx, by) }
                            .size(badgeSize),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Others",
                            tint = onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = touchedIndex to (topText to bottomText),
                transitionSpec = {
                    (fadeIn(tween(200, easing = AppMotion.EaseOut)) +
                        scaleIn(tween(200, easing = AppMotion.EaseOut), initialScale = 0.9f)) togetherWith
                        (fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 0.9f))
                },
                label = "PieChartCenter",
            ) { (_, info) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 30.dp),
                ) {
                    Text(
                        text = info.first,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 1.em,
                            letterSpacing = (-1).sp,
                            color = onSurface,
                        ),
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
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
