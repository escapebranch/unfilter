package com.escapebranch.unfilter.core.theme

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.ui.unit.dp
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
    secondaryContainer = AppColors.LightPrimary,
    onSecondaryContainer = AppColors.LightOnPrimary,
    tertiary = AppColors.LightPrimary,
    onTertiary = AppColors.LightOnPrimary,
    tertiaryContainer = AppColors.LightPrimary,
    onTertiaryContainer = AppColors.LightOnPrimary,
    background = AppColors.LightBackground,
    onBackground = AppColors.LightTextPrimary,
    surface = AppColors.LightSurface,
    onSurface = AppColors.LightTextPrimary,
    surfaceVariant = AppColors.LightSurface,
    onSurfaceVariant = AppColors.LightTextPrimary,
    surfaceContainerLowest = AppColors.LightSurface,
    surfaceContainerLow = AppColors.LightSurface,
    surfaceContainer = AppColors.LightSurface,
    surfaceContainerHigh = AppColors.LightSurface,
    surfaceContainerHighest = AppColors.LightSurface,
    surfaceDim = AppColors.LightSurface,
    surfaceBright = AppColors.LightBackground,
    inverseSurface = AppColors.LightTextPrimary,
    inverseOnSurface = AppColors.LightSurface,
    inversePrimary = AppColors.LightOnPrimary,
    surfaceTint = Color.Transparent,
    error = AppColors.Black,
    onError = AppColors.White,
    errorContainer = AppColors.Black,
    onErrorContainer = AppColors.White,
    outline = AppColors.LightBorder,
    outlineVariant = AppColors.LightTextPrimary,
)

private val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = AppColors.DarkPrimary,
    onPrimary = AppColors.DarkOnPrimary,
    primaryContainer = AppColors.DarkPrimary,
    onPrimaryContainer = AppColors.DarkOnPrimary,
    secondary = AppColors.DarkPrimary,
    onSecondary = AppColors.DarkOnPrimary,
    secondaryContainer = AppColors.DarkPrimary,
    onSecondaryContainer = AppColors.DarkOnPrimary,
    tertiary = AppColors.DarkPrimary,
    onTertiary = AppColors.DarkOnPrimary,
    tertiaryContainer = AppColors.DarkPrimary,
    onTertiaryContainer = AppColors.DarkOnPrimary,
    background = AppColors.DarkBackground,
    onBackground = AppColors.DarkTextPrimary,
    surface = AppColors.DarkSurface,
    onSurface = AppColors.DarkTextPrimary,
    surfaceVariant = AppColors.DarkSurface,
    onSurfaceVariant = AppColors.DarkTextPrimary,
    surfaceContainerLowest = AppColors.DarkSurface,
    surfaceContainerLow = AppColors.DarkSurface,
    surfaceContainer = AppColors.DarkSurface,
    surfaceContainerHigh = AppColors.DarkSurface,
    surfaceContainerHighest = AppColors.DarkSurface,
    surfaceDim = AppColors.DarkBackground,
    surfaceBright = AppColors.DarkSurface,
    inverseSurface = AppColors.DarkTextPrimary,
    inverseOnSurface = AppColors.DarkSurface,
    inversePrimary = AppColors.DarkOnPrimary,
    surfaceTint = Color.Transparent,
    error = AppColors.White,
    onError = AppColors.Black,
    errorContainer = AppColors.White,
    onErrorContainer = AppColors.Black,
    outline = AppColors.DarkBorder,
    outlineVariant = AppColors.DarkTextPrimary,
)

private val UnfilterShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Matches AppTheme.elevatedButtonTheme / outlinedButtonTheme in Flutter app_theme.dart.
 */
object UnfilterButtonStyle {
    val shape = RoundedCornerShape(8.dp)
    val contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp)
    val textStyle = TextStyle(
        fontFamily = UncutSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
    )

    fun outlinedBorder(onSurface: Color): BorderStroke = BorderStroke(width = 1.5.dp, color = onSurface)
}

/**
 * Matches AppTheme.getTheme() in app_theme.dart (englishLike2021 line heights & letter spacing)
 * with Tamil dynamic glyph scaling:
 * Display: 0.60, Headline: 0.70, Label: 0.75, Body: 0.80.
 */
fun unfilterTypography(
    isTamil: Boolean,
    textColor: Color = Color.Unspecified,
): Typography {
    val displayFactor = if (isTamil) 0.60f else 1.0f
    val headlineFactor = if (isTamil) 0.70f else 1.0f
    val bodyFactor = if (isTamil) 0.80f else 1.0f
    val labelFactor = if (isTamil) 0.75f else 1.0f

    return Typography(
        displayLarge = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (57f * displayFactor).sp,
            lineHeight = (64f * displayFactor).sp,
            letterSpacing = if (isTamil) (-0.2).sp else (-1.5).sp,
            color = textColor,
        ),
        displayMedium = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (45f * displayFactor).sp,
            lineHeight = (52f * displayFactor).sp,
            letterSpacing = if (isTamil) (-0.1).sp else (-0.5).sp,
            color = textColor,
        ),
        displaySmall = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (36f * displayFactor).sp,
            lineHeight = (44f * displayFactor).sp,
            letterSpacing = 0.sp,
            color = textColor,
        ),
        headlineLarge = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (32f * headlineFactor).sp,
            lineHeight = (40f * headlineFactor).sp,
            letterSpacing = 0.sp,
            color = textColor,
        ),
        headlineMedium = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (28f * headlineFactor).sp,
            lineHeight = (36f * headlineFactor).sp,
            letterSpacing = 0.sp,
            color = textColor,
        ),
        headlineSmall = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (24f * headlineFactor).sp,
            lineHeight = (32f * headlineFactor).sp,
            letterSpacing = 0.sp,
            color = textColor,
        ),
        titleLarge = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (22f * bodyFactor).sp,
            lineHeight = (28f * bodyFactor).sp,
            letterSpacing = 0.sp,
            color = textColor,
        ),
        titleMedium = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (16f * bodyFactor).sp,
            lineHeight = (24f * bodyFactor).sp,
            letterSpacing = 0.15.sp,
            color = textColor,
        ),
        titleSmall = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * bodyFactor).sp,
            lineHeight = (20f * bodyFactor).sp,
            letterSpacing = 0.1.sp,
            color = textColor,
        ),
        bodyLarge = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (16f * bodyFactor).sp,
            lineHeight = (24f * bodyFactor).sp,
            letterSpacing = 0.5.sp,
            color = textColor,
        ),
        bodyMedium = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (14f * bodyFactor).sp,
            lineHeight = (20f * bodyFactor).sp,
            letterSpacing = 0.25.sp,
            color = textColor,
        ),
        bodySmall = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (12f * bodyFactor).sp,
            lineHeight = (16f * bodyFactor).sp,
            letterSpacing = 0.4.sp,
            color = textColor,
        ),
        labelLarge = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * labelFactor).sp,
            lineHeight = (20f * labelFactor).sp,
            letterSpacing = 0.1.sp,
            color = textColor,
        ),
        labelMedium = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (12f * labelFactor).sp,
            lineHeight = (16f * labelFactor).sp,
            letterSpacing = 0.5.sp,
            color = textColor,
        ),
        labelSmall = TextStyle(
            fontFamily = UncutSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (11f * labelFactor).sp,
            lineHeight = (16f * labelFactor).sp,
            letterSpacing = 0.5.sp,
            color = textColor,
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
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(
        LocalIsDarkTheme provides isDark,
        LocalContentColor provides colorScheme.onSurface,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = unfilterTypography(isTamil = isTamil),
            shapes = UnfilterShapes,
            content = content,
        )
    }
}
