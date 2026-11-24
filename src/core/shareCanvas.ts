import tokens from '../../shared/tokens/design-tokens.json';
import {canonicalLanguageLabel} from './text';
import type {
  FontPreference,
  Hymn,
  HymnVersion,
  ShareFormatId,
  ShareThemeId,
} from './types';

export interface ShareFormatSpec {
  id: ShareFormatId;
  width: number;
  height: number;
  label: string;
  imageKey: string;
}

export interface ShareThemeSpec {
  id: ShareThemeId;
  label: string;
  assetSlug: string;
  background: string;
  overlay: string;
  logoVariant: 'dark' | 'white';
  title: string;
  text: string;
  muted: string;
  accent: string;
  accentLight: string;
  refrain: string;
  comment: string;
}

export const SHARE_FORMATS: ShareFormatSpec[] = tokens.shareCard.formats.map((f) => ({
  id: f.id as ShareFormatId,
  width: f.width,
  height: f.height,
  label: f.label,
  imageKey: f.id.replace(':', 'x'),
}));

export const SHARE_THEMES: ShareThemeSpec[] = (
  Object.entries(tokens.shareCard.themes) as Array<[ShareThemeId, Record<string, string>]>
).map(([id, theme]) => ({
  id,
  label: theme.label || id,
  assetSlug: theme.assetSlug || id,
  background: theme.background,
  overlay: theme.overlay,
  logoVariant: theme.logoVariant === 'white' ? 'white' : 'dark',
  title: theme.title,
  text: theme.text,
  muted: theme.muted,
  accent: theme.accent,
  accentLight: theme.accentLight,
  refrain: theme.refrain,
  comment: theme.comment,
}));

const BODY_FONT_STACKS: Record<FontPreference, string> = {
  system: "-apple-system, BlinkMacSystemFont, 'Segoe UI', 'Helvetica Neue', Arial, sans-serif",
  'open-sans': "'Open Sans', 'Plus Jakarta Sans', sans-serif",
  lora: "'Lora', Georgia, serif",
  atkinson: "'Atkinson Hyperlegible', 'Open Sans', sans-serif",
};

const TITLE_FONT = "'Lora', Georgia, serif";
const TAGLINE_FONT = "'Lora', Georgia, serif";

const imageCache = new Map<string, HTMLImageElement | null>();

function loadImage(src: string): Promise<HTMLImageElement | null> {
  if (imageCache.has(src)) {
    return Promise.resolve(imageCache.get(src) ?? null);
  }
  return new Promise((resolve) => {
    const img = new Image();
    img.onload = () => {
      imageCache.set(src, img);
      resolve(img);
    };
    img.onerror = () => {
      imageCache.set(src, null);
      resolve(null);
    };
    img.src = src;
  });
}

async function loadFirstImage(candidates: string[]): Promise<HTMLImageElement | null> {
  for (const src of candidates) {
    const img = await loadImage(src);
    if (img) return img;
  }
  return null;
}

async function waitForCanvasFonts(bodyFontPref: FontPreference): Promise<void> {
  if (typeof document === 'undefined' || !document.fonts?.load) return;
  try {
    const family =
      bodyFontPref === 'lora'
        ? '"Lora"'
        : bodyFontPref === 'atkinson'
          ? '"Atkinson Hyperlegible"'
          : '"Open Sans"';
    await Promise.allSettled([
      document.fonts.load(`700 38px "Lora"`),
      document.fonts.load(`600 22px ${family}`),
      document.fonts.load(`italic 18px "Lora"`),
    ]);
    await document.fonts.ready;
  } catch {
    // Fallback gracefully
  }
}

function wrapText(ctx: CanvasRenderingContext2D, text: string, maxWidth: number): string[] {
  if (maxWidth <= 0) return [String(text || '')];
  const safeWidth = Math.max(20, Math.floor(maxWidth * 0.95));
  const words = String(text || '').split(/\s+/);
  const lines: string[] = [];
  let current = '';

  for (const word of words) {
    const candidate = current ? `${current} ${word}` : word;
    if (ctx.measureText(candidate).width <= safeWidth) {
      current = candidate;
      continue;
    }
    if (current) lines.push(current);
    current = '';
    let fragment = '';
    for (const char of word) {
      const test = fragment + char;
      if (fragment && ctx.measureText(test).width > safeWidth) {
        lines.push(fragment);
        fragment = char;
      } else {
        fragment = test;
      }
    }
    current = fragment;
  }

  if (current) lines.push(current);
  return lines.length > 0 ? lines : [''];
}

function measureLines(
  ctx: CanvasRenderingContext2D,
  sourceLines: string[],
  maxWidth: number,
): string[] {
  return sourceLines.flatMap((line) => wrapText(ctx, line, maxWidth));
}

function setFont(ctx: CanvasRenderingContext2D, weight: string, size: number, family: string): void {
  ctx.font = `${weight} ${size}px ${family}`;
}

type LayoutElement =
  | {type: 'source-number'; text: string; y: number; size: number}
  | {type: 'title'; lines: string[]; y: number; size: number}
  | {type: 'language'; text: string; y: number; size: number}
  | {type: 'divider'; y: number}
  | {
      type: 'refrain';
      lines: string[];
      y: number;
      height: number;
      size: number;
      labelSize: number;
      lineHeight: number;
      paddingY: number;
    }
  | {type: 'comment'; lines: string[]; y: number; size: number; lineHeight: number}
  | {
      type: 'verse';
      number: string | null;
      lines: string[];
      y: number;
      size: number;
      lineHeight: number;
      numberGutter: number;
    };

function prepareLayout(
  ctx: CanvasRenderingContext2D,
  hymn: Hymn,
  version: HymnVersion,
  width: number,
  scale: number,
  bodyFont: string,
) {
  const marginX = Math.round(width * 0.08);
  const contentWidth = width - marginX * 2;
  const headerHeight = Math.round(168 * scale);
  const footerHeight = Math.round(112 * scale);
  const titleSize = Math.max(24, Math.round(38 * scale));
  const numberSize = Math.max(15, Math.round(19 * scale));
  const languageSize = Math.max(14, Math.round(17 * scale));
  const bodySize = Math.max(16, Math.round(22 * scale));
  const lineHeight = Math.round(bodySize * 1.5);
  const smallSize = Math.max(13, Math.round(16 * scale));
  const refrainLabelSize = Math.max(13, Math.round(15 * scale));
  const gap = Math.round(24 * scale);

  let y = headerHeight + Math.round(42 * scale);
  const elements: LayoutElement[] = [];

  const sourceNumber = version.source?.number;
  if (sourceNumber != null && String(sourceNumber).trim()) {
    elements.push({type: 'source-number', text: `N° ${sourceNumber}`, y, size: numberSize});
    y += Math.round(numberSize * 1.9);
  }

  const title = String(version.title || hymn.title || '').trim();
  setFont(ctx, '700', titleSize, TITLE_FONT);
  const titleLines = wrapText(ctx, title, contentWidth);
  elements.push({type: 'title', lines: titleLines, y, size: titleSize});
  y += titleLines.length * Math.round(titleSize * 1.24) + Math.round(10 * scale);

  const language = canonicalLanguageLabel(version.language?.code, version.language?.label);
  if (language) {
    elements.push({type: 'language', text: language, y, size: languageSize});
    y += Math.round(languageSize * 2.1);
  }

  elements.push({type: 'divider', y});
  y += Math.round(36 * scale);

  for (const block of version.content || []) {
    const cleanLines = (block.lines || []).map((l) => String(l ?? '')).filter((l) => l.trim().length > 0);
    if (cleanLines.length === 0) continue;

    if (block.type === 'refrain') {
      setFont(ctx, '600', bodySize, bodyFont);
      const lines = measureLines(ctx, cleanLines, contentWidth - Math.round(40 * scale));
      const labelHeight = Math.round(refrainLabelSize * 1.85);
      const paddingY = Math.round(16 * scale);
      const blockHeight = paddingY * 2 + labelHeight + lines.length * lineHeight;
      elements.push({
        type: 'refrain',
        lines,
        y,
        height: blockHeight,
        size: bodySize,
        labelSize: refrainLabelSize,
        lineHeight,
        paddingY,
      });
      y += blockHeight + gap;
      continue;
    }

    if (block.type === 'comment') {
      setFont(ctx, 'italic', smallSize, bodyFont);
      const lines = measureLines(ctx, cleanLines, contentWidth);
      const commentLineHeight = Math.round(smallSize * 1.5);
      elements.push({type: 'comment', lines, y, size: smallSize, lineHeight: commentLineHeight});
      y += lines.length * commentLineHeight + Math.round(18 * scale);
      continue;
    }

    const explicitNum =
      block.type === 'verse' && block.number != null && String(block.number).trim()
        ? String(block.number).trim()
        : null;
    const numberGutter = explicitNum ? Math.round(46 * scale) : 0;
    setFont(ctx, '500', bodySize, bodyFont);
    const lines = measureLines(ctx, cleanLines, contentWidth - numberGutter);
    elements.push({
      type: 'verse',
      number: explicitNum,
      lines,
      y,
      size: bodySize,
      lineHeight,
      numberGutter,
    });
    y += lines.length * lineHeight + Math.round(22 * scale);
  }

  return {
    width,
    scale,
    marginX,
    contentWidth,
    headerHeight,
    footerHeight,
    elements,
    requiredHeight: Math.ceil(y + Math.round(32 * scale) + footerHeight),
  };
}

function drawRoundedRect(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  w: number,
  h: number,
  r: number,
): void {
  ctx.beginPath();
  ctx.moveTo(x + r, y);
  ctx.arcTo(x + w, y, x + w, y + h, r);
  ctx.arcTo(x + w, y + h, x, y + h, r);
  ctx.arcTo(x, y + h, x, y, r);
  ctx.arcTo(x, y, x + w, y, r);
  ctx.closePath();
}

function drawImageCover(
  ctx: CanvasRenderingContext2D,
  img: HTMLImageElement,
  width: number,
  height: number,
): void {
  const imgAspect = img.width / img.height;
  const canvasAspect = width / height;
  let sx = 0;
  let sy = 0;
  let sw = img.width;
  let sh = img.height;
  if (imgAspect > canvasAspect) {
    sw = img.height * canvasAspect;
    sx = (img.width - sw) / 2;
  } else {
    sh = img.width / canvasAspect;
    sy = (img.height - sh) / 2;
  }
  ctx.drawImage(img, sx, sy, sw, sh, 0, 0, width, height);
}

function drawImageContain(
  ctx: CanvasRenderingContext2D,
  img: HTMLImageElement,
  centerX: number,
  topY: number,
  maxSize: number,
): void {
  const iw = img.naturalWidth || img.width;
  const ih = img.naturalHeight || img.height;
  if (!iw || !ih) return;
  const ratio = Math.min(maxSize / iw, maxSize / ih);
  const drawW = iw * ratio;
  const drawH = ih * ratio;
  const drawX = centerX - drawW / 2;
  const drawY = topY + (maxSize - drawH) / 2;
  ctx.drawImage(img, drawX, drawY, drawW, drawH);
}

export function autoShareFormatFor(version: HymnVersion): ShareFormatId {
  const blocks = version.content || [];
  const characters = blocks.reduce(
    (sum, blk) => sum + (blk.lines || []).reduce((s, l) => s + l.length, 0),
    0,
  );
  if (characters < 240 && blocks.length <= 3) return '1:1';
  if (characters < 420 && blocks.length <= 4) return '4:5';
  if (characters < 600 && blocks.length <= 5) return '3:4';
  if (characters < 800 && blocks.length <= 6) return '2:3';
  if (characters < 1100 && blocks.length <= 8) return '9:16';
  if (characters < 1400 && blocks.length <= 10) return '9:17';
  if (characters < 1800 && blocks.length <= 12) return '9:18';
  return '9:19';
}

export async function renderShareImage(
  canvas: HTMLCanvasElement,
  hymn: Hymn,
  version: HymnVersion,
  formatId: ShareFormatId,
  themeId: ShareThemeId,
  bodyFontPref: FontPreference,
): Promise<{width: number; height: number}> {
  await waitForCanvasFonts(bodyFontPref);

  const format = SHARE_FORMATS.find((f) => f.id === formatId) || SHARE_FORMATS[0];
  const palette = SHARE_THEMES.find((t) => t.id === themeId) || SHARE_THEMES[0];
  const bodyFont = BODY_FONT_STACKS[bodyFontPref] || BODY_FONT_STACKS['open-sans'];

  const [bgImage, logoImg] = await Promise.all([
    loadFirstImage([
      `/assets/share/themes/theme-${palette.assetSlug}-${format.imageKey}.jpg`,
      `/assets/share/themes/theme-${palette.assetSlug}-${format.imageKey}.png`,
      `/assets/share/themes/theme-${palette.id}-${format.imageKey}.jpg`,
      `/assets/share/themes/theme-${palette.id}.jpg`,
    ]),
    loadFirstImage([
      `/assets/share/logo/logo-cantiques-eujc-${palette.assetSlug}.png`,
      `/assets/share/logo/logo-cantiques-eujc-${palette.assetSlug}.svg`,
      `/assets/share/logo/logo-share-${palette.logoVariant}.png`,
      `/assets/share/logo/logo-share-${palette.logoVariant}.svg`,
    ]),
  ]);

  const measureCanvas = document.createElement('canvas');
  const measureCtx = measureCanvas.getContext('2d');
  if (!measureCtx) return {width: format.width, height: format.height};

  let scale = 1;
  let layout = prepareLayout(measureCtx, hymn, version, format.width, scale, bodyFont);

  while (layout.requiredHeight > format.height && scale > 0.68) {
    scale = Math.max(0.68, scale - 0.04);
    layout = prepareLayout(measureCtx, hymn, version, format.width, scale, bodyFont);
  }
  const maxScale = 2.2;
  while (layout.requiredHeight < format.height * 0.9 && scale < maxScale) {
    const next = Math.min(maxScale, scale + 0.06);
    const trial = prepareLayout(measureCtx, hymn, version, format.width, next, bodyFont);
    if (trial.requiredHeight > format.height) break;
    scale = next;
    layout = trial;
  }

  const width = format.width;
  const height = Math.max(format.height, layout.requiredHeight);
  const pixelRatio = height > 2600 ? 1 : 2;
  canvas.width = width * pixelRatio;
  canvas.height = height * pixelRatio;

  const ctx = canvas.getContext('2d');
  if (!ctx) return {width, height};
  ctx.scale(pixelRatio, pixelRatio);
  ctx.textBaseline = 'top';

  ctx.fillStyle = palette.background;
  ctx.fillRect(0, 0, width, height);

  if (bgImage) {
    drawImageCover(ctx, bgImage, width, height);
    ctx.fillStyle = palette.overlay;
    ctx.fillRect(0, 0, width, height);

    // Subtle vertical scrim anchoring readability across bright Bible pages & footer
    ctx.save();
    const scrim = ctx.createLinearGradient(0, 0, 0, height);
    scrim.addColorStop(0, 'transparent');
    scrim.addColorStop(0.55, 'transparent');
    scrim.addColorStop(1, palette.background);
    ctx.globalAlpha = 0.42;
    ctx.fillStyle = scrim;
    ctx.fillRect(0, 0, width, height);
    ctx.restore();
  } else {
    ctx.save();
    ctx.strokeStyle = palette.accent;
    ctx.globalAlpha = 0.2;
    ctx.lineWidth = 1.5;
    ctx.strokeRect(32, 32, width - 64, height - 64);
    ctx.restore();
  }

  const centerX = width / 2;
  const logoSize = Math.round(68 * scale);
  if (logoImg) {
    drawImageContain(ctx, logoImg, centerX, Math.round(44 * scale), logoSize);
  }

  setFont(ctx, '700', Math.round(23 * scale), TITLE_FONT);
  ctx.textAlign = 'center';
  ctx.fillStyle = palette.title;
  ctx.fillText('Cantiques EUJC', centerX, Math.round(124 * scale));

  setFont(ctx, 'italic', Math.round(14 * scale), TAGLINE_FONT);
  ctx.fillStyle = palette.muted;
  ctx.fillText('Le recueil dans votre poche', centerX, Math.round(154 * scale));

  for (const el of layout.elements) {
    if (el.type === 'source-number') {
      setFont(ctx, '700', el.size, TITLE_FONT);
      ctx.fillStyle = palette.accent;
      ctx.textAlign = 'center';
      ctx.fillText(el.text, centerX, el.y);
    } else if (el.type === 'title') {
      setFont(ctx, '700', el.size, TITLE_FONT);
      ctx.fillStyle = palette.title;
      ctx.textAlign = 'center';
      let ty = el.y;
      const lh = Math.round(el.size * 1.24);
      for (const line of el.lines) {
        ctx.fillText(line, centerX, ty);
        ty += lh;
      }
    } else if (el.type === 'language') {
      setFont(ctx, '600', el.size, bodyFont);
      ctx.fillStyle = palette.muted;
      ctx.textAlign = 'center';
      ctx.fillText(el.text, centerX, el.y);
    } else if (el.type === 'divider') {
      const halfDiv = Math.round(44 * scale);
      ctx.strokeStyle = palette.accentLight;
      ctx.lineWidth = 2;
      ctx.beginPath();
      ctx.moveTo(centerX - halfDiv, el.y);
      ctx.lineTo(centerX + halfDiv, el.y);
      ctx.stroke();
    } else if (el.type === 'refrain') {
      const padX = Math.round(16 * scale);
      const boxX = layout.marginX - padX;
      const boxW = width - boxX * 2;
      ctx.fillStyle = palette.refrain;
      drawRoundedRect(ctx, boxX, el.y, boxW, el.height, 16);
      ctx.fill();

      setFont(ctx, '700', el.labelSize, TITLE_FONT);
      ctx.fillStyle = palette.accent;
      ctx.textAlign = 'left';
      let ry = el.y + el.paddingY;
      ctx.fillText('REFRAIN', layout.marginX, ry);
      ry += Math.round(el.labelSize * 1.85);

      setFont(ctx, '600', el.size, bodyFont);
      ctx.fillStyle = palette.text;
      for (const line of el.lines) {
        ctx.fillText(line, layout.marginX, ry);
        ry += el.lineHeight;
      }
    } else if (el.type === 'comment') {
      setFont(ctx, 'italic', el.size, bodyFont);
      ctx.fillStyle = palette.comment;
      ctx.textAlign = 'left';
      let cy = el.y;
      for (const line of el.lines) {
        ctx.fillText(line, layout.marginX, cy);
        cy += el.lineHeight;
      }
    } else {
      ctx.textAlign = 'left';
      if (el.number !== null) {
        setFont(ctx, '700', Math.round(el.size * 0.94), TITLE_FONT);
        ctx.fillStyle = palette.accent;
        ctx.fillText(`${el.number}.`, layout.marginX, el.y);
      }
      setFont(ctx, '500', el.size, bodyFont);
      ctx.fillStyle = palette.text;
      let vy = el.y;
      for (const line of el.lines) {
        ctx.fillText(line, layout.marginX + el.numberGutter, vy);
        vy += el.lineHeight;
      }
    }
  }

  const footerLineY = height - layout.footerHeight + Math.round(24 * scale);
  ctx.save();
  ctx.strokeStyle = palette.accent;
  ctx.globalAlpha = 0.28;
  ctx.lineWidth = 1.2;
  ctx.beginPath();
  ctx.moveTo(layout.marginX, footerLineY);
  ctx.lineTo(width - layout.marginX, footerLineY);
  ctx.stroke();
  ctx.restore();

  const footY = footerLineY + Math.round(28 * scale);
  setFont(ctx, '700', Math.round(15 * scale), TITLE_FONT);
  ctx.fillStyle = palette.title;
  ctx.textAlign = 'left';
  ctx.fillText('Cantiques EUJC', layout.marginX, footY);

  setFont(ctx, '600', Math.round(13 * scale), bodyFont);
  ctx.fillStyle = palette.accent;
  ctx.textAlign = 'right';
  const rawHost = typeof window !== 'undefined' ? window.location.hostname : '';
  const host =
    rawHost && rawHost !== 'localhost' && !rawHost.startsWith('127.') && !rawHost.endsWith('.run.app')
      ? window.location.host
      : 'dev-cantiques-eujc.lnk-studio.com';
  ctx.fillText(host, width - layout.marginX, footY + 2);

  return {width, height};
}

export function canvasToBlob(canvas: HTMLCanvasElement): Promise<Blob | null> {
  return new Promise((resolve) => {
    canvas.toBlob((blob) => resolve(blob), 'image/png');
  });
}
