/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import {lazy, Suspense, useEffect} from 'react';
import {DEFAULT_SEO_DESCRIPTION, syncRouteSeoMetadata} from './core/seo';
import {HomePage} from './features/HomePage';
import {AppProvider, useApp} from './services/AppContext';
import {AudioProvider} from './services/AudioContext';
import {AppShell} from './ui/AppShell';
import {ErrorBoundary} from './ui/ErrorBoundary';
import {Link, RouterProvider, useRouter} from './ui/router';

const CategoryPage = lazy(() =>
  import('./features/CategoryPage').then((mod) => ({default: mod.CategoryPage})),
);
const HymnPage = lazy(() =>
  import('./features/HymnPage').then((mod) => ({default: mod.HymnPage})),
);
const SearchPage = lazy(() =>
  import('./features/SearchPage').then((mod) => ({default: mod.SearchPage})),
);
const LibraryPage = lazy(() =>
  import('./features/LibraryPage').then((mod) => ({default: mod.LibraryPage})),
);
const FavoritesPage = lazy(() =>
  import('./features/FavoritesHistoryPages').then((mod) => ({default: mod.FavoritesPage})),
);
const HistoryPage = lazy(() =>
  import('./features/FavoritesHistoryPages').then((mod) => ({default: mod.HistoryPage})),
);
const SettingsPage = lazy(() =>
  import('./features/SettingsPage').then((mod) => ({default: mod.SettingsPage})),
);
const MorePage = lazy(() =>
  import('./features/MoreAboutContributePages').then((mod) => ({default: mod.MorePage})),
);
const AboutPage = lazy(() =>
  import('./features/MoreAboutContributePages').then((mod) => ({default: mod.AboutPage})),
);
const ContributePage = lazy(() =>
  import('./features/MoreAboutContributePages').then((mod) => ({default: mod.ContributePage})),
);
const ReportPage = lazy(() =>
  import('./features/ReportPage').then((mod) => ({default: mod.ReportPage})),
);
const AdminPage = lazy(() =>
  import('./features/AdminPage').then((mod) => ({default: mod.AdminPage})),
);

function RouteLoadingFallback() {
  const {t} = useApp();
  return (
    <div
      role="status"
      aria-live="polite"
      className="mx-auto max-w-3xl px-4 py-12 text-center text-sm text-[var(--text-secondary)]"
    >
      {t('app.loading')}
    </div>
  );
}

function AppRoutes() {
  const {pathname} = useRouter();
  const {t} = useApp();

  useEffect(() => {
    const appName = t('app.name');
    const titleMap: Record<string, string> = {
      '/': `${appName} — ${t('app.tagline')}`,
      '/recherche': `${t('search.title')} — ${appName}`,
      '/bibliotheque': `${t('library.title')} — ${appName}`,
      '/favoris': `${t('favorites.title')} — ${appName}`,
      '/historique': `${t('history.title')} — ${appName}`,
      '/parametres': `${t('settings.title')} — ${appName}`,
      '/plus': `${t('more.title')} — ${appName}`,
      '/apropos': `${t('more.about')} — ${appName}`,
      '/contribuer': `${t('contribute.title')}`,
      '/signaler': `${t('more.report')} — ${appName}`,
      '/admin': `Modération & Admin — ${appName}`,
    };

    if (pathname in titleMap) {
      syncRouteSeoMetadata({
        title: titleMap[pathname],
        description: DEFAULT_SEO_DESCRIPTION,
        canonicalPath: pathname,
      });
    } else if (!pathname.startsWith('/categorie/') && !pathname.startsWith('/cantique/')) {
      syncRouteSeoMetadata({
        title: `${t('app.notFoundTitle')} — ${appName}`,
        description: t('app.notFoundDesc'),
        canonicalPath: pathname,
      });
    }
  }, [pathname, t]);

  if (pathname === '/') {
    return <HomePage />;
  }

  let routeElement: React.ReactNode = null;
  if (pathname === '/recherche') {
    routeElement = <SearchPage />;
  } else if (pathname === '/bibliotheque') {
    routeElement = <LibraryPage />;
  } else if (pathname === '/favoris') {
    routeElement = <FavoritesPage />;
  } else if (pathname === '/historique') {
    routeElement = <HistoryPage />;
  } else if (pathname === '/parametres') {
    routeElement = <SettingsPage />;
  } else if (pathname === '/plus') {
    routeElement = <MorePage />;
  } else if (pathname === '/apropos') {
    routeElement = <AboutPage />;
  } else if (pathname === '/contribuer') {
    routeElement = <ContributePage />;
  } else if (pathname === '/signaler') {
    routeElement = <ReportPage />;
  } else if (pathname === '/admin') {
    routeElement = <AdminPage />;
  } else {
    const catMatch = pathname.match(/^\/categorie\/([^/]+)$/);
    if (catMatch) {
      routeElement = <CategoryPage categoryId={decodeURIComponent(catMatch[1])} />;
    } else {
      const hymnMatch = pathname.match(/^\/cantique\/([^/]+)\/([^/]+)$/);
      if (hymnMatch) {
        routeElement = (
          <HymnPage
            categoryId={decodeURIComponent(hymnMatch[1])}
            routeKey={decodeURIComponent(hymnMatch[2])}
          />
        );
      }
    }
  }

  if (routeElement) {
    return <Suspense fallback={<RouteLoadingFallback />}>{routeElement}</Suspense>;
  }

  return (
    <div className="mx-auto max-w-xl px-4 py-16 text-center space-y-4">
      <h1 className="font-display text-2xl font-bold text-[var(--text-primary)]">
        {t('app.notFoundTitle')}
      </h1>
      <p className="text-sm text-[var(--text-secondary)]">
        {t('app.notFoundDesc')}
      </p>
      <Link
        to="/"
        className="inline-flex min-h-[44px] items-center rounded-xl bg-[var(--accent-primary)] px-5 text-sm font-semibold text-[var(--text-inverse)]"
      >
        {t('app.backHome')}
      </Link>
    </div>
  );
}

export default function App() {
  return (
    <ErrorBoundary scope="app">
      <RouterProvider>
        <AppProvider>
          <AudioProvider>
            <AppShell>
              <ErrorBoundary scope="app">
                <AppRoutes />
              </ErrorBoundary>
            </AppShell>
          </AudioProvider>
        </AppProvider>
      </RouterProvider>
    </ErrorBoundary>
  );
}
