import enDict from '../../shared/i18n/en.json';
import frDict from '../../shared/i18n/fr.json';
import kgDict from '../../shared/i18n/kg.json';
import languagesConfig from '../../shared/i18n/languages.json';
import lnDict from '../../shared/i18n/ln.json';
import swDict from '../../shared/i18n/sw.json';
import type {EffectiveUiLanguage, UiLanguagePreference} from './types';

export interface UiLanguageMeta {
  code: EffectiveUiLanguage;
  nativeLabel: string;
  englishLabel: string;
}

export type TranslationKey = keyof typeof frDict;
export type TranslationVars = Record<string, string | number>;

export const UI_LANGUAGES: UiLanguageMeta[] = languagesConfig.locales as UiLanguageMeta[];

const VALID_LOCALE_CODES = new Set<EffectiveUiLanguage>(['fr', 'en', 'sw', 'ln', 'kg']);
const PARTIAL_LOCALES = new Set<EffectiveUiLanguage>(['sw', 'ln', 'kg']);

const DICTIONARIES: Record<EffectiveUiLanguage, Record<string, string>> = {
  fr: frDict,
  en: enDict,
  sw: swDict,
  ln: lnDict,
  kg: kgDict,
};

const INTL_LOCALES: Record<EffectiveUiLanguage, string> = {
  fr: 'fr-FR',
  en: 'en-US',
  sw: 'sw-CD',
  ln: 'fr-FR',
  kg: 'fr-FR',
};

export function isValidUiLanguage(raw: unknown): raw is UiLanguagePreference {
  return raw === 'system' || VALID_LOCALE_CODES.has(raw as EffectiveUiLanguage);
}

export function isPartialLocale(lang: EffectiveUiLanguage): boolean {
  return PARTIAL_LOCALES.has(lang);
}

export function detectBrowserUiLanguage(): EffectiveUiLanguage {
  if (typeof navigator === 'undefined') return 'fr';
  const candidates = Array.isArray(navigator.languages) && navigator.languages.length > 0
    ? navigator.languages
    : [navigator.language];

  for (const raw of candidates) {
    if (!raw) continue;
    const base = raw.toLowerCase().split(/[-_]/)[0];
    if (base === 'kg' || base === 'kng') return 'kg';
    if (VALID_LOCALE_CODES.has(base as EffectiveUiLanguage)) {
      return base as EffectiveUiLanguage;
    }
  }
  return 'fr';
}

export function resolveUiLanguage(pref?: UiLanguagePreference): EffectiveUiLanguage {
  if (!pref || pref === 'system') {
    return detectBrowserUiLanguage();
  }
  if (VALID_LOCALE_CODES.has(pref)) {
    return pref;
  }
  return 'fr';
}

export function translate(
  lang: EffectiveUiLanguage,
  key: TranslationKey | (string & {}),
  vars?: TranslationVars,
): string {
  const dict = DICTIONARIES[lang] || DICTIONARIES.fr;
  let template = dict[key] ?? DICTIONARIES.fr[key] ?? String(key);
  if (vars) {
    for (const [varName, value] of Object.entries(vars)) {
      template = template.replaceAll(`{${varName}}`, String(value));
    }
  }
  return template;
}

export function formatCount(lang: EffectiveUiLanguage, value: number): string {
  const locale = INTL_LOCALES[lang] || 'fr-FR';
  try {
    return value.toLocaleString(locale);
  } catch {
    return value.toLocaleString('fr-FR');
  }
}
