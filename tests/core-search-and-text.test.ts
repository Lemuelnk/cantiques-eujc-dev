import assert from 'node:assert/strict';
import test from 'node:test';
import {
  computeSearchCounts,
  filterSearchItems,
  resolveSearchMatchVersion,
  sortCategoryHymns,
} from '../src/core/search';
import {
  buildHighlightedSegments,
  canonicalLanguageCode,
  canonicalLanguageLabel,
  computeAllRouteKeys,
  computeRouteKey,
  findHighlightRanges,
  hymnNumberSlug,
  normalizeText,
} from '../src/core/text';
import type {Hymn, SearchIndexItem} from '../src/core/types';

function makeHymn(id: string, number: string | number | null, title: string, position?: number): Hymn {
  return {
    id,
    title,
    versions: [
      {
        id: `${id}_v1`,
        title,
        language: {code: 'fr', label: 'Français'},
        source: {
          number,
          position,
        },
        content: [],
      },
    ],
  };
}

test('normalizeText strips diacritics and lowercases consistently', () => {
  assert.equal(normalizeText('À Dieu soit la gloire, Éternel œ'), 'a dieu soit la gloire, eternel œ');
  assert.equal(normalizeText(null), '');
  assert.equal(normalizeText(176), '176');
});

test('canonicalLanguageCode and canonicalLanguageLabel normalize legacy aliases', () => {
  assert.equal(canonicalLanguageCode('TSH'), 'lua');
  assert.equal(canonicalLanguageCode('lin'), 'ln');
  assert.equal(canonicalLanguageCode('SW'), 'sw');
  assert.equal(canonicalLanguageCode('xyz'), 'unknown');
  assert.equal(canonicalLanguageLabel('tsh'), 'Tshiluba');
  assert.equal(canonicalLanguageLabel('unknown', 'Kikongo'), 'Kikongo');
});

test('hymnNumberSlug handles numbers, ligatures, and trailing hyphens', () => {
  assert.equal(hymnNumberSlug('176'), '176');
  assert.equal(hymnNumberSlug('12-bis'), '12-bis');
  assert.equal(hymnNumberSlug('Cœur-1-'), 'coeur-1');
});

test('computeAllRouteKeys matches computeRouteKey across duplicate numbers in O(N)', () => {
  const hymns: Hymn[] = [
    makeHymn('h_first', '12', 'Premier cantique', 1),
    makeHymn('h_second', '12', 'Deuxième cantique', 2),
    makeHymn('h_third', '12', 'Troisième cantique', 3),
    makeHymn('h_nonum', null, 'Sans numéro', 4),
  ];

  const batchMap = computeAllRouteKeys(hymns);
  for (const hymn of hymns) {
    assert.equal(batchMap.get(hymn.id), computeRouteKey(hymn, hymns));
  }
  assert.equal(batchMap.get('h_first'), '12');
  assert.equal(batchMap.get('h_second'), '12-h_second');
  assert.equal(batchMap.get('h_third'), '12-h_third-2');
  assert.equal(batchMap.get('h_nonum'), 'h_nonum');
});

test('findHighlightRanges and buildHighlightedSegments preserve original accented characters', () => {
  const source = 'À Éden, béni soit l’Éternel';
  const ranges = findHighlightRanges(source, 'edEn');
  assert.deepEqual(ranges, [{start: 2, end: 6}]);

  const segments = buildHighlightedSegments(source, 'eden');
  assert.deepEqual(segments, [
    {text: 'À ', match: false},
    {text: 'Éden', match: true},
    {text: ', béni soit l’Éternel', match: false},
  ]);
});

test('filterSearchItems finds merged/multilingual hymn titles and lyrics accurately', () => {
  const items: SearchIndexItem[] = [
    {
      id: 'h_176',
      primaryCategory: 'lesson-1-creation',
      categories: ['lesson-1-creation'],
      domain: 'lessons',
      routeKey: '176',
      number: '176',
      position: 2,
      title: 'Au commencement Dieu créa',
      normalizedTitle: 'au commencement dieu crea · awali mu edeni',
      languages: [
        {code: 'fr', label: 'Français'},
        {code: 'sw', label: 'Swahili'},
      ],
      versionCount: 2,
      versions: [
        {
          languageCode: 'fr',
          languageLabel: 'Français',
          title: 'Au commencement Dieu créa',
          normalizedTitle: 'au commencement dieu crea',
          number: '176',
          previewLine: 'Au commencement Dieu créa les cieux',
        },
        {
          languageCode: 'sw',
          languageLabel: 'Swahili',
          title: 'Awali mu Edeni',
          normalizedTitle: 'awali mu edeni',
          number: '176',
          previewLine: 'Mungu aliumba mbingu na dunia',
        },
      ],
      verseCount: 3,
      previewLine: 'Au commencement Dieu créa les cieux',
      normalizedLyrics: 'au commencement dieu crea les cieux awali mu edeni mungu aliumba',
    },
    {
      id: 'h_12',
      primaryCategory: 'dimanche-louange',
      categories: ['dimanche-louange'],
      domain: 'sunday',
      routeKey: '12',
      number: '12',
      position: 1,
      title: 'Louons le Seigneur',
      normalizedTitle: 'louons le seigneur',
      languages: [{code: 'fr', label: 'Français'}],
      versionCount: 1,
      versions: [
        {
          languageCode: 'fr',
          languageLabel: 'Français',
          title: 'Louons le Seigneur',
          normalizedTitle: 'louons le seigneur',
          number: '12',
          previewLine: 'Chantons sa grâce éternelle',
        },
      ],
      verseCount: 2,
      previewLine: 'Chantons sa grâce éternelle',
      normalizedLyrics: 'louons le seigneur chantons sa grace eternelle 176 fois',
    },
  ];

  // Merged Swahili version query
  const swMatch = filterSearchItems(items, {query: 'awali mu Edeni', mode: 'title'});
  assert.equal(swMatch.length, 1);
  assert.equal(swMatch[0].id, 'h_176');

  const resolved = resolveSearchMatchVersion(swMatch[0], 'awali mu Edeni');
  assert.equal(resolved?.languageCode, 'sw');
  assert.equal(resolved?.title, 'Awali mu Edeni');

  // Exact number ranks before lyric-only occurrence
  const numResults = filterSearchItems(items, {query: '176', mode: 'all'});
  assert.equal(numResults.length, 2);
  assert.equal(numResults[0].id, 'h_176');

  const counts = computeSearchCounts(items, {query: '176'});
  assert.deepEqual(counts, {all: 2, title: 1, content: 1});
});

test('sortCategoryHymns orders by source position, alphabetical title, and favorites', () => {
  const hymns = [
    makeHymn('b', '20', 'Zèle du Seigneur', 2),
    makeHymn('a', '10', 'Amour divin', 1),
  ];

  assert.deepEqual(
    sortCategoryHymns(hymns, 'source', new Set()).map((h) => h.id),
    ['a', 'b'],
  );
  assert.deepEqual(
    sortCategoryHymns(hymns, 'alpha', new Set()).map((h) => h.id),
    ['a', 'b'],
  );
  assert.deepEqual(
    sortCategoryHymns(hymns, 'favorites', new Set(['b'])).map((h) => h.id),
    ['b', 'a'],
  );
});
