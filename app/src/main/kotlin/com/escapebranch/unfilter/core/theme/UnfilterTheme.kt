package com.escapebranch.unfilter.core.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.escapebranch.unfilter.R

enum class AppThemeMode(val prefValue: String) {
    SYSTEM("ThemeMode.system"),
    LIGHT("ThemeMode.light"),
    DARK("ThemeMode.dark");

    companion object {
        fun fromPref(value: String?): AppThemeMode =
            entries.firstOrNull { it.prefValue == value } ?: SYSTEM
    }
}

val LocalIsDarkTheme = staticCompositionLocalOf { false }

@OptIn(ExperimentalTextApi::class)
val UncutSansFontFamily: FontFamily = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    FontFamily(
        Font(
            resId = R.font.uncut_sans_variable,
            weight = FontWeight.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(400)),
        ),
        Font(
            resId = R.font.uncut_sans_variable,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(500)),
        ),
        Font(
            resId = R.font.uncut_sans_variable,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(600)),
        ),
        Font(
            resId = R.font.uncut_sans_variable,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(700)),
        ),
        Font(
            resId = R.font.uncut_sans_variable,
            weight = FontWeight.ExtraBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(800)),
        ),
        Font(
            resId = R.font.uncut_sans_variable,
            weight = FontWeight.Black,
            variationSettings = FontVariation.Settings(FontVariation.weight(900)),
        ),
    )
} else {
    FontFamily(Font(R.font.uncut_sans_variable, FontWeight.Normal))
}

private val LightColorScheme: ColorScheme = lightColorScheme(
    primary = AppColors.LightPrimary,
    onPrimary = AppColors.LightOnPrimary,
    primaryContainer = AppColors.LightPrimary,
    onPrimaryContainer = AppColors.LightOnPrimary,
    secondary = AppColors.LightPrimary,
    onSecondary = AppColors.LightOnPrimary,
    secondaryContainer = AppColors.LightSurfaceContainerHighest,
    onSecondaryContainer = AppColors.Black,
    tertiary = AppColors.LightPrimary,
    onTertiary = AppColors.LightOnPrimary,
    tertiaryContainer = AppColors.LightPrimary,
    onTertiaryContainer = AppColors.LightOnPrimary,
    background = AppColors.LightBackground,
    onBackground = AppColors.LightTextPrimary,
    surface = AppColors.LightSurface,
    onSurface = AppColors.LightTextPrimary,
    surfaceVariant = AppColors.UltraLightGrey,
    onSurfaceVariant = AppColors.LightOnSurfaceVariant,
    surfaceContainerLowest = AppColors.LightSurfaceContainerLowest,
    surfaceContainerLow = AppColors.LightSurfaceContainerLow,
    surfaceContainer = AppColors.LightSurfaceContainer,
    surfaceContainerHigh = AppColors.LightSurfaceContainerHigh,
    surfaceContainerHighest = AppColors.LightSurfaceContainerHighest,
    surfaceTint = Color.Transparent,
    error = AppColors.Black,
    onError = AppColors.White,
    errorContainer = AppColors.LightGrey,
    onErrorContainer = AppColors.Black,
    outline = AppColors.LightBorder,
    outlineVariant = AppColors.Black,
)

private val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = AppColors.DarkPrimary,
    onPrimary = AppColors.DarkOnPrimary,
    primaryContainer = AppColors.DarkPrimary,
    onPrimaryContainer = AppColors.DarkOnPrimary,
    secondary = AppColors.DarkPrimary,
    onSecondary = AppColors.DarkOnPrimary,
    secondaryContainer = AppColors.DarkSurfaceContainerHighest,
    onSecondaryContainer = AppColors.White,
    tertiary = AppColors.DarkPrimary,
    onTertiary = AppColors.DarkOnPrimary,
    tertiaryContainer = AppColors.DarkPrimary,
    onTertiaryContainer = AppColors.DarkOnPrimary,
    background = AppColors.DarkBackground,
    onBackground = AppColors.DarkTextPrimary,
    surface = AppColors.DarkSurface,
    onSurface = AppColors.DarkTextPrimary,
    surfaceVariant = AppColors.DarkSurfaceContainerHigh,
    onSurfaceVariant = AppColors.DarkTextSecondary,
    surfaceContainerLowest = AppColors.DarkSurfaceContainerLowest,
    surfaceContainerLow = AppColors.DarkSurfaceContainerLow,
    surfaceContainer = AppColors.DarkSurfaceContainer,
    surfaceContainerHigh = AppColors.DarkSurfaceContainerHigh,
    surfaceContainerHighest = AppColors.DarkSurfaceContainerHighest,
    surfaceTint = Color.Transparent,
    error = AppColors.White,
    onError = AppColors.Black,
    errorContainer = AppColors.DarkBorder,
    onErrorContainer = AppColors.White,
    outline = AppColors.DarkBorder,
    outlineVariant = AppColors.DarkOutlineVariant,
)

private val UnfilterShapes = Shapes(
    extraSmall = RoundedCornerShape(AppBorderRadius.sm),
    small = RoundedCornerShape(AppBorderRadius.md),
    medium = RoundedCornerShape(AppBorderRadius.standard),
    large = RoundedCornerShape(AppBorderRadius.xl),
    extraLarge = RoundedCornerShape(AppBorderRadius.card),
)

/**
 * Matches AppTheme.getTheme() in DESIGN.md with Tamil dynamic glyph scaling:
 * Display: 0.60, Headline: 0.70, Label: 0.75, Body: 0.80.
 */
fun unfilterTypography(isTamil: Boolean): Typography {
    val displayFactor = if (isTamil) 0.60f else 1.0f
    val headlineFactor = if (isTamil) 0.70f else 1.0f
    val bodyFactor = if (isTamil) 0.80f else 1.0f
    val labelFactor = if (isTamil) 0.75f else 1.0f

    return Typography(
        displayLarge = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (57f * displayFactor).sp,
            letterSpacing = if (isTamil) (-0.2).sp else (-1.5).sp,
        ),
        displayMedium = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (45f * displayFactor).sp,
            letterSpacing = if (isTamil) (-0.1).sp else (-0.5).sp,
        ),
        displaySmall = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (36f * displayFactor).sp,
        ),
        headlineLarge = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (32f * headlineFactor).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (28f * headlineFactor).sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (24f * headlineFactor).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (22f * bodyFactor).sp,
        ),
        titleMedium = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (16f * bodyFactor).sp,
        ),
        titleSmall = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * bodyFactor).sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (16f * bodyFactor).sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (14f * bodyFactor).sp,
        ),
        bodySmall = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (12f * bodyFactor).sp,
        ),
        labelLarge = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * labelFactor).sp,
        ),
        labelMedium = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (12f * labelFactor).sp,
        ),
        labelSmall = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (11f * labelFactor).sp,
        ),
    )
}

@Composable
fun UnfilterTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    localeCode: String? = null,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val configLocale = LocalConfiguration.current.locales.get(0)?.language
    val effectiveLang = localeCode?.takeIf { it.isNotBlank() } ?: configLocale
    val isTamil = effectiveLang == "ta"

    CompositionLocalProvider(LocalIsDarkTheme provides isDark) {
        MaterialTheme(
            colorScheme = if (isDark) DarkColorScheme else LightColorScheme,
            typography = unfilterTypography(isTamil = isTamil),
            shapes = UnfilterShapes,
            content = content,
        )
    }
}
