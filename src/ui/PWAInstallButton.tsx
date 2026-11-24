import {Download, Share, X} from 'lucide-react';
import {useCallback, useState} from 'react';
import {useApp} from '../services/AppContext';
import {usePWAInstall} from '../services/pwaHooks';
import {useModalAccessibility} from './useModalAccessibility';

export function PWAInstallButton({
  compact = false,
  className = '',
}: {
  compact?: boolean;
  className?: string;
}) {
  const {canInstallNatively, isIOSInstallable, isInstalled, promptInstall} = usePWAInstall();
  const {t, showToast} = useApp();
  const [showIOSGuide, setShowIOSGuide] = useState(false);
  const closeIOSGuide = useCallback(() => setShowIOSGuide(false), []);
  const dialogRef = useModalAccessibility(showIOSGuide, closeIOSGuide);

  if (isInstalled) return null;
  if (!canInstallNatively && !isIOSInstallable) return null;

  const handleClick = async () => {
    if (canInstallNatively) {
      const outcome = await promptInstall();
      if (outcome === 'accepted') {
        showToast(t('pwa.installingToast'), 'success');
      }
      return;
    }
    if (isIOSInstallable) {
      setShowIOSGuide(true);
    }
  };

  return (
    <>
      <button
        type="button"
        onClick={handleClick}
        className={`inline-flex min-h-[44px] items-center justify-center gap-2 rounded-xl border border-[var(--border-strong)] bg-[var(--bg-elevated)] px-3.5 py-2 text-sm font-semibold text-[var(--accent-primary)] transition hover:bg-[var(--accent-primary-soft)] whitespace-nowrap ${className}`}
        title={t('pwa.installTitle')}
      >
        <Download className="h-4 w-4 shrink-0" />
        <span>{compact ? t('pwa.installCompact') : t('pwa.installFull')}</span>
      </button>

      {showIOSGuide && (
        <div
          className="fixed inset-0 z-50 flex items-end justify-center bg-black/50 p-4 backdrop-blur-sm sm:items-center"
          onClick={(e) => {
            if (e.target === e.currentTarget) closeIOSGuide();
          }}
          role="dialog"
          aria-modal="true"
          aria-labelledby="ios-install-title"
        >
          <div
            ref={dialogRef}
            className="w-full max-w-md rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-sheet)] p-6 shadow-xl"
          >
            <div className="mb-4 flex items-start justify-between gap-3">
              <div>
                <h2
                  id="ios-install-title"
                  className="font-display text-lg font-semibold text-[var(--text-primary)]"
                >
                  {t('pwa.iosTitle')}
                </h2>
                <p className="mt-1 text-sm text-[var(--text-secondary)]">
                  {t('pwa.iosDesc')}
                </p>
              </div>
              <button
                type="button"
                onClick={() => setShowIOSGuide(false)}
                className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-[var(--text-secondary)] hover:bg-[var(--bg-page-alt)]"
                aria-label={t('share.close')}
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <ol className="space-y-3 text-sm text-[var(--text-primary)]">
              <li className="flex items-center gap-3 rounded-xl bg-[var(--bg-page-alt)] p-3">
                <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-lg bg-[var(--accent-primary)] text-xs font-bold text-[var(--text-inverse)]">
                  1
                </span>
                <span>
                  {t('pwa.iosStep1Prefix')}{' '}
                  <Share className="mx-1 inline h-4 w-4 align-text-bottom text-[var(--accent-primary)]" />{' '}
                  <strong>{t('pwa.iosStep1Action')}</strong> {t('pwa.iosStep1Suffix')}
                </span>
              </li>
              <li className="flex items-center gap-3 rounded-xl bg-[var(--bg-page-alt)] p-3">
                <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-lg bg-[var(--accent-primary)] text-xs font-bold text-[var(--text-inverse)]">
                  2
                </span>
                <span>
                  {t('pwa.iosStep2Prefix')} <strong>{t('pwa.iosStep2Option')}</strong>{' '}
                  {t('pwa.iosStep2Mid')} <strong>{t('pwa.iosStep2Confirm')}</strong>.
                </span>
              </li>
            </ol>
          </div>
        </div>
      )}
    </>
  );
}
