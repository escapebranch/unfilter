package com.escapebranch.unfilter.feature.apps.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTimeFilled
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.PeopleAlt
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.theme.AppBorderRadius
import com.escapebranch.unfilter.core.theme.AppMotion
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.core.ui.AppIconImage
import com.escapebranch.unfilter.core.ui.LocalHazeState
import com.escapebranch.unfilter.core.ui.ShimmerBox
import com.escapebranch.unfilter.core.ui.StackVectorIcon
import com.escapebranch.unfilter.core.ui.glassEffect
import com.escapebranch.unfilter.core.ui.softShadow
import com.escapebranch.unfilter.core.util.Formatters
import com.escapebranch.unfilter.core.util.StackUtils
import com.escapebranch.unfilter.engine.AppCategory
import com.escapebranch.unfilter.engine.AppIconLoader
import com.escapebranch.unfilter.engine.DeviceApp

@Composable
fun AppCard(
    app: DeviceApp,
    iconLoader: AppIconLoader,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val stackColor = StackUtils.getStackColor(app.stack, isDark)
    val cardShape = RoundedCornerShape(AppBorderRadius.standard)
    val chevronShadowColor = if (isDark) {
        Color.Black.copy(alpha = 0.6f)
    } else {
        Color(0xFF9E9E9E).copy(alpha = 0.2f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = cardShape,
            )
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(stackColor.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center,
            ) {
                AppIconImage(
                    packageName = app.packageName,
                    iconLoader = iconLoader,
                    size = 40.dp,
                    isCircular = true,
                    fallbackInitial = app.appName,
                    fallbackColor = stackColor,
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = app.appName,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (app.totalTimeInForeground > 0L) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.AccessTimeFilled,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = Formatters.formatDurationMinutes(app.totalTimeInForeground),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(stackColor.copy(alpha = 0.05f))
                            .border(
                                width = 0.8.dp,
                                color = stackColor.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(20.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StackVectorIcon(
                            assetPath = StackUtils.getStackAssetPath(app.stack),
                            contentDescription = app.stack,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = app.stack,
                            modifier = Modifier.weight(1f, fill = false),
                            color = stackColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .softShadow(
                                color = chevronShadowColor,
                                blurRadius = 10.dp,
                                offsetY = 4.dp,
                                cornerRadius = 10.dp,
                            )
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(10.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppCardSkeleton(modifier: Modifier = Modifier) {
    val cardShape = RoundedCornerShape(AppBorderRadius.standard)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = cardShape,
            )
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
        verticalAlignment = Alignment.Top,
    ) {
        ShimmerBox(modifier = Modifier.size(40.dp), cornerRadius = 20.dp)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            ShimmerBox(modifier = Modifier.fillMaxWidth(0.55f).height(16.dp), cornerRadius = 4.dp)
            Spacer(modifier = Modifier.height(6.dp))
            ShimmerBox(modifier = Modifier.fillMaxWidth(0.75f).height(12.dp), cornerRadius = 4.dp)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShimmerBox(modifier = Modifier.width(86.dp).height(26.dp), cornerRadius = 14.dp)
                ShimmerBox(modifier = Modifier.size(32.dp), cornerRadius = 10.dp)
            }
        }
    }
}

@Composable
fun CategorySlider(
    selectedCategory: AppCategory?,
    onSelectCategory: (AppCategory?) -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = true,
    horizontalPadding: Dp = 20.dp,
) {
    val categories = AppCategory.entries.filter { it != AppCategory.UNKNOWN }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp),
    ) {
        CategoryChip(
            label = "All Apps",
            icon = Icons.Rounded.GridView,
            isSelected = selectedCategory == null,
            isCompact = isCompact,
            onClick = { onSelectCategory(null) },
        )
        for (cat in categories) {
            CategoryChip(
                label = cat.name,
                icon = categoryIcon(cat),
                isSelected = selectedCategory == cat,
                isCompact = isCompact,
                onClick = { onSelectCategory(cat) },
            )
        }
    }
}

@Composable
private fun CategoryChip(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    isCompact: Boolean,
    onClick: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val radius = if (isCompact) 12.dp else 16.dp
    val hPad = if (isCompact) 12.dp else 16.dp
    val vPad = if (isCompact) 8.dp else 10.dp

    val targetBg = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isDark -> MaterialTheme.colorScheme.surface
        else -> Color(0xFFF5F5F5)
    }
    val targetBorder = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
    }
    val bgColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(200, easing = AppMotion.EaseInOut),
        label = "chip_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = targetBorder,
        animationSpec = tween(200, easing = AppMotion.EaseInOut),
        label = "chip_border",
    )

    val fgColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(radius))
            .background(bgColor)
            .border(
                width = 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(radius),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = hPad + 1.dp, vertical = vPad + 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(if (isCompact) 16.dp else 18.dp),
            tint = if (isSelected) fgColor else fgColor.copy(alpha = 0.7f),
        )
        Spacer(modifier = Modifier.width(if (isCompact) 6.dp else 8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                color = fgColor,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = if (isCompact) 11.sp else 13.sp,
            ),
        )
    }
}

private fun categoryIcon(category: AppCategory): ImageVector = when (category) {
    AppCategory.GAME -> Icons.Rounded.SportsEsports
    AppCategory.AUDIO -> Icons.Rounded.Headphones
    AppCategory.VIDEO -> Icons.Rounded.PlayCircleFilled
    AppCategory.IMAGE -> Icons.Rounded.Image
    AppCategory.SOCIAL -> Icons.Rounded.PeopleAlt
    AppCategory.NEWS -> Icons.Rounded.Newspaper
    AppCategory.MAPS -> Icons.Rounded.Map
    AppCategory.PRODUCTIVITY -> Icons.Rounded.CheckCircleOutline
    AppCategory.TOOLS -> Icons.Rounded.Build
    AppCategory.UNKNOWN -> Icons.Rounded.Category
}

@Composable
fun AppCountOverlayBadge(
    count: Int,
    isVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val hazeState = LocalHazeState.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val slideOffsetPx = with(density) { 80.dp.roundToPx() }
    val shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp)
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
    val glassTint = if (isDark) Color.Black.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.60f)
    val fallbackBg = if (isDark) Color.Black.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.85f)

    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier,
        enter = slideInHorizontally(
            initialOffsetX = { -slideOffsetPx },
            animationSpec = tween(500, easing = AppMotion.EaseOutQuart),
        ) + fadeIn(tween(400, delayMillis = 100, easing = AppMotion.EaseOut)),
        exit = slideOutHorizontally(
            targetOffsetX = { -slideOffsetPx },
            animationSpec = tween(500, easing = AppMotion.EaseInQuad),
        ) + fadeOut(tween(250, easing = AppMotion.EaseIn)),
    ) {
        Column(
            modifier = Modifier
                .padding(end = 16.dp, top = 8.dp, bottom = 14.dp)
                .softShadow(
                    color = Color.Black.copy(alpha = 0.10f),
                    blurRadius = 10.dp,
                    offsetX = 2.dp,
                    offsetY = 4.dp,
                    cornerRadius = 12.dp,
                )
                .clip(shape)
                .glassEffect(
                    hazeState = hazeState,
                    tintColor = glassTint,
                    blurRadius = 16.dp,
                    backgroundColor = MaterialTheme.colorScheme.background,
                    fallbackColor = fallbackBg,
                )
                .drawBehind {
                    val r = 12.dp.toPx()
                    val strokePx = 1.dp.toPx()
                    val half = strokePx / 2f
                    val path = Path().apply {
                        moveTo(0f, half)
                        lineTo(size.width - r, half)
                        arcTo(Rect(size.width - 2f * r, half, size.width - half, 2f * r), -90f, 90f, false)
                        lineTo(size.width - half, size.height - r)
                        arcTo(
                            Rect(size.width - 2f * r, size.height - 2f * r, size.width - half, size.height - half),
                            0f,
                            90f,
                            false,
                        )
                        lineTo(0f, size.height - half)
                    }
                    drawPath(path = path, color = borderColor, style = Stroke(width = strokePx))
                }
                .animateContentSize(
                    animationSpec = tween(300, easing = AppMotion.EaseOutExpo),
                    alignment = Alignment.CenterStart,
                )
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.verticalLayout(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedContent(
                    targetState = count,
                    transitionSpec = {
                        (fadeIn(tween(300)) + scaleIn(initialScale = 0f, animationSpec = tween(300)))
                            .togetherWith(fadeOut(tween(300)) + scaleOut(targetScale = 0f, animationSpec = tween(300)))
                    },
                    label = "app_count_badge",
                ) { value ->
                    Text(
                        text = "$value",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.apps),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        letterSpacing = 0.5.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    ),
                )
            }
        }
    }
}

private fun Modifier.verticalLayout(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.height, placeable.width) {
        placeable.place(
            x = -(placeable.width / 2 - placeable.height / 2),
            y = -(placeable.height / 2 - placeable.width / 2),
        )
    }
}.rotate(-90f)
