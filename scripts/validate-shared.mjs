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

  const i18nMeta = readJson('shared/i18n/languages.json');
  assert(
    Array.isArray(i18nMeta.locales) && i18nMeta.locales.length >= 5,
    'shared/i18n/languages.json: au moins 5 locales attendues',
  );
  const frDict = readJson('shared/i18n/fr.json');
  const frKeys = Object.keys(frDict);
  assert(frKeys.length > 0, 'shared/i18n/fr.json ne peut pas être vide');

  for (const loc of i18nMeta.locales) {
    assert(typeof loc.code === 'string' && loc.code.length > 0, 'Locale sans code dans languages.json');
    const dict = readJson(`shared/i18n/${loc.code}.json`);
    if (loc.code === 'en') {
      for (const k of frKeys) {
        assert(typeof dict[k] === 'string' && dict[k].length > 0, `shared/i18n/en.json: clé manquante "${k}"`);
      }
    }
    for (const k of Object.keys(dict)) {
      assert(typeof dict[k] === 'string', `shared/i18n/${loc.code}.json: valeur non textuelle pour "${k}"`);
      assert(Object.prototype.hasOwnProperty.call(frDict, k), `shared/i18n/${loc.code}.json: clé inconnue "${k}"`);
    }
  }

  const sitemapPath = path.join(ROOT, 'public', 'sitemap.xml');
  assert(fs.existsSync(sitemapPath), 'Fichier manquant : public/sitemap.xml');
  const sitemapXml = fs.readFileSync(sitemapPath, 'utf8');
  assert(sitemapXml.startsWith('<?xml'), 'public/sitemap.xml: en-tête XML manquant');
  assert(sitemapXml.includes('<urlset'), 'public/sitemap.xml: balise <urlset> manquante');
  assert(
    sitemapXml.includes('https://cantiques-eujc.lnk-studio.com/cantique/'),
    'public/sitemap.xml: URLs de cantiques manquantes',
  );

  console.log(
    `[validate-shared] OK (${catalog.categories.length} catégories, ${searchIdx.items.length} cantiques indexés, ${i18nMeta.locales.length} langues UI, public/data/canonical: ${
      fs.existsSync(publicCanonicalDir) ? fs.readdirSync(publicCanonicalDir).length : 0
    } fichiers).`,
  );
}

main();
