import {computeRouteKey} from '../core/text';
import type {CanonicalCorpus, CatalogData, Hymn, SearchIndexData, StatsData} from '../core/types';

let catalogPromise: Promise<CatalogData> | null = null;
let statsPromise: Promise<StatsData> | null = null;
let searchIndexPromise: Promise<SearchIndexData> | null = null;
const corpusPromises = new Map<string, Promise<CanonicalCorpus>>();

async function fetchJson<T>(url: string): Promise<T> {
  const res = await fetch(url);
  if (!res.ok) {
    throw new Error(`Impossible de charger ${url} (${res.status})`);
  }
  return (await res.json()) as T;
}

export function loadCatalog(): Promise<CatalogData> {
  if (!catalogPromise) {
    catalogPromise = fetchJson<CatalogData>('/data/catalog.json').catch((err) => {
      catalogPromise = null;
      throw err;
    });
  }
  return catalogPromise;
}

export function loadStats(): Promise<StatsData> {
  if (!statsPromise) {
    statsPromise = fetchJson<StatsData>('/data/stats.json').catch((err) => {
      statsPromise = null;
      throw err;
    });
  }
  return statsPromise;
}

export function loadSearchIndex(): Promise<SearchIndexData> {
  if (!searchIndexPromise) {
    searchIndexPromise = fetchJson<SearchIndexData>('/data/search-index.json').catch((err) => {
      searchIndexPromise = null;
      throw err;
    });
  }
  return searchIndexPromise;
}

export async function loadCorpusByCategory(categoryId: string): Promise<CanonicalCorpus> {
  if (corpusPromises.has(categoryId)) {
    return corpusPromises.get(categoryId)!;
  }
  const promise = (async () => {
    const catalog = await loadCatalog();
    const cat = catalog.categories.find((c) => c.id === categoryId && c.status === 'active');
    if (!cat || !cat.dataFile) {
      throw new Error(`Catégorie introuvable ou à venir : ${categoryId}`);
    }
    return fetchJson<CanonicalCorpus>(`/data/${cat.dataFile}`);
  })().catch((err) => {
    corpusPromises.delete(categoryId);
    throw err;
  });
  corpusPromises.set(categoryId, promise);
  return promise;
}

export interface HymnCorpusMatch {
  hymn: Hymn | null;
  index: number;
  routeKey: string;
  redirect?: {
    categoryId: string;
    hymnId: string;
  };
}

export function findHymnInCorpus(
  corpus: CanonicalCorpus,
  routeKeyOrId: string,
): HymnCorpusMatch | null {
  const hymns = corpus.hymns || [];
  for (let i = 0; i < hymns.length; i++) {
    const hymn = hymns[i];
    const rk = computeRouteKey(hymn, hymns);
    if (hymn.id === routeKeyOrId || rk === routeKeyOrId) {
      return {hymn, index: i, routeKey: rk};
    }
  }
  for (let i = 0; i < hymns.length; i++) {
    const hymn = hymns[i];
    if (Array.isArray(hymn.aliases) && hymn.aliases.includes(routeKeyOrId)) {
      return {hymn, index: i, routeKey: computeRouteKey(hymn, hymns)};
    }
  }
  const redirectEntry = (corpus.redirects || []).find(
    (entry) => entry.from_hymn_id === routeKeyOrId,
  );
  if (redirectEntry) {
    const targetCategory =
      redirectEntry.to_category_id || corpus.taxonomy?.category_id || '';
    if (targetCategory === corpus.taxonomy?.category_id) {
      const targetIdx = hymns.findIndex((item) => item.id === redirectEntry.to_hymn_id);
      if (targetIdx >= 0) {
        const targetHymn = hymns[targetIdx];
        return {
          hymn: targetHymn,
          index: targetIdx,
          routeKey: computeRouteKey(targetHymn, hymns),
        };
      }
    }
    return {
      hymn: null,
      index: -1,
      routeKey: redirectEntry.to_hymn_id,
      redirect: {
        categoryId: targetCategory,
        hymnId: redirectEntry.to_hymn_id,
      },
    };
  }
  return null;
}

export async function precacheAllOfflineData(
  onProgress?: (done: number, total: number) => void,
): Promise<{total: number; cached: number}> {
  const [catalog] = await Promise.all([loadCatalog(), loadStats(), loadSearchIndex()]);
  const active = catalog.categories.filter((c) => c.status === 'active' && c.dataFile);
  let done = 0;
  const total = active.length;

  for (const cat of active) {
    try {
      await loadCorpusByCategory(cat.id);
    } catch {
      // Skip individual failures while preserving progress
    }
    done++;
    onProgress?.(done, total);
  }

  return {total, cached: done};
}
