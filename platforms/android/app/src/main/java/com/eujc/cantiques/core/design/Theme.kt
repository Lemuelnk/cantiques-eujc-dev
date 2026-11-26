package com.eujc.cantiques.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class CantiquesColors(
    val bgPage: Color,
    val bgPageAlt: Color,
    val bgElevated: Color,
    val bgSheet: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val textInverse: Color,
    val accentPrimary: Color,
    val accentPrimarySoft: Color,
    val accentBrass: Color,
    val accentBrassSoft: Color,
    val accentTeal: Color,
    val borderSoft: Color,
    val borderStrong: Color,
    val statusSuccess: Color,
    val statusError: Color,
    val isDark: Boolean,
)

private val LightPalette = CantiquesColors(
    bgPage = Color(ThemeTokens.LightColors.bgPage),
    bgPageAlt = Color(ThemeTokens.LightColors.bgPageAlt),
    bgElevated = Color(ThemeTokens.LightColors.bgElevated),
    bgSheet = Color(ThemeTokens.LightColors.bgSheet),
    textPrimary = Color(ThemeTokens.LightColors.textPrimary),
    textSecondary = Color(ThemeTokens.LightColors.textSecondary),
    textTertiary = Color(ThemeTokens.LightColors.textTertiary),
    textInverse = Color(ThemeTokens.LightColors.textInverse),
    accentPrimary = Color(ThemeTokens.LightColors.accentPrimary),
    accentPrimarySoft = Color(ThemeTokens.LightColors.accentPrimarySoft),
    accentBrass = Color(ThemeTokens.LightColors.accentGoldText),
    accentBrassSoft = Color(ThemeTokens.LightColors.accentGoldSoft),
    accentTeal = Color(ThemeTokens.LightColors.accentTeal),
    borderSoft = Color(ThemeTokens.LightColors.borderSoft),
    borderStrong = Color(ThemeTokens.LightColors.borderStrong),
    statusSuccess = Color(ThemeTokens.LightColors.statusSuccess),
    statusError = Color(ThemeTokens.LightColors.statusError),
    isDark = false,
)

private val DarkPalette = CantiquesColors(
    bgPage = Color(ThemeTokens.DarkColors.bgPage),
    bgPageAlt = Color(ThemeTokens.DarkColors.bgPageAlt),
    bgElevated = Color(ThemeTokens.DarkColors.bgElevated),
    bgSheet = Color(ThemeTokens.DarkColors.bgSheet),
    textPrimary = Color(ThemeTokens.DarkColors.textPrimary),
    textSecondary = Color(ThemeTokens.DarkColors.textSecondary),
    textTertiary = Color(ThemeTokens.DarkColors.textTertiary),
    textInverse = Color(ThemeTokens.DarkColors.textInverse),
    accentPrimary = Color(ThemeTokens.DarkColors.accentPrimary),
    accentPrimarySoft = Color(ThemeTokens.DarkColors.accentPrimarySoft),
    accentBrass = Color(ThemeTokens.DarkColors.accentGoldText),
    accentBrassSoft = Color(ThemeTokens.DarkColors.accentGoldSoft),
    accentTeal = Color(ThemeTokens.DarkColors.accentTeal),
    borderSoft = Color(ThemeTokens.DarkColors.borderSoft),
    borderStrong = Color(ThemeTokens.DarkColors.borderStrong),
    statusSuccess = Color(ThemeTokens.DarkColors.statusSuccess),
    statusError = Color(ThemeTokens.DarkColors.statusError),
    isDark = true,
)

val LocalCantiquesColors = staticCompositionLocalOf { LightPalette }

private val LightM3Scheme = lightColorScheme(
    primary = LightPalette.accentPrimary,
    onPrimary = LightPalette.textInverse,
    primaryContainer = LightPalette.accentPrimarySoft,
    secondary = LightPalette.accentBrass,
    secondaryContainer = LightPalette.accentBrassSoft,
    background = LightPalette.bgPage,
    onBackground = LightPalette.textPrimary,
    surface = LightPalette.bgElevated,
    onSurface = LightPalette.textPrimary,
    surfaceVariant = LightPalette.bgPageAlt,
    onSurfaceVariant = LightPalette.textSecondary,
    outline = LightPalette.borderStrong,
    outlineVariant = LightPalette.borderSoft,
    error = LightPalette.statusError,
)

private val DarkM3Scheme = darkColorScheme(
    primary = DarkPalette.accentPrimary,
    onPrimary = DarkPalette.textInverse,
    primaryContainer = DarkPalette.accentPrimarySoft,
    secondary = DarkPalette.accentBrass,
    secondaryContainer = DarkPalette.accentBrassSoft,
    background = DarkPalette.bgPage,
    onBackground = DarkPalette.textPrimary,
    surface = DarkPalette.bgElevated,
    onSurface = DarkPalette.textPrimary,
    surfaceVariant = DarkPalette.bgPageAlt,
    onSurfaceVariant = DarkPalette.textSecondary,
    outline = DarkPalette.borderStrong,
    outlineVariant = DarkPalette.borderSoft,
    error = DarkPalette.statusError,
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

@Composable
fun CantiquesTheme(
    themePreference: String = "system",
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themePreference) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }

    val palette = if (useDark) DarkPalette else LightPalette
    val scheme = if (useDark) DarkM3Scheme else LightM3Scheme

    CompositionLocalProvider(LocalCantiquesColors provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            content = content,
        )
    }
}
