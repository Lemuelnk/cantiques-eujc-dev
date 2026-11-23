import {ArrowRight, Filter, Search, X} from 'lucide-react';
import {useEffect, useMemo, useState} from 'react';
import {computeSearchCounts, filterSearchItems} from '../core/search';
import type {CanonicalLanguageCode, DomainId, SearchMode} from '../core/types';
import {useApp} from '../services/AppContext';
import {HighlightText} from '../ui/HighlightText';
import {Link, useRouter} from '../ui/router';

const LANGUAGE_FILTERS: Array<{code: CanonicalLanguageCode | ''; label: string}> = [
  {code: '', label: 'Toutes les langues'},
  {code: 'lua', label: 'Tshiluba'},
  {code: 'sw', label: 'Swahili'},
  {code: 'ln', label: 'Lingala'},
  {code: 'fr', label: 'Français'},
  {code: 'autres', label: 'Autres'},
];

export function SearchPage() {
  const {params, navigate} = useRouter();
  const {catalog, searchItems, searchLoading, searchError, ensureSearchIndexLoaded} = useApp();

  const [query, setQuery] = useState<string>(() => params.get('q') || '');
  const [mode, setMode] = useState<SearchMode>(() => {
    const m = params.get('mode');
    return m === 'title' || m === 'content' ? m : 'all';
  });
  const [domain, setDomain] = useState<DomainId | ''>(
    () => (params.get('domain') as DomainId) || '',
  );
  const [category, setCategory] = useState<string>(() => params.get('category') || '');
  const [language, setLanguage] = useState<CanonicalLanguageCode | ''>(
    () => (params.get('lang') as CanonicalLanguageCode) || '',
  );
  const [showFilters, setShowFilters] = useState<boolean>(() =>
    Boolean(params.get('domain') || params.get('category') || params.get('lang')),
  );
  const [visibleLimit, setVisibleLimit] = useState<number>(50);

  useEffect(() => {
    void ensureSearchIndexLoaded();
  }, [ensureSearchIndexLoaded]);

  // Sync URL query params silently when query changes
  useEffect(() => {
    const nextParams = new URLSearchParams();
    if (query.trim()) nextParams.set('q', query.trim());
    if (mode !== 'all') nextParams.set('mode', mode);
    if (domain) nextParams.set('domain', domain);
    if (category) nextParams.set('category', category);
    if (language) nextParams.set('lang', language);
    const qs = nextParams.toString();
    navigate(`/recherche${qs ? `?${qs}` : ''}`, {replace: true});
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [query, mode, domain, category, language]);

  // Reset pagination when filters change
  useEffect(() => {
    setVisibleLimit(50);
  }, [query, mode, domain, category, language]);

  const categoryLabels = useMemo(() => {
    const map = new Map<string, string>();
    for (const c of catalog?.categories || []) {
      map.set(c.id, c.shortLabel || c.title);
    }
    return map;
  }, [catalog]);

  const availableCategories = useMemo(() => {
    const active = (catalog?.categories || []).filter((c) => c.status === 'active');
    return domain ? active.filter((c) => c.domain === domain) : active;
  }, [catalog, domain]);

  const counts = useMemo(
    () =>
      computeSearchCounts(searchItems, {
        query,
        domain,
        category,
        language,
      }),
    [searchItems, query, domain, category, language],
  );

  const results = useMemo(
    () =>
      filterSearchItems(searchItems, {
        query,
        mode,
        domain,
        category,
        language,
      }),
    [searchItems, query, mode, domain, category, language],
  );

  const activeFilterCount = [domain, category, language].filter(Boolean).length;

  const resetFilters = () => {
    setDomain('');
    setCategory('');
    setLanguage('');
  };

  return (
    <div className="mx-auto max-w-5xl px-4 py-6 sm:px-6 space-y-6">
      {/* Header & Search Input */}
      <div className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h1 className="font-display text-2xl font-bold text-[var(--text-primary)] sm:text-3xl">
            Rechercher
          </h1>
          <button
            type="button"
            onClick={() => setShowFilters((s) => !s)}
            className={`inline-flex min-h-[44px] items-center gap-2 rounded-xl border px-3.5 text-sm font-medium transition ${
              showFilters || activeFilterCount > 0
                ? 'border-[var(--accent-primary)] bg-[var(--accent-primary-soft)] text-[var(--accent-primary)]'
                : 'border-[var(--border-soft)] bg-[var(--bg-elevated)] text-[var(--text-secondary)]'
            }`}
          >
            <Filter className="h-4 w-4" />
            <span>Filtres{activeFilterCount > 0 ? ` (${activeFilterCount})` : ''}</span>
          </button>
        </div>

        <div className="flex items-center gap-2 rounded-2xl border border-[var(--border-strong)] bg-[var(--bg-elevated)] px-4 py-1.5 shadow-[var(--shadow-soft)] focus-within:border-[var(--accent-primary)] focus-within:ring-2 focus-within:ring-[var(--accent-primary-soft)]">
          <Search className="h-5 w-5 shrink-0 text-[var(--text-tertiary)]" />
          <input
            type="search"
            autoFocus
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Titre, paroles, ou numéro (ex. 12, 176)..."
            aria-label="Rechercher dans tout le recueil"
            className="min-w-0 flex-1 bg-transparent py-2.5 text-base text-[var(--text-primary)] placeholder:text-[var(--text-tertiary)] focus:outline-none"
          />
          {query && (
            <button
              type="button"
              onClick={() => setQuery('')}
              className="flex min-h-[40px] min-w-[40px] items-center justify-center rounded-xl text-[var(--text-tertiary)] hover:bg-[var(--bg-page-alt)] hover:text-[var(--text-primary)]"
              aria-label="Effacer la recherche"
            >
              <X className="h-4 w-4" />
            </button>
          )}
        </div>

        {/* Mode Switcher with Exact Counts */}
        <div className="flex items-center gap-2 overflow-x-auto pb-1">
          {[
            {id: 'all' as const, label: 'Tout', count: counts.all},
            {id: 'title' as const, label: 'Titres & N°', count: counts.title},
            {id: 'content' as const, label: 'Paroles', count: counts.content},
          ].map((tab) => {
            const active = mode === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => setMode(tab.id)}
                className={`inline-flex min-h-[40px] shrink-0 items-center gap-2 rounded-xl border px-3.5 text-sm font-medium transition whitespace-nowrap ${
                  active
                    ? 'border-[var(--accent-primary)] bg-[var(--accent-primary)] font-semibold text-[var(--text-inverse)]'
                    : 'border-[var(--border-soft)] bg-[var(--bg-elevated)] text-[var(--text-secondary)] hover:border-[var(--border-strong)]'
                }`}
              >
                <span>{tab.label}</span>
                <span className="tabular-nums opacity-80">({tab.count})</span>
              </button>
            );
          })}
        </div>

        {/* Combinable Facet Filters */}
        {showFilters && (
          <div className="grid grid-cols-1 gap-3 rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-4 sm:grid-cols-3">
            <div>
              <label className="mb-1.5 block text-xs font-semibold text-[var(--text-tertiary)]">
                Recueil
              </label>
              <select
                value={domain}
                onChange={(e) => {
                  const val = e.target.value as DomainId | '';
                  setDomain(val);
                  if (category) setCategory('');
                }}
                className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
              >
                <option value="">Tous les recueils</option>
                {(catalog?.domains || []).map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.label}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="mb-1.5 block text-xs font-semibold text-[var(--text-tertiary)]">
                Catégorie / Leçon
              </label>
              <select
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
              >
                <option value="">Toutes les catégories</option>
                {availableCategories.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.label}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="mb-1.5 block text-xs font-semibold text-[var(--text-tertiary)]">
                Langue
              </label>
              <select
                value={language}
                onChange={(e) => setLanguage(e.target.value as CanonicalLanguageCode | '')}
                className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
              >
                {LANGUAGE_FILTERS.map((l) => (
                  <option key={l.code || 'all'} value={l.code}>
                    {l.label}
                  </option>
                ))}
              </select>
            </div>

            {activeFilterCount > 0 && (
              <div className="sm:col-span-3 flex justify-end">
                <button
                  type="button"
                  onClick={resetFilters}
                  className="text-xs font-semibold text-[var(--accent-primary)] hover:underline"
                >
                  Réinitialiser les filtres
                </button>
              </div>
            )}
          </div>
        )}
      </div>

      {/* Results */}
      {searchLoading ? (
        <div className="rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-8 text-center text-sm text-[var(--text-secondary)]">
          Chargement de l’index des cantiques…
        </div>
      ) : searchError ? (
        <div className="rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-8 text-center space-y-2">
          <p className="font-display text-lg font-semibold text-[var(--text-primary)]">
            Index de recherche indisponible
          </p>
          <p className="text-sm text-[var(--text-secondary)]">{searchError}</p>
        </div>
      ) : searchItems.length === 0 ? (
        <div className="rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-8 text-center space-y-2">
          <p className="font-display text-lg font-semibold text-[var(--text-primary)]">
            Index en attente de synchronisation
          </p>
          <p className="text-sm text-[var(--text-secondary)]">
            Ajoutez vos fichiers dans{' '}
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
      ) : results.length === 0 ? (
        <div className="rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-8 text-center space-y-3">
          <p className="font-display text-lg font-semibold text-[var(--text-primary)]">
            Aucun cantique trouvé
          </p>
          <p className="text-sm text-[var(--text-secondary)]">
            Essayez un autre mot-clé, un numéro ou élargissez vos filtres.
          </p>
          {activeFilterCount > 0 && (
            <button
              type="button"
              onClick={resetFilters}
              className="inline-flex min-h-[44px] items-center rounded-xl bg-[var(--accent-primary-soft)] px-4 text-sm font-semibold text-[var(--accent-primary)]"
            >
              Effacer les filtres
            </button>
          )}
        </div>
      ) : (
        <div className="space-y-3">
          <p className="text-xs font-medium text-[var(--text-tertiary)] tabular-nums">
            {results.length.toLocaleString('fr-FR')} résultat{results.length > 1 ? 's' : ''}
          </p>

          <div className="divide-y divide-[var(--border-soft)] overflow-hidden rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] shadow-[var(--shadow-soft)]">
            {results.slice(0, visibleLimit).map((item) => {
              const targetCat = category && item.categories.includes(category)
                ? category
                : item.primaryCategory;
              const catLabel = categoryLabels.get(targetCat) || targetCat;
              const langs = item.languages.map((l) => l.label).join(', ');

              return (
                <Link
                  key={item.id}
                  to={`/cantique/${encodeURIComponent(targetCat)}/${encodeURIComponent(item.routeKey)}`}
                  className="flex min-h-[68px] items-center justify-between gap-4 px-4 py-3.5 transition hover:bg-[var(--bg-page-alt)] sm:px-5"
                >
                  <div className="min-w-0 flex-1 space-y-1">
                    <div className="flex flex-wrap items-baseline gap-2">
                      {item.number && (
                        <span className="shrink-0 text-xs font-bold tabular-nums text-[var(--accent-primary)]">
                          N° <HighlightText text={item.number} query={query} />
                        </span>
                      )}
                      <h2 className="text-sm font-semibold text-[var(--text-primary)] sm:text-base">
                        <HighlightText text={item.title} query={query} />
                      </h2>
                    </div>

                    {item.previewLine && (
                      <p className="truncate text-xs text-[var(--text-secondary)]">
                        <HighlightText text={item.previewLine} query={query} />
                      </p>
                    )}

                    <p className="text-xs text-[var(--text-tertiary)]">
                      {catLabel} · {langs}
                    </p>
                  </div>

                  <ArrowRight className="h-4 w-4 shrink-0 text-[var(--text-tertiary)]" />
                </Link>
              );
            })}
          </div>

          {results.length > visibleLimit && (
            <div className="pt-2 text-center">
              <button
                type="button"
                onClick={() => setVisibleLimit((n) => n + 50)}
                className="inline-flex min-h-[44px] items-center rounded-xl border border-[var(--border-strong)] bg-[var(--bg-elevated)] px-5 text-sm font-semibold text-[var(--accent-primary)] transition hover:bg-[var(--accent-primary-soft)]"
              >
                Afficher 50 suivants ({results.length - visibleLimit} restants)
              </button>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
