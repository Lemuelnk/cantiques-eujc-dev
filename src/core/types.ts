export type DomainId = 'lessons' | 'sunday' | 'prayer' | 'a-classer';

export type CanonicalLanguageCode = 'fr' | 'sw' | 'lua' | 'ln' | 'autres' | 'unknown';

export type ContentBlockType = 'verse' | 'refrain' | 'comment' | 'source_block';

export interface DomainDef {
  id: DomainId;
  label: string;
  description: string;
}

export interface CategoryDef {
  id: string;
  domain: DomainId;
  order: number;
  shortLabel: string;
  title: string;
  label: string;
  status: 'active' | 'planned';
  dataFile: string | null;
  hymnCount: number;
  languages: CanonicalLanguageCode[];
}

export interface CatalogData {
  schemaVersion: string;
  appName: string;
  generatedAt: string;
  domains: DomainDef[];
  categories: CategoryDef[];
}

export interface StatsLanguageItem {
  code: CanonicalLanguageCode;
  label: string;
  rawCodes: string[];
  count: number;
}

export interface StatsData {
  schemaVersion: string;
  generatedAt: string;
  totalEntries: number;
  uniqueHymns: number;
  duplicateHymns: number;
  totalVersions: number;
  activeCategories: number;
  plannedCategories: number;
  activeLessons: number;
  plannedLessons: number;
  knownLanguagesCount: number;
  languages: StatsLanguageItem[];
}

export interface LanguageInfo {
  code: string;
  label: string;
  status?: string;
  detection?: string;
}

export interface ContentBlock {
  id: string;
  type: ContentBlockType;
  number?: string | number | null;
  lines: string[];
}

export interface HymnSource {
  file?: string;
  position?: number | null;
  number?: string | number | null;
  section?: string;
  reference?: string | null;
  updated_from?: string;
}

export type AudioSourceType = 'local_ref' | 'hosted_audio' | 'youtube_ref';
export type AudioVariant = 'vocal' | 'instrumental' | 'choir' | 'accompaniment' | 'other';

export interface AudioTrack {
  id: string;
  title?: string;
  url: string;
  source_type: AudioSourceType;
  language_code?: string;
  duration_sec?: number;
  attribution?: string;
  variant?: AudioVariant;
  mime_type?: string;
  size_bytes?: number;
  bitrate_kbps?: number;
  license?: string;
  rights_verified?: boolean;
  uploaded_at?: string;
  r2_key?: string;
}

export interface HymnVersion {
  id: string;
  language: LanguageInfo;
  title?: string;
  source?: HymnSource;
  taxonomy?: {
    domain?: string;
    category_id?: string;
    category_label?: string;
    lesson_id?: string | null;
    lesson_label?: string | null;
  };
  content: ContentBlock[];
  audio?: AudioTrack[];
}

export interface HymnRedirect {
  from_hymn_id: string;
  from_category_id?: string;
  to_hymn_id: string;
  to_category_id?: string;
  reason?: 'merged' | 'moved_category' | 'deduplicated';
  updated_at?: string;
  report_id?: string;
}

export interface Hymn {
  schema_version?: string;
  id: string;
  title: string;
  status?: string;
  aliases?: string[];
  versions: HymnVersion[];
  audio?: AudioTrack[];
}

export interface CanonicalCorpus {
  schema_version: string;
  corpus_status?: string;
  taxonomy: {
    domain: string;
    category_id: string;
    category_label: string;
    lesson_id: string | null;
    lesson_label: string | null;
  };
  source?: {
    file?: string;
  };
  hymns: Hymn[];
  redirects?: HymnRedirect[];
}

export interface SearchVersionEntry {
  languageCode: CanonicalLanguageCode;
  languageLabel: string;
  title: string;
  normalizedTitle: string;
  number: string;
  previewLine: string;
  hasAudio?: boolean;
  audioCount?: number;
}

export interface SearchIndexItem {
  id: string;
  primaryCategory: string;
  categories: string[];
  domain: DomainId;
  routeKey: string;
  number: string;
  position: number | null;
  title: string;
  normalizedTitle: string;
  languages: Array<{code: CanonicalLanguageCode; label: string}>;
  versionCount: number;
  versions?: SearchVersionEntry[];
  verseCount: number;
  previewLine: string;
  normalizedLyrics: string;
  hasAudio?: boolean;
  audioCount?: number;
}

export interface SearchIndexData {
  schemaVersion: string;
  generatedAt: string;
  totalUniqueHymns: number;
  items: SearchIndexItem[];
}

export type ThemePreference = 'light' | 'dark' | 'system';
export type TextScaleOption = 0.85 | 1 | 1.15 | 1.3;
export type FontPreference = 'system' | 'open-sans' | 'lora' | 'atkinson';
export type EffectiveUiLanguage = 'fr' | 'en' | 'sw' | 'ln' | 'kg';
export type UiLanguagePreference = 'system' | EffectiveUiLanguage;

export interface UserPreferences {
  theme: ThemePreference;
  textScale: TextScaleOption;
  font: FontPreference;
  keepScreenOn: boolean;
  uiLanguage?: UiLanguagePreference;
}

export interface StoredHymnRef {
  id: string;
  category: string;
  ts: number;
}

export interface UserDataExport {
  schemaVersion: string;
  exportedAt: string;
  preferences: UserPreferences;
  favorites: StoredHymnRef[];
  recents: StoredHymnRef[];
}

export type SearchMode = 'all' | 'title' | 'content';

export type ShareFormatId = '1:1' | '4:5' | '3:4' | '2:3' | '9:16' | '9:17' | '9:18' | '9:19';
export type ShareThemeId = 'cream' | 'midnight' | 'forest' | 'botanical';

export type ReportScope =
  | 'cantique'
  | 'liste-lessons'
  | 'liste-cantiques'
  | 'liste-dimanche'
  | 'liste-priere'
  | 'liste-autres'
  | 'global';

export type ReportMode = 'signaler' | 'correction' | 'ajout';

export type ReportType =
  | 'bloc_texte'
  | 'bloc_manquant'
  | 'bloc_a_supprimer'
  | 'blocs_melanges'
  | 'bloc_type_incorrect'
  | 'ordre'
  | 'mauvaise_langue'
  | 'version_mal_rattachee'
  | 'fusion_cantique'
  | 'nouvelle_version'
  | 'titre'
  | 'numero'
  | 'categorie'
  | 'cantiques_melanges'
  | 'cantique_doublon'
  | 'nom_incorrect'
  | 'categorie_manquante'
  | 'categorie_en_trop'
  | 'categorie_ordre'
  | 'cantique_en_trop'
  | 'cantique_ordre'
  | 'nouveau_cantique'
  | 'audio_melodie'
  | 'bug_technique'
  | 'autre';
