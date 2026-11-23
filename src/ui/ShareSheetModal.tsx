import {Check, Copy, Download, Image as ImageIcon, Share2, X} from 'lucide-react';
import {useEffect, useRef, useState} from 'react';
import {
  autoShareFormatFor,
  canvasToBlob,
  renderShareImage,
  SHARE_FORMATS,
  SHARE_THEMES,
} from '../core/shareCanvas';
import {formatHymnPlainText, getShareFilename} from '../core/shareFormat';
import type {Hymn, HymnVersion, ShareFormatId, ShareThemeId} from '../core/types';
import {useApp} from '../services/AppContext';

export function ShareSheetModal({
  open,
  onClose,
  hymn,
  version,
  categoryLabel,
}: {
  open: boolean;
  onClose: () => void;
  hymn: Hymn;
  version: HymnVersion;
  categoryLabel: string;
}) {
  const {preferences, showToast} = useApp();
  const [formatId, setFormatId] = useState<ShareFormatId>(() => autoShareFormatFor(version));
  const [themeId, setThemeId] = useState<ShareThemeId>(() =>
    preferences.theme === 'dark' ? 'midnight' : 'cream',
  );
  const [rendering, setRendering] = useState(false);
  const [copiedText, setCopiedText] = useState(false);
  const [copiedLink, setCopiedLink] = useState(false);
  const canvasRef = useRef<HTMLCanvasElement | null>(null);

  const canonicalUrl = typeof window !== 'undefined' ? window.location.href : '';

  useEffect(() => {
    if (!open) return;
    setFormatId(autoShareFormatFor(version));
  }, [open, version]);

  useEffect(() => {
    if (!open || !canvasRef.current) return;
    let cancelled = false;
    setRendering(true);
    renderShareImage(canvasRef.current, hymn, version, formatId, themeId, preferences.font)
      .catch((err) => {
        console.error('[ShareSheet] Canvas render error:', err);
      })
      .finally(() => {
        if (!cancelled) setRendering(false);
      });
    return () => {
      cancelled = true;
    };
  }, [open, hymn, version, formatId, themeId, preferences.font]);

  if (!open) return null;

  const plainText = formatHymnPlainText(hymn, version, categoryLabel, canonicalUrl);

  const handleCopyText = async () => {
    try {
      await navigator.clipboard.writeText(plainText);
      setCopiedText(true);
      showToast('Paroles copiées dans le presse-papiers.', 'success');
      window.setTimeout(() => setCopiedText(false), 2000);
    } catch {
      showToast('Copie impossible sur ce navigateur.', 'error');
    }
  };

  const handleCopyLink = async () => {
    try {
      await navigator.clipboard.writeText(canonicalUrl);
      setCopiedLink(true);
      showToast('Lien du cantique copié.', 'success');
      window.setTimeout(() => setCopiedLink(false), 2000);
    } catch {
      showToast('Copie impossible sur ce navigateur.', 'error');
    }
  };

  const handleDownloadImage = async () => {
    if (!canvasRef.current) return;
    const blob = await canvasToBlob(canvasRef.current);
    if (!blob) return;
    const filename = getShareFilename(hymn, version, formatId, themeId);
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    showToast('Image téléchargée.', 'success');
  };

  const handleNativeShareImage = async () => {
    if (!canvasRef.current) return;
    const blob = await canvasToBlob(canvasRef.current);
    if (!blob) return;
    const filename = getShareFilename(hymn, version, formatId, themeId);
    const file = new File([blob], filename, {type: 'image/png'});
    if (navigator.canShare?.({files: [file]})) {
      try {
        await navigator.share({
          files: [file],
          title: version.title || hymn.title,
          text: `${version.title || hymn.title} — Cantiques EUJC`,
        });
        return;
      } catch {
        // Fallback to download if cancelled or unsupported
      }
    }
    await handleDownloadImage();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/55 backdrop-blur-sm sm:items-center sm:p-4"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
      role="dialog"
      aria-modal="true"
      aria-label="Partager le cantique"
    >
      <div className="flex max-h-[92dvh] w-full max-w-2xl flex-col overflow-hidden rounded-t-3xl border border-[var(--border-soft)] bg-[var(--bg-sheet)] shadow-2xl sm:rounded-3xl">
        <div className="flex items-center justify-between border-b border-[var(--border-soft)] px-6 py-4">
          <div>
            <h2 className="font-display text-lg font-semibold text-[var(--text-primary)]">
              Partager ce cantique
            </h2>
            <p className="text-xs text-[var(--text-secondary)] truncate max-w-xs sm:max-w-md">
              {version.title || hymn.title}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-[var(--text-secondary)] hover:bg-[var(--bg-page-alt)]"
            aria-label="Fermer"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto p-6 space-y-6">
          {/* Quick text & link copy */}
          <div className="grid grid-cols-2 gap-3">
            <button
              type="button"
              onClick={handleCopyText}
              className="flex min-h-[48px] items-center justify-center gap-2 rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page-alt)] px-4 py-2.5 text-sm font-semibold text-[var(--text-primary)] transition hover:bg-[var(--accent-primary-soft)] hover:text-[var(--accent-primary)]"
            >
              {copiedText ? <Check className="h-4 w-4 text-[var(--accent-primary)]" /> : <Copy className="h-4 w-4" />}
              <span>{copiedText ? 'Paroles copiées' : 'Copier les paroles'}</span>
            </button>
            <button
              type="button"
              onClick={handleCopyLink}
              className="flex min-h-[48px] items-center justify-center gap-2 rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page-alt)] px-4 py-2.5 text-sm font-semibold text-[var(--text-primary)] transition hover:bg-[var(--accent-primary-soft)] hover:text-[var(--accent-primary)]"
            >
              {copiedLink ? <Check className="h-4 w-4 text-[var(--accent-primary)]" /> : <Share2 className="h-4 w-4" />}
              <span>{copiedLink ? 'Lien copié' : 'Copier le lien'}</span>
            </button>
          </div>

          {/* Image Share Studio */}
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <span className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-[var(--text-tertiary)]">
                <ImageIcon className="h-4 w-4" />
                Carte illustrée (PNG)
              </span>
              <button
                type="button"
                onClick={() => setFormatId(autoShareFormatFor(version))}
                className="text-xs font-semibold text-[var(--accent-primary)] hover:underline"
              >
                Format auto
              </button>
            </div>

            {/* Theme swatches */}
            <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
              {SHARE_THEMES.map((theme) => {
                const active = themeId === theme.id;
                return (
                  <button
                    key={theme.id}
                    type="button"
                    onClick={() => setThemeId(theme.id)}
                    className={`flex min-h-[44px] items-center gap-2.5 rounded-xl border px-3 py-2 text-left text-xs font-semibold transition ${
                      active
                        ? 'border-[var(--accent-primary)] bg-[var(--accent-primary-soft)] text-[var(--accent-primary)]'
                        : 'border-[var(--border-soft)] bg-[var(--bg-page-alt)] text-[var(--text-secondary)]'
                    }`}
                  >
                    <span
                      className="h-4 w-4 shrink-0 rounded-full ring-1 ring-black/15"
                      style={{backgroundColor: theme.background}}
                    />
                    <span className="truncate">{theme.label}</span>
                  </button>
                );
              })}
            </div>

            {/* Format selector */}
            <div className="flex gap-1.5 overflow-x-auto pb-1">
              {SHARE_FORMATS.map((fmt) => {
                const active = formatId === fmt.id;
                return (
                  <button
                    key={fmt.id}
                    type="button"
                    onClick={() => setFormatId(fmt.id)}
                    className={`min-h-[40px] shrink-0 rounded-lg border px-3 py-1.5 text-xs font-medium transition whitespace-nowrap ${
                      active
                        ? 'border-[var(--accent-primary)] bg-[var(--accent-primary)] font-semibold text-[var(--text-inverse)]'
                        : 'border-[var(--border-soft)] bg-[var(--bg-page-alt)] text-[var(--text-secondary)]'
                    }`}
                  >
                    {fmt.id} · {fmt.label}
                  </button>
                );
              })}
            </div>

            {/* Canvas preview */}
            <div className="relative flex max-h-[380px] justify-center overflow-auto rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-page-alt)] p-4">
              <canvas
                ref={canvasRef}
                className={`max-w-[260px] rounded-xl shadow-md transition-opacity ${
                  rendering ? 'opacity-60' : 'opacity-100'
                }`}
                style={{height: 'auto'}}
              />
            </div>
          </div>
        </div>

        <div className="grid grid-cols-2 gap-3 border-t border-[var(--border-soft)] px-6 py-4">
          <button
            type="button"
            onClick={handleDownloadImage}
            className="flex min-h-[48px] items-center justify-center gap-2 rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page-alt)] px-4 text-sm font-semibold text-[var(--text-primary)] transition hover:bg-[var(--bg-elevated)]"
          >
            <Download className="h-4 w-4" />
            <span>Télécharger</span>
          </button>
          <button
            type="button"
            onClick={handleNativeShareImage}
            className="flex min-h-[48px] items-center justify-center gap-2 rounded-xl bg-[var(--accent-primary)] px-4 text-sm font-semibold text-[var(--text-inverse)] transition hover:bg-[var(--accent-primary-hover)]"
          >
            <Share2 className="h-4 w-4" />
            <span>Partager l’image</span>
          </button>
        </div>
      </div>
    </div>
  );
}
