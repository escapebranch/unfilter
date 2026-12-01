package com.escapebranch.unfilter.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.theme.AppMotion
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay

@Immutable
data class PremiumAppBarMenuAction(
    val icon: ImageVector,
    val label: String,
    val isSelected: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
fun PremiumAppBar(
    title: String,
    onBack: (() -> Unit)? = null,
    onResync: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    menuActions: List<PremiumAppBarMenuAction> = emptyList(),
    isScrolling: Boolean = false,
    isFixed: Boolean = false,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val slideOffsetPx = with(density) { 24.dp.roundToPx() }

    var isVisible by remember { mutableStateOf(true) }
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(isScrolling, isFixed) {
        if (isFixed) {
            isVisible = true
        } else if (isScrolling) {
            menuExpanded = false
            isVisible = false
        } else {
            delay(120)
            isVisible = true
        }
    }

    val hasMenu = onResync != null || onShare != null || menuActions.isNotEmpty()
    val pillBg = if (isDark) Color(0xEB212121) else Color(0xEBF4F4F4)
    val pillShape = RoundedCornerShape(20.dp)

    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = statusTop + 8.dp, start = 16.dp, end = 16.dp, bottom = 8.dp),
        enter = fadeIn(tween(200, easing = AppMotion.EaseOutQuart)) +
            slideInVertically(tween(250, easing = AppMotion.EaseOutQuart)) { -slideOffsetPx },
        exit = fadeOut(tween(200, easing = AppMotion.EaseOutQuart)) +
            slideOutVertically(tween(250, easing = AppMotion.EaseOutQuart)) { -slideOffsetPx },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .softShadow(
                    color = Color.Black.copy(alpha = 0.05f),
                    blurRadius = 10.dp,
                    offsetY = 4.dp,
                    cornerRadius = 20.dp,
                )
                .clip(pillShape)
                .background(pillBg)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    shape = pillShape,
                )
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            Text(
                text = title,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            actions()

            if (hasMenu) {
                Spacer(modifier = Modifier.width(8.dp))
                Box {
                    IconButton(
                        onClick = { menuExpanded = !menuExpanded },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = if (menuExpanded) Icons.Rounded.Close else Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.premium_app_bar_menu_tooltip),
                            modifier = Modifier.size(22.dp),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    val menuWidth = if (menuActions.isNotEmpty()) 180.dp else 160.dp
                    val menuContainerColor = if (isDark) {
                        Color(0xEB1A1A1A)
                    } else {
                        Color(0xEBF0F0F0)
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        offset = DpOffset(0.dp, 8.dp),
                        shape = RoundedCornerShape(18.dp),
                        containerColor = menuContainerColor,
                        tonalElevation = 0.dp,
                        shadowElevation = 10.dp,
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                        ),
                    ) {
                        Column(modifier = Modifier.width(menuWidth)) {
                            if (menuActions.isNotEmpty()) {
                                menuActions.forEachIndexed { index, action ->
                                    OverlayMenuItemRow(
                                        icon = action.icon,
                                        label = action.label,
                                        isSelected = action.isSelected,
                                        onClick = {
                                            menuExpanded = false
                                            action.onClick()
                                        },
                                    )
                                    if (index < menuActions.lastIndex) {
                                        HorizontalDivider(
                                            thickness = 1.dp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                        )
                                    }
                                }
                            } else {
                                if (onResync != null) {
                                    OverlayMenuItemRow(
                                        icon = Icons.Rounded.Sync,
                                        label = stringResource(R.string.premium_app_bar_resync_app),
                                        onClick = {
                                            menuExpanded = false
                                            onResync()
                                        },
                                    )
                                }
                                if (onResync != null && onShare != null) {
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                    )
                                }
                                if (onShare != null) {
                                    OverlayMenuItemRow(
                                        icon = Icons.Rounded.IosShare,
                                        label = stringResource(R.string.premium_app_bar_share),
                                        onClick = {
                                            menuExpanded = false
                                            onShare()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (onBack != null) {
                // Keep title visually centered when no actions/menu are present
                Spacer(modifier = Modifier.width(36.dp))
            }
        }
    }
}

@Composable
private fun OverlayMenuItemRow(
    icon: ImageVector,
    label: String,
    isSelected: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                .padding(6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
