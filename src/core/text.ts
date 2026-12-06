import type {CanonicalLanguageCode, Hymn} from './types';

export function normalizeText(value: string | number | null | undefined): string {
  return String(value ?? '')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase();
}

export function canonicalLanguageCode(rawCode?: string | null): CanonicalLanguageCode {
  const code = String(rawCode ?? 'unknown').toLowerCase().trim();
  if (code === 'fr') return 'fr';
  if (code === 'sw') return 'sw';
  if (code === 'tsh' || code === 'lua') return 'lua';
  if (code === 'lin' || code === 'ln') return 'ln';
  if (code === 'autres') return 'autres';
  return 'unknown';
}

export function canonicalLanguageLabel(rawCode?: string | null, fallback?: string | null): string {
  const code = canonicalLanguageCode(rawCode);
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
      return fallback && fallback.trim() ? fallback : 'Langue indéterminée';
  }
}

export function hymnNumberSlug(number: string | number | null | undefined): string {
  const s = String(number ?? '').toLowerCase();
  let out = '';
  for (let i = 0; i < s.length; i++) {
    const c = s.charCodeAt(i);
    if (c === 339) {
      out += 'oe';
      continue;
    }
    if (c >= 97 && c <= 122) {
      out += s.charAt(i);
      continue;
    }
    if (c >= 48 && c <= 57) {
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

export function computeRouteKey(hymn: Hymn, hymns: Hymn[]): string {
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
  return base + '-' + ident + (index > 1 ? '-' + index : '');
}

export function computeAllRouteKeys(hymns: Hymn[]): Map<string, string> {
  const result = new Map<string, string>();
  if (hymns.length === 0) return result;
  const slugCounts = new Map<string, number>();

  for (const hymn of hymns) {
    const num = hymn?.versions?.[0]?.source?.number;
    const base = num != null && String(num).trim() !== '' ? hymnNumberSlug(num) : '';
    if (!base) {
      result.set(hymn.id, hymn.id);
      continue;
    }
    const idx = slugCounts.get(base) ?? 0;
    slugCounts.set(base, idx + 1);
    if (idx === 0) {
      result.set(hymn.id, base);
    } else {
      const ident = hymnNumberSlug(hymn.id) || 'doublon';
      result.set(hymn.id, idx > 1 ? `${base}-${ident}-${idx}` : `${base}-${ident}`);
    }
  }
  return result;
}

export interface TextRange {
  start: number;
  end: number;
}

export function findHighlightRanges(source: string, rawQuery: string): TextRange[] {
  const query = normalizeText(rawQuery).trim();
  if (!source || !query) return [];

  let normStr = '';
  const normToOrigStart: number[] = [];
  const normToOrigEnd: number[] = [];

  for (let i = 0; i < source.length; ) {
    const codePoint = source.codePointAt(i)!;
    const charLen = codePoint > 0xffff ? 2 : 1;
    const char = source.slice(i, i + charLen);
    const stripped = char
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .toLowerCase();
    for (let j = 0; j < stripped.length; j++) {
      normStr += stripped[j];
      normToOrigStart.push(i);
      normToOrigEnd.push(i + charLen);
    }
    i += charLen;
  }

  const ranges: TextRange[] = [];
  let fromIndex = 0;
  while (fromIndex < normStr.length) {
    const found = normStr.indexOf(query, fromIndex);
    if (found === -1) break;
    const start = normToOrigStart[found];
    const end = normToOrigEnd[found + query.length - 1];
    const prev = ranges[ranges.length - 1];
    if (prev && start <= prev.end) {
      prev.end = Math.max(prev.end, end);
    } else {
      ranges.push({start, end});
    }
    fromIndex = found + query.length;
  }

  return ranges;
}

export function buildHighlightedSegments(
  source: string,
  query: string,
): Array<{text: string; match: boolean}> {
  const ranges = findHighlightRanges(source, query);
  if (ranges.length === 0) {
    return [{text: source, match: false}];
  }

  const segments: Array<{text: string; match: boolean}> = [];
  let cursor = 0;
  for (const r of ranges) {
    if (r.start > cursor) {
      segments.push({text: source.slice(cursor, r.start), match: false});
    }
    segments.push({text: source.slice(r.start, r.end), match: true});
    cursor = r.end;
  }
  if (cursor < source.length) {
    segments.push({text: source.slice(cursor), match: false});
  }
  return segments;
}

export function formatHymnNumber(value?: string | number | null): string {
  if (value == null) return '';
  const trimmed = String(value).trim();
  return trimmed ? `N° ${trimmed}` : '';
}
