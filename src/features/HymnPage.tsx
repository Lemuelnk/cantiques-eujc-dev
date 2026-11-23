import {
  ArrowLeft,
  ArrowRight,
  Flag,
  Heart,
  Share2,
  SlidersHorizontal,
  Sun,
} from 'lucide-react';
import {useEffect, useMemo, useState} from 'react';
import {canonicalLanguageLabel, computeRouteKey} from '../core/text';
import type {CanonicalCorpus, Hymn} from '../core/types';
import {useApp} from '../services/AppContext';
import {findHymnInCorpus, loadCorpusByCategory} from '../services/catalogService';
import {useWakeLock} from '../services/pwaHooks';
import {ReaderSettingsSheet} from '../ui/ReaderSettingsSheet';
import {Link, useRouter} from '../ui/router';
import {ShareSheetModal} from '../ui/ShareSheetModal';

export function HymnPage({
  categoryId,
  routeKey,
}: {
  categoryId: string;
  routeKey: string;
}) {
  const {goBack, navigate} = useRouter();
  const {
    catalog,
    preferences,
    updatePreferences,
    isFavorite,
    toggleFavorite,
    recordRecent,
    showToast,
  } = useApp();

  const [corpus, setCorpus] = useState<CanonicalCorpus | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [versionIndex, setVersionIndex] = useState(0);
  const [showSettings, setShowSettings] = useState(false);
  const [showShare, setShowShare] = useState(false);

  const wakeLock = useWakeLock(preferences.keepScreenOn);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    setVersionIndex(0);

    loadCorpusByCategory(categoryId)
      .then((data) => {
        if (!active) return;
        setCorpus(data);
      })
      .catch((err: Error) => {
        if (!active) return;
        setError(err.message || 'Cantique introuvable.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [categoryId]);

  const match = useMemo(() => {
    if (!corpus) return null;
    return findHymnInCorpus(corpus, routeKey);
  }, [corpus, routeKey]);

  const hymn: Hymn | null = match?.hymn || null;
  const hymns = corpus?.hymns || [];
  const currentIdx = match?.index ?? -1;
  const prevHymn = currentIdx > 0 ? hymns[currentIdx - 1] : null;
  const nextHymn = currentIdx >= 0 && currentIdx < hymns.length - 1 ? hymns[currentIdx + 1] : null;

  useEffect(() => {
    if (hymn) {
      recordRecent(hymn.id, categoryId);
    }
  }, [hymn, categoryId, recordRecent]);

  const categoryMeta = useMemo(
    () => catalog?.categories.find((c) => c.id === categoryId),
    [catalog, categoryId],
  );

  const categoryLabel =
    categoryMeta?.title || corpus?.taxonomy?.category_label || categoryId;

  const activeVersion =
    hymn?.versions?.[versionIndex] || hymn?.versions?.[0] || null;

  useEffect(() => {
    if (activeVersion && hymn) {
      document.title = `${activeVersion.title || hymn.title} — Cantiques EUJC`;
    }
    return () => {
      document.title = 'Cantiques EUJC';
    };
  }, [activeVersion, hymn]);

  if (loading) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-12 text-center text-sm text-[var(--text-secondary)]">
        Chargement du cantique…
      </div>
    );
  }

  if (error || !hymn || !activeVersion) {
    return (
      <div className="mx-auto max-w-xl px-4 py-12 text-center space-y-4">
        <p className="font-display text-xl font-semibold text-[var(--text-primary)]">
          {error || 'Ce cantique est introuvable dans cette catégorie.'}
        </p>
        <div className="flex justify-center gap-3">
          <Link
            to={`/categorie/${encodeURIComponent(categoryId)}`}
            className="inline-flex min-h-[44px] items-center rounded-xl bg-[var(--accent-primary)] px-4 text-sm font-semibold text-[var(--text-inverse)]"
          >
            Voir la catégorie
          </Link>
          <Link
            to="/recherche"
            className="inline-flex min-h-[44px] items-center rounded-xl border border-[var(--border-strong)] bg-[var(--bg-elevated)] px-4 text-sm font-semibold text-[var(--text-primary)]"
          >
            Rechercher
          </Link>
        </div>
      </div>
    );
  }

  const fav = isFavorite(hymn.id);
  const sourceNum = activeVersion.source?.number;
  const languageLabel = canonicalLanguageLabel(
    activeVersion.language?.code,
    activeVersion.language?.label,
  );
  const displayTitle = activeVersion.title || hymn.title;

  let verseCounter = 0;

  return (
    <div className="mx-auto max-w-3xl px-4 py-4 sm:px-6 sm:py-6">
      {/* Compact Reading Action Bar */}
      <div className="no-print mb-6 flex items-center justify-between gap-2 border-b border-[var(--border-soft)] pb-3">
        <button
          type="button"
          onClick={() => goBack(`/categorie/${encodeURIComponent(categoryId)}`)}
          className="inline-flex min-h-[44px] items-center gap-2 rounded-xl px-2.5 text-sm font-medium text-[var(--text-secondary)] transition hover:bg-[var(--bg-page-alt)] hover:text-[var(--text-primary)]"
        >
          <ArrowLeft className="h-4 w-4" />
          <span className="truncate max-w-[140px] sm:max-w-xs">{categoryMeta?.shortLabel || 'Retour'}</span>
        </button>

        <div className="flex items-center gap-1">
          {wakeLock.supported && (
            <button
              type="button"
              onClick={() => {
                const next = !preferences.keepScreenOn;
                updatePreferences({keepScreenOn: next});
                showToast(
                  next ? 'Écran maintenu allumé pendant la lecture.' : 'Mise en veille normale réactivée.',
                  'info',
                );
              }}
              aria-label="Garder l’écran allumé"
              title="Garder l’écran allumé"
              className={`flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl transition ${
                preferences.keepScreenOn
                  ? 'bg-[var(--accent-brass-soft)] text-[var(--accent-brass)]'
                  : 'text-[var(--text-secondary)] hover:bg-[var(--bg-page-alt)]'
              }`}
            >
              <Sun className="h-5 w-5" />
            </button>
          )}

          <button
            type="button"
            onClick={() => {
              const added = toggleFavorite(hymn.id, categoryId);
              showToast(added ? 'Ajouté aux favoris.' : 'Retiré des favoris.', added ? 'success' : 'info');
            }}
            aria-label={fav ? 'Retirer des favoris' : 'Ajouter aux favoris'}
            title={fav ? 'Retirer des favoris' : 'Ajouter aux favoris'}
            className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-[var(--text-secondary)] transition hover:bg-[var(--bg-page-alt)]"
          >
            <Heart
              className={`h-5 w-5 ${
                fav ? 'fill-[var(--accent-brass)] text-[var(--accent-brass)]' : ''
              }`}
            />
          </button>

          <button
            type="button"
            onClick={() => setShowShare(true)}
            aria-label="Partager"
            title="Partager"
            className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-[var(--text-secondary)] transition hover:bg-[var(--bg-page-alt)]"
          >
            <Share2 className="h-5 w-5" />
          </button>

          <button
            type="button"
            onClick={() => setShowSettings(true)}
            aria-label="Confort de lecture"
            title="Taille et police"
            className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-[var(--text-secondary)] transition hover:bg-[var(--bg-page-alt)]"
          >
            <SlidersHorizontal className="h-5 w-5" />
          </button>
        </div>
      </div>

      {/* Editorial Reading Canvas */}
      <article className="mx-auto max-w-2xl rounded-3xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] px-5 py-7 shadow-[var(--shadow-card)] sm:px-10 sm:py-10">
        <header className="space-y-3 border-b border-[var(--border-soft)] pb-6">
          {sourceNum != null && String(sourceNum).trim() !== '' && (
            <p className="text-xs font-bold uppercase tracking-[0.16em] tabular-nums text-[var(--accent-primary)]">
              N° {String(sourceNum).trim()}
            </p>
          )}
          <h1 className="font-display text-2xl font-bold leading-tight text-[var(--text-primary)] sm:text-3xl">
            {displayTitle}
          </h1>
          <p className="text-sm text-[var(--text-secondary)]">
            {languageLabel} · {categoryLabel}
          </p>

          {hymn.versions.length > 1 && (
            <div className="flex flex-wrap gap-2 pt-2">
              {hymn.versions.map((ver, idx) => {
                const active = idx === versionIndex;
                const label = canonicalLanguageLabel(ver.language?.code, ver.language?.label);
                return (
                  <button
                    key={ver.id}
                    type="button"
                    onClick={() => setVersionIndex(idx)}
                    className={`min-h-[38px] rounded-xl border px-3.5 text-xs font-semibold transition ${
                      active
                        ? 'border-[var(--accent-primary)] bg-[var(--accent-primary)] text-[var(--text-inverse)]'
                        : 'border-[var(--border-soft)] bg-[var(--bg-page-alt)] text-[var(--text-secondary)] hover:border-[var(--border-strong)]'
                    }`}
                  >
                    {label}
                  </button>
                );
              })}
            </div>
          )}
        </header>

        {/* Lyrics Blocks */}
        <div
          className="font-reader mt-7 space-y-6 text-[var(--text-primary)]"
          style={{
            fontSize: 'calc(17px * var(--reader-scale))',
            lineHeight: 1.68,
          }}
        >
          {(activeVersion.content || []).map((block) => {
            const lines = (block.lines || []).filter((l) => String(l ?? '').trim().length > 0);
            if (lines.length === 0) return null;

            if (block.type === 'refrain') {
              return (
                <section
                  key={block.id}
                  className="rounded-2xl bg-[var(--accent-brass-soft)] px-5 py-4"
                >
                  <p className="mb-1.5 font-sans text-[11px] font-bold uppercase tracking-[0.16em] text-[var(--accent-brass)]">
                    Refrain
                  </p>
                  <div className="space-y-1 font-medium text-[var(--text-primary)]">
                    {lines.map((line, idx) => (
                      <p key={idx}>{line}</p>
                    ))}
                  </div>
                </section>
              );
            }

            if (block.type === 'comment') {
              return (
                <aside
                  key={block.id}
                  className="rounded-xl bg-[var(--bg-page-alt)] px-4 py-3 text-[0.92em] italic text-[var(--text-secondary)]"
                >
                  <p className="mb-1 not-italic font-sans text-[11px] font-semibold uppercase tracking-[0.14em] text-[var(--text-tertiary)]">
                    Note
                  </p>
                  <div className="space-y-1">
                    {lines.map((line, idx) => (
                      <p key={idx}>{line}</p>
                    ))}
                  </div>
                </aside>
              );
            }

            verseCounter++;
            const numLabel =
              block.number != null && String(block.number).trim()
                ? String(block.number).trim()
                : String(verseCounter);

            return (
              <section key={block.id} className="flex items-baseline gap-4">
                <span className="w-6 shrink-0 select-none text-right font-sans text-sm font-bold tabular-nums text-[var(--accent-primary)]">
                  {numLabel}.
                </span>
                <div className="min-w-0 flex-1 space-y-1">
                  {lines.map((line, idx) => (
                    <p key={idx}>{line}</p>
                  ))}
                </div>
              </section>
            );
          })}
        </div>

        {/* Report CTA */}
        <footer className="no-print mt-10 flex flex-wrap items-center justify-between gap-4 border-t border-[var(--border-soft)] pt-6 text-xs text-[var(--text-tertiary)]">
          <span>Une coquille dans les paroles ou le numéro ?</span>
          <Link
            to={`/signaler?scope=cantique&category=${encodeURIComponent(categoryId)}&hymn=${encodeURIComponent(hymn.id)}&version=${encodeURIComponent(activeVersion.id)}`}
            className="inline-flex min-h-[40px] items-center gap-1.5 rounded-xl px-3 font-semibold text-[var(--accent-primary)] transition hover:bg-[var(--accent-primary-soft)]"
          >
            <Flag className="h-3.5 w-3.5" />
            <span>Signaler ou corriger</span>
          </Link>
        </footer>
      </article>

      {/* Previous / Next Hymn Navigation */}
      {(prevHymn || nextHymn) && (
        <nav
          className="no-print mx-auto mt-6 grid max-w-2xl grid-cols-2 gap-3"
          aria-label="Cantique précédent et suivant"
        >
          {prevHymn ? (
            <button
              type="button"
              onClick={() => {
                const rk = computeRouteKey(prevHymn, hymns);
                navigate(`/cantique/${encodeURIComponent(categoryId)}/${encodeURIComponent(rk)}`);
              }}
              className="flex min-h-[56px] items-center gap-2.5 rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] px-4 py-3 text-left transition hover:border-[var(--border-strong)]"
            >
              <ArrowLeft className="h-4 w-4 shrink-0 text-[var(--text-tertiary)]" />
              <div className="min-w-0">
                <p className="text-[11px] font-medium text-[var(--text-tertiary)]">Précédent</p>
                <p className="truncate text-xs font-semibold text-[var(--text-primary)]">
                  {prevHymn.versions?.[0]?.title || prevHymn.title}
                </p>
              </div>
            </button>
          ) : (
            <div />
          )}

          {nextHymn ? (
            <button
              type="button"
              onClick={() => {
                const rk = computeRouteKey(nextHymn, hymns);
                navigate(`/cantique/${encodeURIComponent(categoryId)}/${encodeURIComponent(rk)}`);
              }}
              className="flex min-h-[56px] items-center justify-end gap-2.5 rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] px-4 py-3 text-right transition hover:border-[var(--border-strong)]"
            >
              <div className="min-w-0">
                <p className="text-[11px] font-medium text-[var(--text-tertiary)]">Suivant</p>
                <p className="truncate text-xs font-semibold text-[var(--text-primary)]">
                  {nextHymn.versions?.[0]?.title || nextHymn.title}
                </p>
              </div>
              <ArrowRight className="h-4 w-4 shrink-0 text-[var(--text-tertiary)]" />
            </button>
          ) : (
            <div />
          )}
        </nav>
      )}

      <ReaderSettingsSheet open={showSettings} onClose={() => setShowSettings(false)} />
      <ShareSheetModal
        open={showShare}
        onClose={() => setShowShare(false)}
        hymn={hymn}
        version={activeVersion}
        categoryLabel={categoryLabel}
      />
    </div>
  );
}
