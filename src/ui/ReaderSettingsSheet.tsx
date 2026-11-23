import {Monitor, Moon, Smartphone, Sun, X} from 'lucide-react';
import type {FontPreference, TextScaleOption, ThemePreference} from '../core/types';
import {useApp} from '../services/AppContext';

const THEME_OPTIONS: Array<{id: ThemePreference; label: string; icon: typeof Sun}> = [
  {id: 'system', label: 'Système', icon: Monitor},
  {id: 'light', label: 'Albâtre', icon: Sun},
  {id: 'dark', label: 'Nocturne', icon: Moon},
];

const SCALE_OPTIONS: Array<{value: TextScaleOption; label: string; sample: string}> = [
  {value: 0.85, label: 'Petit', sample: 'A'},
  {value: 1, label: 'Normal', sample: 'A'},
  {value: 1.15, label: 'Grand', sample: 'A'},
  {value: 1.3, label: 'Très grand', sample: 'A'},
];

const FONT_OPTIONS: Array<{id: FontPreference; label: string; desc: string}> = [
  {id: 'open-sans', label: 'Open Sans', desc: 'Claire et équilibrée'},
  {id: 'lora', label: 'Lora', desc: 'Sérif éditoriale classique'},
  {id: 'atkinson', label: 'Atkinson', desc: 'Lisibilité maximale'},
  {id: 'system', label: 'Système', desc: 'Police native de l’appareil'},
];

export function ReaderSettingsSheet({open, onClose}: {open: boolean; onClose: () => void}) {
  const {preferences, updatePreferences} = useApp();

  if (!open) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/50 backdrop-blur-sm sm:items-center sm:p-4"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
      role="dialog"
      aria-modal="true"
      aria-label="Confort de lecture"
    >
      <div className="max-h-[88dvh] w-full max-w-lg overflow-y-auto rounded-t-3xl border border-[var(--border-soft)] bg-[var(--bg-sheet)] p-6 shadow-2xl sm:rounded-3xl">
        <div className="mx-auto mb-4 h-1.5 w-10 rounded-full bg-[var(--border-strong)] sm:hidden" />

        <div className="mb-6 flex items-center justify-between">
          <div>
            <h2 className="font-display text-xl font-semibold text-[var(--text-primary)]">
              Confort de lecture
            </h2>
            <p className="text-sm text-[var(--text-secondary)]">
              Réglages synchronisés sur tout le recueil
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl text-[var(--text-secondary)] hover:bg-[var(--bg-page-alt)]"
            aria-label="Fermer"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="space-y-6">
          {/* Theme */}
          <div>
            <p className="mb-2.5 text-xs font-semibold uppercase tracking-wider text-[var(--text-tertiary)]">
              Apparence
            </p>
            <div className="grid grid-cols-3 gap-2">
              {THEME_OPTIONS.map((opt) => {
                const Icon = opt.icon;
                const active = preferences.theme === opt.id;
                return (
                  <button
                    key={opt.id}
                    type="button"
                    onClick={() => updatePreferences({theme: opt.id})}
                    className={`flex min-h-[48px] items-center justify-center gap-2 rounded-xl border px-3 text-sm font-medium transition ${
                      active
                        ? 'border-[var(--accent-primary)] bg-[var(--accent-primary-soft)] font-semibold text-[var(--accent-primary)]'
                        : 'border-[var(--border-soft)] bg-[var(--bg-page-alt)] text-[var(--text-secondary)] hover:border-[var(--border-strong)]'
                    }`}
                  >
                    <Icon className="h-4 w-4" />
                    <span>{opt.label}</span>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Text Scale */}
          <div>
            <div className="mb-2.5 flex items-center justify-between">
              <p className="text-xs font-semibold uppercase tracking-wider text-[var(--text-tertiary)]">
                Taille du texte
              </p>
              <span className="text-xs font-semibold tabular-nums text-[var(--accent-primary)]">
                {Math.round(preferences.textScale * 100)} %
              </span>
            </div>
            <div className="grid grid-cols-4 gap-2">
              {SCALE_OPTIONS.map((opt) => {
                const active = preferences.textScale === opt.value;
                return (
                  <button
                    key={opt.value}
                    type="button"
                    onClick={() => updatePreferences({textScale: opt.value})}
                    className={`flex min-h-[54px] flex-col items-center justify-center rounded-xl border px-2 py-2 transition ${
                      active
                        ? 'border-[var(--accent-primary)] bg-[var(--accent-primary-soft)] text-[var(--accent-primary)]'
                        : 'border-[var(--border-soft)] bg-[var(--bg-page-alt)] text-[var(--text-secondary)] hover:border-[var(--border-strong)]'
                    }`}
                  >
                    <span
                      className="font-semibold leading-none"
                      style={{fontSize: `${Math.round(16 * opt.value)}px`}}
                    >
                      {opt.sample}
                    </span>
                    <span className="mt-1 text-[11px]">{opt.label}</span>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Font Family */}
          <div>
            <p className="mb-2.5 text-xs font-semibold uppercase tracking-wider text-[var(--text-tertiary)]">
              Typographie des paroles
            </p>
            <div className="grid grid-cols-2 gap-2">
              {FONT_OPTIONS.map((opt) => {
                const active = preferences.font === opt.id;
                return (
                  <button
                    key={opt.id}
                    type="button"
                    onClick={() => updatePreferences({font: opt.id})}
                    className={`flex min-h-[56px] flex-col items-start justify-center rounded-xl border px-3.5 py-2 text-left transition ${
                      active
                        ? 'border-[var(--accent-primary)] bg-[var(--accent-primary-soft)] text-[var(--accent-primary)]'
                        : 'border-[var(--border-soft)] bg-[var(--bg-page-alt)] text-[var(--text-primary)] hover:border-[var(--border-strong)]'
                    }`}
                  >
                    <span className="text-sm font-semibold">{opt.label}</span>
                    <span className="text-xs text-[var(--text-secondary)]">{opt.desc}</span>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Wake Lock */}
          <label className="flex min-h-[56px] cursor-pointer items-center justify-between gap-4 rounded-xl border border-[var(--border-soft)] bg-[var(--bg-page-alt)] px-4 py-3">
            <div className="flex items-center gap-3">
              <Smartphone className="h-5 w-5 text-[var(--accent-primary)]" />
              <div>
                <p className="text-sm font-semibold text-[var(--text-primary)]">
                  Garder l’écran allumé
                </p>
                <p className="text-xs text-[var(--text-secondary)]">
                  Empêche la mise en veille pendant la louange
                </p>
              </div>
            </div>
            <input
              type="checkbox"
              checked={preferences.keepScreenOn}
              onChange={(e) => updatePreferences({keepScreenOn: e.target.checked})}
              className="h-5 w-5 accent-[var(--accent-primary)]"
            />
          </label>
        </div>
      </div>
    </div>
  );
}
