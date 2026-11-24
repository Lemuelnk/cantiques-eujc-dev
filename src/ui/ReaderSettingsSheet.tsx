import {X} from 'lucide-react';
import {useApp} from '../services/AppContext';
import {ReaderPreferencesPanel} from './ReaderPreferencesPanel';
import {useModalAccessibility} from './useModalAccessibility';

export function ReaderSettingsSheet({open, onClose}: {open: boolean; onClose: () => void}) {
  const {t} = useApp();
  const dialogRef = useModalAccessibility(open, onClose);

  if (!open) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/50 backdrop-blur-sm sm:items-center sm:p-4"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
      role="dialog"
      aria-modal="true"
      aria-labelledby="reader-settings-title"
    >
      <div
        ref={dialogRef}
        className="max-h-[90dvh] w-full max-w-lg overflow-y-auto rounded-t-3xl border border-[var(--border-soft)] bg-[var(--bg-sheet)] p-4 shadow-2xl sm:rounded-3xl sm:p-6"
      >
        <div className="mx-auto mb-4 h-1.5 w-10 rounded-full bg-[var(--border-strong)] sm:hidden" />

        <div className="mb-5 flex items-center justify-between">
          <div>
            <h2
              id="reader-settings-title"
              className="font-display text-xl font-semibold text-[var(--text-primary)]"
            >
              {t('prefs.sheetTitle')}
            </h2>
            <p className="text-sm text-[var(--text-secondary)]">
              {t('prefs.sheetSubtitle')}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-[var(--text-secondary)] hover:bg-[var(--bg-page-alt)]"
            aria-label={t('prefs.sheetClose')}
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <ReaderPreferencesPanel wakeLockSwitchId="sheet-wake-lock-switch" />
      </div>
    </div>
  );
}
