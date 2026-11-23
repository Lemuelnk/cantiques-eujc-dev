import {canonicalLanguageLabel, hymnNumberSlug} from './text';
import type {Hymn, HymnVersion, ShareFormatId, ShareThemeId} from './types';

export function formatHymnPlainText(
  hymn: Hymn,
  version: HymnVersion,
  categoryLabel: string,
  canonicalUrl: string,
): string {
  const num = version.source?.number;
  const title = (version.title || hymn.title || '').trim();
  const languageLabel = canonicalLanguageLabel(
    version.language?.code,
    version.language?.label,
  );

  const lines: string[] = [];
  if (num != null && String(num).trim()) {
    lines.push(`N° ${String(num).trim()}`);
  }
  lines.push(title);
  lines.push(`${languageLabel} · ${categoryLabel}`);
  lines.push('');

  let verseCounter = 0;
  for (const block of version.content || []) {
    const blockLines = (block.lines || []).map((l) => String(l ?? '').trim()).filter(Boolean);
    if (blockLines.length === 0) continue;

    if (block.type === 'refrain') {
      lines.push('REFRAIN');
      lines.push(...blockLines);
      lines.push('');
    } else if (block.type === 'comment') {
      lines.push('NOTE');
      lines.push(...blockLines);
      lines.push('');
    } else {
      verseCounter++;
      const labelNum = block.number != null && String(block.number).trim()
        ? String(block.number).trim()
        : String(verseCounter);
      const [first, ...rest] = blockLines;
      lines.push(`${labelNum}.  ${first}`);
      for (const extra of rest) {
        lines.push(`    ${extra}`);
      }
      lines.push('');
    }
  }

  lines.push('Cantiques EUJC');
  lines.push(canonicalUrl);
  return lines.join('\n').trim();
}

export function getShareFilename(
  hymn: Hymn,
  version: HymnVersion,
  formatId: ShareFormatId,
  themeId: ShareThemeId,
): string {
  const rawNum = version.source?.number ?? hymn.id.slice(0, 8);
  const numSlug = hymnNumberSlug(rawNum) || 'cantique';
  const formatSlug = formatId.replace(':', 'x');
  return `cantiques-eujc-${numSlug}-${formatSlug}-${themeId}.png`;
}
