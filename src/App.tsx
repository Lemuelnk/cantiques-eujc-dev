/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import {useEffect} from 'react';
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

const STATIC_ROUTE_TITLES: Record<string, string> = {
  '/': 'Cantiques EUJC — Le recueil dans votre poche',
  '/recherche': 'Rechercher — Cantiques EUJC',
  '/bibliotheque': 'Bibliothèque — Cantiques EUJC',
  '/favoris': 'Favoris — Cantiques EUJC',
  '/historique': 'Historique récent — Cantiques EUJC',
  '/parametres': 'Paramètres — Cantiques EUJC',
  '/plus': 'Plus — Cantiques EUJC',
  '/apropos': 'À propos — Cantiques EUJC',
  '/contribuer': 'Contribuer — Cantiques EUJC',
  '/signaler': 'Signaler ou proposer — Cantiques EUJC',
};

function AppRoutes() {
  const {pathname} = useRouter();

  useEffect(() => {
    if (pathname in STATIC_ROUTE_TITLES) {
      document.title = STATIC_ROUTE_TITLES[pathname];
    } else if (!pathname.startsWith('/categorie/') && !pathname.startsWith('/cantique/')) {
      document.title = 'Page introuvable — Cantiques EUJC';
    }
  }, [pathname]);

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
