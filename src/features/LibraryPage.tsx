import {ArrowRight, Flag, Lock} from 'lucide-react';
import {useMemo} from 'react';
import {canonicalLanguageLabel} from '../core/text';
import type {DomainId} from '../core/types';
import {useApp} from '../services/AppContext';
import {Link, useRouter} from '../ui/router';

export function LibraryPage() {
  const {params, navigate} = useRouter();
  const {catalog} = useApp();

  const activeDomain = (params.get('domain') as DomainId) || 'lessons';

  const domains = catalog?.domains || [];
  const categories = useMemo(() => {
    return (catalog?.categories || [])
      .filter((c) => c.domain === activeDomain)
      .sort((a, b) => a.order - b.order);
  }, [catalog, activeDomain]);

  const currentDomainObj = domains.find((d) => d.id === activeDomain);

  const reportScope =
    activeDomain === 'lessons'
      ? 'liste-lessons'
      : activeDomain === 'sunday'
        ? 'liste-dimanche'
        : activeDomain === 'prayer'
          ? 'liste-priere'
          : 'global';

  return (
    <div className="mx-auto max-w-6xl px-4 py-6 sm:px-6 space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="font-display text-2xl font-bold text-[var(--text-primary)] sm:text-3xl">
            Bibliothèque
          </h1>
          <p className="mt-1 text-sm text-[var(--text-secondary)]">
            {currentDomainObj?.description || 'Parcourez l’ensemble des rubriques du recueil.'}
          </p>
        </div>

        <Link
          to={`/signaler?scope=${reportScope}`}
          className="inline-flex min-h-[44px] items-center gap-2 self-start rounded-xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] px-3.5 text-xs font-semibold text-[var(--text-secondary)] transition hover:border-[var(--border-strong)] hover:text-[var(--text-primary)] whitespace-nowrap"
        >
          <Flag className="h-3.5 w-3.5" />
          <span>Signaler une anomalie</span>
        </Link>
      </div>

      {/* Domain Switcher Tabs */}
      <div className="flex gap-2 overflow-x-auto pb-1">
        {domains.map((dom) => {
          const active = dom.id === activeDomain;
          return (
            <button
              key={dom.id}
              type="button"
              onClick={() => navigate(`/bibliotheque?domain=${dom.id}`)}
              className={`min-h-[44px] shrink-0 rounded-xl border px-4 text-sm font-medium transition whitespace-nowrap ${
                active
                  ? 'border-[var(--accent-primary)] bg-[var(--accent-primary)] font-semibold text-[var(--text-inverse)]'
                  : 'border-[var(--border-soft)] bg-[var(--bg-elevated)] text-[var(--text-secondary)] hover:border-[var(--border-strong)]'
              }`}
            >
              {dom.label}
            </button>
          );
        })}
      </div>

      {/* Categories Grid */}
      {categories.length === 0 ? (
        <div className="rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-8 text-center space-y-2">
          <p className="font-display text-lg font-semibold text-[var(--text-primary)]">
            Aucune rubrique synchronisée dans ce domaine
          </p>
          <p className="text-sm text-[var(--text-secondary)]">
            Ajoutez vos fichiers JSON dans{' '}
            <code className="rounded bg-[var(--bg-page-alt)] px-1.5 py-0.5 font-mono text-xs">
              legacy-pwa/app/data/canonical/
            </code>{' '}
            puis exécutez{' '}
            <code className="rounded bg-[var(--bg-page-alt)] px-1.5 py-0.5 font-mono text-xs">
              npm run data:build
            </code>
            .
          </p>
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {categories.map((cat) => {
            if (cat.status === 'planned') {
              return (
                <div
                  key={cat.id}
                  aria-disabled="true"
                  className="flex min-h-[84px] items-center justify-between gap-4 rounded-2xl border border-dashed border-[var(--border-strong)] bg-[var(--bg-page-alt)]/70 p-4 opacity-70"
                >
                  <div className="min-w-0">
                    <p className="text-xs font-semibold uppercase tracking-wider text-[var(--text-tertiary)]">
                      {cat.shortLabel}
                    </p>
                    <p className="mt-0.5 truncate text-sm font-semibold text-[var(--text-secondary)]">
                      {cat.title}
                    </p>
                    <p className="mt-1 text-xs text-[var(--text-tertiary)]">
                      Bientôt disponible
                    </p>
                  </div>
                  <Lock className="h-4 w-4 shrink-0 text-[var(--text-tertiary)]" />
                </div>
              );
            }

            const langs = cat.languages.map((code) => canonicalLanguageLabel(code)).join(', ');

            return (
              <Link
                key={cat.id}
                to={`/categorie/${encodeURIComponent(cat.id)}`}
                className="group flex min-h-[84px] items-center justify-between gap-4 rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-4 shadow-[var(--shadow-soft)] transition hover:border-[var(--border-strong)] hover:shadow-[var(--shadow-card)]"
              >
                <div className="min-w-0 flex-1">
                  <p className="text-xs font-semibold uppercase tracking-wider text-[var(--accent-primary)]">
                    {cat.shortLabel}
                  </p>
                  <h2 className="mt-0.5 truncate font-display text-base font-semibold text-[var(--text-primary)] group-hover:text-[var(--accent-primary)] transition-colors">
                    {cat.title}
                  </h2>
                  <p className="mt-1 text-xs text-[var(--text-tertiary)] tabular-nums">
                    {cat.hymnCount} cantique{cat.hymnCount > 1 ? 's' : ''}
                    {langs ? ` · ${langs}` : ''}
                  </p>
                </div>
                <ArrowRight className="h-4 w-4 shrink-0 text-[var(--text-tertiary)] transition-transform group-hover:translate-x-0.5 group-hover:text-[var(--accent-primary)]" />
              </Link>
            );
          })}
        </div>
      )}
    </div>
  );
}
