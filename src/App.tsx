/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import {CategoryPage} from './features/CategoryPage';
import {FavoritesPage, HistoryPage} from './features/FavoritesHistoryPages';
import {HomePage} from './features/HomePage';
import {HymnPage} from './features/HymnPage';
import {LibraryPage} from './features/LibraryPage';
import {AboutPage, ContributePage, MorePage} from './features/MoreAboutContributePages';
import {ReportPage} from './features/ReportPage';
import {SearchPage} from './features/SearchPage';
import {SettingsPage} from './features/SettingsPage';
import {AppProvider} from './services/AppContext';
import {AppShell} from './ui/AppShell';
import {Link, RouterProvider, useRouter} from './ui/router';

function AppRoutes() {
  const {pathname} = useRouter();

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
        Page introuvable
      </h1>
      <p className="text-sm text-[var(--text-secondary)]">
        L’adresse demandée ne correspond à aucun cantique ou rubrique.
      </p>
      <Link
        to="/"
        className="inline-flex min-h-[44px] items-center rounded-xl bg-[var(--accent-primary)] px-5 text-sm font-semibold text-[var(--text-inverse)]"
      >
        Retour à l’accueil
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
