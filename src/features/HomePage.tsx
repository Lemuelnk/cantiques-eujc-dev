import {
  ArrowRight,
  BookOpen,
  Clock,
  Flame,
  FolderOpen,
  Heart,
  Search,
  Sparkles,
  SunMedium,
} from 'lucide-react';
import React, {useEffect, useMemo, useState} from 'react';
import type {DomainId, SearchIndexItem} from '../core/types';
import {useApp} from '../services/AppContext';
import {PWAInstallButton} from '../ui/PWAInstallButton';
import {Link, useRouter} from '../ui/router';

const DOMAIN_META: Record<
  DomainId,
  {icon: typeof BookOpen; accentClass: string; bgSoftClass: string}
> = {
  lessons: {
    icon: BookOpen,
    accentClass: 'text-[var(--accent-primary)]',
    bgSoftClass: 'bg-[var(--accent-primary-soft)]',
  },
  sunday: {
    icon: SunMedium,
    accentClass: 'text-[var(--accent-brass)]',
    bgSoftClass: 'bg-[var(--accent-brass-soft)]',
  },
  prayer: {
    icon: Flame,
    accentClass: 'text-[#3B4C86] dark:text-[#99A8EC]',
    bgSoftClass: 'bg-[#3B4C86]/10 dark:bg-[#99A8EC]/14',
  },
  'a-classer': {
    icon: FolderOpen,
    accentClass: 'text-[var(--accent-teal)]',
    bgSoftClass: 'bg-[#2C6B5E]/10 dark:bg-[#6EC0AE]/14',
  },
};

export function HomePage() {
  const {navigate} = useRouter();
  const {catalog, stats, recents, favorites, searchItems, ensureSearchIndexLoaded} = useApp();
  const [query, setQuery] = useState('');

  useEffect(() => {
    if (recents.length > 0 && searchItems.length === 0) {
      void ensureSearchIndexLoaded();
    }
  }, [recents.length, searchItems.length, ensureSearchIndexLoaded]);

  const byId = useMemo(() => {
    const map = new Map<string, SearchIndexItem>();
    for (const item of searchItems) map.set(item.id, item);
    return map;
  }, [searchItems]);

  const domainCounts = useMemo(() => {
    const counts = new Map<DomainId, {categories: number; hymns: number}>();
    for (const cat of catalog?.categories || []) {
      if (cat.status !== 'active') continue;
      const cur = counts.get(cat.domain) || {categories: 0, hymns: 0};
      cur.categories += 1;
      cur.hymns += cat.hymnCount;
      counts.set(cat.domain, cur);
    }
    return counts;
  }, [catalog]);

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = query.trim();
    navigate(trimmed ? `/recherche?q=${encodeURIComponent(trimmed)}` : '/recherche');
  };

  const recentEntries = useMemo(
    () =>
      recents
        .slice(0, 6)
        .map((r) => ({ref: r, item: byId.get(r.id)}))
        .filter((x): x is {ref: typeof x.ref; item: SearchIndexItem} => Boolean(x.item)),
    [recents, byId],
  );

  return (
    <div className="mx-auto max-w-6xl px-4 py-6 sm:px-6 sm:py-10 space-y-10">
      {/* Editorial Hero & Search */}
      <section className="rounded-3xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-6 shadow-[var(--shadow-card)] sm:p-8 lg:p-10">
        <div className="flex flex-col gap-6 lg:flex-row lg:items-end lg:justify-between">
          <div className="max-w-2xl space-y-3">
            <p className="text-xs font-semibold uppercase tracking-[0.16em] text-[var(--accent-primary)]">
              Église Universelle de Jésus-Christ
            </p>
            <h1 className="font-display text-3xl font-bold tracking-tight text-[var(--text-primary)] sm:text-4xl">
              Le recueil dans votre poche
            </h1>
            <p className="text-sm leading-relaxed text-[var(--text-secondary)] sm:text-base">
              Louange, prière et leçons bibliques en Swahili, Tshiluba, Lingala et Français —
              consultables instantanément, même sans connexion.
            </p>
            {stats && stats.uniqueHymns > 0 && (
              <p className="pt-1 text-xs font-medium tracking-wide text-[var(--text-tertiary)] tabular-nums">
                {stats.uniqueHymns.toLocaleString('fr-FR')} cantiques ·{' '}
                {stats.activeCategories} recueils · {stats.knownLanguagesCount} langues
              </p>
            )}
          </div>

          <div className="flex flex-wrap items-center gap-3">
            <PWAInstallButton />
            <Link
              to="/favoris"
              className="inline-flex min-h-[44px] items-center gap-2 rounded-xl border border-[var(--border-soft)] bg-[var(--bg-page-alt)] px-4 py-2 text-sm font-medium text-[var(--text-primary)] transition hover:border-[var(--border-strong)]"
            >
              <Heart className="h-4 w-4 text-[var(--accent-brass)]" />
              <span>Favoris ({favorites.length})</span>
            </Link>
          </div>
        </div>

        {/* Instant Search Form */}
        <form onSubmit={handleSearchSubmit} className="mt-6">
          <div className="flex items-center gap-2 rounded-2xl border border-[var(--border-strong)] bg-[var(--bg-page)] p-1.5 pl-4 focus-within:border-[var(--accent-primary)] focus-within:ring-2 focus-within:ring-[var(--accent-primary-soft)]">
            <Search className="h-5 w-5 shrink-0 text-[var(--text-tertiary)]" />
            <input
              type="search"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Rechercher un titre, un couplet ou un numéro (ex. 176)..."
              aria-label="Rechercher un cantique"
              className="min-w-0 flex-1 bg-transparent py-2.5 text-sm text-[var(--text-primary)] placeholder:text-[var(--text-tertiary)] focus:outline-none sm:text-base"
            />
            <button
              type="submit"
              className="inline-flex min-h-[44px] shrink-0 items-center gap-1.5 rounded-xl bg-[var(--accent-primary)] px-4 py-2 text-sm font-semibold text-[var(--text-inverse)] transition hover:bg-[var(--accent-primary-hover)] whitespace-nowrap"
            >
              <span>Chercher</span>
              <ArrowRight className="h-4 w-4" />
            </button>
          </div>
        </form>
      </section>

      {/* Notice if corpus files have not been built yet */}
      {catalog && catalog.categories.length === 0 && (
        <section className="rounded-2xl border border-[var(--border-strong)] bg-[var(--accent-brass-soft)] p-5 text-sm text-[var(--text-primary)] space-y-1.5">
          <p className="font-semibold">
            Recueil prêt pour la synchronisation des données
          </p>
          <p className="text-xs leading-relaxed text-[var(--text-secondary)]">
            Placez vos fichiers canoniques JSON dans{' '}
            <code className="rounded bg-[var(--bg-elevated)] px-1.5 py-0.5 font-mono">
              legacy-pwa/app/data/canonical/
            </code>{' '}
            puis exécutez{' '}
            <code className="rounded bg-[var(--bg-elevated)] px-1.5 py-0.5 font-mono">
              npm run data:build
            </code>{' '}
            pour peupler les recueils et l’index de recherche hors ligne.
          </p>
        </section>
      )}

      {/* Domains Grid */}
      <section className="space-y-4">
        <div className="flex items-baseline justify-between gap-4">
          <h2 className="font-display text-xl font-semibold text-[var(--text-primary)] sm:text-2xl">
            Explorer le recueil
          </h2>
          <Link
            to="/bibliotheque"
            className="inline-flex items-center gap-1 text-sm font-semibold text-[var(--accent-primary)] hover:underline whitespace-nowrap"
          >
            <span>Tout voir</span>
            <ArrowRight className="h-4 w-4" />
          </Link>
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {(catalog?.domains || []).map((domain) => {
            const meta = DOMAIN_META[domain.id];
            const Icon = meta.icon;
            const counts = domainCounts.get(domain.id);

            return (
              <Link
                key={domain.id}
                to={`/bibliotheque?domain=${domain.id}`}
                className="group flex flex-col justify-between rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-5 shadow-[var(--shadow-soft)] transition hover:-translate-y-0.5 hover:border-[var(--border-strong)] hover:shadow-[var(--shadow-card)]"
              >
                <div>
                  <div
                    className={`mb-4 inline-flex h-11 w-11 items-center justify-center rounded-xl ${meta.bgSoftClass} ${meta.accentClass}`}
                  >
                    <Icon className="h-5 w-5" />
                  </div>
                  <h3 className="font-display text-lg font-semibold text-[var(--text-primary)] group-hover:text-[var(--accent-primary)] transition-colors">
                    {domain.label}
                  </h3>
                  <p className="mt-1.5 text-sm leading-relaxed text-[var(--text-secondary)]">
                    {domain.description}
                  </p>
                </div>

                {counts && (
                  <div className="mt-5 flex items-center justify-between border-t border-[var(--border-soft)] pt-3 text-xs font-medium text-[var(--text-tertiary)] tabular-nums">
                    <span>
                      {counts.categories} rubriques · {counts.hymns} cantiques
                    </span>
                    <ArrowRight className="h-4 w-4 text-[var(--text-tertiary)] transition-transform group-hover:translate-x-0.5 group-hover:text-[var(--accent-primary)]" />
                  </div>
                )}
              </Link>
            );
          })}
        </div>
      </section>

      {/* Recents or Curated Quick Starts */}
      {(recentEntries.length > 0 || (catalog && catalog.categories.length > 0)) && (
        <section className="space-y-4">
          <div className="flex items-baseline justify-between gap-4">
            <h2 className="font-display text-xl font-semibold text-[var(--text-primary)] sm:text-2xl">
              {recentEntries.length > 0 ? 'Récemment lus' : 'Accès direct'}
            </h2>
            {recentEntries.length > 0 && (
              <Link
                to="/historique"
                className="inline-flex items-center gap-1 text-sm font-semibold text-[var(--accent-primary)] hover:underline whitespace-nowrap"
              >
                <span>Historique complet</span>
                <ArrowRight className="h-4 w-4" />
              </Link>
            )}
          </div>

          {recentEntries.length > 0 ? (
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
              {recentEntries.map(({ref, item}) => {
                const targetCat = ref.category || item.primaryCategory;
                return (
                  <Link
                    key={item.id}
                    to={`/cantique/${encodeURIComponent(targetCat)}/${encodeURIComponent(item.routeKey)}`}
                    className="flex min-h-[72px] items-center justify-between gap-3 rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] px-4 py-3.5 transition hover:border-[var(--border-strong)]"
                  >
                    <div className="min-w-0 flex-1">
                      <div className="flex items-baseline gap-2">
                        {item.number && (
                          <span className="shrink-0 text-xs font-bold tabular-nums text-[var(--accent-primary)]">
                            N° {item.number}
                          </span>
                        )}
                        <p className="truncate text-sm font-semibold text-[var(--text-primary)]">
                          {item.title}
                        </p>
                      </div>
                      <p className="mt-0.5 truncate text-xs text-[var(--text-secondary)]">
                        {item.languages.map((l) => l.label).join(', ')} · {item.previewLine || 'Ouvrir'}
                      </p>
                    </div>
                    <Clock className="h-4 w-4 shrink-0 text-[var(--text-tertiary)]" />
                  </Link>
                );
              })}
            </div>
          ) : (
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
              {catalog!.categories
                .filter((c) => c.status === 'active')
                .slice(0, 3)
                .map((cat) => (
                  <Link
                    key={cat.id}
                    to={`/categorie/${encodeURIComponent(cat.id)}`}
                    className="flex min-h-[68px] items-center justify-between gap-3 rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] px-4 py-3.5 transition hover:border-[var(--border-strong)]"
                  >
                    <div className="min-w-0">
                      <p className="truncate text-sm font-semibold text-[var(--text-primary)]">{cat.title}</p>
                      <p className="mt-0.5 text-xs text-[var(--text-secondary)] tabular-nums">
                        {cat.shortLabel} · {cat.hymnCount} cantique{cat.hymnCount > 1 ? 's' : ''}
                      </p>
                    </div>
                    <Sparkles className="h-4 w-4 shrink-0 text-[var(--accent-brass)]" />
                  </Link>
                ))}
            </div>
          )}
        </section>
      )}
    </div>
  );
}
