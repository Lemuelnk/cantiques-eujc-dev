package com.eujc.cantiques.core.design

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.eujc.cantiques.R

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
)

val LoraFamily = FontFamily(
    Font(R.font.lora_regular, FontWeight.Normal),
    Font(R.font.lora_medium, FontWeight.Medium),
    Font(R.font.lora_semibold, FontWeight.SemiBold),
    Font(R.font.lora_bold, FontWeight.Bold),
    Font(R.font.lora_italic, FontWeight.Normal, FontStyle.Italic),
)

val OpenSansFamily = FontFamily(
    Font(R.font.open_sans_regular, FontWeight.Normal),
    Font(R.font.open_sans_medium, FontWeight.Medium),
    Font(R.font.open_sans_semibold, FontWeight.SemiBold),
    Font(R.font.open_sans_bold, FontWeight.Bold),
    Font(R.font.open_sans_italic, FontWeight.Normal, FontStyle.Italic),
)

val AtkinsonFamily = FontFamily(
    Font(R.font.atkinson_hyperlegible_regular, FontWeight.Normal),
    Font(R.font.atkinson_hyperlegible_bold, FontWeight.Bold),
    Font(R.font.atkinson_hyperlegible_italic, FontWeight.Normal, FontStyle.Italic),
)

@Immutable
data class CantiquesFonts(
    val display: FontFamily,
    val ui: FontFamily,
)

private val PwaFonts = CantiquesFonts(
    display = LoraFamily,
    ui = PlusJakartaSansFamily,
)

private val SystemFonts = CantiquesFonts(
    display = FontFamily.Default,
    ui = FontFamily.Default,
)

fun fontsFor(uiFontPreference: String): CantiquesFonts = when (uiFontPreference) {
    "system" -> SystemFonts
    else -> PwaFonts
}

val LocalCantiquesFonts = staticCompositionLocalOf { PwaFonts }
val LocalCantiquesLocale = staticCompositionLocalOf { "fr" }

@Immutable
data class CantiquesColors(
    val bgPage: Color,
    val bgPageAlt: Color,
    val bgElevated: Color,
    val bgSheet: Color,
    val bgPageTranslucent: Color,
    val bgElevatedTranslucent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val textInverse: Color,
    val accentPrimary: Color,
    val accentPrimarySoft: Color,
    val accentBrass: Color,
    val accentBrassBright: Color,
    val accentBrassSoft: Color,
    val accentTeal: Color,
    val accentTealSoft: Color,
    val domainIndigo: Color,
    val domainIndigoSoft: Color,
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
    bgPageTranslucent = Color(ThemeTokens.LightColors.bgPageTranslucent),
    bgElevatedTranslucent = Color(ThemeTokens.LightColors.bgElevatedTranslucent),
    textPrimary = Color(ThemeTokens.LightColors.textPrimary),
    textSecondary = Color(ThemeTokens.LightColors.textSecondary),
    textTertiary = Color(ThemeTokens.LightColors.textTertiary),
    textInverse = Color(ThemeTokens.LightColors.textInverse),
    accentPrimary = Color(ThemeTokens.LightColors.accentPrimary),
    accentPrimarySoft = Color(ThemeTokens.LightColors.accentPrimarySoft),
    accentBrass = Color(ThemeTokens.LightColors.accentGoldText),
    accentBrassBright = Color(ThemeTokens.LightColors.accentGold),
    accentBrassSoft = Color(ThemeTokens.LightColors.accentGoldSoft),
    accentTeal = Color(ThemeTokens.LightColors.accentTeal),
    accentTealSoft = Color(0x1A2C6B5EL),
    domainIndigo = Color(0xFF3B4C86L),
    domainIndigoSoft = Color(0x1A3B4C86L),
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
    bgPageTranslucent = Color(ThemeTokens.DarkColors.bgPageTranslucent),
    bgElevatedTranslucent = Color(ThemeTokens.DarkColors.bgElevatedTranslucent),
    textPrimary = Color(ThemeTokens.DarkColors.textPrimary),
    textSecondary = Color(ThemeTokens.DarkColors.textSecondary),
    textTertiary = Color(ThemeTokens.DarkColors.textTertiary),
    textInverse = Color(ThemeTokens.DarkColors.textInverse),
    accentPrimary = Color(ThemeTokens.DarkColors.accentPrimary),
    accentPrimarySoft = Color(ThemeTokens.DarkColors.accentPrimarySoft),
    accentBrass = Color(ThemeTokens.DarkColors.accentGoldText),
    accentBrassBright = Color(ThemeTokens.DarkColors.accentGold),
    accentBrassSoft = Color(ThemeTokens.DarkColors.accentGoldSoft),
    accentTeal = Color(ThemeTokens.DarkColors.accentTeal),
    accentTealSoft = Color(0x246EC0AEL),
    domainIndigo = Color(0xFF99A8ECL),
    domainIndigoSoft = Color(0x2499A8ECL),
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

private fun buildAppTypography(fonts: CantiquesFonts): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = fonts.display,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = fonts.display,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
    ),
    displaySmall = TextStyle(
        fontFamily = fonts.display,
        fontWeight = FontWeight.Bold,
        fontSize = 27.sp,
        lineHeight = 33.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = fonts.display,
        fontWeight = FontWeight.Bold,
        fontSize = 27.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.2).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = fonts.display,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
        lineHeight = 29.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = fonts.display,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = fonts.display,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = fonts.ui,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = fonts.ui,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = fonts.ui,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = fonts.ui,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = fonts.ui,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = fonts.ui,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = fonts.ui,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = fonts.ui,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.2.sp,
    ),
)

private val PwaTypography = buildAppTypography(PwaFonts)
private val SystemTypography = buildAppTypography(SystemFonts)

fun readerFontFamilyFor(fontPref: String): FontFamily = when (fontPref) {
    "lora" -> LoraFamily
    "atkinson" -> AtkinsonFamily
    "system" -> FontFamily.Default
    else -> OpenSansFamily
}

@Composable
fun CantiquesTheme(
    themePreference: String = "system",
    uiFontPreference: String = "pwa",
    effectiveLocale: String = "fr",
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
    val fonts = fontsFor(uiFontPreference)
    val typography = if (uiFontPreference == "system") SystemTypography else PwaTypography
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(
        LocalCantiquesColors provides palette,
        LocalCantiquesFonts provides fonts,
        LocalCantiquesLocale provides effectiveLocale,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            content = content,
        )
    }
}
