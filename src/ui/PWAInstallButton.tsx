import {Download, Share, X} from 'lucide-react';
import {useCallback, useState} from 'react';
import {useApp} from '../services/AppContext';
import {isAndroidDevice, usePWAInstall} from '../services/pwaHooks';
import {ModalPortal, useModalAccessibility} from './useModalAccessibility';
import {useSheetDragDismiss} from './useSheetDragDismiss';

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
  const {isDragging, sheetStyle, backdropStyle, dragZoneProps} = useSheetDragDismiss({
    open: showIOSGuide,
    onClose: closeIOSGuide,
    sheetRef: dialogRef,
  });

  if (isAndroidDevice() || isInstalled) return null;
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
        <ModalPortal>
          <div
            className="fixed inset-0 z-50 flex items-end justify-center sm:items-center sm:p-4"
            onClick={(e) => {
              if (e.target === e.currentTarget) closeIOSGuide();
            }}
            role="dialog"
            aria-modal="true"
            aria-labelledby="ios-install-title"
          >
            <div
              aria-hidden="true"
              style={backdropStyle}
              className="pointer-events-none absolute inset-0 bg-black/50 backdrop-blur-sm"
            />
            <div
              ref={dialogRef}
              tabIndex={-1}
              style={sheetStyle}
              className="relative z-10 w-full max-w-md rounded-t-3xl border border-[var(--border-soft)] bg-[var(--bg-sheet)] p-5 shadow-xl outline-none sm:rounded-2xl sm:p-6"
            >
            <div
              {...dragZoneProps}
              className="-mx-5 -mt-5 mb-1 flex min-h-[36px] cursor-grab touch-none select-none items-center justify-center px-5 pt-3 pb-1.5 active:cursor-grabbing sm:hidden"
            >
              <div
                className={`h-1.5 rounded-full transition-all duration-150 ${
                  isDragging
                    ? 'w-12 bg-[var(--text-tertiary)]'
                    : 'w-10 bg-[var(--border-strong)]'
                }`}
              />
            </div>
            <div
              {...dragZoneProps}
              className="mb-4 flex touch-none select-none items-start justify-between gap-3 sm:touch-auto"
            >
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
        </ModalPortal>
      )}
    </>
  );
}
