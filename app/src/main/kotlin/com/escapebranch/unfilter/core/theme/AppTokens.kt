package com.escapebranch.unfilter.core.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object AppColors {
    val Black = Color(0xFF000000)
    val White = Color(0xFFFFFFFF)

    val DarkGrey = Color(0xFF1E1E1E)
    val MediumGrey = Color(0xFF757575)
    val LightGrey = Color(0xFFE0E0E0)
    val UltraLightGrey = Color(0xFFF5F5F5)

    val LightBackground = White
    val LightSurface = White
    val LightTextPrimary = Black
    val LightTextSecondary = MediumGrey
    val LightBorder = LightGrey
    val LightPrimary = Black
    val LightOnPrimary = White
    val LightOnSurfaceVariant = Color(0xFF666666)
    val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
    val LightSurfaceContainerLow = Color(0xFFFAFAFA)
    val LightSurfaceContainer = Color(0xFFF6F6F6)
    val LightSurfaceContainerHigh = Color(0xFFF2F2F2)
    val LightSurfaceContainerHighest = Color(0xFFEBEBEB)

    val DarkBackground = Black
    val DarkSurface = DarkGrey
    val DarkTextPrimary = White
    val DarkTextSecondary = Color(0xFFAAAAAA)
    val DarkBorder = Color(0xFF333333)
    val DarkPrimary = White
    val DarkOnPrimary = Black
    val DarkSurfaceContainerLowest = Color(0xFF141414)
    val DarkSurfaceContainerLow = Color(0xFF1A1A1A)
    val DarkSurfaceContainer = Color(0xFF222222)
    val DarkSurfaceContainerHigh = Color(0xFF282828)
    val DarkSurfaceContainerHighest = Color(0xFF323232)
    val DarkOutlineVariant = Color(0xFF888888)

    val SuccessGreen = Color(0xFF4CAF50)
    val ErrorRed = Color(0xFFE53935)
    val WarningOrange = Color(0xFFFF9800)
}

object AppShimmerColors {
    val DarkBase = Color(0xFF303030)
    val DarkHighlight = Color(0xFF424242)
    val LightBase = Color(0xFFE0E0E0)
    val LightHighlight = Color(0xFFFAFAFA)
}

object AppSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val standard = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
    val section = 40.dp
    val sectionLarge = 48.dp
    val contentHorizontal = 20.dp
    val contentVertical = 12.dp
    val bottomSafeArea = 80.dp
}

object AppBorderRadius {
    val sm = 8.dp
    val md = 12.dp
    val standard = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 28.dp
    val circular = 30.dp
    val card = 32.dp
}

object AppOpacity {
    const val VERY_SUBTLE = 0.03f
    const val SUBTLE = 0.05f
    const val LIGHT = 0.1f
    const val LOW = 0.2f
    const val MEDIUM = 0.3f
    const val MEDIUM_HIGH = 0.4f
    const val HALF = 0.5f
    const val HIGH = 0.6f
    const val VERY_HIGH = 0.8f
    const val NEARLY_OPAQUE = 0.9f
}

object AppDurations {
    const val FAST_MS = 200
    const val THEME_SWITCHER_MS = 250
    const val STANDARD_MS = 300
    const val EXTENDED_MS = 400
    const val PROGRESS_BAR_MS = 500
    const val SLOW_MS = 600
    const val SLIDE_IN_MS = 800
    const val SHIMMER_MS = 1500
    const val SNACKBAR_MS = 2000
    const val SNACKBAR_QUICK_MS = 1000
}

object AppMotion {
    val EaseOut = CubicBezierEasing(0.0f, 0.0f, 0.58f, 1.0f)
    val EaseIn = CubicBezierEasing(0.42f, 0.0f, 1.0f, 1.0f)
    val EaseInOut = CubicBezierEasing(0.42f, 0.0f, 0.58f, 1.0f)
    val EaseOutCubic = CubicBezierEasing(0.215f, 0.61f, 0.355f, 1.0f)
    val EaseInOutCubic = CubicBezierEasing(0.645f, 0.045f, 0.355f, 1.0f)
    val EaseOutQuart = CubicBezierEasing(0.165f, 0.84f, 0.44f, 1.0f)
    val EaseOutExpo = CubicBezierEasing(0.19f, 1.0f, 0.22f, 1.0f)
    val EaseInQuad = CubicBezierEasing(0.55f, 0.085f, 0.68f, 0.53f)
    val EaseOutBack = CubicBezierEasing(0.175f, 0.885f, 0.32f, 1.275f)
}

object HomeBlurSigma {
    val STANDARD = 10.dp
    val STRONG = 15.dp
    val PERMISSION = 8.dp
}

object HomeDimensions {
    val toolbarHeight = 56.dp
    val searchBarHeight = 50.dp
    val themeSwitcherHeight = 46.dp
    val drawerWidthWide = 400.dp
    const val DRAWER_WIDTH_FACTOR = 0.85f
    val drawerCornerRadius = 24.dp
    val fabSize = 56.dp
    const val BACK_TO_TOP_THRESHOLD_PX = 300
    val navTileIconSize = 34.dp
    val badgeSize = 10.dp
    val updateBadgeSize = 12.dp
    val collapsedHeaderHeight = 170.dp
    val expandedHeaderHeight = 260.dp
}

object AppDetailsTokens {
    val appIconSize = 100.dp
    val techStackIconSize = 20.dp
    val emptyStateHeight = 130.dp
    val totalUsageOnlyHeight = 180.dp
    val loadingHeight = 340.dp
    val fullChartHeight = 360.dp
    val smallContainerHeight = 120.dp
}

object AnalyticsTokens {
    val centerSpaceRadius = 70.dp
    val sectionRadius = 55.dp
    val sectionRadiusTouched = 65.dp
    const val BADGE_POSITION_OFFSET = 0.98f
    val sectionsSpace = 2.dp
    val chartHeight = 300.dp
    val badgeSm = 20.dp
    val badgeMd = 28.dp
    val badgeLg = 36.dp
    val appIcon = 48.dp
}

object TaskManagerTokens {
    const val REFRESH_INTERVAL_MS = 5000L
    const val SWITCHER_TRANSITION_MS = 800
    val searchBarHeight = 50.dp
    val appIconSize = 40.dp
    val sparklineWidth = 70.dp
    val sparklineHeight = 24.dp
}
