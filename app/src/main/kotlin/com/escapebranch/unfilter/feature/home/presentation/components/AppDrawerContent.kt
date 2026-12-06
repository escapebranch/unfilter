package com.escapebranch.unfilter.feature.home.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HdrAuto
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.PeopleAlt
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.escapebranch.unfilter.R
import com.escapebranch.unfilter.core.theme.AppThemeMode
import com.escapebranch.unfilter.core.theme.HomeDimensions
import com.escapebranch.unfilter.core.theme.LocalIsDarkTheme
import com.escapebranch.unfilter.core.theme.LocalThemeSwitchHandler
import com.escapebranch.unfilter.core.ui.SectionHeader
import com.escapebranch.unfilter.core.ui.SectionHeaderStyle
import com.escapebranch.unfilter.core.ui.StackVectorIcon
import com.escapebranch.unfilter.core.ui.softShadow
import com.escapebranch.unfilter.engine.AppActionsManager
import com.escapebranch.unfilter.feature.home.data.Contributor

private val R4KHUL_VARIANTS = setOf("r4khul", "Rakhul", "R4KHUL", "rakhul")

@Composable
fun AppDrawerContent(
    themeMode: AppThemeMode,
    appVersion: String,
    isUpdateAvailable: Boolean,
    githubStars: Int?,
    starsLoading: Boolean = false,
    contributors: List<Contributor>,
    contributorsLoading: Boolean,
    contributorsError: Boolean = false,
    actionsManager: AppActionsManager,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onClose: () -> Unit,
    onNavigateLanguage: () -> Unit,
    onNavigateAnalytics: () -> Unit,
    onNavigateStorage: () -> Unit,
    onNavigateTaskManager: () -> Unit,
    onNavigateDeeplinkTester: () -> Unit,
    onNavigateSensorDiagnostics: () -> Unit,
    onNavigatePrivacy: () -> Unit,
    onNavigateAbout: () -> Unit,
    onNavigateSponsors: () -> Unit,
    onNavigateContributors: () -> Unit,
    onReportIssue: () -> Unit,
) {
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val drawerWidth = if (screenWidth > HomeDimensions.drawerWidthWide) {
        HomeDimensions.drawerWidthWide
    } else {
        screenWidth * HomeDimensions.DRAWER_WIDTH_FACTOR
    }

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(drawerWidth)
            .clip(
                RoundedCornerShape(
                    topStart = HomeDimensions.drawerCornerRadius,
                    bottomStart = HomeDimensions.drawerCornerRadius,
                ),
            )
            .background(MaterialTheme.colorScheme.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .safeDrawingPadding(),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = stringResource(R.string.drawer_menu),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp,
                        lineHeight = 26.4.sp,
                    ),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.drawer_settings_info),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                    ),
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(48.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
        ) {
            SectionHeader(
                title = stringResource(R.string.drawer_appearance),
                style = SectionHeaderStyle.DRAWER,
            )
            Spacer(modifier = Modifier.height(8.dp))
            DrawerThemeSwitcher(
                currentTheme = themeMode,
                onSelectTheme = onThemeModeChange,
            )
            Spacer(modifier = Modifier.height(12.dp))
            DrawerNavTile(
                title = stringResource(R.string.choose_language_dialog_title),
                subtitle = stringResource(R.string.choose_language_dialog_subtitle),
                icon = Icons.Rounded.Translate,
                onClick = {
                    onClose()
                    onNavigateLanguage()
                },
            )

            Spacer(modifier = Modifier.height(32.dp))
            SectionHeader(
                title = stringResource(R.string.drawer_insights),
                style = SectionHeaderStyle.DRAWER,
            )
            Spacer(modifier = Modifier.height(12.dp))
            DrawerNavTile(
                title = stringResource(R.string.usage_statistics_title),
                subtitle = stringResource(R.string.usage_statistics_subtitle),
                icon = Icons.Outlined.PieChart,
                onClick = {
                    onClose()
                    onNavigateAnalytics()
                },
            )
            DrawerNavTile(
                title = stringResource(R.string.storage_insights_title),
                subtitle = stringResource(R.string.storage_insights_subtitle),
                icon = Icons.Rounded.SdStorage,
                onClick = {
                    onClose()
                    onNavigateStorage()
                },
            )
            DrawerNavTile(
                title = stringResource(R.string.task_manager_title),
                subtitle = stringResource(R.string.task_manager_subtitle),
                icon = Icons.Rounded.Memory,
                onClick = {
                    onClose()
                    onNavigateTaskManager()
                },
            )

            Spacer(modifier = Modifier.height(24.dp))
            SectionHeader(
                title = stringResource(R.string.drawer_tools),
                style = SectionHeaderStyle.DRAWER,
            )
            Spacer(modifier = Modifier.height(12.dp))
            DrawerNavTile(
                title = stringResource(R.string.deeplink_tester_title),
                subtitle = stringResource(R.string.deeplink_tester_subtitle),
                icon = Icons.Rounded.Link,
                onClick = {
                    onClose()
                    onNavigateDeeplinkTester()
                },
            )
            DrawerNavTile(
                title = stringResource(R.string.sensor_diagnostics_title),
                subtitle = stringResource(R.string.sensor_diagnostics_subtitle),
                icon = Icons.Rounded.Sensors,
                sashText = "BETA",
                onClick = {
                    onClose()
                    onNavigateSensorDiagnostics()
                },
            )

            Spacer(modifier = Modifier.height(24.dp))
            SectionHeader(
                title = stringResource(R.string.drawer_information),
                style = SectionHeaderStyle.DRAWER,
            )
            Spacer(modifier = Modifier.height(12.dp))
            DrawerNavTile(
                title = stringResource(R.string.privacy_security_title),
                subtitle = stringResource(R.string.privacy_security_subtitle),
                icon = Icons.Outlined.Shield,
                onClick = {
                    onClose()
                    onNavigatePrivacy()
                },
            )
            val versionText = "v$appVersion"
            val aboutSubtitle = if (isUpdateAvailable) {
                "$versionText${stringResource(R.string.update_available_badge)}"
            } else {
                versionText
            }
            DrawerNavTile(
                title = stringResource(R.string.drawer_about),
                subtitle = aboutSubtitle,
                icon = Icons.Outlined.Info,
                onClick = {
                    onClose()
                    onNavigateAbout()
                },
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.3f))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(16.dp),
                    )
                    .clickable {
                        onClose()
                        onReportIssue()
                    }
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.BugReport,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.report_issue),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
            SectionHeader(
                title = stringResource(R.string.drawer_community),
                style = SectionHeaderStyle.DRAWER,
            )
            Spacer(modifier = Modifier.height(12.dp))
            DrawerOpenSourceCard(
                stars = githubStars,
                isLoading = starsLoading,
                onClick = { actionsManager.openUrl("https://github.com/r4khul/unfilter") },
            )
            Spacer(modifier = Modifier.height(12.dp))
            DrawerRateAppCard(
                onClick = { actionsManager.openPlayStore("com.escapebranch.unfilter") },
            )
            Spacer(modifier = Modifier.height(12.dp))
            DrawerSponsorCard(
                onViewSponsors = {
                    onClose()
                    onNavigateSponsors()
                },
                onOpenAuthorProfile = { actionsManager.openUrl("https://github.com/r4khul") },
            )
            Spacer(modifier = Modifier.height(12.dp))
            DrawerContributorsCard(
                contributors = contributors,
                isLoading = contributorsLoading,
                hasError = contributorsError,
                onClick = {
                    onClose()
                    onNavigateContributors()
                },
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DrawerThemeSwitcher(
    currentTheme: AppThemeMode,
    onSelectTheme: (AppThemeMode) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val switchHandler = LocalThemeSwitchHandler.current

    val selectedIndex = when (currentTheme) {
        AppThemeMode.LIGHT -> 0
        AppThemeMode.SYSTEM -> 1
        AppThemeMode.DARK -> 2
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(HomeDimensions.themeSwitcherHeight)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.3f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                shape = RoundedCornerShape(24.dp),
            )
            .padding(4.dp),
    ) {
        val segmentWidth = maxWidth / 3f
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = tween(250),
            label = "theme_pill_offset",
        )

        Box(
            modifier = Modifier
                .offset { androidx.compose.ui.unit.IntOffset(indicatorOffset.roundToPx(), 0) }
                .width(segmentWidth)
                .fillMaxHeight()
                .softShadow(
                    color = Color.Black.copy(alpha = 0.08f),
                    blurRadius = 4.dp,
                    offsetY = 2.dp,
                    cornerRadius = 20.dp,
                )
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            listOf(
                Triple(AppThemeMode.LIGHT, Icons.Rounded.WbSunny, stringResource(R.string.theme_light)),
                Triple(AppThemeMode.SYSTEM, Icons.Rounded.HdrAuto, stringResource(R.string.theme_auto)),
                Triple(AppThemeMode.DARK, Icons.Rounded.NightlightRound, stringResource(R.string.theme_dark)),
            ).forEach { (mode, icon, label) ->
                val isSelected = mode == currentTheme
                val iconColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    },
                    animationSpec = tween(200),
                    label = "theme_icon_color",
                )
                var rootPos by remember { mutableStateOf(Offset.Zero) }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .onGloballyPositioned { coords -> rootPos = coords.positionInRoot() }
                        .pointerInput(mode, currentTheme) {
                            detectTapGestures { localOffset ->
                                if (mode == currentTheme) return@detectTapGestures
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                switchHandler(rootPos + localOffset) {
                                    onSelectTheme(mode)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = iconColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerNavTile(
    title: String,
    subtitle: String?,
    icon: ImageVector,
    sashText: String? = null,
    showBadge: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .softShadow(
                color = Color.Black.copy(alpha = 0.01f),
                blurRadius = 10.dp,
                offsetY = 4.dp,
                cornerRadius = 20.dp,
            )
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(20.dp),
                )
                .padding(horizontal = 17.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.4f))
                        .padding(6.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
                }
                if (showBadge) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 2.dp, y = (-2).dp)
                            .size(HomeDimensions.badgeSize)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        lineHeight = 18.sp,
                    ),
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                        ),
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            )
        }

        if (sashText != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-22).dp, y = 8.dp)
                    .rotate(-45f)
                    .width(80.dp)
                    .softShadow(
                        color = Color.Black.copy(alpha = 0.2f),
                        blurRadius = 4.dp,
                        offsetY = 2.dp,
                        cornerRadius = 0.dp,
                    )
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(vertical = 2.5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = sashText.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Black,
                        fontSize = 8.sp,
                        lineHeight = 11.5.sp,
                        letterSpacing = 1.2.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun DrawerOpenSourceCard(
    stars: Int?,
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .softShadow(
                color = Color.Black.copy(alpha = if (isDark) 0.3f else 0.05f),
                blurRadius = 10.dp,
                offsetY = 4.dp,
                cornerRadius = 20.dp,
            )
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(20.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.3f))
                .padding(8.dp),
        ) {
            StackVectorIcon(
                assetPath = "file:///android_asset/vectors/icon_github.svg",
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.how_it_works_open_source_label),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
            )
            Text(
                text = stringResource(R.string.give_astar_on_github),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                ),
            )
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(12.dp),
                )
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(8.dp), strokeWidth = 1.5.dp)
            } else {
                Text(
                    text = stars?.toString() ?: "-",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                )
            }
        }
    }
}

@Composable
private fun DrawerRateAppCard(onClick: () -> Unit) {
    val isDark = LocalIsDarkTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (!isDark) {
                    Modifier.softShadow(
                        color = Color.Black.copy(alpha = 0.03f),
                        blurRadius = 10.dp,
                        offsetY = 4.dp,
                        cornerRadius = 16.dp,
                    )
                } else {
                    Modifier
                },
            )
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (isDark) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerLowest,
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .softShadow(
                    color = Color(0xFFFFA000).copy(alpha = 0.4f),
                    blurRadius = 8.dp,
                    offsetY = 3.dp,
                    cornerRadius = 12.dp,
                )
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFFFD700), Color(0xFFFFA000))))
                .padding(10.dp),
        ) {
            Icon(Icons.Rounded.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.rate_app),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Love the app? Let us know!",
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        )
    }
}

@Composable
private fun DrawerSponsorCard(
    onViewSponsors: () -> Unit,
    onOpenAuthorProfile: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (!isDark) {
                    Modifier.softShadow(
                        color = Color.Black.copy(alpha = 0.03f),
                        blurRadius = 10.dp,
                        offsetY = 4.dp,
                        cornerRadius = 16.dp,
                    )
                } else {
                    Modifier
                },
            )
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (isDark) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerLowest,
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onViewSponsors)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .softShadow(
                    color = Color(0xFFDB61A2).copy(alpha = 0.4f),
                    blurRadius = 8.dp,
                    offsetY = 3.dp,
                    cornerRadius = 12.dp,
                )
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFEC6CB9), Color(0xFFDB61A2))))
                .padding(10.dp),
        ) {
            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.support_project),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.made_by),
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenAuthorProfile)
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = "https://github.com/r4khul.png",
                        contentDescription = "r4khul",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(16.dp).clip(CircleShape),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "r4khul",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = TextDecoration.Underline,
                        ),
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.ArrowOutward,
                        contentDescription = null,
                        modifier = Modifier.size(10.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        )
    }
}

@Composable
private fun DrawerContributorsCard(
    contributors: List<Contributor>,
    isLoading: Boolean,
    hasError: Boolean,
    onClick: () -> Unit,
) {
    val external = contributors.filter { !R4KHUL_VARIANTS.contains(it.login) }
    val subtitle = when {
        isLoading -> stringResource(R.string.common_loading_label)
        hasError -> stringResource(R.string.view_all_contributors)
        external.isEmpty() -> stringResource(R.string.contribute_be_first_external)
        else -> "${external.size} external contributor${if (external.size == 1) "" else "s"}"
    }

    val isDark = LocalIsDarkTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (!isDark) {
                    Modifier.softShadow(
                        color = Color.Black.copy(alpha = 0.03f),
                        blurRadius = 10.dp,
                        offsetY = 4.dp,
                        cornerRadius = 16.dp,
                    )
                } else {
                    Modifier
                },
            )
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (isDark) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerLowest,
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .softShadow(
                    color = Color(0xFF4F46E5).copy(alpha = 0.4f),
                    blurRadius = 8.dp,
                    offsetY = 3.dp,
                    cornerRadius = 12.dp,
                )
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF4F46E5))))
                .padding(10.dp),
        ) {
            Icon(Icons.Rounded.PeopleAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.contributors_title),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            )
        }

        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(32.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
            )
        } else if (hasError) {
            Icon(
                imageVector = Icons.Outlined.People,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
        } else if (external.isEmpty()) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                    .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            }
        } else {
            val topTwo = external.take(2)
            Box(modifier = Modifier.height(36.dp).width(if (topTwo.size > 1) 47.dp else 36.dp)) {
                topTwo.forEachIndexed { idx, contributor ->
                    AsyncImage(
                        model = contributor.avatarUrl,
                        contentDescription = contributor.login,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .offset(x = (idx * 11).dp)
                            .size(36.dp)
                            .softShadow(
                                color = Color.Black.copy(alpha = 0.1f),
                                blurRadius = 4.dp,
                                offsetY = 2.dp,
                                isCircle = true,
                            )
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        )
    }
}
