/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import {lazy, Suspense, useEffect} from 'react';
import {CategoryPage} from './features/CategoryPage';
import {FavoritesPage, HistoryPage} from './features/FavoritesHistoryPages';
import {HomePage} from './features/HomePage';
import {HymnPage} from './features/HymnPage';
import {LibraryPage} from './features/LibraryPage';
import {AboutPage, ContributePage, MorePage} from './features/MoreAboutContributePages';
import {ReportPage} from './features/ReportPage';
import {SearchPage} from './features/SearchPage';
import {SettingsPage} from './features/SettingsPage';
import {AppProvider, useApp} from './services/AppContext';
import {AppShell} from './ui/AppShell';
import {Link, RouterProvider, useRouter} from './ui/router';

const AdminPage = lazy(() =>
  import('./features/AdminPage').then((mod) => ({default: mod.AdminPage})),
);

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
      document.title = titleMap[pathname];
    } else if (!pathname.startsWith('/categorie/') && !pathname.startsWith('/cantique/')) {
      document.title = `${t('app.notFoundTitle')} — ${appName}`;
    }
  }, [pathname, t]);

  if (pathname === '/') {
    return <HomePage />;
  }
  if (pathname === '/recherche') {
    return <SearchPage />;
  }
  if (pathname === '/bibliotheque') {
    return <LibraryPage />;
  }
  if (pathname === '/favoris') {
    return <FavoritesPage />;
  }
  if (pathname === '/historique') {
    return <HistoryPage />;
  }
  if (pathname === '/parametres') {
    return <SettingsPage />;
  }
  if (pathname === '/plus') {
    return <MorePage />;
  }
  if (pathname === '/apropos') {
    return <AboutPage />;
  }
  if (pathname === '/contribuer') {
    return <ContributePage />;
  }
  if (pathname === '/signaler') {
    return <ReportPage />;
  }
  if (pathname === '/admin') {
    return (
      <Suspense
        fallback={
          <div className="mx-auto max-w-3xl px-4 py-12 text-center text-sm text-[var(--text-secondary)]">
            Chargement de l’espace Admin…
          </div>
        }
      >
        <AdminPage />
      </Suspense>
    );
  }

  const catMatch = pathname.match(/^\/categorie\/([^/]+)$/);
  if (catMatch) {
    return <CategoryPage categoryId={decodeURIComponent(catMatch[1])} />;
  }

  const hymnMatch = pathname.match(/^\/cantique\/([^/]+)\/([^/]+)$/);
  if (hymnMatch) {
    return (
      <HymnPage
        categoryId={decodeURIComponent(hymnMatch[1])}
        routeKey={decodeURIComponent(hymnMatch[2])}
      />
    );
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
    <RouterProvider>
      <AppProvider>
        <AppShell>
          <AppRoutes />
        </AppShell>
      </AppProvider>
    </RouterProvider>
  );
}
