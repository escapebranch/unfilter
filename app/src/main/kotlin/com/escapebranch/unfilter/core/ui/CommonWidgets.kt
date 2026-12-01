package com.escapebranch.unfilter.core.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.escapebranch.unfilter.core.theme.AppBorderRadius
import com.escapebranch.unfilter.core.theme.AppColors
import com.escapebranch.unfilter.core.theme.AppDurations
import com.escapebranch.unfilter.core.theme.AppOpacity
import com.escapebranch.unfilter.core.theme.AppSpacing
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.engine.AppActionsManager
import com.escapebranch.unfilter.engine.AppIconLoader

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
                modifier = Modifier.weight(0.38f),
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
    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier.padding(bottom = AppSpacing.xl, end = AppSpacing.sm),
        enter = scaleIn(animationSpec = spring(dampingRatio = 0.65f)) + fadeIn(),
        exit = scaleOut(animationSpec = tween(AppDurations.STANDARD_MS)) + fadeOut(),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(
                    if (isDark) Color.White.copy(alpha = AppOpacity.LIGHT)
                    else Color.Black.copy(alpha = AppOpacity.SUBTLE),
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

@Composable
fun TopShadowGradient(modifier: Modifier = Modifier) {
    val isDark = LocalIsDarkTheme.current
    val baseColor = if (isDark) Color.Black else Color.White
    val colors = if (isDark) {
        listOf(
            baseColor.copy(alpha = 0.85f),
            baseColor.copy(alpha = 0.65f),
            baseColor.copy(alpha = 0.40f),
            baseColor.copy(alpha = 0.10f),
            Color.Transparent,
        )
    } else {
        listOf(
            baseColor.copy(alpha = 0.75f),
            baseColor.copy(alpha = 0.55f),
            baseColor.copy(alpha = 0.35f),
            baseColor.copy(alpha = 0.10f),
            Color.Transparent,
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .background(Brush.verticalGradient(colors = colors)),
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

    val base = if (isDark) Color(0xFF1A1A1A) else Color(0xFFEBEBEB)
    val highlight = if (isDark) Color(0xFF2B2B2B) else Color(0xFFF8F8F8)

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
) {
    var bitmap by remember(packageName) {
        mutableStateOf<ImageBitmap?>(iconLoader.getCachedImageBitmap(packageName))
    }

    LaunchedEffect(packageName) {
        if (bitmap == null) {
            bitmap = iconLoader.loadImageBitmap(packageName)
        }
    }

    val shape = RoundedCornerShape(cornerRadius)
    val isDark = LocalIsDarkTheme.current

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!,
            contentDescription = packageName,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(shape),
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(
                    if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                ),
            contentAlignment = Alignment.Center,
        ) {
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
    val iconColor = if (isError) AppColors.ErrorRed else AppColors.SuccessGreen
    val bgColor = if (isDark) Color(0xEB1A1A1A) else Color(0xEBF0F0F0)

    Row(
        modifier = Modifier
            .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.standard)
            .clip(RoundedCornerShape(AppBorderRadius.md))
            .background(bgColor)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = AppOpacity.LIGHT),
                shape = RoundedCornerShape(AppBorderRadius.md),
            )
            .padding(horizontal = AppSpacing.standard, vertical = 14.dp),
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
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircleOutline,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(AppSpacing.md))
        Text(
            text = data.visuals.message,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = AppOpacity.NEARLY_OPAQUE),
            ),
        )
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
