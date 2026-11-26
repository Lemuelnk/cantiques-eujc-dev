export interface AndroidReleaseInfo {
  downloadUrl: string;
  releasesUrl: string;
  isDirectApk: boolean;
  versionName: string | null;
  versionCode: number | null;
  sizeBytes: number | null;
  source: 'supabase' | 'github' | 'fallback';
}

const GITHUB_REPO = 'Lemuelnk/cantiques-eujc-dev';
export const ANDROID_RELEASES_FALLBACK_URL = `https://github.com/${GITHUB_REPO}/releases`;

function getChannel(): 'prod' | 'dev' {
  return import.meta.env.VITE_APP_ENV === 'production' ? 'prod' : 'dev';
}

function getSupabaseManifestUrl(channel: 'prod' | 'dev'): string | null {
  const explicit = String(import.meta.env.VITE_ANDROID_APK_MANIFEST_URL || '').trim();
  if (explicit) return explicit;

  const supabaseUrl = String(import.meta.env.VITE_SUPABASE_URL || '')
    .trim()
    .replace(/\/+$/, '');
  if (!supabaseUrl) return null;

  const bucket = String(import.meta.env.VITE_SUPABASE_OTA_BUCKET || 'cantiques-releases').trim();
  return `${supabaseUrl}/storage/v1/object/public/${bucket}/${channel}/latest.json`;
}

function isSafeHttpsUrl(value: unknown): value is string {
  return typeof value === 'string' && /^https:\/\/\S+/i.test(value.trim());
}

async function fetchJsonWithTimeout<T>(url: string, headers?: Record<string, string>): Promise<T> {
  const controller = new AbortController();
  const timer = window.setTimeout(() => controller.abort(), 6500);
  try {
    const res = await fetch(url, {
      method: 'GET',
      headers,
      signal: controller.signal,
    });
    if (!res.ok) {
      throw new Error(`HTTP ${res.status}`);
    }
    return (await res.json()) as T;
  } finally {
    window.clearTimeout(timer);
  }
}

interface SupabaseOtaManifest {
  versionCode?: number;
  versionName?: string;
  apkUrl?: string;
}

interface GitHubAsset {
  name?: string;
  browser_download_url?: string;
  size?: number;
}

interface GitHubRelease {
  tag_name?: string;
  name?: string;
  html_url?: string;
  draft?: boolean;
  assets?: GitHubAsset[];
}

function parseVersionFromTag(tag: string): {versionName: string | null; versionCode: number | null} {
  const match = tag.match(/v(\d+\.\d+\.\d+)(?:\+(\d+))?/i);
  if (!match) return {versionName: null, versionCode: null};
  return {
    versionName: match[1] || null,
    versionCode: match[2] ? Number(match[2]) : null,
  };
}

let cachedPromise: Promise<AndroidReleaseInfo> | null = null;

async function resolveLatestAndroidRelease(): Promise<AndroidReleaseInfo> {
  const channel = getChannel();
  const manifestUrl = getSupabaseManifestUrl(channel);

  if (manifestUrl) {
    try {
      const manifest = await fetchJsonWithTimeout<SupabaseOtaManifest>(manifestUrl, {
        'Cache-Control': 'no-cache',
      });
      if (isSafeHttpsUrl(manifest?.apkUrl)) {
        return {
          downloadUrl: manifest.apkUrl.trim(),
          releasesUrl: ANDROID_RELEASES_FALLBACK_URL,
          isDirectApk: true,
          versionName:
            typeof manifest.versionName === 'string' && manifest.versionName.trim()
              ? manifest.versionName.trim()
              : null,
          versionCode: typeof manifest.versionCode === 'number' ? manifest.versionCode : null,
          sizeBytes: null,
          source: 'supabase',
        };
      }
    } catch {
      // Fall through to GitHub Releases API
    }
  }

  try {
    const releases = await fetchJsonWithTimeout<GitHubRelease[]>(
      `https://api.github.com/repos/${GITHUB_REPO}/releases?per_page=15`,
      {Accept: 'application/vnd.github+json'},
    );
    if (Array.isArray(releases)) {
      const validReleases = releases.filter(
        (r) => !r.draft && Array.isArray(r.assets) && r.assets.some((a) => a.name?.endsWith('.apk')),
      );
      const preferredPrefix = `android-${channel}-v`;
      const picked =
        validReleases.find((r) => (r.tag_name || '').startsWith(preferredPrefix)) ||
        validReleases[0];

      if (picked) {
        const apkAsset = picked.assets?.find(
          (a) => a.name?.endsWith('.apk') && isSafeHttpsUrl(a.browser_download_url),
        );
        if (apkAsset && isSafeHttpsUrl(apkAsset.browser_download_url)) {
          const parsed = parseVersionFromTag(picked.tag_name || '');
          return {
            downloadUrl: apkAsset.browser_download_url.trim(),
            releasesUrl: isSafeHttpsUrl(picked.html_url)
              ? picked.html_url
              : ANDROID_RELEASES_FALLBACK_URL,
            isDirectApk: true,
            versionName: parsed.versionName,
            versionCode: parsed.versionCode,
            sizeBytes: typeof apkAsset.size === 'number' ? apkAsset.size : null,
            source: 'github',
          };
        }
      }
    }
  } catch {
    // Fall back gracefully to public GitHub Releases page
  }

  return {
    downloadUrl: ANDROID_RELEASES_FALLBACK_URL,
    releasesUrl: ANDROID_RELEASES_FALLBACK_URL,
    isDirectApk: false,
    versionName: null,
    versionCode: null,
    sizeBytes: null,
    source: 'fallback',
  };
}

export function getLatestAndroidRelease(): Promise<AndroidReleaseInfo> {
  if (!cachedPromise) {
    cachedPromise = resolveLatestAndroidRelease();
  }
  return cachedPromise;
}

export function formatApkSizeMb(bytes: number | null | undefined): string | null {
  if (!bytes || bytes <= 0) return null;
  const mb = bytes / (1024 * 1024);
  return `${mb.toFixed(1).replace('.', ',')} Mo`;
}
