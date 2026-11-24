import {
  BookOpen,
  Heart,
  Home,
  Menu,
  Moon,
  RefreshCw,
  Search,
  Sun,
  WifiOff,
  X,
} from 'lucide-react';
import React from 'react';
import {useApp} from '../services/AppContext';
import {useOnlineStatus, usePWAUpdate} from '../services/pwaHooks';
import {PWAInstallButton} from './PWAInstallButton';
import {Link, useRouter} from './router';

export function AppShell({children}: {children: React.ReactNode}) {
  const {pathname} = useRouter();
  const {effectiveTheme, updatePreferences, toasts, dismissToast, favorites} = useApp();
  const isOnline = useOnlineStatus();
  const {needRefresh, applyUpdate, dismissUpdate} = usePWAUpdate();

  const toggleTheme = () => {
    updatePreferences({theme: effectiveTheme === 'dark' ? 'light' : 'dark'});
  };

  const isActive = (target: string) => {
    if (target === '/') return pathname === '/';
    if (target === '/bibliotheque') {
      return pathname.startsWith('/bibliotheque') || pathname.startsWith('/categorie');
    }
    return pathname.startsWith(target);
  };

  const hideNav = pathname.startsWith('/cantique/');

  return (
    <div className="min-h-dvh flex flex-col bg-[var(--bg-page)] text-[var(--text-primary)]">
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-50 focus:rounded-xl focus:bg-[var(--accent-primary)] focus:px-4 focus:py-2.5 focus:text-sm focus:font-semibold focus:text-[var(--text-inverse)] focus:shadow-lg"
      >
        Aller au contenu principal
      </a>

      {/* Top Header (compact on mobile to stay well within 15% sticky surface cap) */}
      <header className="no-print sticky top-0 z-30 border-b border-[var(--border-soft)] bg-[var(--bg-translucent)] backdrop-blur-md pt-safe">
        <div className="mx-auto flex h-13 max-w-6xl items-center justify-between gap-4 px-4 sm:px-6 lg:h-16">
          <Link to="/" className="flex min-w-0 items-center gap-2.5 whitespace-nowrap shrink-0">
            <img
              src={
                effectiveTheme === 'dark'
                  ? '/assets/logo/logo-cantiques-eujc-dark.svg'
                  : '/assets/logo/logo-cantiques-eujc.svg'
              }
              alt="EUJC"
              className="h-8 w-8 shrink-0 rounded-full object-contain lg:h-9 lg:w-9"
            />
            <span className="font-display text-base font-bold tracking-tight text-[var(--text-primary)] sm:text-lg">
              Cantiques EUJC
            </span>
          </Link>

          <nav className="hidden items-center gap-1 lg:flex" aria-label="Navigation principale">
            {[
              {to: '/', label: 'Accueil'},
              {to: '/recherche', label: 'Recherche'},
              {to: '/bibliotheque', label: 'Bibliothèque'},
              {to: '/favoris', label: `Favoris${favorites.length ? ` (${favorites.length})` : ''}`},
              {to: '/parametres', label: 'Paramètres'},
            ].map((item) => {
              const active = isActive(item.to);
              return (
                <Link
                  key={item.to}
                  to={item.to}
                  aria-current={active ? 'page' : undefined}
                  className={`relative inline-flex min-h-[42px] items-center rounded-lg px-3.5 py-2 text-sm transition whitespace-nowrap shrink-0 ${
                    active
                      ? 'font-semibold text-[var(--accent-primary)] after:absolute after:inset-x-3 after:bottom-1 after:h-0.5 after:rounded-full after:bg-[var(--accent-primary)]'
                      : 'font-medium text-[var(--text-secondary)] hover:bg-[var(--bg-page-alt)] hover:text-[var(--text-primary)]'
                  }`}
                >
                  {item.label}
                </Link>
              );
            })}
          </nav>

          <div className="flex items-center gap-1.5 shrink-0">
            <PWAInstallButton compact className="hidden sm:inline-flex" />
            {hideNav && (
              <Link
                to="/recherche"
                className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-[var(--text-secondary)] transition hover:bg-[var(--bg-page-alt)] hover:text-[var(--text-primary)] lg:hidden"
                aria-label="Rechercher un cantique"
              >
                <Search className="h-5 w-5" />
              </Link>
            )}
            <button
              type="button"
              onClick={toggleTheme}
              className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-[var(--text-secondary)] transition hover:bg-[var(--bg-page-alt)] hover:text-[var(--text-primary)]"
              aria-label={effectiveTheme === 'dark' ? 'Passer au thème clair' : 'Passer au thème sombre'}
              title={effectiveTheme === 'dark' ? 'Thème clair' : 'Thème sombre'}
            >
              {effectiveTheme === 'dark' ? <Sun className="h-5 w-5" /> : <Moon className="h-5 w-5" />}
            </button>
          </div>
        </div>
      </header>

      {/* Offline or SW update notification strip (only visible when relevant) */}
      {(!isOnline || needRefresh) && (
        <div
          className="no-print border-b border-[var(--border-soft)] bg-[var(--bg-page-alt)] px-4 py-2 text-xs"
          role="status"
          aria-live="polite"
        >
          <div className="mx-auto flex max-w-6xl items-center justify-between gap-3">
            {!isOnline ? (
              <div className="flex items-center gap-2 text-[var(--text-secondary)]">
                <WifiOff className="h-4 w-4 shrink-0 text-[var(--accent-brass)]" />
                <span>Mode hors ligne — les cantiques enregistrés restent consultables.</span>
              </div>
            ) : (
              <div className="flex w-full flex-wrap items-center justify-between gap-2 sm:gap-3">
                <span className="flex min-w-0 items-center gap-2 font-medium text-[var(--text-primary)]">
                  <RefreshCw className="h-3.5 w-3.5 shrink-0 text-[var(--accent-primary)]" />
                  <span className="truncate">Une nouvelle version du recueil est disponible.</span>
                </span>
                <div className="flex items-center gap-1.5 shrink-0">
                  <button
                    type="button"
                    onClick={applyUpdate}
                    className="min-h-[36px] rounded-lg bg-[var(--accent-primary)] px-3 py-1 font-semibold text-[var(--text-inverse)] whitespace-nowrap"
                  >
                    Mettre à jour
                  </button>
                  <button
                    type="button"
                    onClick={dismissUpdate}
                    className="flex min-h-[36px] min-w-[36px] items-center justify-center rounded-lg text-[var(--text-tertiary)] hover:text-[var(--text-primary)]"
                    aria-label="Ignorer"
                  >
                    <X className="h-4 w-4" />
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      {/* Main Content */}
      <main
        id="main-content"
        tabIndex={-1}
        className={`flex-1 outline-none ${hideNav ? 'pb-24 lg:pb-12' : 'pb-22 lg:pb-12'}`}
      >
        {children}
      </main>

      {/* Mobile Bottom Tab Bar */}
      {!hideNav && (
        <nav
          className="no-print fixed bottom-0 left-0 right-0 z-40 border-t border-[var(--border-soft)] bg-[var(--bg-translucent)] backdrop-blur-md lg:hidden"
          aria-label="Navigation mobile"
        >
          <div className="mx-auto grid h-14 max-w-lg grid-cols-4 items-center pb-safe">
            {[
              {to: '/', label: 'Accueil', icon: Home},
              {to: '/recherche', label: 'Recherche', icon: Search},
              {to: '/bibliotheque', label: 'Recueil', icon: BookOpen},
              {to: '/plus', label: 'Plus', icon: Menu},
            ].map((tab) => {
              const Icon = tab.icon;
              const active =
                tab.to === '/plus'
                  ? ['/plus', '/favoris', '/historique', '/parametres', '/apropos', '/contribuer', '/signaler'].some((p) =>
                      pathname.startsWith(p),
                    )
                  : isActive(tab.to);
              return (
                <Link
                  key={tab.to}
                  to={tab.to}
                  aria-current={active ? 'page' : undefined}
                  className={`flex min-h-[44px] flex-col items-center justify-center gap-0.5 transition ${
                    active ? 'text-[var(--accent-primary)]' : 'text-[var(--text-tertiary)]'
                  }`}
                >
                  <Icon className={`h-5 w-5 ${active ? 'stroke-[2.3]' : 'stroke-[1.8]'}`} />
                  <span className={`text-[11px] leading-none ${active ? 'font-semibold' : 'font-medium'}`}>
                    {tab.label}
                  </span>
                </Link>
              );
            })}
          </div>
        </nav>
      )}

      {/* Non-blocking Toasts */}
      {toasts.length > 0 && (
        <div
          className="no-print pointer-events-none fixed bottom-[calc(4.5rem+env(safe-area-inset-bottom))] left-0 right-0 z-50 flex flex-col items-center gap-2 px-4 lg:bottom-6"
          aria-live="polite"
        >
          {toasts.map((toast) => (
            <div
              key={toast.id}
              className="pointer-events-auto flex max-w-md items-center gap-3 rounded-xl border border-[var(--border-strong)] bg-[var(--bg-elevated)] px-4 py-3 text-sm font-medium text-[var(--text-primary)] shadow-lg"
            >
              {toast.tone === 'success' && <Heart className="h-4 w-4 shrink-0 text-[var(--accent-brass)]" />}
              <span>{toast.text}</span>
              <button
                type="button"
                onClick={() => dismissToast(toast.id)}
                className="ml-1 rounded-lg p-1 text-[var(--text-tertiary)] hover:text-[var(--text-primary)]"
                aria-label="Fermer la notification"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
