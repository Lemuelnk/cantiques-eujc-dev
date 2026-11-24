import {CheckCircle2, Download, HardDriveDownload, Upload} from 'lucide-react';
import React, {useRef, useState} from 'react';
import {useApp} from '../services/AppContext';
import {precacheAllOfflineData} from '../services/catalogService';
import {PWAInstallButton} from '../ui/PWAInstallButton';
import {ReaderPreferencesPanel} from '../ui/ReaderPreferencesPanel';

export function SettingsPage() {
  const {stats, exportUserDataJson, importUserDataJson, showToast} = useApp();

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
      <section className="rounded-3xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-4 shadow-[var(--shadow-soft)] space-y-5 sm:p-6">
        <h2 className="font-display text-lg font-semibold text-[var(--text-primary)]">
          Affichage et lecture
        </h2>
        <ReaderPreferencesPanel wakeLockSwitchId="settings-wake-lock-switch" />
      </section>

      {/* Offline & PWA */}
      <section className="rounded-3xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-4 shadow-[var(--shadow-soft)] space-y-4 sm:p-6">
        <h2 className="font-display text-lg font-semibold text-[var(--text-primary)]">
          Application et mode hors ligne
        </h2>
        <p className="text-sm text-[var(--text-secondary)]">
          Préparez l’ensemble des{' '}
          {stats ? `${stats.activeCategories} recueils` : 'recueils'} et{' '}
          {stats ? `${stats.uniqueHymns.toLocaleString('fr-FR')} cantiques` : 'cantiques'} en
          cache local pour chanter même dans les lieux sans réseau.
        </p>

        <div className="flex flex-wrap items-center gap-3">
          <button
            type="button"
            disabled={offlineSyncing}
            onClick={handlePrecacheAll}
            className="inline-flex min-h-[46px] w-full items-center justify-center gap-2 rounded-xl bg-[var(--accent-primary)] px-4 text-sm font-semibold text-[var(--text-inverse)] transition hover:bg-[var(--accent-primary-hover)] disabled:opacity-60 sm:w-auto"
          >
            <HardDriveDownload className="h-4 w-4 shrink-0" />
            <span>
              {offlineSyncing && offlineProgress
                ? `Mise en cache (${offlineProgress.done}/${offlineProgress.total})…`
                : 'Télécharger tout le recueil hors ligne'}
            </span>
          </button>

          <PWAInstallButton className="w-full sm:w-auto" />
        </div>

        {offlineProgress && offlineProgress.done === offlineProgress.total && !offlineSyncing && (
          <p className="flex items-center gap-2 text-xs font-medium text-[#1F6F50] dark:text-[#59C99B]">
            <CheckCircle2 className="h-4 w-4" />
            <span>Tous les recueils sont disponibles hors ligne.</span>
          </p>
        )}
      </section>

      {/* User Data Export / Import */}
      <section className="rounded-3xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-4 shadow-[var(--shadow-soft)] space-y-4 sm:p-6">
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
            className="inline-flex min-h-[44px] w-full items-center justify-center gap-2 rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page-alt)] px-4 text-sm font-semibold text-[var(--text-primary)] hover:bg-[var(--bg-page)] sm:w-auto"
          >
            <Download className="h-4 w-4" />
            <span>Exporter JSON</span>
          </button>

          <button
            type="button"
            onClick={() => fileInputRef.current?.click()}
            className="inline-flex min-h-[44px] w-full items-center justify-center gap-2 rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page-alt)] px-4 text-sm font-semibold text-[var(--text-primary)] hover:bg-[var(--bg-page)] sm:w-auto"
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
