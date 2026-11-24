import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
} from 'react';
import {
  resolveUiLanguage,
  translate,
  type TranslationKey,
  type TranslationVars,
} from '../core/i18n';
import type {
  CatalogData,
  EffectiveUiLanguage,
  FontPreference,
  SearchIndexItem,
  StatsData,
  StoredHymnRef,
  UserPreferences,
} from '../core/types';
import {loadCatalog, loadSearchIndex, loadStats} from './catalogService';
import {
  buildUserDataExport,
  loadFavorites,
  loadPreferences,
  loadRecents,
  MAX_RECENTS,
  parseUserDataImport,
  saveFavorites,
  savePreferences,
  saveRecents,
} from './storageService';

export interface ToastMessage {
  id: number;
  text: string;
  tone: 'info' | 'success' | 'error';
}

interface AppContextValue {
  catalog: CatalogData | null;
  stats: StatsData | null;
  searchItems: SearchIndexItem[];
  searchLoading: boolean;
  searchError: string | null;
  ensureSearchIndexLoaded: () => Promise<SearchIndexItem[]>;
  preferences: UserPreferences;
  effectiveTheme: 'light' | 'dark';
  uiLanguage: EffectiveUiLanguage;
  t: (key: TranslationKey | (string & {}), vars?: TranslationVars) => string;
  updatePreferences: (patch: Partial<UserPreferences>) => void;
  favorites: StoredHymnRef[];
  favoriteIds: Set<string>;
  toggleFavorite: (id: string, category: string) => boolean;
  isFavorite: (id: string) => boolean;
  clearFavorites: () => void;
  recents: StoredHymnRef[];
  recordRecent: (id: string, category: string) => void;
  clearRecents: () => void;
  exportUserDataJson: () => string;
  importUserDataJson: (raw: string) => void;
  toasts: ToastMessage[];
  showToast: (text: string, tone?: 'info' | 'success' | 'error') => void;
  dismissToast: (id: number) => void;
}

const AppContext = createContext<AppContextValue | null>(null);

const READER_FONT_CSS: Record<FontPreference, string> = {
  system: "-apple-system, BlinkMacSystemFont, 'Segoe UI', 'Helvetica Neue', Arial, sans-serif",
  'open-sans': "'Open Sans', 'Plus Jakarta Sans', sans-serif",
  lora: "'Lora', Georgia, serif",
  atkinson: "'Atkinson Hyperlegible', 'Open Sans', sans-serif",
};

export function AppProvider({children}: {children: React.ReactNode}) {
  const [catalog, setCatalog] = useState<CatalogData | null>(null);
  const [stats, setStats] = useState<StatsData | null>(null);
  const [searchItems, setSearchItems] = useState<SearchIndexItem[]>([]);
  const [searchLoading, setSearchLoading] = useState<boolean>(false);
  const [searchError, setSearchError] = useState<string | null>(null);

  const [preferences, setPreferences] = useState<UserPreferences>(() => loadPreferences());
  const [favorites, setFavorites] = useState<StoredHymnRef[]>(() => loadFavorites());
  const [recents, setRecents] = useState<StoredHymnRef[]>(() => loadRecents());
  const [systemDark, setSystemDark] = useState<boolean>(() =>
    typeof window !== 'undefined'
      ? window.matchMedia?.('(prefers-color-scheme: dark)').matches ?? false
      : false,
  );
  const [toasts, setToasts] = useState<ToastMessage[]>([]);

  const dismissToast = useCallback((id: number) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const showToast = useCallback(
    (text: string, tone: 'info' | 'success' | 'error' = 'info') => {
      const id = Date.now() + Math.floor(Math.random() * 1000);
      setToasts((prev) => [...prev.slice(-2), {id, text, tone}]);
      window.setTimeout(() => {
        dismissToast(id);
      }, 3600);
    },
    [dismissToast],
  );

  // Load lightweight catalog & stats immediately at startup
  useEffect(() => {
    let active = true;
    Promise.all([loadCatalog(), loadStats()])
      .then(([cat, st]) => {
        if (!active) return;
        setCatalog(cat);
        setStats(st);
      })
      .catch((err) => {
        console.error('[AppContext] Failed loading catalog/stats:', err);
      });
    return () => {
      active = false;
    };
  }, []);

  // Listen to OS dark mode changes
  useEffect(() => {
    const mq = window.matchMedia?.('(prefers-color-scheme: dark)');
    if (!mq) return;
    const onChange = (e: MediaQueryListEvent) => setSystemDark(e.matches);
    mq.addEventListener('change', onChange);
    return () => mq.removeEventListener('change', onChange);
  }, []);

  const effectiveTheme: 'light' | 'dark' =
    preferences.theme === 'system' ? (systemDark ? 'dark' : 'light') : preferences.theme;

  const uiLanguage: EffectiveUiLanguage = useMemo(
    () => resolveUiLanguage(preferences.uiLanguage),
    [preferences.uiLanguage],
  );

  const t = useCallback(
    (key: TranslationKey | (string & {}), vars?: TranslationVars) =>
      translate(uiLanguage, key, vars),
    [uiLanguage],
  );

  // Apply theme, language, reader font, and text scale cleanly to document root
  useEffect(() => {
    const root = document.documentElement;
    root.lang = uiLanguage;
    root.classList.toggle('dark', effectiveTheme === 'dark');
    root.dataset.theme = effectiveTheme;
    root.style.setProperty('--reader-scale', String(preferences.textScale));
    root.style.setProperty('--font-reader', READER_FONT_CSS[preferences.font]);
  }, [effectiveTheme, uiLanguage, preferences.textScale, preferences.font]);

  const ensureSearchIndexLoaded = useCallback(async (): Promise<SearchIndexItem[]> => {
    if (searchItems.length > 0) return searchItems;
    setSearchLoading(true);
    setSearchError(null);
    try {
      const idx = await loadSearchIndex();
      setSearchItems(idx.items);
      return idx.items;
    } catch (err) {
      const msg =
        err instanceof Error
          ? err.message
          : 'Impossible de charger l’index des cantiques.';
      setSearchError(msg);
      return [];
    } finally {
      setSearchLoading(false);
    }
  }, [searchItems]);

  const updatePreferences = useCallback((patch: Partial<UserPreferences>) => {
    setPreferences((prev) => {
      const next = {...prev, ...patch};
      savePreferences(next);
      return next;
    });
  }, []);

  const favoriteIds = useMemo(() => new Set(favorites.map((f) => f.id)), [favorites]);

  const isFavorite = useCallback((id: string) => favoriteIds.has(id), [favoriteIds]);

  const toggleFavorite = useCallback(
    (id: string, category: string): boolean => {
      const added = !favoriteIds.has(id);
      setFavorites((prev) => {
        const exists = prev.some((f) => f.id === id);
        const next = exists
          ? prev.filter((f) => f.id !== id)
          : [{id, category, ts: Date.now()}, ...prev];
        saveFavorites(next);
        return next;
      });
      return added;
    },
    [favoriteIds],
  );

  const clearFavorites = useCallback(() => {
    setFavorites([]);
    saveFavorites([]);
  }, []);

  const recordRecent = useCallback((id: string, category: string) => {
    setRecents((prev) => {
      const filtered = prev.filter((r) => r.id !== id);
      const next = [{id, category, ts: Date.now()}, ...filtered].slice(0, MAX_RECENTS);
      saveRecents(next);
      return next;
    });
  }, []);

  const clearRecents = useCallback(() => {
    setRecents([]);
    saveRecents([]);
  }, []);

  const exportUserDataJson = useCallback((): string => {
    return JSON.stringify(buildUserDataExport(preferences, favorites, recents), null, 2);
  }, [preferences, favorites, recents]);

  const importUserDataJson = useCallback((raw: string) => {
    const imported = parseUserDataImport(raw);
    setPreferences(imported.preferences);
    setFavorites(imported.favorites);
    setRecents(imported.recents);
    savePreferences(imported.preferences);
    saveFavorites(imported.favorites);
    saveRecents(imported.recents);
  }, []);

  const value: AppContextValue = {
    catalog,
    stats,
    searchItems,
    searchLoading,
    searchError,
    ensureSearchIndexLoaded,
    preferences,
    effectiveTheme,
    uiLanguage,
    t,
    updatePreferences,
    favorites,
    favoriteIds,
    toggleFavorite,
    isFavorite,
    clearFavorites,
    recents,
    recordRecent,
    clearRecents,
    exportUserDataJson,
    importUserDataJson,
    toasts,
    showToast,
    dismissToast,
  };

  return <AppContext.Provider value={value}>{children}</AppContext.Provider>;
}

export function useApp(): AppContextValue {
  const ctx = useContext(AppContext);
  if (!ctx) {
    throw new Error('useApp must be used inside AppProvider');
  }
  return ctx;
}
