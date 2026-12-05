import {isValidUiLanguage} from '../core/i18n';
import type {
  FontPreference,
  StoredHymnRef,
  TextScaleOption,
  ThemePreference,
  UiLanguagePreference,
  UserDataExport,
  UserPreferences,
} from '../core/types';

export const STORAGE_KEYS = {
  preferences: 'cantiques-eujc-preferences',
  favorites: 'cantiques-eujc-favoris',
  recents: 'cantiques-eujc-recents',
} as const;

export const MAX_RECENTS = 20;
export const MAX_FAVORITES = 2000;
export const MAX_IMPORT_BYTES = 512 * 1024;
const MAX_REF_ID_LENGTH = 128;
const MAX_CATEGORY_LENGTH = 64;

export const DEFAULT_PREFERENCES: UserPreferences = {
  theme: 'system',
  textScale: 1,
  font: 'open-sans',
  keepScreenOn: false,
  uiLanguage: 'system',
};

const VALID_THEMES = new Set<ThemePreference>(['light', 'dark', 'system']);
const VALID_SCALES: TextScaleOption[] = [0.85, 1, 1.15, 1.3];
const VALID_FONTS = new Set<FontPreference>(['system', 'open-sans', 'lora', 'atkinson']);

function normalizeScale(raw: unknown): TextScaleOption {
  const num = Number(raw);
  if (VALID_SCALES.includes(num as TextScaleOption)) {
    return num as TextScaleOption;
  }
  return DEFAULT_PREFERENCES.textScale;
}

export function normalizePreferences(raw: unknown): UserPreferences {
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) return {...DEFAULT_PREFERENCES};
  const obj = raw as Record<string, unknown>;
  const theme = VALID_THEMES.has(obj.theme as ThemePreference)
    ? (obj.theme as ThemePreference)
    : DEFAULT_PREFERENCES.theme;
  const font = VALID_FONTS.has(obj.font as FontPreference)
    ? (obj.font as FontPreference)
    : DEFAULT_PREFERENCES.font;
  const uiLanguage: UiLanguagePreference = isValidUiLanguage(obj.uiLanguage)
    ? obj.uiLanguage
    : (DEFAULT_PREFERENCES.uiLanguage ?? 'system');
  return {
    theme,
    textScale: normalizeScale(obj.textScale),
    font,
    keepScreenOn: Boolean(obj.keepScreenOn),
    uiLanguage,
  };
}

export function normalizeHymnRefs(raw: unknown, maxItems?: number): StoredHymnRef[] {
  if (!Array.isArray(raw)) return [];
  const seen = new Set<string>();
  const out: StoredHymnRef[] = [];

  for (const entry of raw) {
    let id = '';
    let category = '';
    let ts = Date.now();

    if (typeof entry === 'string') {
      id = entry.trim();
    } else if (entry && typeof entry === 'object' && !Array.isArray(entry)) {
      const obj = entry as Record<string, unknown>;
      id = typeof obj.id === 'string' ? obj.id.trim() : '';
      category = typeof obj.category === 'string' ? obj.category.trim() : '';
      ts = typeof obj.ts === 'number' && Number.isFinite(obj.ts) ? obj.ts : ts;
    }

    if (!id || id.length > MAX_REF_ID_LENGTH || category.length > MAX_CATEGORY_LENGTH || seen.has(id)) {
      continue;
    }
    seen.add(id);
    out.push({id, category, ts});
  }

  out.sort((a, b) => b.ts - a.ts);
  return typeof maxItems === 'number' ? out.slice(0, maxItems) : out;
}

export function loadPreferences(): UserPreferences {
  try {
    const raw = localStorage.getItem(STORAGE_KEYS.preferences);
    if (!raw) return {...DEFAULT_PREFERENCES};
    return normalizePreferences(JSON.parse(raw));
  } catch {
    return {...DEFAULT_PREFERENCES};
  }
}

export function savePreferences(prefs: UserPreferences): void {
  try {
    localStorage.setItem(STORAGE_KEYS.preferences, JSON.stringify(prefs));
  } catch {
    // Ignore storage quota errors
  }
}

export function loadFavorites(): StoredHymnRef[] {
  try {
    const raw = localStorage.getItem(STORAGE_KEYS.favorites);
    if (!raw) return [];
    const normalized = normalizeHymnRefs(JSON.parse(raw), MAX_FAVORITES);
    localStorage.setItem(STORAGE_KEYS.favorites, JSON.stringify(normalized));
    return normalized;
  } catch {
    return [];
  }
}

export function saveFavorites(items: StoredHymnRef[]): void {
  try {
    localStorage.setItem(STORAGE_KEYS.favorites, JSON.stringify(items.slice(0, MAX_FAVORITES)));
  } catch {
    // Ignore storage quota errors
  }
}

export function loadRecents(): StoredHymnRef[] {
  try {
    const raw = localStorage.getItem(STORAGE_KEYS.recents);
    if (!raw) return [];
    const normalized = normalizeHymnRefs(JSON.parse(raw), MAX_RECENTS);
    localStorage.setItem(STORAGE_KEYS.recents, JSON.stringify(normalized));
    return normalized;
  } catch {
    return [];
  }
}

export function saveRecents(items: StoredHymnRef[]): void {
  try {
    localStorage.setItem(STORAGE_KEYS.recents, JSON.stringify(items.slice(0, MAX_RECENTS)));
  } catch {
    // Ignore storage quota errors
  }
}

export function buildUserDataExport(
  preferences: UserPreferences,
  favorites: StoredHymnRef[],
  recents: StoredHymnRef[],
): UserDataExport {
  return {
    schemaVersion: '2.0.0',
    exportedAt: new Date().toISOString(),
    preferences,
    favorites,
    recents,
  };
}

export function parseUserDataImport(jsonText: string): {
  preferences: UserPreferences;
  favorites: StoredHymnRef[];
  recents: StoredHymnRef[];
} {
  if (typeof jsonText !== 'string' || jsonText.length === 0 || jsonText.length > MAX_IMPORT_BYTES) {
    throw new Error('Fichier de sauvegarde trop volumineux ou vide.');
  }
  const parsed = JSON.parse(jsonText) as Record<string, unknown>;
  if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
    throw new Error('Fichier de sauvegarde invalide.');
  }
  if (
    !('preferences' in parsed) &&
    !('favorites' in parsed) &&
    !('recents' in parsed)
  ) {
    throw new Error('Fichier de sauvegarde invalide.');
  }
  if (
    parsed.schemaVersion !== undefined &&
    (typeof parsed.schemaVersion !== 'string' || parsed.schemaVersion.length > 32)
  ) {
    throw new Error('Version de sauvegarde invalide.');
  }
  return {
    preferences: normalizePreferences(parsed.preferences),
    favorites: normalizeHymnRefs(parsed.favorites, MAX_FAVORITES),
    recents: normalizeHymnRefs(parsed.recents, MAX_RECENTS),
  };
}
