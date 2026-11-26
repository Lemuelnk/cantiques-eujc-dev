import {Download, ExternalLink, Smartphone} from 'lucide-react';
import {useEffect, useState} from 'react';
import {useApp} from '../services/AppContext';
import {
  ANDROID_RELEASES_FALLBACK_URL,
  type AndroidReleaseInfo,
  formatApkSizeMb,
  getLatestAndroidRelease,
} from '../services/androidReleaseService';

type Variant = 'button' | 'compact' | 'panel' | 'row';

export function AndroidDownloadButton({
  variant = 'button',
  className = '',
}: {
  variant?: Variant;
  className?: string;
}) {
  const {t} = useApp();
  const [release, setRelease] = useState<AndroidReleaseInfo>({
    downloadUrl: ANDROID_RELEASES_FALLBACK_URL,
    releasesUrl: ANDROID_RELEASES_FALLBACK_URL,
    isDirectApk: false,
    versionName: null,
    versionCode: null,
    sizeBytes: null,
    source: 'fallback',
  });
  const [loading, setLoading] = useState(true);

  useEffect(() => {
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
  }, []);

  const sizeLabel = formatApkSizeMb(release.sizeBytes);
  const versionMeta = release.versionName
    ? `${t('androidApp.versionMeta', {version: release.versionName})}${sizeLabel ? ` · ${sizeLabel}` : ''}`
    : null;

  if (variant === 'compact') {
    return (
      <a
        href={release.downloadUrl}
        target={release.isDirectApk ? undefined : '_blank'}
        rel={release.isDirectApk ? undefined : 'noopener noreferrer'}
        download={release.isDirectApk ? '' : undefined}
        className={`inline-flex min-h-[44px] items-center justify-center gap-2 rounded-xl border border-[var(--border-strong)] bg-[var(--bg-elevated)] px-3.5 py-2 text-sm font-semibold text-[var(--text-primary)] transition hover:border-[var(--accent-primary)] hover:text-[var(--accent-primary)] whitespace-nowrap ${className}`}
        title={versionMeta ? `${t('androidApp.title')} (${versionMeta})` : t('androidApp.title')}
      >
        <Smartphone className="h-4 w-4 shrink-0 text-[var(--accent-primary)]" />
        <span>{t('androidApp.downloadCompact')}</span>
      </a>
    );
  }

  if (variant === 'row') {
    return (
      <a
        href={release.downloadUrl}
        target={release.isDirectApk ? undefined : '_blank'}
        rel={release.isDirectApk ? undefined : 'noopener noreferrer'}
        download={release.isDirectApk ? '' : undefined}
        className={`flex min-h-[56px] items-center justify-between gap-3 px-5 py-3 text-sm font-semibold text-[var(--text-primary)] transition hover:bg-[var(--bg-page-alt)] ${className}`}
      >
        <span className="flex min-w-0 items-center gap-3">
          <Smartphone className="h-4 w-4 shrink-0 text-[var(--accent-primary)]" />
          <span className="min-w-0 truncate">{t('androidApp.title')}</span>
        </span>
        <span className="flex shrink-0 items-center gap-2 text-xs font-medium text-[var(--text-tertiary)] tabular-nums">
          {release.versionName ? <span>v{release.versionName}</span> : null}
          {release.isDirectApk ? (
            <Download className="h-4 w-4 text-[var(--accent-primary)]" />
          ) : (
            <ExternalLink className="h-4 w-4" />
          )}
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
                  : versionMeta || 'APK Android · GitHub Releases'}
              </p>
            </div>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <a
            href={release.downloadUrl}
            target={release.isDirectApk ? undefined : '_blank'}
            rel={release.isDirectApk ? undefined : 'noopener noreferrer'}
            download={release.isDirectApk ? '' : undefined}
            className="inline-flex min-h-[44px] flex-1 items-center justify-center gap-2 rounded-xl bg-[var(--accent-primary)] px-4 text-sm font-semibold text-[var(--text-inverse)] transition hover:bg-[var(--accent-primary-hover)] whitespace-nowrap sm:flex-none"
          >
            <Download className="h-4 w-4 shrink-0" />
            <span>{t('androidApp.downloadApk')}</span>
          </a>

          <a
            href={release.releasesUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex min-h-[44px] items-center justify-center gap-1.5 rounded-xl border border-[var(--border-strong)] bg-[var(--bg-elevated)] px-3.5 text-xs font-semibold text-[var(--text-secondary)] transition hover:text-[var(--text-primary)] whitespace-nowrap"
          >
            <span>{t('androidApp.openReleases')}</span>
            <ExternalLink className="h-3.5 w-3.5 shrink-0" />
          </a>
        </div>
      </div>
    );
  }

  return (
    <a
      href={release.downloadUrl}
      target={release.isDirectApk ? undefined : '_blank'}
      rel={release.isDirectApk ? undefined : 'noopener noreferrer'}
      download={release.isDirectApk ? '' : undefined}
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
