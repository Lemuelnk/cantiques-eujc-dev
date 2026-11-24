// AUTO-GENERATED FILE — DO NOT EDIT DIRECTLY.
// Source: shared/tokens/design-tokens.json (schemaVersion: 2.0.0)
// Regenerate via: npm run platforms:sync

package com.eujc.cantiques.core.design

object ThemeTokens {
    const val SCHEMA_VERSION: String = "2.0.0"
    const val BRAND_NAME: String = "Cantiques EUJC"
    const val BRAND_TAGLINE: String = "Le recueil dans votre poche"

    object LightColors {
        const val bgPage: Long = 0xFFF7F8FBL
        const val bgPageAlt: Long = 0xFFEEF1F7L
        const val bgElevated: Long = 0xFFFFFFFFL
        const val bgSheet: Long = 0xFFFFFFFFL
        const val bgPageTranslucent: Long = 0xE6F7F8FBL
        const val bgElevatedTranslucent: Long = 0xC7FFFFFFL
        const val textPrimary: Long = 0xFF101726L
        const val textSecondary: Long = 0xFF435066L
        const val textTertiary: Long = 0xFF56637AL
        const val textInverse: Long = 0xFFF7F8FBL
        const val accentPrimary: Long = 0xFF16428BL
        const val accentPrimarySoft: Long = 0x1416428BL
        const val accentGold: Long = 0xFFC89B47L
        const val accentGoldText: Long = 0xFF8E631FL
        const val accentGoldSoft: Long = 0x24C89B47L
        const val accentTeal: Long = 0xFF2C6B5EL
        const val accentDark: Long = 0xFF0F316BL
        const val borderSoft: Long = 0x14101726L
        const val borderStrong: Long = 0x29101726L
        const val shadowSoft: Long = 0x12101726L
        const val hoverTeal: Long = 0x1416428BL
        const val hoverTealLight: Long = 0x0A16428BL
        const val statusSuccess: Long = 0xFF1F6F50L
        const val statusError: Long = 0xFFB4303AL
        const val statusInfo: Long = 0xFF16428BL
        const val systemBarColor: Long = 0xFFF7F8FBL
    }

    object DarkColors {
        const val bgPage: Long = 0xFF0B111DL
        const val bgPageAlt: Long = 0xFF121A2BL
        const val bgElevated: Long = 0xFF172238L
        const val bgSheet: Long = 0xFF172238L
        const val bgPageTranslucent: Long = 0xE60B111DL
        const val bgElevatedTranslucent: Long = 0xC7172238L
        const val textPrimary: Long = 0xFFF0F4FAL
        const val textSecondary: Long = 0xFFB2BFD4L
        const val textTertiary: Long = 0xFF94A2BAL
        const val textInverse: Long = 0xFF0B111DL
        const val accentPrimary: Long = 0xFF75A4FFL
        const val accentPrimarySoft: Long = 0x2475A4FFL
        const val accentGold: Long = 0xFFE5BF73L
        const val accentGoldText: Long = 0xFFE5BF73L
        const val accentGoldSoft: Long = 0x24E5BF73L
        const val accentTeal: Long = 0xFF6EC0AEL
        const val accentDark: Long = 0xFF75A4FFL
        const val borderSoft: Long = 0x17F0F4FAL
        const val borderStrong: Long = 0x2EF0F4FAL
        const val shadowSoft: Long = 0x5C000000L
        const val hoverTeal: Long = 0x1F75A4FFL
        const val hoverTealLight: Long = 0x0F75A4FFL
        const val statusSuccess: Long = 0xFF59C99BL
        const val statusError: Long = 0xFFF08088L
        const val statusInfo: Long = 0xFF75A4FFL
        const val systemBarColor: Long = 0xFF0B111DL
    }

    object Typography {
        const val DEFAULT_FONT_ID: String = "open-sans"
        const val DEFAULT_SCALE: Float = 1f
        const val LYRICS_BASE_SIZE_SP: Int = 17
        const val LYRICS_LINE_HEIGHT_RATIO: Float = 1.68f
        const val LYRICS_BLOCK_GAP_DP: Int = 20
        const val TITLE_SIZE_SP: Int = 26

        val textScales = listOf(
        TextScaleToken(id = "sm", label = "Petit", multiplier = 0.85f),
        TextScaleToken(id = "md", label = "Normal", multiplier = 1f),
        TextScaleToken(id = "lg", label = "Grand", multiplier = 1.15f),
        TextScaleToken(id = "xl", label = "Très grand", multiplier = 1.3f)
        )
    }

    object Spacing {
        const val XS_DP: Int = 4
        const val SM_DP: Int = 8
        const val MD_DP: Int = 12
        const val LG_DP: Int = 16
        const val XL_DP: Int = 20
        const val XXL_DP: Int = 24
        const val TOUCH_TARGET_MIN_DP: Int = 44
    }

    object Radii {
        const val SM_DP: Int = 8
        const val MD_DP: Int = 12
        const val LG_DP: Int = 16
        const val XL_DP: Int = 20
    }

    data class TextScaleToken(val id: String, val label: String, val multiplier: Float)

    data class ShareFormatToken(val id: String, val width: Int, val height: Int, val label: String)

    data class ShareThemeToken(
        val id: String,
        val label: String,
        val assetSlug: String,
        val logoVariant: String,
        val background: Long,
        val overlay: Long,
        val title: Long,
        val text: Long,
        val muted: Long,
        val accent: Long,
        val accentLight: Long,
        val refrain: Long,
        val comment: Long
    )

    data class UiLocaleToken(val code: String, val nativeLabel: String, val englishLabel: String)

    val uiLocales = listOf(
        UiLocaleToken(code = "fr", nativeLabel = "Français", englishLabel = "French"),
        UiLocaleToken(code = "en", nativeLabel = "English", englishLabel = "English"),
        UiLocaleToken(code = "sw", nativeLabel = "Kiswahili", englishLabel = "Swahili"),
        UiLocaleToken(code = "ln", nativeLabel = "Lingála", englishLabel = "Lingala"),
        UiLocaleToken(code = "kg", nativeLabel = "Kikongo", englishLabel = "Kikongo")
    )

    val shareFormats = listOf(
        ShareFormatToken(id = "1:1", width = 1080, height = 1080, label = "Court"),
        ShareFormatToken(id = "4:5", width = 1080, height = 1350, label = "Moyen"),
        ShareFormatToken(id = "3:4", width = 1080, height = 1440, label = "Moyen +"),
        ShareFormatToken(id = "2:3", width = 1080, height = 1620, label = "Long"),
        ShareFormatToken(id = "9:16", width = 1080, height = 1920, label = "Long +"),
        ShareFormatToken(id = "9:17", width = 1080, height = 2040, label = "Très long"),
        ShareFormatToken(id = "9:18", width = 1080, height = 2160, label = "Très long +"),
        ShareFormatToken(id = "9:19", width = 1080, height = 2280, label = "Max")
    )

    val shareThemes = mapOf(
        "cream" to ShareThemeToken(
            id = "cream",
            label = "Albâtre & Or",
            assetSlug = "albatre-or",
            logoVariant = "dark",
            background = 0xFFF8F6F0L,
            overlay = 0xADF8F6F0L,
            title = 0xFF102857L,
            text = 0xFF101726L,
            muted = 0xFF48556BL,
            accent = 0xFF16428BL,
            accentLight = 0xFF8E631FL,
            refrain = 0x1416428BL,
            comment = 0xFF48556BL
        ),
        "midnight" to ShareThemeToken(
            id = "midnight",
            label = "Sanctuaire",
            assetSlug = "sanctuaire",
            logoVariant = "white",
            background = 0xFF091326L,
            overlay = 0x94091326L,
            title = 0xFFF5F7FCL,
            text = 0xFFEAEEF7L,
            muted = 0xFFB6C3D8L,
            accent = 0xFFE5BF73L,
            accentLight = 0xFF75A4FFL,
            refrain = 0x26E5BF73L,
            comment = 0xFFB6C3D8L
        ),
        "forest" to ShareThemeToken(
            id = "forest",
            label = "Cèdre",
            assetSlug = "cedre",
            logoVariant = "white",
            background = 0xFF0B1E1BL,
            overlay = 0xA30B1E1BL,
            title = 0xFFF5F7F4L,
            text = 0xFFEBF2EDL,
            muted = 0xFFBDCEC4L,
            accent = 0xFFE5BF73L,
            accentLight = 0xFF6EC0AEL,
            refrain = 0x29E5BF73L,
            comment = 0xFFBDCEC4L
        ),
        "botanical" to ShareThemeToken(
            id = "botanical",
            label = "Lin & Laiton",
            assetSlug = "lin-laiton",
            logoVariant = "dark",
            background = 0xFFF3F0E8L,
            overlay = 0xADF3F0E8L,
            title = 0xFF1B2C26L,
            text = 0xFF18221DL,
            muted = 0xFF4D5C54L,
            accent = 0xFF8E631FL,
            accentLight = 0xFFC89B47L,
            refrain = 0x1C8E631FL,
            comment = 0xFF4D5C54L
        )
    )
}
