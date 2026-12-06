import {canonicalLanguageCode} from '../core/text';
import type {AudioTrack, AudioVariant, Hymn, HymnVersion} from '../core/types';

export const OFFLINE_AUDIO_CACHE_NAME = 'cantiques-audio-offline-v1';
export const STREAM_AUDIO_CACHE_NAME = 'cantiques-audio-stream-v1';
const OFFLINE_META_KEY = 'cantiques_audio_offline_meta_v1';
const STREAM_META_KEY = 'cantiques_audio_stream_meta_v1';

const MAX_AUDIO_DOWNLOAD_BYTES = 50 * 1024 * 1024; // 50 Mo
const MAX_STREAM_CACHE_BYTES = 150 * 1024 * 1024; // 150 Mo
const MAX_STREAM_CACHE_ENTRIES = 60;

export interface AudioStorageStats {
  offlineCount: number;
  offlineBytes: number;
  streamCacheCount: number;
  streamCacheBytes: number;
  supported: boolean;
}

interface CachedAudioMetaEntry {
  url: string;
  sizeBytes: number;
  cachedAt: number;
}

export function isAllowedAudioUrl(rawUrl: string): boolean {
  const trimmed = rawUrl.trim();
  if (!trimmed) return false;
  try {
    const parsed = new URL(trimmed);
    const protocol = parsed.protocol.toLowerCase();
    if (protocol === 'https:') return true;
    if (protocol === 'http:') {
      const host = parsed.hostname.toLowerCase();
      return host === 'localhost' || host === '127.0.0.1';
    }
    return false;
  } catch {
    return false;
  }
}

export function isPlayableAudioTrack(track: AudioTrack | null | undefined): track is AudioTrack {
  if (!track) return false;
  if (track.source_type === 'youtube_ref') return false;
  return isAllowedAudioUrl(track.url || '');
}

export function getAudioTrackKey(track: Pick<AudioTrack, 'id' | 'url'>): string {
  const id = (track.id || '').trim();
  if (id) return id;
  return (track.url || '').trim();
}

export function getTracksForHymnVersion(
  hymn: Hymn | null | undefined,
  version: HymnVersion | null | undefined,
): AudioTrack[] {
  if (!hymn || !version) return [];
  const verLang = canonicalLanguageCode(version.language?.code);
  const fromVersion = (version.audio || []).filter(isPlayableAudioTrack);
  const fromHymn = (hymn.audio || []).filter(
    (track) =>
      isPlayableAudioTrack(track) &&
      (!track.language_code || canonicalLanguageCode(track.language_code) === verLang),
  );

  const merged = [...fromVersion, ...fromHymn];
  const seen = new Set<string>();
  const deduped: AudioTrack[] = [];
  for (const track of merged) {
    const key = getAudioTrackKey(track);
    if (!key || seen.has(key)) continue;
    seen.add(key);
    deduped.push(track);
  }
  return deduped;
}

export function getAllPlayableTracksForHymn(hymn: Hymn | null | undefined): AudioTrack[] {
  if (!hymn) return [];
  const raw = [...(hymn.audio || []), ...(hymn.versions || []).flatMap((v) => v.audio || [])].filter(
    isPlayableAudioTrack,
  );
  const seen = new Set<string>();
  const deduped: AudioTrack[] = [];
  for (const track of raw) {
    const key = getAudioTrackKey(track);
    if (!key || seen.has(key)) continue;
    seen.add(key);
    deduped.push(track);
  }
  return deduped;
}

export function getOtherAudioVersions(
  hymn: Hymn | null | undefined,
  activeVersion: HymnVersion | null | undefined,
): Array<{index: number; version: HymnVersion}> {
  if (!hymn || !activeVersion) return [];
  const results: Array<{index: number; version: HymnVersion}> = [];
  (hymn.versions || []).forEach((v, index) => {
    if (v.id === activeVersion.id) return;
    const vLang = canonicalLanguageCode(v.language?.code);
    const hasOwn =
      (v.audio || []).some(isPlayableAudioTrack) ||
      (hymn.audio || []).some(
        (track) =>
          isPlayableAudioTrack(track) &&
          Boolean(track.language_code) &&
          canonicalLanguageCode(track.language_code) === vLang,
      );
    if (hasOwn) {
      results.push({index, version: v});
    }
  });
  return results;
}

export function hymnHasPlayableAudio(hymn: Hymn | null | undefined): boolean {
  if (!hymn) return false;
  if ((hymn.audio || []).some(isPlayableAudioTrack)) return true;
  return (hymn.versions || []).some((v) => (v.audio || []).some(isPlayableAudioTrack));
}

export function resolveAudioVariantI18nKey(variant?: AudioVariant | string): string {
  switch (variant) {
    case 'vocal':
      return 'audio.variantVocal';
    case 'instrumental':
      return 'audio.variantInstrumental';
    case 'choir':
      return 'audio.variantChoir';
    case 'accompaniment':
      return 'audio.variantAccompaniment';
    default:
      return 'audio.variantOther';
  }
}

export function formatDurationSec(seconds: number): string {
  if (!Number.isFinite(seconds) || seconds < 0) return '00:00';
  const total = Math.floor(seconds);
  const hours = Math.floor(total / 3600);
  const mins = Math.floor((total % 3600) / 60);
  const secs = total % 60;
  const mm = String(mins).padStart(2, '0');
  const ss = String(secs).padStart(2, '0');
  if (hours > 0) {
    return `${hours}:${mm}:${ss}`;
  }
  return `${mm}:${ss}`;
}

export function formatAudioStorageSize(bytes: number): string {
  if (!Number.isFinite(bytes) || bytes <= 0) return '0 Mo';
  const mb = bytes / (1024 * 1024);
  if (mb < 0.1) {
    return `${Math.max(1, Math.round(bytes / 1024))} Ko`;
  }
  return `${mb.toFixed(1)} Mo`;
}

export function hasAudioCacheSupport(): boolean {
  return typeof window !== 'undefined' && 'caches' in window;
}

function readMetaMap(storageKey: string): Record<string, CachedAudioMetaEntry> {
  if (typeof window === 'undefined') return {};
  try {
    const raw = window.localStorage.getItem(storageKey);
    if (!raw) return {};
    const parsed = JSON.parse(raw) as unknown;
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) return {};
    const out: Record<string, CachedAudioMetaEntry> = {};
    for (const [k, v] of Object.entries(parsed)) {
      if (
        v &&
        typeof v === 'object' &&
        typeof (v as CachedAudioMetaEntry).url === 'string' &&
        typeof (v as CachedAudioMetaEntry).sizeBytes === 'number'
      ) {
        out[k] = {
          url: (v as CachedAudioMetaEntry).url,
          sizeBytes: Math.max(0, (v as CachedAudioMetaEntry).sizeBytes),
          cachedAt:
            typeof (v as CachedAudioMetaEntry).cachedAt === 'number'
              ? (v as CachedAudioMetaEntry).cachedAt
              : Date.now(),
        };
      }
    }
    return out;
  } catch {
    return {};
  }
}

function writeMetaMap(storageKey: string, map: Record<string, CachedAudioMetaEntry>): void {
  if (typeof window === 'undefined') return;
  try {
    window.localStorage.setItem(storageKey, JSON.stringify(map));
  } catch {
    // Ignore storage quota errors cleanly
  }
}

async function fetchAudioBlobWithProgress(
  url: string,
  expectedMime?: string,
  onProgress?: (fraction: number) => void,
): Promise<{blob: Blob; contentType: string}> {
  const controller = new AbortController();
  const timeout = window.setTimeout(() => controller.abort(), 90_000);

  try {
    const response = await fetch(url, {
      method: 'GET',
      mode: 'cors',
      signal: controller.signal,
    });
    if (!response.ok) {
      throw new Error(`HTTP ${response.status}`);
    }

    const contentType = (response.headers.get('content-type') || expectedMime || 'audio/mpeg')
      .split(';')[0]
      .trim()
      .toLowerCase();
    if (contentType.startsWith('text/html') || contentType.startsWith('application/json')) {
      throw new Error(`Invalid audio content-type: ${contentType}`);
    }

    const totalLength = Number(response.headers.get('content-length') || '0');
    if (Number.isFinite(totalLength) && totalLength > MAX_AUDIO_DOWNLOAD_BYTES) {
      throw new Error('Fichier audio trop volumineux (> 50 Mo)');
    }

    if (!response.body) {
      const blob = await response.blob();
      if (blob.size <= 0 || blob.size > MAX_AUDIO_DOWNLOAD_BYTES) {
        throw new Error('Fichier audio invalide');
      }
      onProgress?.(1);
      return {blob, contentType};
    }

    if (!totalLength || totalLength <= 0) {
      onProgress?.(-1);
    }

    const reader = response.body.getReader();
    const chunks: Uint8Array[] = [];
    let received = 0;

    while (true) {
      const {done, value} = await reader.read();
      if (done) break;
      if (!value) continue;
      received += value.byteLength;
      if (received > MAX_AUDIO_DOWNLOAD_BYTES) {
        await reader.cancel().catch(() => {});
        throw new Error('Fichier audio trop volumineux (> 50 Mo)');
      }
      chunks.push(value);
      if (totalLength > 0) {
        onProgress?.(Math.min(1, received / totalLength));
      }
    }

    if (received <= 0) {
      throw new Error('Fichier audio vide');
    }

    const blob = new Blob(chunks as BlobPart[], {type: contentType || 'audio/mpeg'});
    onProgress?.(1);
    return {blob, contentType: contentType || 'audio/mpeg'};
  } finally {
    window.clearTimeout(timeout);
  }
}

export async function downloadAudioTrackOffline(
  track: AudioTrack,
  onProgress?: (fraction: number) => void,
): Promise<number> {
  if (!hasAudioCacheSupport()) {
    throw new Error('Cache API indisponible');
  }
  if (!isPlayableAudioTrack(track)) {
    throw new Error('URL audio invalide');
  }

  const url = track.url.trim();
  const keyId = getAudioTrackKey(track);
  const {blob, contentType} = await fetchAudioBlobWithProgress(url, track.mime_type, onProgress);

  const cache = await window.caches.open(OFFLINE_AUDIO_CACHE_NAME);
  await cache.put(
    url,
    new Response(blob, {
      status: 200,
      headers: {
        'Content-Type': contentType,
        'Content-Length': String(blob.size),
      },
    }),
  );

  const meta = readMetaMap(OFFLINE_META_KEY);
  meta[keyId] = {url, sizeBytes: blob.size, cachedAt: Date.now()};
  writeMetaMap(OFFLINE_META_KEY, meta);
  return blob.size;
}

export async function removeOfflineAudioTrack(track: Pick<AudioTrack, 'id' | 'url'>): Promise<void> {
  const keyId = getAudioTrackKey(track);
  const meta = readMetaMap(OFFLINE_META_KEY);
  const url = (track.url || meta[keyId]?.url || '').trim();
  delete meta[keyId];
  writeMetaMap(OFFLINE_META_KEY, meta);

  if (hasAudioCacheSupport() && url) {
    try {
      const cache = await window.caches.open(OFFLINE_AUDIO_CACHE_NAME);
      await cache.delete(url);
    } catch {
      // Ignore cache delete failures
    }
  }
}

export async function listOfflineTrackIds(tracks: AudioTrack[]): Promise<Set<string>> {
  const offlineIds = new Set<string>();
  if (!hasAudioCacheSupport() || tracks.length === 0) return offlineIds;

  try {
    const cache = await window.caches.open(OFFLINE_AUDIO_CACHE_NAME);
    const meta = readMetaMap(OFFLINE_META_KEY);
    let metaDirty = false;

    for (const track of tracks) {
      if (!isPlayableAudioTrack(track)) continue;
      const url = track.url.trim();
      const keyId = getAudioTrackKey(track);
      const match = await cache.match(url);
      if (match) {
        offlineIds.add(keyId);
        if (!meta[keyId]) {
          const len = Number(match.headers.get('content-length') || track.size_bytes || '0');
          meta[keyId] = {url, sizeBytes: Number.isFinite(len) ? len : 0, cachedAt: Date.now()};
          metaDirty = true;
        }
      } else if (meta[keyId]) {
        delete meta[keyId];
        metaDirty = true;
      }
    }

    if (metaDirty) writeMetaMap(OFFLINE_META_KEY, meta);
  } catch {
    // Cache read failed
  }

  return offlineIds;
}

export async function resolvePlayableAudioSource(
  track: AudioTrack,
): Promise<{src: string; revoke?: () => void; fromCache: boolean}> {
  const url = track.url.trim();
  if (!hasAudioCacheSupport()) {
    return {src: url, fromCache: false};
  }

  try {
    const offlineCache = await window.caches.open(OFFLINE_AUDIO_CACHE_NAME);
    const offlineMatch = await offlineCache.match(url);
    if (offlineMatch) {
      const blob = await offlineMatch.blob();
      if (blob.size > 0) {
        const objectUrl = URL.createObjectURL(blob);
        return {src: objectUrl, revoke: () => URL.revokeObjectURL(objectUrl), fromCache: true};
      }
    }

    const streamCache = await window.caches.open(STREAM_AUDIO_CACHE_NAME);
    const streamMatch = await streamCache.match(url);
    if (streamMatch) {
      const blob = await streamMatch.blob();
      if (blob.size > 0) {
        const objectUrl = URL.createObjectURL(blob);
        return {src: objectUrl, revoke: () => URL.revokeObjectURL(objectUrl), fromCache: true};
      }
    }
  } catch {
    // Fall back to direct URL streaming
  }

  return {src: url, fromCache: false};
}

const activeStreamCacheJobs = new Set<string>();

export async function cacheStreamTrackInBackground(track: AudioTrack): Promise<void> {
  if (!hasAudioCacheSupport() || !isPlayableAudioTrack(track)) return;
  if (typeof navigator !== 'undefined' && navigator.onLine === false) return;

  const url = track.url.trim();
  const keyId = getAudioTrackKey(track);
  if (activeStreamCacheJobs.has(url)) return;
  activeStreamCacheJobs.add(url);

  try {
    const offlineCache = await window.caches.open(OFFLINE_AUDIO_CACHE_NAME);
    if (await offlineCache.match(url)) return;

    const streamCache = await window.caches.open(STREAM_AUDIO_CACHE_NAME);
    if (await streamCache.match(url)) return;

    const {blob, contentType} = await fetchAudioBlobWithProgress(url, track.mime_type);
    await streamCache.put(
      url,
      new Response(blob, {
        status: 200,
        headers: {
          'Content-Type': contentType,
          'Content-Length': String(blob.size),
        },
      }),
    );

    const streamMeta = readMetaMap(STREAM_META_KEY);
    streamMeta[keyId] = {url, sizeBytes: blob.size, cachedAt: Date.now()};

    // Enforce bounded FIFO cap (60 entries / 150 Mo)
    const sortedEntries = Object.entries(streamMeta).sort(
      (a, b) => a[1].cachedAt - b[1].cachedAt,
    );
    let totalBytes = sortedEntries.reduce((acc, [, v]) => acc + v.sizeBytes, 0);
    while (
      sortedEntries.length > MAX_STREAM_CACHE_ENTRIES ||
      (totalBytes > MAX_STREAM_CACHE_BYTES && sortedEntries.length > 1)
    ) {
      const oldest = sortedEntries.shift();
      if (!oldest) break;
      const [oldKey, oldVal] = oldest;
      totalBytes -= oldVal.sizeBytes;
      delete streamMeta[oldKey];
      await streamCache.delete(oldVal.url).catch(() => {});
    }

    writeMetaMap(STREAM_META_KEY, streamMeta);
  } catch {
    // Silent background cache failure (playback continues cleanly)
  } finally {
    activeStreamCacheJobs.delete(url);
  }
}

export async function getAudioStorageStats(): Promise<AudioStorageStats> {
  const supported = hasAudioCacheSupport();
  if (!supported) {
    return {
      offlineCount: 0,
      offlineBytes: 0,
      streamCacheCount: 0,
      streamCacheBytes: 0,
      supported: false,
    };
  }

  try {
    const offlineCache = await window.caches.open(OFFLINE_AUDIO_CACHE_NAME);
    const offlineKeys = await offlineCache.keys();
    const offlineUrls = new Set(offlineKeys.map((req) => req.url));
    const offlineMeta = readMetaMap(OFFLINE_META_KEY);

    let offlineBytes = 0;
    for (const req of offlineKeys) {
      const metaEntry = Object.values(offlineMeta).find((m) => m.url === req.url);
      if (metaEntry && metaEntry.sizeBytes > 0) {
        offlineBytes += metaEntry.sizeBytes;
      } else {
        const res = await offlineCache.match(req);
        const len = Number(res?.headers.get('content-length') || '0');
        if (Number.isFinite(len) && len > 0) offlineBytes += len;
      }
    }
    for (const [k, v] of Object.entries(offlineMeta)) {
      if (!offlineUrls.has(v.url)) delete offlineMeta[k];
    }
    writeMetaMap(OFFLINE_META_KEY, offlineMeta);

    const streamCache = await window.caches.open(STREAM_AUDIO_CACHE_NAME);
    const streamKeys = await streamCache.keys();
    const streamMeta = readMetaMap(STREAM_META_KEY);
    let streamCacheBytes = 0;
    for (const req of streamKeys) {
      const metaEntry = Object.values(streamMeta).find((m) => m.url === req.url);
      if (metaEntry && metaEntry.sizeBytes > 0) {
        streamCacheBytes += metaEntry.sizeBytes;
      } else {
        const res = await streamCache.match(req);
        const len = Number(res?.headers.get('content-length') || '0');
        if (Number.isFinite(len) && len > 0) streamCacheBytes += len;
      }
    }

    return {
      offlineCount: offlineKeys.length,
      offlineBytes,
      streamCacheCount: streamKeys.length,
      streamCacheBytes,
      supported: true,
    };
  } catch {
    return {
      offlineCount: 0,
      offlineBytes: 0,
      streamCacheCount: 0,
      streamCacheBytes: 0,
      supported: true,
    };
  }
}

export async function clearAudioStreamCache(): Promise<void> {
  if (typeof window !== 'undefined') {
    try {
      window.localStorage.removeItem(STREAM_META_KEY);
    } catch {
      // Ignore
    }
  }
  if (hasAudioCacheSupport()) {
    await window.caches.delete(STREAM_AUDIO_CACHE_NAME).catch(() => {});
  }
}

export async function clearAllAudioStorage(): Promise<void> {
  if (typeof window !== 'undefined') {
    try {
      window.localStorage.removeItem(OFFLINE_META_KEY);
      window.localStorage.removeItem(STREAM_META_KEY);
    } catch {
      // Ignore
    }
  }
  if (hasAudioCacheSupport()) {
    await Promise.all([
      window.caches.delete(OFFLINE_AUDIO_CACHE_NAME).catch(() => {}),
      window.caches.delete(STREAM_AUDIO_CACHE_NAME).catch(() => {}),
    ]);
  }
}
