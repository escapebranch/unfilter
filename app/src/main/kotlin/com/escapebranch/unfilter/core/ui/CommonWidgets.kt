package com.escapebranch.unfilter.core.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BlurMaskFilter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.escapebranch.unfilter.core.theme.AppBorderRadius
import com.escapebranch.unfilter.core.theme.AppDurations
import com.escapebranch.unfilter.core.theme.AppMotion
import com.escapebranch.unfilter.core.theme.AppOpacity
import com.escapebranch.unfilter.core.theme.AppShimmerColors
import com.escapebranch.unfilter.core.theme.AppSpacing
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.engine.AppActionsManager
import com.escapebranch.unfilter.engine.AppIconLoader

val LocalHazeState = compositionLocalOf<HazeState?> { null }

/**
 * Applies real backdrop blur via Haze over scrollable content when a [HazeState]
 * is provided via [LocalHazeState], falling back gracefully to [fallbackColor].
 */
fun Modifier.glassEffect(
    hazeState: HazeState?,
    tintColor: Color,
    blurRadius: Dp = 15.dp,
    backgroundColor: Color = Color.Transparent,
    fallbackColor: Color = tintColor,
): Modifier = if (hazeState != null) {
    this.hazeEffect(
        state = hazeState,
        style = HazeStyle(
            backgroundColor = backgroundColor,
            tint = HazeTint(tintColor),
            blurRadius = blurRadius,
            noiseFactor = 0f,
        ),
    )
} else {
    this.background(fallbackColor)
}

/**
 * Draws a Flutter/Skia-equivalent BoxShadow beneath a composable without the harsh grey
 * edge artifacts of Material elevation shadows. When [clipOutInterior] is true, clips out
 * the interior rounded rect so translucent glass surfaces receive only the outer shadow.
 */
fun Modifier.softShadow(
    color: Color,
    blurRadius: Dp = 10.dp,
    offsetX: Dp = 0.dp,
    offsetY: Dp = 4.dp,
    cornerRadius: Dp = 16.dp,
    spread: Dp = 0.dp,
    isCircle: Boolean = false,
    clipOutInterior: Boolean = false,
): Modifier = drawWithCache {
    if (color.alpha <= 0f) {
        return@drawWithCache onDrawBehind {}
    }
    val blurPx = (blurRadius.toPx() * 0.57735f + 0.5f).coerceAtLeast(0.5f)
    val spreadPx = spread.toPx()
    val dx = offsetX.toPx()
    val dy = offsetY.toPx()
    val colorArgb = color.toArgb()

    val paint = Paint().apply {
        val frameworkPaint = asFrameworkPaint()
        frameworkPaint.color = colorArgb
        frameworkPaint.maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
    }

    val left = dx - spreadPx
    val top = dy - spreadPx
    val right = size.width + dx + spreadPx
    val bottom = size.height + dy + spreadPx
    val radiusPx = cornerRadius.toPx().coerceAtLeast(0f)

    val interiorPath = if (clipOutInterior) {
        Path().apply {
            if (isCircle) {
                addOval(Rect(0f, 0f, size.width, size.height))
            } else {
                addRoundRect(
                    RoundRect(
                        left = 0f,
                        top = 0f,
                        right = size.width,
                        bottom = size.height,
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                    ),
                )
            }
        }
    } else {
        null
    }

    val circleCenter = Offset((left + right) / 2f, (top + bottom) / 2f)
    val circleRadius = (minOf(right - left, bottom - top) / 2f).coerceAtLeast(0f)

    onDrawBehind {
        drawIntoCanvas { canvas ->
            canvas.save()
            if (interiorPath != null) {
                canvas.clipPath(interiorPath, ClipOp.Difference)
            }
            if (isCircle) {
                canvas.drawCircle(
                    center = circleCenter,
                    radius = circleRadius,
                    paint = paint,
                )
            } else {
                canvas.drawRoundRect(
                    left = left,
                    top = top,
                    right = right,
                    bottom = bottom,
                    radiusX = radiusPx,
                    radiusY = radiusPx,
                    paint = paint,
                )
            }
            canvas.restore()
        }
    }
}

@Composable
fun PremiumModalHeader(
    title: String,
    icon: ImageVector,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                    .padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable(onClick = onClose)
                    .padding(8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
        )
    }
}

@Composable
fun SectionContainer(
    modifier: Modifier = Modifier,
    useAltBackground: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(AppBorderRadius.xl)
    val bgColor = when {
        useAltBackground -> MaterialTheme.colorScheme.surface
        isDark -> Color.White.copy(alpha = AppOpacity.SUBTLE)
        else -> Color.Black.copy(alpha = AppOpacity.VERY_SUBTLE)
    }

    val borderMod = if (useAltBackground) {
        Modifier.border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = AppOpacity.LOW),
            shape = shape,
        )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .then(borderMod)
            .padding(AppSpacing.lg),
        content = content,
    )
}

enum class SectionHeaderStyle {
    TITLE,
    LABEL,
    DRAWER,
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    style: SectionHeaderStyle = SectionHeaderStyle.TITLE,
) {
    when (style) {
        SectionHeaderStyle.TITLE -> Text(
            text = title,
            modifier = modifier,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
            ),
        )
        SectionHeaderStyle.LABEL -> Text(
            text = title,
            modifier = modifier,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.5.sp,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = AppOpacity.HIGH),
            ),
        )
        SectionHeaderStyle.DRAWER -> Text(
            text = title,
            modifier = modifier.padding(horizontal = AppSpacing.xs),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.5.sp,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = AppOpacity.HIGH),
            ),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DetailItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
    onCopied: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText(label, value))
                    onCopied?.invoke("Copied $label")
                },
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = AppSpacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                modifier = Modifier.weight(0.38f, fill = false),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = AppOpacity.HIGH),
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(AppSpacing.standard))
            Text(
                text = value,
                modifier = Modifier.weight(0.62f),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = AppOpacity.LIGHT),
            )
        }
    }
}

@Composable
fun StatDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(30.dp)
            .width(1.dp)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = AppOpacity.MEDIUM)),
    )
}

@Composable
fun ExternalLinkTile(
    label: String,
    value: String,
    url: String,
    actionsManager: AppActionsManager,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = AppSpacing.sm)
            .clip(RoundedCornerShape(AppBorderRadius.md))
            .clickable { actionsManager.openUrl(url) }
            .padding(vertical = AppSpacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = AppOpacity.HIGH),
                fontWeight = FontWeight.Medium,
            ),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                ),
            )
            Spacer(modifier = Modifier.width(AppSpacing.xs))
            Icon(
                imageVector = Icons.Rounded.ArrowOutward,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
fun BackToTopFab(
    isVisible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val hazeState = LocalHazeState.current
    val tint = if (isDark) {
        Color.White.copy(alpha = AppOpacity.LIGHT)
    } else {
        Color.Black.copy(alpha = AppOpacity.SUBTLE)
    }
    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier.padding(bottom = 10.dp),
        enter = scaleIn(
            initialScale = 0f,
            animationSpec = tween(AppDurations.STANDARD_MS, easing = AppMotion.EaseOutBack),
        ),
        exit = scaleOut(
            targetScale = 0f,
            animationSpec = tween(AppDurations.STANDARD_MS, easing = AppMotion.EaseOutBack),
        ),
    ) {
        Box(
            modifier = Modifier.padding(
                start = 18.dp,
                top = 12.dp,
                end = AppSpacing.sm,
                bottom = 22.dp,
            ),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .softShadow(
                        color = Color.Black.copy(alpha = 0.08f),
                        blurRadius = 15.dp,
                        offsetY = 6.dp,
                        isCircle = true,
                        clipOutInterior = true,
                    )
                    .clip(CircleShape)
                    .glassEffect(
                        hazeState = hazeState,
                        tintColor = tint,
                        blurRadius = 10.dp,
                        backgroundColor = MaterialTheme.colorScheme.background,
                        fallbackColor = tint,
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = AppOpacity.LIGHT),
                        shape = CircleShape,
                    )
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Back to top",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
    }
}

@Composable
fun TopShadowGradient(modifier: Modifier = Modifier) {
    val isDark = LocalIsDarkTheme.current
    val baseColor = if (isDark) Color.Black else Color.White
    val brush = if (isDark) {
        Brush.verticalGradient(
            0.0f to baseColor.copy(alpha = 0.85f),
            0.2f to baseColor.copy(alpha = 0.65f),
            0.45f to baseColor.copy(alpha = 0.40f),
            0.7f to baseColor.copy(alpha = 0.10f),
            1.0f to Color.Transparent,
        )
    } else {
        Brush.verticalGradient(
            0.0f to baseColor.copy(alpha = 0.75f),
            0.2f to baseColor.copy(alpha = 0.55f),
            0.45f to baseColor.copy(alpha = 0.35f),
            0.7f to baseColor.copy(alpha = 0.10f),
            1.0f to Color.Transparent,
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .background(brush),
    )
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = AppBorderRadius.md,
) {
    val isDark = LocalIsDarkTheme.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = AppDurations.SHIMMER_MS, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_offset",
    )

    val base = if (isDark) AppShimmerColors.DarkBase else AppShimmerColors.LightBase
    val highlight = if (isDark) AppShimmerColors.DarkHighlight else AppShimmerColors.LightHighlight

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(translate, 0f),
                    end = Offset(translate + 300f, 300f),
                ),
            ),
    )
}

@Composable
fun AppIconImage(
    packageName: String,
    iconLoader: AppIconLoader,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    cornerRadius: Dp = 14.dp,
    isCircular: Boolean = false,
    whiteBackdrop: Boolean = false,
    fallbackInitial: String? = null,
    fallbackColor: Color? = null,
) {
    var bitmap by remember(packageName) {
        mutableStateOf<ImageBitmap?>(iconLoader.getCachedImageBitmap(packageName))
    }

    LaunchedEffect(packageName) {
        if (bitmap == null) {
            bitmap = iconLoader.loadImageBitmap(packageName)
        }
    }

    val shape = if (isCircular) CircleShape else RoundedCornerShape(cornerRadius)
    val isDark = LocalIsDarkTheme.current
    val accentColor = fallbackColor ?: MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                when {
                    whiteBackdrop -> Color.White
                    bitmap == null && fallbackInitial != null -> accentColor.copy(alpha = 0.1f)
                    bitmap == null -> if (isDark) {
                        Color.White.copy(alpha = 0.08f)
                    } else {
                        Color.Black.copy(alpha = 0.06f)
                    }
                    else -> Color.Transparent
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = packageName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(shape),
            )
        } else if (!fallbackInitial.isNullOrBlank()) {
            Text(
                text = fallbackInitial.take(1).uppercase(),
                color = accentColor,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.42f).sp,
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Android,
                contentDescription = packageName,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

@Composable
fun StackVectorIcon(
    assetPath: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color? = null,
) {
    AsyncImage(
        model = assetPath,
        contentDescription = contentDescription,
        colorFilter = tint?.let { ColorFilter.tint(it) },
        modifier = modifier,
    )
}

@Composable
fun PremiumSnackbar(
    data: SnackbarData,
    isError: Boolean = false,
) {
    val isDark = LocalIsDarkTheme.current
    val hazeState = LocalHazeState.current
    val iconColor = if (isError) MaterialTheme.colorScheme.error else Color(0xFF4CAF50)
    val bgColor = if (isDark) {
        Color(0xFF1A1A1A).copy(alpha = 0.92f)
    } else {
        Color(0xFFF0F0F0).copy(alpha = 0.92f)
    }
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .clip(shape)
            .glassEffect(
                hazeState = hazeState,
                tintColor = bgColor,
                blurRadius = 10.dp,
                backgroundColor = MaterialTheme.colorScheme.background,
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = AppOpacity.LIGHT),
                shape = shape,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(iconColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = data.visuals.message,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = AppOpacity.NEARLY_OPAQUE),
            ),
        )
        data.visuals.actionLabel?.let { label ->
            Spacer(modifier = Modifier.width(8.dp))
            TextButton(onClick = { data.performAction() }) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
        }
    }
}

@Composable
fun UnfilterTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.sm, vertical = AppSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
            )
        }
        Spacer(modifier = Modifier.width(AppSpacing.xs))
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        actions()
    }
}
