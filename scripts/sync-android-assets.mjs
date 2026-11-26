#!/usr/bin/env node
/**
 * Sync generated shared data, i18n dictionaries, share assets, and design tokens
 * into platforms/android/app/src/main/assets/ before an Android build.
 *
 * Usage: node scripts/sync-android-assets.mjs
 */

import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const ROOT = path.resolve(__dirname, '..');

const ANDROID_ASSETS_DIR = path.join(ROOT, 'platforms', 'android', 'app', 'src', 'main', 'assets');

function copyDirClean(src, dest) {
  if (!fs.existsSync(src)) {
    throw new Error(`Dossier source introuvable : ${src}`);
  }
  fs.rmSync(dest, { recursive: true, force: true });
  fs.mkdirSync(path.dirname(dest), { recursive: true });
  fs.cpSync(src, dest, { recursive: true, force: true });
}

function main() {
  execFileSync(process.execPath, [path.join(__dirname, 'sync-platforms.mjs')], {
    stdio: 'inherit',
  });

  const publicDataDir = path.join(ROOT, 'public', 'data');
  if (!fs.existsSync(path.join(publicDataDir, 'catalog.json'))) {
    execFileSync(process.execPath, [path.join(__dirname, 'build-shared-data.mjs')], {
      stdio: 'inherit',
    });
  }

  // 1. Corpus, catalog, stats, search index
  copyDirClean(publicDataDir, path.join(ANDROID_ASSETS_DIR, 'data'));

  // 2. UI translations (fr, en, sw, ln, kg + languages.json)
  const i18nSrc = path.join(ROOT, 'shared', 'i18n');
  const i18nDest = path.join(ANDROID_ASSETS_DIR, 'i18n');
  fs.rmSync(i18nDest, { recursive: true, force: true });
  fs.mkdirSync(i18nDest, { recursive: true });
  for (const file of fs.readdirSync(i18nSrc)) {
    if (file.endsWith('.json')) {
      fs.copyFileSync(path.join(i18nSrc, file), path.join(i18nDest, file));
    }
  }

  // 3. Share card backgrounds & logos (exclude raw/stores folders to keep APK light)
  const shareSrc = path.join(ROOT, 'public', 'assets', 'share');
  const shareDest = path.join(ANDROID_ASSETS_DIR, 'share');
  fs.rmSync(shareDest, { recursive: true, force: true });
  for (const sub of ['themes', 'logo']) {
    const subSrc = path.join(shareSrc, sub);
    if (fs.existsSync(subSrc)) {
      copyDirClean(subSrc, path.join(shareDest, sub));
    }
  }

  console.log('[sync-android-assets] OK: data, i18n et share assets copiés vers platforms/android/app/src/main/assets/.');
}

main();
