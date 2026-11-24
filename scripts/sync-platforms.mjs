#!/usr/bin/env node
/**
 * Generate native Android (Kotlin) and iOS (Swift) design token files
 * directly from shared/tokens/design-tokens.json.
 *
 * Usage: node scripts/sync-platforms.mjs
 */

import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const ROOT = path.resolve(__dirname, '..');

const TOKENS_PATH = path.join(ROOT, 'shared', 'tokens', 'design-tokens.json');
const I18N_LANGUAGES_PATH = path.join(ROOT, 'shared', 'i18n', 'languages.json');
const ANDROID_OUT = path.join(ROOT, 'platforms', 'android', 'shared-tokens', 'ThemeTokens.kt');
const IOS_OUT = path.join(ROOT, 'platforms', 'ios', 'SharedTokens', 'ThemeTokens.swift');

function ensureDir(dirPath) {
  fs.mkdirSync(dirPath, { recursive: true });
}

function normalizeColorValue(raw) {
  const s = String(raw || '').trim();
  const hexMatch = s.match(/^#([0-9a-fA-F]{6})$/);
  if (hexMatch) {
    return { kind: 'hex', hex: hexMatch[1].toUpperCase(), argb: `0xFF${hexMatch[1].toUpperCase()}`, alpha: 1 };
  }
  const rgbaMatch = s.match(/^rgba\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)\s*,\s*([0-9.]+)\s*\)$/i);
  if (rgbaMatch) {
    const r = Number(rgbaMatch[1]).toString(16).padStart(2, '0').toUpperCase();
    const g = Number(rgbaMatch[2]).toString(16).padStart(2, '0').toUpperCase();
    const b = Number(rgbaMatch[3]).toString(16).padStart(2, '0').toUpperCase();
    const alphaFloat = Math.max(0, Math.min(1, Number(rgbaMatch[4])));
    const a = Math.round(alphaFloat * 255)
      .toString(16)
      .padStart(2, '0')
      .toUpperCase();
    return { kind: 'rgba', hex: `${r}${g}${b}`, argb: `0x${a}${r}${g}${b}`, alpha: alphaFloat };
  }
  return { kind: 'raw', raw: s };
}

function toPascalCase(key) {
  return String(key)
    .replace(/[-_](\w)/g, (_, c) => c.toUpperCase())
    .replace(/^\w/, (c) => c.toUpperCase());
}

function toCamelCase(key) {
  const p = toPascalCase(key);
  return p.charAt(0).toLowerCase() + p.slice(1);
}

function escapeString(s) {
  return String(s).replace(/\\/g, '\\\\').replace(/"/g, '\\"');
}

function generateKotlin(tokens, i18nConfig) {
  const themeLines = (themeObj) =>
    Object.entries(themeObj)
      .map(([k, v]) => {
        const parsed = normalizeColorValue(v);
        if (parsed.kind === 'hex' || parsed.kind === 'rgba') {
          return `        const val ${toCamelCase(k)}: Long = ${parsed.argb}L`;
        }
        return `        const val ${toCamelCase(k)}: String = "${escapeString(v)}"`;
      })
      .join('\n');

  const formatEntries = tokens.shareCard.formats
    .map(
      (f) =>
        `        ShareFormatToken(id = "${f.id}", width = ${f.width}, height = ${f.height}, label = "${escapeString(f.label)}")`,
    )
    .join(',\n');

  const shareThemeEntries = Object.entries(tokens.shareCard.themes)
    .map(([id, theme]) => {
      const bg = normalizeColorValue(theme.background);
      const ov = normalizeColorValue(theme.overlay);
      const ti = normalizeColorValue(theme.title);
      const tx = normalizeColorValue(theme.text);
      const mu = normalizeColorValue(theme.muted);
      const ac = normalizeColorValue(theme.accent);
      const al = normalizeColorValue(theme.accentLight);
      const rf = normalizeColorValue(theme.refrain);
      const cm = normalizeColorValue(theme.comment);
      return `        "${id}" to ShareThemeToken(
            id = "${id}",
            label = "${escapeString(theme.label)}",
            assetSlug = "${escapeString(theme.assetSlug || id)}",
            logoVariant = "${theme.logoVariant}",
            background = ${bg.argb}L,
            overlay = ${ov.argb}L,
            title = ${ti.argb}L,
            text = ${tx.argb}L,
            muted = ${mu.argb}L,
            accent = ${ac.argb}L,
            accentLight = ${al.argb}L,
            refrain = ${rf.argb}L,
            comment = ${cm.argb}L
        )`;
    })
    .join(',\n');

  const scaleEntries = tokens.typography.textScales
    .map(
      (s) =>
        `        TextScaleToken(id = "${s.id}", label = "${escapeString(s.label)}", multiplier = ${s.multiplier}f)`,
    )
    .join(',\n');

  return `// AUTO-GENERATED FILE — DO NOT EDIT DIRECTLY.
// Source: shared/tokens/design-tokens.json (schemaVersion: ${tokens.schemaVersion})
// Regenerate via: npm run platforms:sync

package com.eujc.cantiques.core.design

object ThemeTokens {
    const val SCHEMA_VERSION: String = "${tokens.schemaVersion}"
    const val BRAND_NAME: String = "${escapeString(tokens.brand.name)}"
    const val BRAND_TAGLINE: String = "${escapeString(tokens.brand.tagline)}"

    object LightColors {
${themeLines(tokens.themes.light)}
    }

    object DarkColors {
${themeLines(tokens.themes.dark)}
    }

    object Typography {
        const val DEFAULT_FONT_ID: String = "${tokens.typography.defaultFont}"
        const val DEFAULT_SCALE: Float = ${tokens.typography.defaultScale}f
        const val LYRICS_BASE_SIZE_SP: Int = ${tokens.typography.lyrics.baseFontSizePx}
        const val LYRICS_LINE_HEIGHT_RATIO: Float = ${tokens.typography.lyrics.lineHeight}f
        const val LYRICS_BLOCK_GAP_DP: Int = ${tokens.typography.lyrics.blockGapPx}
        const val TITLE_SIZE_SP: Int = ${tokens.typography.lyrics.titleFontSizePx}

        val textScales = listOf(
${scaleEntries}
        )
    }

    object Spacing {
        const val XS_DP: Int = ${tokens.spacing.xs}
        const val SM_DP: Int = ${tokens.spacing.sm}
        const val MD_DP: Int = ${tokens.spacing.md}
        const val LG_DP: Int = ${tokens.spacing.lg}
        const val XL_DP: Int = ${tokens.spacing.xl}
        const val XXL_DP: Int = ${tokens.spacing['2xl']}
        const val TOUCH_TARGET_MIN_DP: Int = ${tokens.spacing.touchTargetMinPx}
    }

    object Radii {
        const val SM_DP: Int = ${tokens.radii.sm}
        const val MD_DP: Int = ${tokens.radii.md}
        const val LG_DP: Int = ${tokens.radii.lg}
        const val XL_DP: Int = ${tokens.radii.xl}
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
${(i18nConfig.locales || [])
  .map(
    (l) =>
      `        UiLocaleToken(code = "${escapeString(l.code)}", nativeLabel = "${escapeString(l.nativeLabel)}", englishLabel = "${escapeString(l.englishLabel)}")`,
  )
  .join(',\n')}
    )

    val shareFormats = listOf(
${formatEntries}
    )

    val shareThemes = mapOf(
${shareThemeEntries}
    )
}
`;
}

function generateSwift(tokens, i18nConfig) {
  const swiftColorSpec = (raw) => {
    const parsed = normalizeColorValue(raw);
    if (parsed.kind === 'hex' || parsed.kind === 'rgba') {
      return `HexColor(hex: 0x${parsed.hex}, alpha: ${parsed.alpha})`;
    }
    return `HexColor(hex: 0x000000, alpha: 1.0)`;
  };

  const themeLines = (themeObj) =>
    Object.entries(themeObj)
      .map(([k, v]) => `        public static let ${toCamelCase(k)} = ${swiftColorSpec(v)}`)
      .join('\n');

  const formatEntries = tokens.shareCard.formats
    .map(
      (f) =>
        `        ShareFormatToken(id: "${f.id}", width: ${f.width}, height: ${f.height}, label: "${escapeString(f.label)}")`,
    )
    .join(',\n');

  const shareThemeEntries = Object.entries(tokens.shareCard.themes)
    .map(
      ([id, theme]) => `        "${id}": ShareThemeToken(
            id: "${id}",
            label: "${escapeString(theme.label)}",
            assetSlug: "${escapeString(theme.assetSlug || id)}",
            logoVariant: "${theme.logoVariant}",
            background: ${swiftColorSpec(theme.background)},
            overlay: ${swiftColorSpec(theme.overlay)},
            title: ${swiftColorSpec(theme.title)},
            text: ${swiftColorSpec(theme.text)},
            muted: ${swiftColorSpec(theme.muted)},
            accent: ${swiftColorSpec(theme.accent)},
            accentLight: ${swiftColorSpec(theme.accentLight)},
            refrain: ${swiftColorSpec(theme.refrain)},
            comment: ${swiftColorSpec(theme.comment)}
        )`,
    )
    .join(',\n');

  const scaleEntries = tokens.typography.textScales
    .map(
      (s) =>
        `        TextScaleToken(id: "${s.id}", label: "${escapeString(s.label)}", multiplier: ${s.multiplier})`,
    )
    .join(',\n');

  return `// AUTO-GENERATED FILE — DO NOT EDIT DIRECTLY.
// Source: shared/tokens/design-tokens.json (schemaVersion: ${tokens.schemaVersion})
// Regenerate via: npm run platforms:sync

import Foundation

public enum ThemeTokens {
    public static let schemaVersion = "${tokens.schemaVersion}"
    public static let brandName = "${escapeString(tokens.brand.name)}"
    public static let brandTagline = "${escapeString(tokens.brand.tagline)}"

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
${themeLines(tokens.themes.light)}
    }

    public enum DarkColors {
${themeLines(tokens.themes.dark)}
    }

    public enum Typography {
        public static let defaultFontId = "${tokens.typography.defaultFont}"
        public static let defaultScale: Double = ${tokens.typography.defaultScale}
        public static let lyricsBaseSizePt: Double = ${tokens.typography.lyrics.baseFontSizePx}
        public static let lyricsLineHeightRatio: Double = ${tokens.typography.lyrics.lineHeight}
        public static let lyricsBlockGapPt: Double = ${tokens.typography.lyrics.blockGapPx}
        public static let titleSizePt: Double = ${tokens.typography.lyrics.titleFontSizePx}

        public static let textScales: [TextScaleToken] = [
${scaleEntries}
        ]
    }

    public enum Spacing {
        public static let xs: Double = ${tokens.spacing.xs}
        public static let sm: Double = ${tokens.spacing.sm}
        public static let md: Double = ${tokens.spacing.md}
        public static let lg: Double = ${tokens.spacing.lg}
        public static let xl: Double = ${tokens.spacing.xl}
        public static let xxl: Double = ${tokens.spacing['2xl']}
        public static let touchTargetMinPt: Double = ${tokens.spacing.touchTargetMinPx}
    }

    public enum Radii {
        public static let sm: Double = ${tokens.radii.sm}
        public static let md: Double = ${tokens.radii.md}
        public static let lg: Double = ${tokens.radii.lg}
        public static let xl: Double = ${tokens.radii.xl}
    }

    public static let uiLocales: [UiLocaleToken] = [
${(i18nConfig.locales || [])
  .map(
    (l) =>
      `        UiLocaleToken(code: "${escapeString(l.code)}", nativeLabel: "${escapeString(l.nativeLabel)}", englishLabel: "${escapeString(l.englishLabel)}")`,
  )
  .join(',\n')}
    ]

    public static let shareFormats: [ShareFormatToken] = [
${formatEntries}
    ]

    public static let shareThemes: [String: ShareThemeToken] = [
${shareThemeEntries}
    ]
}
`;
}

function main() {
  if (!fs.existsSync(TOKENS_PATH)) {
    throw new Error(`Fichier introuvable : ${TOKENS_PATH}`);
  }
  const tokens = JSON.parse(fs.readFileSync(TOKENS_PATH, 'utf8'));
  const i18nConfig = fs.existsSync(I18N_LANGUAGES_PATH)
    ? JSON.parse(fs.readFileSync(I18N_LANGUAGES_PATH, 'utf8'))
    : { locales: [] };

  ensureDir(path.dirname(ANDROID_OUT));
  fs.writeFileSync(ANDROID_OUT, generateKotlin(tokens, i18nConfig), 'utf8');

  ensureDir(path.dirname(IOS_OUT));
  fs.writeFileSync(IOS_OUT, generateSwift(tokens, i18nConfig), 'utf8');

  console.log('[sync-platforms] OK: ThemeTokens.kt et ThemeTokens.swift générés depuis shared/tokens/design-tokens.json et shared/i18n/languages.json.');
}

main();
