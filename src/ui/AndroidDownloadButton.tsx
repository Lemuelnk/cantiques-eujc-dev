import {Download, Smartphone} from 'lucide-react';
import {useEffect, useState} from 'react';
import {useApp} from '../services/AppContext';
import {isAndroidDevice} from '../services/pwaHooks';
import {
  type AndroidReleaseInfo,
  formatApkSizeMb,
  getLatestAndroidRelease,
} from '../services/androidReleaseService';

type Variant = 'button' | 'compact' | 'panel' | 'row';

const INITIAL_RELEASE: AndroidReleaseInfo = {
  downloadUrl: null,
  manifestUrl: null,
  isDirectApk: false,
  isAvailable: false,
  versionName: null,
  versionCode: null,
  sizeBytes: null,
  releaseNotes: null,
  publishedAt: null,
  source: 'unavailable',
};

export function AndroidDownloadButton({
  variant = 'button',
  className = '',
}: {
  variant?: Variant;
  className?: string;
}) {
  const {t} = useApp();
  const [release, setRelease] = useState<AndroidReleaseInfo>(INITIAL_RELEASE);
  const [loading, setLoading] = useState(true);

  const isAndroid = isAndroidDevice();

  useEffect(() => {
    if (!isAndroid) return;
    let active = true;
    getLatestAndroidRelease()
      .then((info) => {
        if (active) setRelease(info);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [isAndroid]);

  if (!isAndroid) return null;

  const sizeLabel = formatApkSizeMb(release.sizeBytes);
  const versionMeta = release.versionName
    ? `${t('androidApp.versionMeta', {version: release.versionName})}${sizeLabel ? ` · ${sizeLabel}` : ''}`
    : null;
  const downloadUrl = release.downloadUrl;

  if (variant === 'compact') {
    if (!downloadUrl) {
      if (loading) return null;
      return (
        <span
          className={`inline-flex min-h-[44px] items-center justify-center gap-2 rounded-xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] px-3.5 py-2 text-sm font-semibold text-[var(--text-tertiary)] opacity-70 whitespace-nowrap ${className}`}
          title="APK Android Supabase bientôt disponible"
        >
          <Smartphone className="h-4 w-4 shrink-0" />
          <span>{t('androidApp.downloadCompact')}</span>
        </span>
      );
    }

    return (
      <a
        href={downloadUrl}
        target="_blank"
        rel="noopener noreferrer"
        download=""
        className={`inline-flex min-h-[44px] items-center justify-center gap-2 rounded-xl border border-[var(--border-strong)] bg-[var(--bg-elevated)] px-3.5 py-2 text-sm font-semibold text-[var(--text-primary)] transition hover:border-[var(--accent-primary)] hover:text-[var(--accent-primary)] whitespace-nowrap ${className}`}
        title={versionMeta ? `${t('androidApp.title')} (${versionMeta})` : t('androidApp.title')}
      >
        <Smartphone className="h-4 w-4 shrink-0 text-[var(--accent-primary)]" />
        <span>{t('androidApp.downloadCompact')}</span>
      </a>
    );
  }

  if (variant === 'row') {
    if (!downloadUrl) {
      return (
        <div
          className={`flex min-h-[56px] items-center justify-between gap-3 px-5 py-3 text-sm font-semibold text-[var(--text-tertiary)] ${className}`}
        >
          <span className="flex min-w-0 items-center gap-3">
            <Smartphone className="h-4 w-4 shrink-0" />
            <span className="min-w-0 truncate">{t('androidApp.title')}</span>
          </span>
          <span className="shrink-0 text-xs font-medium">
            {loading ? t('androidApp.loading') : 'Bientôt disponible'}
          </span>
        </div>
      );
    }

    return (
      <a
        href={downloadUrl}
        target="_blank"
        rel="noopener noreferrer"
        download=""
        className={`flex min-h-[56px] items-center justify-between gap-3 px-5 py-3 text-sm font-semibold text-[var(--text-primary)] transition hover:bg-[var(--bg-page-alt)] ${className}`}
      >
        <span className="flex min-w-0 items-center gap-3">
          <Smartphone className="h-4 w-4 shrink-0 text-[var(--accent-primary)]" />
          <span className="min-w-0 truncate">{t('androidApp.title')}</span>
        </span>
        <span className="flex shrink-0 items-center gap-2 text-xs font-medium text-[var(--text-tertiary)] tabular-nums">
          {release.versionName ? <span>v{release.versionName}</span> : null}
          <Download className="h-4 w-4 text-[var(--accent-primary)]" />
        </span>
      </a>
    );
  }

  if (variant === 'panel') {
    return (
      <div
        className={`rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-page-alt)] p-4 space-y-3 ${className}`}
      >
        <div className="flex items-start justify-between gap-3">
          <div className="flex items-start gap-3 min-w-0">
            <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-[var(--accent-primary-soft)] text-[var(--accent-primary)]">
              <Smartphone className="h-5 w-5" />
            </div>
            <div className="min-w-0">
              <p className="text-sm font-semibold text-[var(--text-primary)]">
                {t('androidApp.title')}
              </p>
              <p className="mt-0.5 text-xs leading-relaxed text-[var(--text-secondary)]">
                {t('androidApp.desc')}
              </p>
              <p className="mt-1 text-[11px] font-medium text-[var(--text-tertiary)] tabular-nums">
                {loading && !versionMeta
                  ? t('androidApp.loading')
                  : versionMeta
                    ? `${versionMeta} · Supabase`
                    : downloadUrl
                      ? 'APK Android · Supabase'
                      : 'APK Android · Bientôt disponible sur Supabase'}
              </p>
            </div>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {downloadUrl ? (
            <a
              href={downloadUrl}
              target="_blank"
              rel="noopener noreferrer"
              download=""
              className="inline-flex min-h-[44px] w-full items-center justify-center gap-2 rounded-xl bg-[var(--accent-primary)] px-4 text-sm font-semibold text-[var(--text-inverse)] transition hover:bg-[var(--accent-primary-hover)] whitespace-nowrap sm:w-auto"
            >
              <Download className="h-4 w-4 shrink-0" />
              <span>{t('androidApp.downloadApk')}</span>
            </a>
          ) : (
            <button
              type="button"
              disabled
              className="inline-flex min-h-[44px] w-full items-center justify-center gap-2 rounded-xl border border-[var(--border-strong)] bg-[var(--bg-elevated)] px-4 text-sm font-semibold text-[var(--text-tertiary)] opacity-70 whitespace-nowrap sm:w-auto"
            >
              <Download className="h-4 w-4 shrink-0" />
              <span>{loading ? t('androidApp.loading') : 'APK indisponible'}</span>
            </button>
          )}
        </div>
      </div>
    );
  }

  if (!downloadUrl) {
    return (
      <button
        type="button"
        disabled
        className={`inline-flex min-h-[44px] items-center justify-center gap-2 rounded-xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] px-4 py-2 text-sm font-semibold text-[var(--text-tertiary)] opacity-70 whitespace-nowrap ${className}`}
        title={t('androidApp.title')}
      >
        <Download className="h-4 w-4 shrink-0" />
        <span>{t('androidApp.title')}</span>
      </button>
    );
  }

  return (
    <a
      href={downloadUrl}
      target="_blank"
      rel="noopener noreferrer"
      download=""
      className={`inline-flex min-h-[44px] items-center justify-center gap-2 rounded-xl border border-[var(--border-strong)] bg-[var(--bg-elevated)] px-4 py-2 text-sm font-semibold text-[var(--text-primary)] transition hover:border-[var(--accent-primary)] hover:bg-[var(--accent-primary-soft)] hover:text-[var(--accent-primary)] whitespace-nowrap ${className}`}
      title={versionMeta || t('androidApp.title')}
    >
      <Download className="h-4 w-4 shrink-0 text-[var(--accent-primary)]" />
      <span>{t('androidApp.title')}</span>
      {release.versionName && (
        <span className="text-xs font-medium text-[var(--text-tertiary)] tabular-nums">
          v{release.versionName}
        </span>
      )}
    </a>
  );
}
