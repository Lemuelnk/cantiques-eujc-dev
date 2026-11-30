export interface AndroidReleaseInfo {
  downloadUrl: string | null;
  manifestUrl: string | null;
  isDirectApk: boolean;
  isAvailable: boolean;
  versionName: string | null;
  versionCode: number | null;
  sizeBytes: number | null;
  releaseNotes: string | null;
  publishedAt: string | null;
  source: 'supabase' | 'unavailable';
}

const DEFAULT_SUPABASE_URL = 'https://pvwtstuublcphlluonnx.supabase.co';
const DEFAULT_SUPABASE_BUCKET = 'cantiques-releases';

function getChannel(): 'prod' | 'dev' {
  const env = String(import.meta.env.VITE_APP_ENV || '').trim().toLowerCase();
  if (env === 'development') return 'dev';

  if (typeof window !== 'undefined') {
    const host = window.location.hostname.toLowerCase();
    const isDevHost =
      host === 'dev-cantiques-eujc.lnk-studio.com' ||
      host === 'cantiques-eujc-refonte.pages.dev' ||
      host.endsWith('.cantiques-eujc-refonte.pages.dev') ||
      host.startsWith('cantiques-eujc-dev.') ||
      host === 'localhost' ||
      host.startsWith('127.') ||
      host.endsWith('.run.app');
    if (isDevHost) return 'dev';
  }

  return env === 'production' ? 'prod' : 'dev';
}

function isSafeHttpsUrl(value: unknown): value is string {
  return typeof value === 'string' && /^https:\/\/\S+/i.test(value.trim());
}

function getSupabaseManifestUrl(channel: 'prod' | 'dev'): string | null {
  const explicit = String(import.meta.env.VITE_ANDROID_APK_MANIFEST_URL || '').trim();
  if (isSafeHttpsUrl(explicit)) return explicit;

  const supabaseUrl = (
    String(import.meta.env.VITE_SUPABASE_URL || '').trim() || DEFAULT_SUPABASE_URL
  ).replace(/\/+$/, '');
  if (!isSafeHttpsUrl(supabaseUrl)) return null;

  const bucket =
    String(import.meta.env.VITE_SUPABASE_OTA_BUCKET || '').trim() || DEFAULT_SUPABASE_BUCKET;
  return `${supabaseUrl}/storage/v1/object/public/${bucket}/${channel}/latest.json`;
}

function getDirectSupabaseApkOverride(): string | null {
  const direct = String(import.meta.env.VITE_ANDROID_APK_URL || '').trim();
  return isSafeHttpsUrl(direct) ? direct : null;
}

function toSupabaseDownloadUrl(rawUrl: string): string {
  const trimmed = rawUrl.trim();
  try {
    const parsed = new URL(trimmed);
    if (
      parsed.hostname.endsWith('.supabase.co') &&
      parsed.pathname.includes('/storage/v1/object/public/') &&
      !parsed.searchParams.has('download')
    ) {
      parsed.searchParams.set('download', '');
    }
    return parsed.toString();
  } catch {
    return trimmed;
  }
}

async function fetchJsonWithTimeout<T>(url: string): Promise<T> {
  const controller = new AbortController();
  const timer = window.setTimeout(() => controller.abort(), 6500);
  try {
    const res = await fetch(url, {
      method: 'GET',
      cache: 'no-store',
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
  sizeBytes?: number;
  releaseNotes?: string;
  publishedAt?: string;
}

let cachedPromise: Promise<AndroidReleaseInfo> | null = null;

async function resolveLatestAndroidRelease(): Promise<AndroidReleaseInfo> {
  const channel = getChannel();
  const manifestUrl = getSupabaseManifestUrl(channel);
  const directApkOverride = getDirectSupabaseApkOverride();

  if (manifestUrl) {
    try {
      const manifest = await fetchJsonWithTimeout<SupabaseOtaManifest>(manifestUrl);
      if (isSafeHttpsUrl(manifest?.apkUrl)) {
        return {
          downloadUrl: toSupabaseDownloadUrl(manifest.apkUrl),
          manifestUrl,
          isDirectApk: true,
          isAvailable: true,
          versionName:
            typeof manifest.versionName === 'string' && manifest.versionName.trim()
              ? manifest.versionName.trim()
              : null,
          versionCode: typeof manifest.versionCode === 'number' ? manifest.versionCode : null,
          sizeBytes: typeof manifest.sizeBytes === 'number' ? manifest.sizeBytes : null,
          releaseNotes:
            typeof manifest.releaseNotes === 'string' && manifest.releaseNotes.trim()
              ? manifest.releaseNotes.trim()
              : null,
          publishedAt:
            typeof manifest.publishedAt === 'string' && manifest.publishedAt.trim()
              ? manifest.publishedAt.trim()
              : null,
          source: 'supabase',
        };
      }
    } catch {
      // Fall back to direct Supabase APK URL override if configured
    }
  }

  if (directApkOverride) {
    return {
      downloadUrl: toSupabaseDownloadUrl(directApkOverride),
      manifestUrl,
      isDirectApk: true,
      isAvailable: true,
      versionName: null,
      versionCode: null,
      sizeBytes: null,
      releaseNotes: null,
      publishedAt: null,
      source: 'supabase',
    };
  }

  return {
    downloadUrl: null,
    manifestUrl,
    isDirectApk: false,
    isAvailable: false,
    versionName: null,
    versionCode: null,
    sizeBytes: null,
    releaseNotes: null,
    publishedAt: null,
    source: 'unavailable',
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
