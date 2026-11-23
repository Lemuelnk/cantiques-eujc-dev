import {
  CheckCircle2,
  Download,
  HardDriveDownload,
  Monitor,
  Moon,
  Smartphone,
  Sun,
  Upload,
} from 'lucide-react';
import React, {useRef, useState} from 'react';
import type {FontPreference, TextScaleOption, ThemePreference} from '../core/types';
import {useApp} from '../services/AppContext';
import {precacheAllOfflineData} from '../services/catalogService';
import {PWAInstallButton} from '../ui/PWAInstallButton';

export function SettingsPage() {
  const {
    preferences,
    updatePreferences,
    exportUserDataJson,
    importUserDataJson,
    showToast,
  } = useApp();

  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [offlineSyncing, setOfflineSyncing] = useState(false);
  const [offlineProgress, setOfflineProgress] = useState<{done: number; total: number} | null>(
    null,
  );

  const handleExport = () => {
    const json = exportUserDataJson();
    const blob = new Blob([json], {type: 'application/json'});
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `cantiques-eujc-sauvegarde-${new Date().toISOString().slice(0, 10)}.json`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    showToast('Sauvegarde exportée en JSON.', 'success');
  };

  const handleImportFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const text = await file.text();
      importUserDataJson(text);
      showToast('Préférences, favoris et historique restaurés.', 'success');
    } catch {
      showToast('Le fichier JSON sélectionné n’est pas valide.', 'error');
    } finally {
      e.target.value = '';
    }
  };

  const handlePrecacheAll = async () => {
    setOfflineSyncing(true);
    try {
      const result = await precacheAllOfflineData((done, total) => {
        setOfflineProgress({done, total});
      });
      showToast(
        `${result.cached} recueils préparés pour la lecture hors ligne.`,
        'success',
      );
    } catch {
      showToast('Impossible de télécharger tous les recueils hors ligne.', 'error');
    } finally {
      setOfflineSyncing(false);
    }
  };

  return (
    <div className="mx-auto max-w-3xl px-4 py-6 sm:px-6 space-y-8">
      <div>
        <h1 className="font-display text-2xl font-bold text-[var(--text-primary)] sm:text-3xl">
          Paramètres
        </h1>
        <p className="mt-1 text-sm text-[var(--text-secondary)]">
          Apparence, confort de lecture, stockage hors ligne et sauvegarde
        </p>
      </div>

      {/* Appearance & Reading Comfort */}
      <section className="rounded-3xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-6 shadow-[var(--shadow-soft)] space-y-6">
        <h2 className="font-display text-lg font-semibold text-[var(--text-primary)]">
          Affichage et lecture
        </h2>

        <div>
          <p className="mb-2.5 text-xs font-semibold uppercase tracking-wider text-[var(--text-tertiary)]">
            Thème
          </p>
          <div className="grid grid-cols-3 gap-2">
            {(
              [
                {id: 'system', label: 'Système', icon: Monitor},
                {id: 'light', label: 'Albâtre', icon: Sun},
                {id: 'dark', label: 'Nocturne', icon: Moon},
              ] as Array<{id: ThemePreference; label: string; icon: typeof Sun}>
            ).map((opt) => {
              const Icon = opt.icon;
              const active = preferences.theme === opt.id;
              return (
                <button
                  key={opt.id}
                  type="button"
                  onClick={() => updatePreferences({theme: opt.id})}
                  className={`flex min-h-[46px] items-center justify-center gap-2 rounded-xl border px-3 text-sm font-medium transition ${
                    active
                      ? 'border-[var(--accent-primary)] bg-[var(--accent-primary-soft)] font-semibold text-[var(--accent-primary)]'
                      : 'border-[var(--border-soft)] bg-[var(--bg-page-alt)] text-[var(--text-secondary)]'
                  }`}
                >
                  <Icon className="h-4 w-4" />
                  <span>{opt.label}</span>
                </button>
              );
            })}
          </div>
        </div>

        <div>
          <div className="mb-2.5 flex items-center justify-between">
            <p className="text-xs font-semibold uppercase tracking-wider text-[var(--text-tertiary)]">
              Taille des paroles
            </p>
            <span className="text-xs font-semibold tabular-nums text-[var(--accent-primary)]">
              {Math.round(preferences.textScale * 100)} %
            </span>
          </div>
          <div className="grid grid-cols-4 gap-2">
            {(
              [
                {value: 0.85, label: 'Petit'},
                {value: 1, label: 'Normal'},
                {value: 1.15, label: 'Grand'},
                {value: 1.3, label: 'Très grand'},
              ] as Array<{value: TextScaleOption; label: string}>
            ).map((opt) => {
              const active = preferences.textScale === opt.value;
              return (
                <button
                  key={opt.value}
                  type="button"
                  onClick={() => updatePreferences({textScale: opt.value})}
                  className={`min-h-[46px] rounded-xl border px-2 text-xs font-semibold transition ${
                    active
                      ? 'border-[var(--accent-primary)] bg-[var(--accent-primary-soft)] text-[var(--accent-primary)]'
                      : 'border-[var(--border-soft)] bg-[var(--bg-page-alt)] text-[var(--text-secondary)]'
                  }`}
                >
                  {opt.label}
                </button>
              );
            })}
          </div>
        </div>

        <div>
          <p className="mb-2.5 text-xs font-semibold uppercase tracking-wider text-[var(--text-tertiary)]">
            Police de lecture
          </p>
          <div className="grid grid-cols-2 gap-2">
            {(
              [
                {id: 'open-sans', label: 'Open Sans'},
                {id: 'lora', label: 'Lora (Sérif)'},
                {id: 'atkinson', label: 'Atkinson Hyperlegible'},
                {id: 'system', label: 'Système'},
              ] as Array<{id: FontPreference; label: string}>
            ).map((opt) => {
              const active = preferences.font === opt.id;
              return (
                <button
                  key={opt.id}
                  type="button"
                  onClick={() => updatePreferences({font: opt.id})}
                  className={`min-h-[46px] rounded-xl border px-3 text-sm font-medium transition ${
                    active
                      ? 'border-[var(--accent-primary)] bg-[var(--accent-primary-soft)] font-semibold text-[var(--accent-primary)]'
                      : 'border-[var(--border-soft)] bg-[var(--bg-page-alt)] text-[var(--text-secondary)]'
                  }`}
                >
                  {opt.label}
                </button>
              );
            })}
          </div>
        </div>

        <label className="flex min-h-[54px] cursor-pointer items-center justify-between gap-4 rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-page-alt)] px-4 py-3">
          <div className="flex items-center gap-3">
            <Smartphone className="h-5 w-5 text-[var(--accent-primary)]" />
            <div>
              <p className="text-sm font-semibold text-[var(--text-primary)]">
                Garder l’écran allumé
              </p>
              <p className="text-xs text-[var(--text-secondary)]">
                Active le maintien d’écran pendant la lecture d’un cantique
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
      </section>

      {/* Offline & PWA */}
      <section className="rounded-3xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-6 shadow-[var(--shadow-soft)] space-y-4">
        <h2 className="font-display text-lg font-semibold text-[var(--text-primary)]">
          Application et mode hors ligne
        </h2>
        <p className="text-sm text-[var(--text-secondary)]">
          Préparez l’ensemble des 37 recueils et 1 746 cantiques en cache local pour chanter
          même dans les lieux sans réseau.
        </p>

        <div className="flex flex-wrap items-center gap-3">
          <button
            type="button"
            disabled={offlineSyncing}
            onClick={handlePrecacheAll}
            className="inline-flex min-h-[46px] items-center gap-2 rounded-xl bg-[var(--accent-primary)] px-4 text-sm font-semibold text-[var(--text-inverse)] transition hover:bg-[var(--accent-primary-hover)] disabled:opacity-60"
          >
            <HardDriveDownload className="h-4 w-4" />
            <span>
              {offlineSyncing && offlineProgress
                ? `Mise en cache (${offlineProgress.done}/${offlineProgress.total})…`
                : 'Télécharger tout le recueil hors ligne'}
            </span>
          </button>

          <PWAInstallButton />
        </div>

        {offlineProgress && offlineProgress.done === offlineProgress.total && !offlineSyncing && (
          <p className="flex items-center gap-2 text-xs font-medium text-[#1F6F50] dark:text-[#59C99B]">
            <CheckCircle2 className="h-4 w-4" />
            <span>Tous les recueils sont disponibles hors ligne.</span>
          </p>
        )}
      </section>

      {/* User Data Export / Import */}
      <section className="rounded-3xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-6 shadow-[var(--shadow-soft)] space-y-4">
        <h2 className="font-display text-lg font-semibold text-[var(--text-primary)]">
          Sauvegarde et transfert
        </h2>
        <p className="text-sm text-[var(--text-secondary)]">
          Exportez vos favoris, votre historique et vos préférences dans un fichier JSON portable
          (compatible Web, Android et iOS).
        </p>

        <div className="flex flex-wrap gap-3">
          <button
            type="button"
            onClick={handleExport}
            className="inline-flex min-h-[44px] items-center gap-2 rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page-alt)] px-4 text-sm font-semibold text-[var(--text-primary)] hover:bg-[var(--bg-page)]"
          >
            <Download className="h-4 w-4" />
            <span>Exporter JSON</span>
          </button>

          <button
            type="button"
            onClick={() => fileInputRef.current?.click()}
            className="inline-flex min-h-[44px] items-center gap-2 rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page-alt)] px-4 text-sm font-semibold text-[var(--text-primary)] hover:bg-[var(--bg-page)]"
          >
            <Upload className="h-4 w-4" />
            <span>Importer une sauvegarde</span>
          </button>
          <input
            ref={fileInputRef}
            type="file"
            accept="application/json"
            onChange={handleImportFile}
            className="hidden"
          />
        </div>
      </section>
    </div>
  );
}
