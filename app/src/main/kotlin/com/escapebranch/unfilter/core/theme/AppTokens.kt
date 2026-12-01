package com.escapebranch.unfilter.core.theme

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

    val DarkBackground = Black
    val DarkSurface = DarkGrey
    val DarkTextPrimary = White
    val DarkTextSecondary = Color(0xFFAAAAAA)
    val DarkBorder = Color(0xFF333333)
    val DarkPrimary = White
    val DarkOnPrimary = Black

    val SuccessGreen = Color(0xFF4CAF50)
    val ErrorRed = Color(0xFFE53935)
    val WarningOrange = Color(0xFFFF9800)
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
    const val STANDARD_MS = 300
    const val EXTENDED_MS = 400
    const val SLOW_MS = 600
    const val SLIDE_IN_MS = 800
    const val SHIMMER_MS = 1500
    const val SNACKBAR_MS = 2000
    const val SNACKBAR_QUICK_MS = 1000
}
