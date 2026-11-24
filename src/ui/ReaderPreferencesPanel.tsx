import {Monitor, Moon, Smartphone, Sun} from 'lucide-react';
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

export function ReaderPreferencesPanel({
  wakeLockSwitchId = 'wake-lock-switch',
}: {
  wakeLockSwitchId?: string;
}) {
  const {preferences, updatePreferences} = useApp();

  return (
    <div className="space-y-6">
      {/* Live Typography Preview */}
      <div className="rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-page-alt)] px-4 py-3.5">
        <p className="mb-1.5 text-[11px] font-semibold uppercase tracking-wider text-[var(--text-tertiary)]">
          Aperçu des paroles
        </p>
        <p
          className="font-reader leading-relaxed text-[var(--text-primary)]"
          style={{fontSize: 'calc(16px * var(--reader-scale))'}}
        >
          Bénis soit l’Éternel, notre Rocher, qui éclaire nos sentiers de sa paix.
        </p>
      </div>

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
                aria-pressed={active}
                onClick={() => updatePreferences({theme: opt.id})}
                className={`flex min-h-[48px] items-center justify-center gap-1.5 rounded-xl border px-2 text-xs font-medium transition sm:gap-2 sm:px-3 sm:text-sm ${
                  active
                    ? 'border-[var(--accent-primary)] bg-[var(--accent-primary-soft)] font-semibold text-[var(--accent-primary)]'
                    : 'border-[var(--border-soft)] bg-[var(--bg-page-alt)] text-[var(--text-secondary)] hover:border-[var(--border-strong)]'
                }`}
              >
                <Icon className="h-4 w-4 shrink-0" />
                <span className="truncate">{opt.label}</span>
              </button>
            );
          })}
        </div>
      </div>

      {/* Text Scale */}
      <div>
        <div className="mb-2.5 flex items-center justify-between">
          <p className="text-xs font-semibold uppercase tracking-wider text-[var(--text-tertiary)]">
            Taille des paroles
          </p>
          <span className="text-xs font-semibold tabular-nums text-[var(--accent-primary)]">
            {Math.round(preferences.textScale * 100)} %
          </span>
        </div>
        <div className="grid grid-cols-4 gap-1.5 sm:gap-2">
          {SCALE_OPTIONS.map((opt) => {
            const active = preferences.textScale === opt.value;
            return (
              <button
                key={opt.value}
                type="button"
                aria-pressed={active}
                onClick={() => updatePreferences({textScale: opt.value})}
                className={`flex min-h-[54px] flex-col items-center justify-center rounded-xl border px-1.5 py-2 text-center transition sm:px-2 ${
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
                <span className="mt-1 text-[10px] leading-tight sm:text-[11px]">{opt.label}</span>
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
                aria-pressed={active}
                onClick={() => updatePreferences({font: opt.id})}
                className={`flex min-h-[56px] flex-col items-start justify-center rounded-xl border px-3 py-2 text-left transition sm:px-3.5 ${
                  active
                    ? 'border-[var(--accent-primary)] bg-[var(--accent-primary-soft)] text-[var(--accent-primary)]'
                    : 'border-[var(--border-soft)] bg-[var(--bg-page-alt)] text-[var(--text-primary)] hover:border-[var(--border-strong)]'
                }`}
              >
                <span className="text-xs font-semibold sm:text-sm">{opt.label}</span>
                <span className="text-[11px] leading-snug text-[var(--text-secondary)] sm:text-xs">
                  {opt.desc}
                </span>
              </button>
            );
          })}
        </div>
      </div>

      {/* Wake Lock */}
      <label
        htmlFor={wakeLockSwitchId}
        className="flex min-h-[56px] cursor-pointer items-center justify-between gap-4 rounded-xl border border-[var(--border-soft)] bg-[var(--bg-page-alt)] px-4 py-3"
      >
        <div className="flex items-center gap-3">
          <Smartphone className="h-5 w-5 shrink-0 text-[var(--accent-primary)]" />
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
          id={wakeLockSwitchId}
          type="checkbox"
          checked={preferences.keepScreenOn}
          onChange={(e) => updatePreferences({keepScreenOn: e.target.checked})}
          className="h-5 w-5 shrink-0 accent-[var(--accent-primary)]"
        />
      </label>
    </div>
  );
}
