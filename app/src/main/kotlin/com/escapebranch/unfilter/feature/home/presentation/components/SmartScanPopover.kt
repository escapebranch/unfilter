package com.escapebranch.unfilter.feature.home.presentation.components

import android.graphics.BlurMaskFilter
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.theme.AppMotion
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.core.ui.LocalHazeState
import com.escapebranch.unfilter.core.ui.glassEffect

@Composable
fun SmartScanPopover(
    visible: Boolean,
    pointerOffsetFromRight: Dp,
    onTap: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val hazeState = LocalHazeState.current
    val popoverTint = if (isDark) Color(0xFF1E1E1E).copy(alpha = 0.96f) else Color.White.copy(alpha = 0.96f)
    val popoverFallback = if (isDark) Color(0xF51E1E1E) else Color(0xF5FFFFFF)
    val borderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val shadowColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.12f)
    val density = LocalDensity.current

    BackHandler(enabled = visible) { onDismiss() }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(250, easing = AppMotion.EaseOut)) + scaleIn(
            initialScale = 0.92f,
            transformOrigin = TransformOrigin(0.9f, 0.08f),
            animationSpec = tween(250, easing = AppMotion.EaseOutBack),
        ),
        exit = fadeOut(tween(250, easing = AppMotion.EaseOut)) + scaleOut(
            targetScale = 0.92f,
            transformOrigin = TransformOrigin(0.9f, 0.08f),
            animationSpec = tween(250, easing = AppMotion.EaseOut),
        ),
    ) {
        val pointerWidthPx = with(density) { 12.dp.toPx() }
        val pointerHeightPx = with(density) { 6.dp.toPx() }
        val radiusPx = with(density) { 14.dp.toPx() }
        val pointerRightPx = with(density) { pointerOffsetFromRight.toPx() }
        val shadowBlurPx = with(density) { (8.dp.toPx() * 0.57735f + 0.5f).coerceAtLeast(0.5f) }
        val shadowColorArgb = shadowColor.toArgb()
        val popoverShape = GenericShape { size, _ ->
            addPath(
                buildUnifiedPopoverPath(
                    width = size.width,
                    height = size.height,
                    pointerOffsetFromRight = pointerRightPx,
                    pointerWidth = pointerWidthPx,
                    pointerHeight = pointerHeightPx,
                    borderRadius = radiusPx,
                ),
            )
        }

        Box(modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 18.dp)) {
            Box {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawWithCache {
                            val androidPath = buildUnifiedPopoverPath(
                                width = size.width,
                                height = size.height,
                                pointerOffsetFromRight = pointerRightPx,
                                pointerWidth = pointerWidthPx,
                                pointerHeight = pointerHeightPx,
                                borderRadius = radiusPx,
                            ).asAndroidPath()
                            val frameworkPaint = Paint().asFrameworkPaint().apply {
                                color = shadowColorArgb
                                maskFilter = BlurMaskFilter(shadowBlurPx, BlurMaskFilter.Blur.NORMAL)
                            }
                            val shadowOffsetYPx = 3.dp.toPx()
                            onDrawBehind {
                                drawIntoCanvas { canvas ->
                                    canvas.nativeCanvas.save()
                                    canvas.nativeCanvas.translate(0f, shadowOffsetYPx)
                                    canvas.nativeCanvas.drawPath(androidPath, frameworkPaint)
                                    canvas.nativeCanvas.restore()
                                }
                            }
                        },
                )

                Box(
                    modifier = Modifier
                        .clip(popoverShape)
                        .glassEffect(
                            hazeState = hazeState,
                            tintColor = popoverTint,
                            blurRadius = 12.dp,
                            backgroundColor = MaterialTheme.colorScheme.background,
                            fallbackColor = popoverFallback,
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .drawWithCache {
                                val path = buildUnifiedPopoverPath(
                                    width = size.width,
                                    height = size.height,
                                    pointerOffsetFromRight = pointerRightPx,
                                    pointerWidth = pointerWidthPx,
                                    pointerHeight = pointerHeightPx,
                                    borderRadius = radiusPx,
                                )
                                val borderStroke = Stroke(width = 1.dp.toPx())
                                onDrawBehind {
                                    drawPath(path = path, color = borderColor, style = borderStroke)
                                }
                            },
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onTap)
                            .padding(start = 10.dp, top = 12.dp, end = 8.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                    Box(
                        modifier = Modifier
                            .size(23.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.smart_scan_hint_title),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                letterSpacing = (-0.2).sp,
                            ),
                        )
                        Text(
                            text = stringResource(R.string.smart_scan_hint_subtitle),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 11.55.sp,
                            ),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onDismiss)
                            .padding(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss",
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        )
                    }
                }
            }
        }
        }
    }
}

private fun buildUnifiedPopoverPath(
    width: Float,
    height: Float,
    pointerOffsetFromRight: Float,
    pointerWidth: Float,
    pointerHeight: Float,
    borderRadius: Float,
): Path {
    val topY = pointerHeight
    val r = borderRadius.coerceIn(0f, ((height - pointerHeight) / 2f).coerceAtLeast(0f))
    val pointerX = (width - pointerOffsetFromRight).coerceIn(
        r + pointerWidth / 2f,
        (width - r - pointerWidth / 2f).coerceAtLeast(r + pointerWidth / 2f),
    )
    val pLeftX = pointerX - pointerWidth / 2f
    val pRightX = pointerX + pointerWidth / 2f

    return Path().apply {
        moveTo(r, topY)
        lineTo(pLeftX, topY)
        lineTo(pointerX, 0f)
        lineTo(pRightX, topY)
        lineTo(width - r, topY)
        arcTo(Rect(width - 2f * r, topY, width, topY + 2f * r), -90f, 90f, false)
        lineTo(width, height - r)
        arcTo(Rect(width - 2f * r, height - 2f * r, width, height), 0f, 90f, false)
        lineTo(r, height)
        arcTo(Rect(0f, height - 2f * r, 2f * r, height), 90f, 90f, false)
        lineTo(0f, topY + r)
        arcTo(Rect(0f, topY, 2f * r, topY + 2f * r), 180f, 90f, false)
        close()
    }
}
