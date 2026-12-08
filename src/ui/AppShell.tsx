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
import {formatCount} from '../core/i18n';
import {SOURCE_REPO_URL} from '../core/seo';
import {useApp} from '../services/AppContext';
import {useAudio} from '../services/AudioContext';
import {useOnlineStatus, usePWAUpdate} from '../services/pwaHooks';
import {AndroidDownloadButton} from './AndroidDownloadButton';
import {MiniAudioPlayerBar} from './AudioPlayerComponents';
import {Link, useRouter} from './router';

export function AppShell({children}: {children: React.ReactNode}) {
  const {pathname} = useRouter();
  const {effectiveTheme, uiLanguage, t, updatePreferences, toasts, dismissToast, favorites} =
    useApp();
  const {currentTrack, trackContext} = useAudio();
  const isOnline = useOnlineStatus();
  const {needRefresh, applyUpdate, dismissUpdate} = usePWAUpdate();
  const hasMiniPlayer =
    Boolean(currentTrack && trackContext) &&
    pathname !==
      `/cantique/${encodeURIComponent(trackContext!.categoryId)}/${encodeURIComponent(
        trackContext!.routeKey,
      )}`;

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
        {t('app.skipToContent')}
      </a>

      {/* Top Header (compact on mobile to stay well within 15% sticky surface cap) */}
      <header className="no-print sticky top-0 z-30 border-b border-[var(--border-soft)] bg-[var(--bg-translucent)] backdrop-blur-md pt-safe">
        <div className="mx-auto flex h-13 max-w-7xl items-center justify-between gap-4 px-4 sm:px-6 lg:h-16">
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
              {t('app.name')}
            </span>
          </Link>

          <nav className="hidden items-center gap-1 lg:flex" aria-label={t('nav.primaryAria')}>
            {[
              {to: '/', label: t('nav.home')},
              {to: '/recherche', label: t('nav.search')},
              {to: '/bibliotheque', label: t('nav.library')},
              {
                to: '/favoris',
                label: favorites.length
                  ? t('nav.favoritesCount', {count: formatCount(uiLanguage, favorites.length)})
                  : t('nav.favorites'),
              },
              {to: '/parametres', label: t('nav.settings')},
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
            {hideNav && (
              <Link
                to="/recherche"
                className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-[var(--text-secondary)] transition hover:bg-[var(--bg-page-alt)] hover:text-[var(--text-primary)] lg:hidden"
                aria-label={t('home.searchAria')}
              >
                <Search className="h-5 w-5" />
              </Link>
            )}
            <button
              type="button"
              onClick={toggleTheme}
              className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-[var(--text-secondary)] transition hover:bg-[var(--bg-page-alt)] hover:text-[var(--text-primary)]"
              aria-label={effectiveTheme === 'dark' ? t('theme.toLight') : t('theme.toDark')}
              title={effectiveTheme === 'dark' ? t('theme.toLight') : t('theme.toDark')}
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
          <div className="mx-auto flex max-w-7xl items-center justify-between gap-3">
            {!isOnline ? (
              <div className="flex items-center gap-2 text-[var(--text-secondary)]">
                <WifiOff className="h-4 w-4 shrink-0 text-[var(--accent-brass)]" />
                <span>{t('app.offlineBanner')}</span>
              </div>
            ) : (
              <div className="flex w-full flex-wrap items-center justify-between gap-2 sm:gap-3">
                <span className="flex min-w-0 items-center gap-2 font-medium text-[var(--text-primary)]">
                  <RefreshCw className="h-3.5 w-3.5 shrink-0 text-[var(--accent-primary)]" />
                  <span className="truncate">{t('app.updateBanner')}</span>
                </span>
                <div className="flex items-center gap-1.5 shrink-0">
                  <button
                    type="button"
                    onClick={applyUpdate}
                    className="min-h-[36px] rounded-lg bg-[var(--accent-primary)] px-3 py-1 font-semibold text-[var(--text-inverse)] whitespace-nowrap"
                  >
                    {t('app.updateAction')}
                  </button>
                  <button
                    type="button"
                    onClick={dismissUpdate}
                    className="flex min-h-[36px] min-w-[36px] items-center justify-center rounded-lg text-[var(--text-tertiary)] hover:text-[var(--text-primary)]"
                    aria-label={t('app.dismiss')}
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
        className={`flex-1 outline-none ${
          hasMiniPlayer
            ? hideNav
              ? 'pb-38 lg:pb-24'
              : 'pb-36 lg:pb-24'
            : hideNav
              ? 'pb-24 lg:pb-10'
              : 'pb-22 lg:pb-10'
        }`}
      >
        {children}
      </main>

      {/* Desktop Secondary Footer */}
      {!hideNav && (
        <footer className="no-print hidden border-t border-[var(--border-soft)] bg-[var(--bg-page-alt)]/55 lg:block">
          <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-4 px-6 py-4 text-xs text-[var(--text-tertiary)]">
            <div className="flex items-center gap-2">
              <span className="font-display font-semibold text-[var(--text-secondary)]">
                {t('app.name')}
              </span>
              <span>·</span>
              <span>{t('app.church')}</span>
            </div>

            <nav className="flex flex-wrap items-center gap-4" aria-label={t('nav.footerNavAria')}>
              <Link to="/historique" className="font-medium text-[var(--text-secondary)] hover:text-[var(--accent-primary)]">
                {t('more.history')}
              </Link>
              <Link to="/contribuer" className="font-medium text-[var(--text-secondary)] hover:text-[var(--accent-primary)]">
                {t('nav.contribute')}
              </Link>
              <Link to="/apropos" className="font-medium text-[var(--text-secondary)] hover:text-[var(--accent-primary)]">
                {t('nav.about')}
              </Link>
              <Link to="/signaler?scope=global" className="font-medium text-[var(--text-secondary)] hover:text-[var(--accent-primary)]">
                {t('nav.report')}
              </Link>
              <a
                href={SOURCE_REPO_URL}
                target="_blank"
                rel="noopener noreferrer"
                className="font-medium text-[var(--text-secondary)] hover:text-[var(--accent-primary)]"
              >
                {t('nav.sourceCode')}
              </a>
              <AndroidDownloadButton variant="compact" className="min-h-[36px] px-3 py-1 text-xs" />
            </nav>
          </div>
        </footer>
      )}

      {/* Mobile Bottom Tab Bar */}
      {!hideNav && (
        <nav
          className="no-print fixed bottom-0 left-0 right-0 z-40 border-t border-[var(--border-soft)] bg-[var(--bg-translucent)] backdrop-blur-md lg:hidden"
          aria-label={t('nav.mobileAria')}
        >
          <div className="mx-auto grid h-14 max-w-lg grid-cols-4 items-center pb-safe">
            {[
              {to: '/', label: t('nav.home'), icon: Home},
              {to: '/recherche', label: t('nav.search'), icon: Search},
              {to: '/bibliotheque', label: t('nav.libraryShort'), icon: BookOpen},
              {to: '/plus', label: t('nav.more'), icon: Menu},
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

      <MiniAudioPlayerBar />

      {/* Non-blocking Toasts */}
      {toasts.length > 0 && (
        <div
          className={`no-print pointer-events-none fixed left-0 right-0 z-50 flex flex-col items-center gap-2 px-4 ${
            hasMiniPlayer
              ? 'bottom-[calc(8rem+env(safe-area-inset-bottom))] lg:bottom-20'
              : 'bottom-[calc(4.5rem+env(safe-area-inset-bottom))] lg:bottom-6'
          }`}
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
                aria-label={t('app.closeNotification')}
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
