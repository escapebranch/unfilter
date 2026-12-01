package com.escapebranch.unfilter.feature.home.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme

@Composable
fun SmartScanPopover(
    visible: Boolean,
    pointerOffsetFromRight: Dp,
    onTap: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val popoverColor = if (isDark) Color(0xF51E1E1E) else Color(0xF5FFFFFF)
    val borderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val density = LocalDensity.current

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(220)) + scaleIn(
            initialScale = 0.92f,
            transformOrigin = TransformOrigin(1f, 0f),
            animationSpec = spring(dampingRatio = 0.7f),
        ),
        exit = fadeOut(tween(180)) + scaleOut(
            targetScale = 0.92f,
            transformOrigin = TransformOrigin(1f, 0f),
        ),
    ) {
        val pointerWidthPx = with(density) { 12.dp.toPx() }
        val pointerHeightPx = with(density) { 6.dp.toPx() }
        val radiusPx = with(density) { 14.dp.toPx() }
        val pointerRightPx = with(density) { pointerOffsetFromRight.toPx() }

        Box(
            modifier = Modifier
                .shadow(elevation = 8.dp, shape = RoundedCornerShape(14.dp), clip = false),
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val path = buildUnifiedPopoverPath(
                    width = size.width,
                    height = size.height,
                    pointerOffsetFromRight = pointerRightPx,
                    pointerWidth = pointerWidthPx,
                    pointerHeight = pointerHeightPx,
                    borderRadius = radiusPx,
                )
                drawPath(path = path, color = popoverColor)
                drawPath(path = path, color = borderColor, style = Stroke(width = 1.dp.toPx()))
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onTap)
                    .padding(start = 10.dp, top = 12.dp, end = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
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
                            lineHeight = 12.sp,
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

private fun buildUnifiedPopoverPath(
    width: Float,
    height: Float,
    pointerOffsetFromRight: Float,
    pointerWidth: Float,
    pointerHeight: Float,
    borderRadius: Float,
): Path {
    val r = borderRadius.coerceIn(0f, ((height - pointerHeight) / 2f).coerceAtLeast(0f))
    val pointerX = (width - pointerOffsetFromRight).coerceIn(
        r + pointerWidth / 2f,
        (width - r - pointerWidth / 2f).coerceAtLeast(r + pointerWidth / 2f),
    )

    return Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(0f, pointerHeight, width, height),
                cornerRadius = CornerRadius(r, r),
            ),
        )
        moveTo(pointerX - pointerWidth / 2f, pointerHeight)
        lineTo(pointerX, 0f)
        lineTo(pointerX + pointerWidth / 2f, pointerHeight)
        close()
    }
}
