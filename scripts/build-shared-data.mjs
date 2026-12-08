#!/usr/bin/env node
/**
 * Build shared/data/{catalog,stats,search-index}.json and sync assets into public/
 * from legacy-pwa/app/data/canonical/*.json.
 */

import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const ROOT = path.resolve(__dirname, '..');

const LEGACY_APP = path.join(ROOT, 'legacy-pwa', 'app');
const LEGACY_CANONICAL_DIR = path.join(LEGACY_APP, 'data', 'canonical');
const SHARED_DATA_DIR = path.join(ROOT, 'shared', 'data');
const PUBLIC_DATA_DIR = path.join(ROOT, 'public', 'data');
const PUBLIC_CANONICAL_DIR = path.join(PUBLIC_DATA_DIR, 'canonical');

const DOMAINS = [
  {
    id: 'lessons',
    label: 'Leçons du Chemin',
    description: 'Les cantiques organisés par leçon d’enseignement chrétien.',
  },
  {
    id: 'sunday',
    label: 'Cantiques du Dimanche',
    description: 'Louange, adoration, repentance et exhortation pour le culte.',
  },
  {
    id: 'prayer',
    label: 'Cantiques de prière',
    description: 'Invocation, consécration et recueillement.',
  },
  {
    id: 'a-classer',
    label: 'Autres recueils',
    description: 'Fonds francophone, kinyarwanda et cantiques en cours de classement.',
  },
];

function normalizeText(value) {
  return String(value ?? '')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase();
}

function canonicalLanguageCode(rawCode) {
  const code = String(rawCode ?? 'unknown').toLowerCase().trim();
  if (code === 'fr') return 'fr';
  if (code === 'sw' || code === 'kiswahili') return 'sw';
  if (code === 'tsh' || code === 'lua' || code === 'tshiluba') return 'lua';
  if (code === 'lin' || code === 'ln' || code === 'lingala') return 'ln';
  if (code === 'autres') return 'autres';
  return 'unknown';
}

function canonicalLanguageLabel(code) {
  switch (code) {
    case 'fr':
      return 'Français';
    case 'sw':
      return 'Swahili';
    case 'lua':
      return 'Tshiluba';
    case 'ln':
      return 'Lingala';
    case 'autres':
      return 'Autres langues';
    default:
      return 'Langue indéterminée';
  }
}

function hymnNumberSlug(number) {
  const s = String(number ?? '').toLowerCase();
  let out = '';
  for (let i = 0; i < s.length; i++) {
    const c = s.charCodeAt(i);
    if (c === 339) {
      out += 'oe';
      continue;
    }
    if ((c >= 97 && c <= 122) || (c >= 48 && c <= 57)) {
      out += s.charAt(i);
      continue;
    }
    if (c === 95) {
      out += '_';
      continue;
    }
    if (c === 45 && out.length > 0 && out.charAt(out.length - 1) !== '-') {
      out += '-';
    }
  }
  if (out.length > 0 && out.charAt(out.length - 1) === '-') {
    out = out.slice(0, -1);
  }
  return out;
}

function isPlayableAudioTrack(trk) {
  if (!trk || trk.source_type === 'youtube_ref') return false;
  const rawUrl = String(trk.url ?? '').trim();
  if (!rawUrl) return false;
  try {
    const parsed = new URL(rawUrl);
    const protocol = parsed.protocol.toLowerCase();
    if (protocol === 'https:') return true;
    if (protocol === 'http:') {
      const host = parsed.hostname.toLowerCase();
      return host === 'localhost' || host === '127.0.0.1';
    }
    return false;
  } catch {
    return false;
  }
}

function computeRouteKey(hymn, hymns) {
  const num = hymn?.versions?.[0]?.source?.number;
  if (num == null || String(num).trim() === '') return hymn.id;
  const base = hymnNumberSlug(num);
  if (!base) return hymn.id;
  const sameNumber = hymns.filter(
    (item) => hymnNumberSlug(item?.versions?.[0]?.source?.number) === base,
  );
  const index = sameNumber.findIndex((item) => item === hymn || item.id === hymn.id);
  if (index <= 0) return base;
  const ident = hymnNumberSlug(hymn.id) || 'doublon';
  return `${base}-${ident}${index > 1 ? `-${index}` : ''}`;
}

function inferDomain(categoryId, taxonomyDomain) {
  if (taxonomyDomain === 'lessons' || categoryId.startsWith('lesson-')) return 'lessons';
  if (taxonomyDomain === 'sunday' || categoryId.startsWith('dimanche-')) return 'sunday';
  if (taxonomyDomain === 'prayer' || categoryId.startsWith('priere-')) return 'prayer';
  return 'a-classer';
}

function inferOrder(categoryId, index) {
  const match = categoryId.match(/^lesson-(\d+)$/);
  if (match) return Number(match[1]);
  return 100 + index;
}

function buildShortLabel(categoryId, categoryLabel) {
  const lessonMatch = categoryId.match(/^lesson-(\d+)$/);
  if (lessonMatch) return `Leçon ${lessonMatch[1]}`;
  if (categoryId.startsWith('dimanche-')) return 'Dimanche';
  if (categoryId.startsWith('priere-')) return 'Prière';
  return categoryLabel || categoryId;
}

function ensureDir(dirPath) {
  fs.mkdirSync(dirPath, { recursive: true });
}

function writeJson(target, data) {
  ensureDir(path.dirname(target));
  fs.writeFileSync(target, JSON.stringify(data, null, 2) + '\n', 'utf8');
}

function copyDirectoryIfExists(srcDir, destDir) {
  if (!fs.existsSync(srcDir)) return 0;
  if (fs.existsSync(destDir)) {
    fs.rmSync(destDir, { recursive: true, force: true });
  }
  ensureDir(destDir);
  fs.cpSync(srcDir, destDir, { recursive: true, force: true });
  return fs.readdirSync(srcDir).length;
}

function main() {
  if (!fs.existsSync(LEGACY_CANONICAL_DIR)) {
    throw new Error(
      '[build-shared-data] Dossier source introuvable : legacy-pwa/app/data/canonical. ' +
        'Build interrompu pour éviter de publier des données publiques obsolètes.',
    );
  }

  const files = fs
    .readdirSync(LEGACY_CANONICAL_DIR)
    .filter((f) => f.endsWith('.json'))
    .sort((a, b) => a.localeCompare(b, 'fr', { numeric: true }));

  if (files.length === 0) {
    throw new Error(
      '[build-shared-data] Aucun fichier JSON canonique trouvé. Build interrompu pour éviter une publication vide.',
    );
  }

  // Keep the public corpus an exact mirror of the canonical source directory.
  fs.rmSync(PUBLIC_CANONICAL_DIR, { recursive: true, force: true });
  ensureDir(PUBLIC_CANONICAL_DIR);
  const categories = [];
  const searchMap = new Map();
  const rawLangMap = new Map();
  let totalEntries = 0;
  let totalVersions = 0;

  files.forEach((filename, fileIdx) => {
    const srcPath = path.join(LEGACY_CANONICAL_DIR, filename);
    const corpus = JSON.parse(fs.readFileSync(srcPath, 'utf8'));
    fs.copyFileSync(srcPath, path.join(PUBLIC_CANONICAL_DIR, filename));

    const categoryId = corpus?.taxonomy?.category_id || path.basename(filename, '.json');
    const domain = inferDomain(categoryId, corpus?.taxonomy?.domain);
    const categoryLabel = corpus?.taxonomy?.category_label || categoryId;
    const hymns = Array.isArray(corpus?.hymns) ? corpus.hymns : [];
    const catLangs = new Set();

    hymns.forEach((hymn) => {
      totalEntries += 1;
      const versions = Array.isArray(hymn.versions) ? hymn.versions : [];
      totalVersions += versions.length;

      const langsForHymn = [];
      const lyricsParts = [];
      const versionEntries = [];
      const titleCandidates = [];
      let previewLine = '';
      let verseCount = 0;

      const hymnAudioIds = new Set();
      (Array.isArray(hymn.audio) ? hymn.audio : []).forEach((trk) => {
        if (isPlayableAudioTrack(trk)) {
          hymnAudioIds.add(trk.id || trk.url);
        }
      });

      versions.forEach((ver) => {
        const rawCode = String(ver?.language?.code ?? 'unknown').trim() || 'unknown';
        const code = canonicalLanguageCode(rawCode);
        const langLabel = canonicalLanguageLabel(code);
        catLangs.add(code);
        if (!langsForHymn.some((l) => l.code === code)) {
          langsForHymn.push({ code, label: langLabel });
        }

        const bucket = rawLangMap.get(code) || {
          code,
          label: langLabel,
          rawCodes: new Set(),
          count: 0,
        };
        bucket.rawCodes.add(rawCode);
        bucket.count += 1;
        rawLangMap.set(code, bucket);

        const verTitle = String(ver?.title || hymn.title || '').trim();
        const verNumber = ver?.source?.number != null ? String(ver.source.number).trim() : '';
        let verPreview = '';

        if (verTitle) {
          lyricsParts.push(verTitle);
          titleCandidates.push(verTitle);
        }
        (ver?.content || []).forEach((blk) => {
          if (blk?.type === 'verse' || blk?.type === 'source_block') verseCount += 1;
          (blk?.lines || []).forEach((line) => {
            const trimmed = String(line ?? '').trim();
            if (!trimmed) return;
            if (!previewLine) previewLine = trimmed;
            if (!verPreview) verPreview = trimmed;
            lyricsParts.push(trimmed);
          });
        });

        const verAudioIds = new Set();
        (Array.isArray(ver?.audio) ? ver.audio : []).forEach((trk) => {
          if (isPlayableAudioTrack(trk)) {
            const key = trk.id || trk.url;
            verAudioIds.add(key);
            hymnAudioIds.add(key);
          }
        });

        versionEntries.push({
          languageCode: code,
          languageLabel: langLabel,
          title: verTitle || hymn.title || hymn.id,
          normalizedTitle: normalizeText(verTitle || hymn.title || hymn.id),
          number: verNumber,
          previewLine: verPreview,
          ...(verAudioIds.size > 0
            ? { hasAudio: true, audioCount: verAudioIds.size }
            : {}),
        });
      });

      const primary = versions[0] || {};
      const title = primary.title || hymn.title || hymn.id;
      const number = primary?.source?.number != null ? String(primary.source.number).trim() : '';
      const position = primary?.source?.position ?? null;
      const routeKey = computeRouteKey(hymn, hymns);

      const normTitleSet = [];
      for (const candidate of [title, hymn.title, ...titleCandidates]) {
        const norm = normalizeText(candidate).trim();
        if (norm && !normTitleSet.includes(norm)) {
          normTitleSet.push(norm);
        }
      }
      const normalizedAllTitles = normTitleSet.join(' · ') || normalizeText(title);

      const existing = searchMap.get(hymn.id);
      if (existing) {
        if (!existing.categories.includes(categoryId)) {
          existing.categories.push(categoryId);
        }
        if (hymnAudioIds.size > 0) {
          existing.hasAudio = true;
          existing.audioCount = Math.max(existing.audioCount || 0, hymnAudioIds.size);
        }
      } else {
        searchMap.set(hymn.id, {
          id: hymn.id,
          primaryCategory: categoryId,
          categories: [categoryId],
          domain,
          routeKey,
          number,
          position: typeof position === 'number' ? position : null,
          title,
          normalizedTitle: normalizedAllTitles,
          languages: langsForHymn,
          versionCount: versions.length,
          versions: versionEntries,
          verseCount,
          previewLine,
          normalizedLyrics: normalizeText(lyricsParts.join(' ')),
          ...(hymnAudioIds.size > 0
            ? { hasAudio: true, audioCount: hymnAudioIds.size }
            : {}),
        });
      }
    });

    const isActive = corpus?.corpus_status !== 'planned' && hymns.length > 0;
    categories.push({
      id: categoryId,
      domain,
      order: inferOrder(categoryId, fileIdx),
      shortLabel: buildShortLabel(categoryId, categoryLabel),
      title: categoryLabel,
      label: categoryLabel,
      status: isActive ? 'active' : 'planned',
      dataFile: `canonical/${filename}`,
      hymnCount: hymns.length,
      languages: Array.from(catLangs),
    });
  });

  categories.sort((a, b) => a.order - b.order || a.title.localeCompare(b.title, 'fr'));

  const now = new Date().toISOString();
  const catalogData = {
    schemaVersion: '2.0.0',
    appName: 'Cantiques EUJC',
    generatedAt: now,
    domains: DOMAINS,
    categories,
  };

  const uniqueHymns = searchMap.size;
  const activeCategories = categories.filter((c) => c.status === 'active').length;
  const plannedCategories = categories.filter((c) => c.status === 'planned').length;
  const activeLessons = categories.filter((c) => c.domain === 'lessons' && c.status === 'active').length;
  const plannedLessons = categories.filter((c) => c.domain === 'lessons' && c.status === 'planned').length;
  const languagesList = Array.from(rawLangMap.values())
    .map((entry) => ({
      code: entry.code,
      label: entry.label,
      rawCodes: Array.from(entry.rawCodes).sort(),
      count: entry.count,
    }))
    .sort((a, b) => b.count - a.count);

  const statsData = {
    schemaVersion: '2.0.0',
    generatedAt: now,
    totalEntries,
    uniqueHymns,
    duplicateHymns: Math.max(0, totalEntries - uniqueHymns),
    totalVersions,
    activeCategories,
    plannedCategories,
    activeLessons,
    plannedLessons,
    knownLanguagesCount: languagesList.filter((l) => l.code !== 'unknown').length,
    languages: languagesList,
  };

  const searchIndexData = {
    schemaVersion: '2.0.0',
    generatedAt: now,
    totalUniqueHymns: uniqueHymns,
    items: Array.from(searchMap.values()),
  };

function escapeXml(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&apos;');
}

function buildSitemapXml(categories, hymns, lastmodDate) {
  const BASE_URL = 'https://cantiques-eujc.lnk-studio.com';
  const urls = [
    {loc: `${BASE_URL}/`, changefreq: 'weekly', priority: '1.0'},
    {loc: `${BASE_URL}/recherche`, changefreq: 'weekly', priority: '0.8'},
    {loc: `${BASE_URL}/bibliotheque`, changefreq: 'weekly', priority: '0.8'},
    {loc: `${BASE_URL}/apropos`, changefreq: 'monthly', priority: '0.5'},
    {loc: `${BASE_URL}/contribuer`, changefreq: 'monthly', priority: '0.5'},
    {loc: `${BASE_URL}/signaler`, changefreq: 'monthly', priority: '0.4'},
  ];

  for (const cat of categories) {
    if (cat.status !== 'active') continue;
    urls.push({
      loc: `${BASE_URL}/categorie/${encodeURIComponent(cat.id)}`,
      changefreq: 'weekly',
      priority: '0.7',
    });
  }

  const sortedHymns = [...hymns].sort((a, b) => {
    const catCmp = a.primaryCategory.localeCompare(b.primaryCategory, 'fr');
    if (catCmp !== 0) return catCmp;
    return a.routeKey.localeCompare(b.routeKey, 'fr', {numeric: true});
  });

  for (const hymn of sortedHymns) {
    urls.push({
      loc: `${BASE_URL}/cantique/${encodeURIComponent(hymn.primaryCategory)}/${encodeURIComponent(hymn.routeKey)}`,
      changefreq: 'monthly',
      priority: '0.6',
    });
  }

  const entries = urls
    .map(
      (entry) =>
        `  <url>\n` +
        `    <loc>${escapeXml(entry.loc)}</loc>\n` +
        `    <lastmod>${escapeXml(lastmodDate)}</lastmod>\n` +
        `    <changefreq>${entry.changefreq}</changefreq>\n` +
        `    <priority>${entry.priority}</priority>\n` +
        `  </url>`,
    )
    .join('\n');

  return (
    `<?xml version="1.0" encoding="UTF-8"?>\n` +
    `<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n` +
    `${entries}\n` +
    `</urlset>\n`
  );
}

  writeJson(path.join(SHARED_DATA_DIR, 'catalog.json'), catalogData);
  writeJson(path.join(PUBLIC_DATA_DIR, 'catalog.json'), catalogData);

  writeJson(path.join(SHARED_DATA_DIR, 'stats.json'), statsData);
  writeJson(path.join(PUBLIC_DATA_DIR, 'stats.json'), statsData);

  writeJson(path.join(SHARED_DATA_DIR, 'search-index.json'), searchIndexData);
  writeJson(path.join(PUBLIC_DATA_DIR, 'search-index.json'), searchIndexData);

  const sitemapXml = buildSitemapXml(
    categories,
    Array.from(searchMap.values()),
    now.slice(0, 10),
  );
  fs.writeFileSync(path.join(ROOT, 'public', 'sitemap.xml'), sitemapXml, 'utf8');

  // Sync share card backgrounds and optional logos if present in legacy-pwa/app/assets
  copyDirectoryIfExists(
    path.join(LEGACY_APP, 'assets', 'share'),
    path.join(ROOT, 'public', 'assets', 'share'),
  );

  console.log(
    `[build-shared-data] OK: ${uniqueHymns} cantiques uniques, ${activeCategories} recueils actifs synchronisés.`,
  );
}

main();
