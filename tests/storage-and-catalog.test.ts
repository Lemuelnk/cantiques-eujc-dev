import assert from 'node:assert/strict';
import test from 'node:test';
import {resolveUiLanguage, translate} from '../src/core/i18n';
import type {CanonicalCorpus} from '../src/core/types';
import {findHymnInCorpus} from '../src/services/catalogService';
import {
  DEFAULT_PREFERENCES,
  MAX_FAVORITES,
  MAX_IMPORT_BYTES,
  MAX_RECENTS,
  normalizeHymnRefs,
  normalizePreferences,
  parseUserDataImport,
} from '../src/services/storageService';

test('normalizePreferences falls back safely on invalid or corrupted values', () => {
  assert.deepEqual(normalizePreferences(null), DEFAULT_PREFERENCES);
  assert.deepEqual(normalizePreferences([]), DEFAULT_PREFERENCES);
  assert.deepEqual(
    normalizePreferences({
      theme: 'neon',
      textScale: 99,
      font: 'comic-sans',
      keepScreenOn: 1,
      uiLanguage: 'xx',
    }),
    {
      ...DEFAULT_PREFERENCES,
      keepScreenOn: true,
    },
  );
  assert.deepEqual(
    normalizePreferences({
      theme: 'dark',
      textScale: 1.15,
      font: 'lora',
      keepScreenOn: false,
      uiLanguage: 'sw',
    }),
    {
      theme: 'dark',
      textScale: 1.15,
      font: 'lora',
      keepScreenOn: false,
      uiLanguage: 'sw',
    },
  );
});

test('normalizeHymnRefs deduplicates, sorts descending, and rejects oversized refs', () => {
  const longId = 'a'.repeat(129);
  const longCategory = 'c'.repeat(65);
  const refs = normalizeHymnRefs(
    [
      {id: 'h1', category: 'lesson-1', ts: 100},
      {id: 'h1', category: 'lesson-1', ts: 200},
      {id: 'h2', category: 'dimanche', ts: 300},
      {id: longId, category: 'lesson-1', ts: 400},
      {id: 'h3', category: longCategory, ts: 500},
      'h4',
    ],
    20,
  );

  assert.equal(refs.some((r) => r.id === longId), false);
  assert.equal(refs.some((r) => r.id === 'h3'), false);
  assert.equal(refs.filter((r) => r.id === 'h1').length, 1);
  assert.ok(refs.findIndex((r) => r.id === 'h2') < refs.findIndex((r) => r.id === 'h1'));
});

test('parseUserDataImport enforces size limits, structure validation, and array caps', () => {
  assert.throws(() => parseUserDataImport(''), /vide|volumineux/);
  assert.throws(() => parseUserDataImport('x'.repeat(MAX_IMPORT_BYTES + 1)), /volumineux/);
  assert.throws(() => parseUserDataImport('[1, 2, 3]'), /invalide/);
  assert.throws(() => parseUserDataImport('{"foo": "bar"}'), /invalide/);

  const hugeFavorites = Array.from({length: MAX_FAVORITES + 50}, (_, i) => ({
    id: `hymn-${i}`,
    category: 'lesson-1',
    ts: i + 1,
  }));
  const manyRecents = Array.from({length: MAX_RECENTS + 10}, (_, i) => ({
    id: `rec-${i}`,
    category: 'lesson-1',
    ts: i + 1,
  }));

  const parsed = parseUserDataImport(
    JSON.stringify({
      schemaVersion: '2.0.0',
      preferences: {theme: 'dark', textScale: 1.3, font: 'atkinson', uiLanguage: 'en'},
      favorites: hugeFavorites,
      recents: manyRecents,
    }),
  );

  assert.equal(parsed.preferences.theme, 'dark');
  assert.equal(parsed.favorites.length, MAX_FAVORITES);
  assert.equal(parsed.recents.length, MAX_RECENTS);
});

test('findHymnInCorpus resolves ID, routeKey, alias, and redirects', () => {
  const corpus: CanonicalCorpus = {
    schema_version: '2.0.0',
    taxonomy: {
      domain: 'lessons',
      category_id: 'lesson-1',
      category_label: 'Leçon 1',
      lesson_id: null,
      lesson_label: null,
    },
    hymns: [
      {
        id: 'h_eden',
        title: 'Eden',
        aliases: ['old_eden_id'],
        versions: [
          {
            id: 'v1',
            title: 'Eden',
            language: {code: 'fr', label: 'Français'},
            source: {number: '42', position: 1},
            content: [],
          },
        ],
      },
    ],
    redirects: [
      {from_hymn_id: 'merged_same_cat', to_hymn_id: 'h_eden', to_category_id: 'lesson-1'},
      {from_hymn_id: 'moved_other_cat', to_hymn_id: 'h_other', to_category_id: 'lesson-2'},
    ],
  };

  assert.equal(findHymnInCorpus(corpus, 'h_eden')?.hymn?.id, 'h_eden');
  assert.equal(findHymnInCorpus(corpus, '42')?.hymn?.id, 'h_eden');
  assert.equal(findHymnInCorpus(corpus, 'old_eden_id')?.hymn?.id, 'h_eden');
  assert.equal(findHymnInCorpus(corpus, 'merged_same_cat')?.hymn?.id, 'h_eden');

  const crossRedirect = findHymnInCorpus(corpus, 'moved_other_cat');
  assert.equal(crossRedirect?.hymn, null);
  assert.deepEqual(crossRedirect?.redirect, {categoryId: 'lesson-2', hymnId: 'h_other'});
});

test('i18n translation interpolates variables and falls back to French', () => {
  assert.equal(resolveUiLanguage('en'), 'en');
  assert.equal(translate('en', 'search.resultPlural', {count: 12}), '12 results');
  assert.equal(translate('fr', 'hymn.openCategoryAria', {category: 'Leçon 1'}), 'Ouvrir la catégorie Leçon 1');
  assert.equal(translate('sw', 'non.existent.key'), 'non.existent.key');
});
