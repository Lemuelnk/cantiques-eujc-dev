import {normalizeText} from './text';
import type {
  CanonicalLanguageCode,
  DomainId,
  Hymn,
  SearchIndexItem,
  SearchMode,
  SearchVersionEntry,
} from './types';

export interface SearchFilterOptions {
  query: string;
  mode: SearchMode;
  domain?: DomainId | '';
  category?: string;
  language?: CanonicalLanguageCode | '';
}

export interface SearchCounts {
  all: number;
  title: number;
  content: number;
}

function matchesFacetFilters(
  item: SearchIndexItem,
  domain?: DomainId | '',
  category?: string,
  language?: CanonicalLanguageCode | '',
): boolean {
  if (domain && item.domain !== domain) return false;
  if (category && !item.categories.includes(category)) return false;
  if (language && !item.languages.some((l) => l.code === language)) return false;
  return true;
}

function itemMatchesTitle(
  item: SearchIndexItem,
  normQuery: string,
  rawTrimmed: string,
  isNumeric: boolean,
): boolean {
  if (item.normalizedTitle.includes(normQuery)) return true;
  if (isNumeric && item.number.startsWith(rawTrimmed)) return true;
  return (
    item.versions?.some(
      (v) =>
        v.normalizedTitle.includes(normQuery) || (isNumeric && v.number.startsWith(rawTrimmed)),
    ) ?? false
  );
}

function titleMatchRank(item: SearchIndexItem, normQuery: string): number {
  if (
    item.normalizedTitle.startsWith(normQuery) ||
    item.versions?.some((v) => v.normalizedTitle.startsWith(normQuery))
  ) {
    return 2;
  }
  if (
    item.normalizedTitle.includes(normQuery) ||
    item.versions?.some((v) => v.normalizedTitle.includes(normQuery))
  ) {
    return 1;
  }
  return 0;
}

export function resolveSearchMatchVersion(
  item: SearchIndexItem,
  query: string,
  language?: CanonicalLanguageCode | '',
): SearchVersionEntry | null {
  const versions = item.versions;
  if (!versions || versions.length === 0) return null;

  if (language) {
    const byLang = versions.find((v) => v.languageCode === language);
    if (byLang) return byLang;
  }

  const rawTrimmed = query.trim();
  const normQ = normalizeText(rawTrimmed);
  if (!normQ) return null;
  const isNumeric = /^\d+$/.test(rawTrimmed);

  const primaryTitleNorm = normalizeText(item.title);
  const primaryMatches =
    primaryTitleNorm.includes(normQ) || (isNumeric && item.number.startsWith(rawTrimmed));
  if (primaryMatches) return null;

  return (
    versions.find(
      (v) => v.normalizedTitle.includes(normQ) || (isNumeric && v.number.startsWith(rawTrimmed)),
    ) || null
  );
}

function matchesQueryByMode(
  item: SearchIndexItem,
  normQuery: string,
  rawTrimmed: string,
  isNumeric: boolean,
  mode: SearchMode,
): boolean {
  if (!normQuery) return true;

  const titleMatch = itemMatchesTitle(item, normQuery, rawTrimmed, isNumeric);
  const contentMatch = item.normalizedLyrics.includes(normQuery);

  if (mode === 'title') return titleMatch;
  if (mode === 'content') return contentMatch;
  return titleMatch || contentMatch;
}

export function filterSearchItems(
  items: SearchIndexItem[],
  options: SearchFilterOptions,
): SearchIndexItem[] {
  const rawTrimmed = options.query.trim();
  const normQuery = normalizeText(rawTrimmed);
  const isNumeric = /^\d+$/.test(rawTrimmed);

  const matched = items.filter(
    (item) =>
      matchesFacetFilters(item, options.domain, options.category, options.language) &&
      matchesQueryByMode(item, normQuery, rawTrimmed, isNumeric, options.mode),
  );

  if (!normQuery) {
    return matched;
  }

  return matched.sort((a, b) => {
    const aExactNum =
      isNumeric && (a.number === rawTrimmed || a.versions?.some((v) => v.number === rawTrimmed))
        ? 3
        : 0;
    const bExactNum =
      isNumeric && (b.number === rawTrimmed || b.versions?.some((v) => v.number === rawTrimmed))
        ? 3
        : 0;
    if (aExactNum !== bExactNum) return bExactNum - aExactNum;

    const aTitleStart = titleMatchRank(a, normQuery);
    const bTitleStart = titleMatchRank(b, normQuery);
    if (aTitleStart !== bTitleStart) return bTitleStart - aTitleStart;

    return (a.position ?? 9999) - (b.position ?? 9999);
  });
}

export function computeSearchCounts(
  items: SearchIndexItem[],
  options: Omit<SearchFilterOptions, 'mode'>,
): SearchCounts {
  const rawTrimmed = options.query.trim();
  const normQuery = normalizeText(rawTrimmed);
  const isNumeric = /^\d+$/.test(rawTrimmed);

  let all = 0;
  let title = 0;
  let content = 0;

  for (const item of items) {
    if (!matchesFacetFilters(item, options.domain, options.category, options.language)) {
      continue;
    }
    if (!normQuery) {
      all++;
      title++;
      content++;
      continue;
    }
    const titleMatch = itemMatchesTitle(item, normQuery, rawTrimmed, isNumeric);
    const contentMatch = item.normalizedLyrics.includes(normQuery);

    if (titleMatch) title++;
    if (contentMatch) content++;
    if (titleMatch || contentMatch) all++;
  }

  return {all, title, content};
}

export type CategorySortMode = 'source' | 'alpha' | 'favorites';

export function sortCategoryHymns(
  hymns: Hymn[],
  sortBy: CategorySortMode,
  favoriteIds: Set<string>,
): Hymn[] {
  const copy = [...hymns];
  if (sortBy === 'alpha') {
    return copy.sort((a, b) => {
      const ta = a.versions?.[0]?.title || a.title || '';
      const tb = b.versions?.[0]?.title || b.title || '';
      return ta.localeCompare(tb, 'fr', {sensitivity: 'base'});
    });
  }
  if (sortBy === 'favorites') {
    return copy.sort((a, b) => {
      const af = favoriteIds.has(a.id) ? 1 : 0;
      const bf = favoriteIds.has(b.id) ? 1 : 0;
      if (af !== bf) return bf - af;
      const pa = a.versions?.[0]?.source?.position ?? 9999;
      const pb = b.versions?.[0]?.source?.position ?? 9999;
      return pa - pb;
    });
  }
  return copy.sort((a, b) => {
    const pa = a.versions?.[0]?.source?.position ?? 9999;
    const pb = b.versions?.[0]?.source?.position ?? 9999;
    return pa - pb;
  });
}
