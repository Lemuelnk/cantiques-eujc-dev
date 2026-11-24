// AUTO-GENERATED FILE — DO NOT EDIT DIRECTLY.
// Source: shared/tokens/design-tokens.json (schemaVersion: 2.0.0)
// Regenerate via: npm run platforms:sync

import Foundation

public enum ThemeTokens {
    public static let schemaVersion = "2.0.0"
    public static let brandName = "Cantiques EUJC"
    public static let brandTagline = "Le recueil dans votre poche"

    public struct HexColor: Sendable, Equatable {
        public let hex: UInt32
        public let alpha: Double

        public init(hex: UInt32, alpha: Double = 1.0) {
            self.hex = hex
            self.alpha = alpha
        }
    }

    public struct TextScaleToken: Sendable, Identifiable {
        public let id: String
        public let label: String
        public let multiplier: Double
    }

    public struct UiLocaleToken: Sendable, Identifiable {
        public var id: String { code }
        public let code: String
        public let nativeLabel: String
        public let englishLabel: String
    }

    public struct ShareFormatToken: Sendable, Identifiable {
        public let id: String
        public let width: Int
        public let height: Int
        public let label: String
    }

    public struct ShareThemeToken: Sendable, Identifiable {
        public let id: String
        public let label: String
        public let assetSlug: String
        public let logoVariant: String
        public let background: HexColor
        public let overlay: HexColor
        public let title: HexColor
        public let text: HexColor
        public let muted: HexColor
        public let accent: HexColor
        public let accentLight: HexColor
        public let refrain: HexColor
        public let comment: HexColor
    }

    public enum LightColors {
        public static let bgPage = HexColor(hex: 0xF7F8FB, alpha: 1)
        public static let bgPageAlt = HexColor(hex: 0xEEF1F7, alpha: 1)
        public static let bgElevated = HexColor(hex: 0xFFFFFF, alpha: 1)
        public static let bgSheet = HexColor(hex: 0xFFFFFF, alpha: 1)
        public static let bgPageTranslucent = HexColor(hex: 0xF7F8FB, alpha: 0.9)
        public static let bgElevatedTranslucent = HexColor(hex: 0xFFFFFF, alpha: 0.78)
        public static let textPrimary = HexColor(hex: 0x101726, alpha: 1)
        public static let textSecondary = HexColor(hex: 0x435066, alpha: 1)
        public static let textTertiary = HexColor(hex: 0x56637A, alpha: 1)
        public static let textInverse = HexColor(hex: 0xF7F8FB, alpha: 1)
        public static let accentPrimary = HexColor(hex: 0x16428B, alpha: 1)
        public static let accentPrimarySoft = HexColor(hex: 0x16428B, alpha: 0.08)
        public static let accentGold = HexColor(hex: 0xC89B47, alpha: 1)
        public static let accentGoldText = HexColor(hex: 0x8E631F, alpha: 1)
        public static let accentGoldSoft = HexColor(hex: 0xC89B47, alpha: 0.14)
        public static let accentTeal = HexColor(hex: 0x2C6B5E, alpha: 1)
        public static let accentDark = HexColor(hex: 0x0F316B, alpha: 1)
        public static let borderSoft = HexColor(hex: 0x101726, alpha: 0.08)
        public static let borderStrong = HexColor(hex: 0x101726, alpha: 0.16)
        public static let shadowSoft = HexColor(hex: 0x101726, alpha: 0.07)
        public static let hoverTeal = HexColor(hex: 0x16428B, alpha: 0.08)
        public static let hoverTealLight = HexColor(hex: 0x16428B, alpha: 0.04)
        public static let statusSuccess = HexColor(hex: 0x1F6F50, alpha: 1)
        public static let statusError = HexColor(hex: 0xB4303A, alpha: 1)
        public static let statusInfo = HexColor(hex: 0x16428B, alpha: 1)
        public static let systemBarColor = HexColor(hex: 0xF7F8FB, alpha: 1)
    }

    public enum DarkColors {
        public static let bgPage = HexColor(hex: 0x0B111D, alpha: 1)
        public static let bgPageAlt = HexColor(hex: 0x121A2B, alpha: 1)
        public static let bgElevated = HexColor(hex: 0x172238, alpha: 1)
        public static let bgSheet = HexColor(hex: 0x172238, alpha: 1)
        public static let bgPageTranslucent = HexColor(hex: 0x0B111D, alpha: 0.9)
        public static let bgElevatedTranslucent = HexColor(hex: 0x172238, alpha: 0.78)
        public static let textPrimary = HexColor(hex: 0xF0F4FA, alpha: 1)
        public static let textSecondary = HexColor(hex: 0xB2BFD4, alpha: 1)
        public static let textTertiary = HexColor(hex: 0x94A2BA, alpha: 1)
        public static let textInverse = HexColor(hex: 0x0B111D, alpha: 1)
        public static let accentPrimary = HexColor(hex: 0x75A4FF, alpha: 1)
        public static let accentPrimarySoft = HexColor(hex: 0x75A4FF, alpha: 0.14)
        public static let accentGold = HexColor(hex: 0xE5BF73, alpha: 1)
        public static let accentGoldText = HexColor(hex: 0xE5BF73, alpha: 1)
        public static let accentGoldSoft = HexColor(hex: 0xE5BF73, alpha: 0.14)
        public static let accentTeal = HexColor(hex: 0x6EC0AE, alpha: 1)
        public static let accentDark = HexColor(hex: 0x75A4FF, alpha: 1)
        public static let borderSoft = HexColor(hex: 0xF0F4FA, alpha: 0.09)
        public static let borderStrong = HexColor(hex: 0xF0F4FA, alpha: 0.18)
        public static let shadowSoft = HexColor(hex: 0x000000, alpha: 0.36)
        public static let hoverTeal = HexColor(hex: 0x75A4FF, alpha: 0.12)
        public static let hoverTealLight = HexColor(hex: 0x75A4FF, alpha: 0.06)
        public static let statusSuccess = HexColor(hex: 0x59C99B, alpha: 1)
        public static let statusError = HexColor(hex: 0xF08088, alpha: 1)
        public static let statusInfo = HexColor(hex: 0x75A4FF, alpha: 1)
        public static let systemBarColor = HexColor(hex: 0x0B111D, alpha: 1)
    }

    public enum Typography {
        public static let defaultFontId = "open-sans"
        public static let defaultScale: Double = 1
        public static let lyricsBaseSizePt: Double = 17
        public static let lyricsLineHeightRatio: Double = 1.68
        public static let lyricsBlockGapPt: Double = 20
        public static let titleSizePt: Double = 26

        public static let textScales: [TextScaleToken] = [
        TextScaleToken(id: "sm", label: "Petit", multiplier: 0.85),
        TextScaleToken(id: "md", label: "Normal", multiplier: 1),
        TextScaleToken(id: "lg", label: "Grand", multiplier: 1.15),
        TextScaleToken(id: "xl", label: "Très grand", multiplier: 1.3)
        ]
    }

    public enum Spacing {
        public static let xs: Double = 4
        public static let sm: Double = 8
        public static let md: Double = 12
        public static let lg: Double = 16
        public static let xl: Double = 20
        public static let xxl: Double = 24
        public static let touchTargetMinPt: Double = 44
    }

    public enum Radii {
        public static let sm: Double = 8
        public static let md: Double = 12
        public static let lg: Double = 16
        public static let xl: Double = 20
    }

    public static let uiLocales: [UiLocaleToken] = [
        UiLocaleToken(code: "fr", nativeLabel: "Français", englishLabel: "French"),
        UiLocaleToken(code: "en", nativeLabel: "English", englishLabel: "English"),
        UiLocaleToken(code: "sw", nativeLabel: "Kiswahili", englishLabel: "Swahili"),
        UiLocaleToken(code: "ln", nativeLabel: "Lingála", englishLabel: "Lingala"),
        UiLocaleToken(code: "kg", nativeLabel: "Kikongo", englishLabel: "Kikongo")
    ]

    public static let shareFormats: [ShareFormatToken] = [
        ShareFormatToken(id: "1:1", width: 1080, height: 1080, label: "Court"),
        ShareFormatToken(id: "4:5", width: 1080, height: 1350, label: "Moyen"),
        ShareFormatToken(id: "3:4", width: 1080, height: 1440, label: "Moyen +"),
        ShareFormatToken(id: "2:3", width: 1080, height: 1620, label: "Long"),
        ShareFormatToken(id: "9:16", width: 1080, height: 1920, label: "Long +"),
        ShareFormatToken(id: "9:17", width: 1080, height: 2040, label: "Très long"),
        ShareFormatToken(id: "9:18", width: 1080, height: 2160, label: "Très long +"),
        ShareFormatToken(id: "9:19", width: 1080, height: 2280, label: "Max")
    ]

    public static let shareThemes: [String: ShareThemeToken] = [
        "cream": ShareThemeToken(
            id: "cream",
            label: "Albâtre & Or",
            assetSlug: "albatre-or",
            logoVariant: "dark",
            background: HexColor(hex: 0xF8F6F0, alpha: 1),
            overlay: HexColor(hex: 0xF8F6F0, alpha: 0.68),
            title: HexColor(hex: 0x102857, alpha: 1),
            text: HexColor(hex: 0x101726, alpha: 1),
            muted: HexColor(hex: 0x48556B, alpha: 1),
            accent: HexColor(hex: 0x16428B, alpha: 1),
            accentLight: HexColor(hex: 0x8E631F, alpha: 1),
            refrain: HexColor(hex: 0x16428B, alpha: 0.08),
            comment: HexColor(hex: 0x48556B, alpha: 1)
        ),
        "midnight": ShareThemeToken(
            id: "midnight",
            label: "Sanctuaire",
            assetSlug: "sanctuaire",
            logoVariant: "white",
            background: HexColor(hex: 0x091326, alpha: 1),
            overlay: HexColor(hex: 0x091326, alpha: 0.58),
            title: HexColor(hex: 0xF5F7FC, alpha: 1),
            text: HexColor(hex: 0xEAEEF7, alpha: 1),
            muted: HexColor(hex: 0xB6C3D8, alpha: 1),
            accent: HexColor(hex: 0xE5BF73, alpha: 1),
            accentLight: HexColor(hex: 0x75A4FF, alpha: 1),
            refrain: HexColor(hex: 0xE5BF73, alpha: 0.15),
            comment: HexColor(hex: 0xB6C3D8, alpha: 1)
        ),
        "forest": ShareThemeToken(
            id: "forest",
            label: "Cèdre",
            assetSlug: "cedre",
            logoVariant: "white",
            background: HexColor(hex: 0x0B1E1B, alpha: 1),
            overlay: HexColor(hex: 0x0B1E1B, alpha: 0.64),
            title: HexColor(hex: 0xF5F7F4, alpha: 1),
            text: HexColor(hex: 0xEBF2ED, alpha: 1),
            muted: HexColor(hex: 0xBDCEC4, alpha: 1),
            accent: HexColor(hex: 0xE5BF73, alpha: 1),
            accentLight: HexColor(hex: 0x6EC0AE, alpha: 1),
            refrain: HexColor(hex: 0xE5BF73, alpha: 0.16),
            comment: HexColor(hex: 0xBDCEC4, alpha: 1)
        ),
        "botanical": ShareThemeToken(
            id: "botanical",
            label: "Lin & Laiton",
            assetSlug: "lin-laiton",
            logoVariant: "dark",
            background: HexColor(hex: 0xF3F0E8, alpha: 1),
            overlay: HexColor(hex: 0xF3F0E8, alpha: 0.68),
            title: HexColor(hex: 0x1B2C26, alpha: 1),
            text: HexColor(hex: 0x18221D, alpha: 1),
            muted: HexColor(hex: 0x4D5C54, alpha: 1),
            accent: HexColor(hex: 0x8E631F, alpha: 1),
            accentLight: HexColor(hex: 0xC89B47, alpha: 1),
            refrain: HexColor(hex: 0x8E631F, alpha: 0.11),
            comment: HexColor(hex: 0x4D5C54, alpha: 1)
        )
    ]
}
