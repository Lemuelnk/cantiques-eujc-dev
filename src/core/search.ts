import {normalizeText} from './text';
import type {CanonicalLanguageCode, DomainId, Hymn, SearchIndexItem, SearchMode} from './types';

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

function matchesQueryByMode(
  item: SearchIndexItem,
  normQuery: string,
  rawTrimmed: string,
  isNumeric: boolean,
  mode: SearchMode,
): boolean {
  if (!normQuery) return true;

  const titleMatch =
    item.normalizedTitle.includes(normQuery) ||
    (isNumeric && item.number.startsWith(rawTrimmed));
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
    const aExactNum = isNumeric && a.number === rawTrimmed ? 3 : 0;
    const bExactNum = isNumeric && b.number === rawTrimmed ? 3 : 0;
    if (aExactNum !== bExactNum) return bExactNum - aExactNum;

    const aTitleStart = a.normalizedTitle.startsWith(normQuery) ? 2 : a.normalizedTitle.includes(normQuery) ? 1 : 0;
    const bTitleStart = b.normalizedTitle.startsWith(normQuery) ? 2 : b.normalizedTitle.includes(normQuery) ? 1 : 0;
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
    const titleMatch =
      item.normalizedTitle.includes(normQuery) ||
      (isNumeric && item.number.startsWith(rawTrimmed));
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
