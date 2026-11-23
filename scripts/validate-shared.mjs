#!/usr/bin/env node
/**
 * Validate shared/tokens/design-tokens.json and shared/data/*.json integrity.
 */

import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const ROOT = path.resolve(__dirname, '..');

function assert(cond, msg) {
  if (!cond) {
    throw new Error(msg);
  }
}

function readJson(relPath) {
  const full = path.join(ROOT, relPath);
  assert(fs.existsSync(full), `Fichier manquant : ${relPath}`);
  return JSON.parse(fs.readFileSync(full, 'utf8'));
}

function main() {
  const tokens = readJson('shared/tokens/design-tokens.json');
  assert(tokens.themes?.light?.bgPage, 'design-tokens: themes.light.bgPage manquant');
  assert(tokens.themes?.dark?.bgPage, 'design-tokens: themes.dark.bgPage manquant');
  assert(Array.isArray(tokens.shareCard?.formats) && tokens.shareCard.formats.length === 8, 'design-tokens: 8 formats shareCard requis');

  const catalog = readJson('shared/data/catalog.json');
  assert(Array.isArray(catalog.domains) && catalog.domains.length === 4, 'catalog.json: 4 domaines requis');
  assert(Array.isArray(catalog.categories), 'catalog.json: categories doit être un tableau');

  const stats = readJson('shared/data/stats.json');
  assert(typeof stats.uniqueHymns === 'number', 'stats.json: uniqueHymns manquant');

  const searchIdx = readJson('shared/data/search-index.json');
  assert(Array.isArray(searchIdx.items), 'search-index.json: items doit être un tableau');

  const publicCanonicalDir = path.join(ROOT, 'public', 'data', 'canonical');
  for (const cat of catalog.categories) {
    if (cat.status === 'active' && cat.dataFile) {
      const target = path.join(ROOT, 'public', 'data', cat.dataFile);
      assert(fs.existsSync(target), `Corpus canonique manquant : public/data/${cat.dataFile}`);
    }
  }

  console.log(
    `[validate-shared] OK (${catalog.categories.length} catégories, ${searchIdx.items.length} cantiques indexés, public/data/canonical: ${
      fs.existsSync(publicCanonicalDir) ? fs.readdirSync(publicCanonicalDir).length : 0
    } fichiers).`,
  );
}

main();
