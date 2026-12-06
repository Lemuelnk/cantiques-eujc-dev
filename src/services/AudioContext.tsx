import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useRef,
  useState,
} from 'react';
import {canonicalLanguageLabel} from '../core/text';
import type {AudioTrack} from '../core/types';
import {
  type AudioStorageStats,
  cacheStreamTrackInBackground,
  clearAllAudioStorage,
  clearAudioStreamCache,
  downloadAudioTrackOffline,
  getAudioStorageStats,
  getAudioTrackKey,
  isPlayableAudioTrack,
  listOfflineTrackIds,
  removeOfflineAudioTrack,
  resolvePlayableAudioSource,
} from './audioService';

export interface AudioTrackContextInfo {
  hymnId: string;
  hymnTitle: string;
  hymnNumber?: string | null;
  categoryId: string;
  routeKey: string;
  versionId: string;
  languageCode?: string | null;
  languageLabel?: string | null;
}

export type AudioPlaybackSpeed = 0.85 | 1 | 1.25;

interface AudioContextValue {
  currentTrack: AudioTrack | null;
  trackContext: AudioTrackContextInfo | null;
  playlist: AudioTrack[];
  isPlaying: boolean;
  isBuffering: boolean;
  positionSec: number;
  durationSec: number;
  playbackSpeed: AudioPlaybackSpeed;
  errorMessage: string | null;
  offlineTrackIds: Set<string>;
  downloadingProgress: Record<string, number>;
  storageStats: AudioStorageStats;
  playTrack: (
    track: AudioTrack,
    queue: AudioTrack[],
    ctx: AudioTrackContextInfo,
  ) => Promise<void>;
  togglePlayPause: () => Promise<void>;
  seekTo: (seconds: number) => void;
  skipToNext: () => Promise<void>;
  skipToPrevious: () => Promise<void>;
  cyclePlaybackSpeed: () => void;
  stopPlayback: () => void;
  syncOfflineStateForTracks: (tracks: AudioTrack[]) => Promise<void>;
  downloadTrackOffline: (track: AudioTrack) => Promise<boolean>;
  removeOfflineTrack: (track: AudioTrack) => Promise<void>;
  refreshStorageStats: () => Promise<void>;
  clearStreamCache: () => Promise<void>;
  clearAllAudio: () => Promise<void>;
}

const AudioContext = createContext<AudioContextValue | null>(null);

export function AudioProvider({children}: {children: React.ReactNode}) {
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const objectUrlRevokeRef = useRef<(() => void) | null>(null);
  const loadNonceRef = useRef<number>(0);

  const [currentTrack, setCurrentTrack] = useState<AudioTrack | null>(null);
  const [trackContext, setTrackContext] = useState<AudioTrackContextInfo | null>(null);
  const [playlist, setPlaylist] = useState<AudioTrack[]>([]);
  const [isPlaying, setIsPlaying] = useState<boolean>(false);
  const [isBuffering, setIsBuffering] = useState<boolean>(false);
  const [positionSec, setPositionSec] = useState<number>(0);
  const [durationSec, setDurationSec] = useState<number>(0);
  const [playbackSpeed, setPlaybackSpeed] = useState<AudioPlaybackSpeed>(1);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [offlineTrackIds, setOfflineTrackIds] = useState<Set<string>>(() => new Set());
  const [downloadingProgress, setDownloadingProgress] = useState<Record<string, number>>({});
  const [storageStats, setStorageStats] = useState<AudioStorageStats>({
    offlineCount: 0,
    offlineBytes: 0,
    streamCacheCount: 0,
    streamCacheBytes: 0,
    supported: typeof window !== 'undefined' && 'caches' in window,
  });

  const currentTrackRef = useRef<AudioTrack | null>(null);
  const trackContextRef = useRef<AudioTrackContextInfo | null>(null);
  const playlistRef = useRef<AudioTrack[]>([]);
  const playbackSpeedRef = useRef<AudioPlaybackSpeed>(1);
  currentTrackRef.current = currentTrack;
  trackContextRef.current = trackContext;
  playlistRef.current = playlist;
  playbackSpeedRef.current = playbackSpeed;

  const revokeCurrentObjectUrl = useCallback(() => {
    if (objectUrlRevokeRef.current) {
      try {
        objectUrlRevokeRef.current();
      } catch {
        // Ignore cleanup errors
      }
      objectUrlRevokeRef.current = null;
    }
  }, []);

  const refreshStorageStats = useCallback(async () => {
    const nextStats = await getAudioStorageStats();
    setStorageStats(nextStats);
  }, []);

  useEffect(() => {
    void refreshStorageStats();
    return () => {
      revokeCurrentObjectUrl();
    };
  }, [refreshStorageStats, revokeCurrentObjectUrl]);

  const loadAndPlayInternal = useCallback(
    async (track: AudioTrack, queue: AudioTrack[], ctx: AudioTrackContextInfo) => {
      const audio = audioRef.current;
      if (!audio) return;

      const nonce = ++loadNonceRef.current;
      revokeCurrentObjectUrl();

      setCurrentTrack(track);
      setTrackContext(ctx);
      setPlaylist(queue);
      setPositionSec(0);
      setDurationSec(track.duration_sec && track.duration_sec > 0 ? track.duration_sec : 0);
      setErrorMessage(null);
      setIsBuffering(true);

      const resolved = await resolvePlayableAudioSource(track);
      if (loadNonceRef.current !== nonce) {
        resolved.revoke?.();
        return;
      }

      if (resolved.revoke) {
        objectUrlRevokeRef.current = resolved.revoke;
      }

      audio.pause();
      audio.src = resolved.src;
      audio.playbackRate = playbackSpeedRef.current;
      audio.load();

      try {
        await audio.play();
        if (!resolved.fromCache) {
          void cacheStreamTrackInBackground(track).then(() => {
            void refreshStorageStats();
          });
        }
      } catch (err) {
        if (loadNonceRef.current !== nonce) return;
        const msg = err instanceof Error ? err.message : 'Lecture impossible';
        // Ignore AbortError from rapid track switches
        if (!/abort/i.test(msg)) {
          setIsPlaying(false);
          setIsBuffering(false);
          setErrorMessage(msg);
        }
      }
    },
    [refreshStorageStats, revokeCurrentObjectUrl],
  );

  const playTrack = useCallback(
    async (track: AudioTrack, queue: AudioTrack[], ctx: AudioTrackContextInfo) => {
      const playableQueue = queue.filter(isPlayableAudioTrack);
      if (playableQueue.length === 0) return;

      const targetKey = getAudioTrackKey(track);
      const selected =
        playableQueue.find((t) => getAudioTrackKey(t) === targetKey) || playableQueue[0];

      await loadAndPlayInternal(selected, playableQueue, ctx);
    },
    [loadAndPlayInternal],
  );

  const togglePlayPause = useCallback(async () => {
    const audio = audioRef.current;
    if (!audio || !currentTrackRef.current) return;

    if (!audio.paused) {
      audio.pause();
      return;
    }

    setErrorMessage(null);
    if (audio.ended) {
      audio.currentTime = 0;
    }
    try {
      await audio.play();
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Lecture impossible';
      setIsPlaying(false);
      setIsBuffering(false);
      setErrorMessage(msg);
    }
  }, []);

  const seekTo = useCallback((seconds: number) => {
    const audio = audioRef.current;
    if (!audio || !Number.isFinite(seconds)) return;
    const clamped = Math.max(0, Math.min(seconds, audio.duration || seconds));
    audio.currentTime = clamped;
    setPositionSec(clamped);
  }, []);

  const skipToNext = useCallback(async () => {
    const cur = currentTrackRef.current;
    const ctx = trackContextRef.current;
    const queue = playlistRef.current;
    if (!cur || !ctx || queue.length <= 1) return;
    const curKey = getAudioTrackKey(cur);
    const idx = queue.findIndex((t) => getAudioTrackKey(t) === curKey);
    if (idx >= 0 && idx < queue.length - 1) {
      await loadAndPlayInternal(queue[idx + 1], queue, ctx);
    }
  }, [loadAndPlayInternal]);

  const skipToPrevious = useCallback(async () => {
    const audio = audioRef.current;
    const cur = currentTrackRef.current;
    const ctx = trackContextRef.current;
    const queue = playlistRef.current;
    if (!audio || !cur || !ctx) return;

    const curKey = getAudioTrackKey(cur);
    const idx = queue.findIndex((t) => getAudioTrackKey(t) === curKey);
    if (audio.currentTime > 3 || idx <= 0) {
      audio.currentTime = 0;
      setPositionSec(0);
      return;
    }
    await loadAndPlayInternal(queue[idx - 1], queue, ctx);
  }, [loadAndPlayInternal]);

  const cyclePlaybackSpeed = useCallback(() => {
    const next: AudioPlaybackSpeed =
      playbackSpeedRef.current < 0.95 ? 1 : playbackSpeedRef.current < 1.15 ? 1.25 : 0.85;
    setPlaybackSpeed(next);
    if (audioRef.current) {
      audioRef.current.playbackRate = next;
    }
  }, []);

  const stopPlayback = useCallback(() => {
    loadNonceRef.current++;
    const audio = audioRef.current;
    if (audio) {
      audio.pause();
      audio.removeAttribute('src');
      audio.load();
    }
    revokeCurrentObjectUrl();
    setCurrentTrack(null);
    setTrackContext(null);
    setPlaylist([]);
    setIsPlaying(false);
    setIsBuffering(false);
    setPositionSec(0);
    setDurationSec(0);
    setErrorMessage(null);
  }, [revokeCurrentObjectUrl]);

  const syncOfflineStateForTracks = useCallback(async (tracks: AudioTrack[]) => {
    const found = await listOfflineTrackIds(tracks);
    if (found.size === 0 && tracks.length === 0) return;
    setOfflineTrackIds((prev) => {
      const next = new Set(prev);
      for (const track of tracks) {
        const key = getAudioTrackKey(track);
        if (found.has(key)) next.add(key);
        else next.delete(key);
      }
      return next;
    });
  }, []);

  const downloadTrackOffline = useCallback(
    async (track: AudioTrack): Promise<boolean> => {
      const key = getAudioTrackKey(track);
      if (!key) return false;

      setDownloadingProgress((prev) => ({...prev, [key]: 0}));
      try {
        await downloadAudioTrackOffline(track, (fraction) => {
          setDownloadingProgress((prev) => ({...prev, [key]: fraction}));
        });
        setOfflineTrackIds((prev) => {
          const next = new Set(prev);
          next.add(key);
          return next;
        });
        await refreshStorageStats();
        return true;
      } catch {
        return false;
      } finally {
        setDownloadingProgress((prev) => {
          const next = {...prev};
          delete next[key];
          return next;
        });
      }
    },
    [refreshStorageStats],
  );

  const removeOfflineTrack = useCallback(
    async (track: AudioTrack) => {
      const key = getAudioTrackKey(track);
      await removeOfflineAudioTrack(track);
      setOfflineTrackIds((prev) => {
        const next = new Set(prev);
        next.delete(key);
        return next;
      });
      await refreshStorageStats();
    },
    [refreshStorageStats],
  );

  const clearStreamCacheAction = useCallback(async () => {
    await clearAudioStreamCache();
    await refreshStorageStats();
  }, [refreshStorageStats]);

  const clearAllAudioAction = useCallback(async () => {
    await clearAllAudioStorage();
    setOfflineTrackIds(new Set());
    await refreshStorageStats();
  }, [refreshStorageStats]);

  // Attach native <audio> element event listeners
  useEffect(() => {
    const audio = audioRef.current;
    if (!audio) return;

    const onPlay = () => {
      setIsPlaying(true);
      setIsBuffering(false);
    };
    const onPlaying = () => {
      setIsPlaying(true);
      setIsBuffering(false);
    };
    const onPause = () => {
      setIsPlaying(false);
    };
    const onWaiting = () => {
      setIsBuffering(true);
    };
    const onCanPlay = () => {
      setIsBuffering(false);
    };
    const onTimeUpdate = () => {
      setPositionSec(audio.currentTime || 0);
      if (Number.isFinite(audio.duration) && audio.duration > 0) {
        setDurationSec(audio.duration);
      }
    };
    const onLoadedMetadata = () => {
      if (Number.isFinite(audio.duration) && audio.duration > 0) {
        setDurationSec(audio.duration);
      }
    };
    const onEnded = () => {
      const cur = currentTrackRef.current;
      const queue = playlistRef.current;
      const curKey = cur ? getAudioTrackKey(cur) : '';
      const idx = queue.findIndex((t) => getAudioTrackKey(t) === curKey);
      if (idx >= 0 && idx < queue.length - 1) {
        void skipToNext();
      } else {
        setIsPlaying(false);
        setIsBuffering(false);
      }
    };
    const onError = () => {
      if (!currentTrackRef.current) return;
      setIsPlaying(false);
      setIsBuffering(false);
      setErrorMessage('audio_playback_error');
    };

    audio.addEventListener('play', onPlay);
    audio.addEventListener('playing', onPlaying);
    audio.addEventListener('pause', onPause);
    audio.addEventListener('waiting', onWaiting);
    audio.addEventListener('canplay', onCanPlay);
    audio.addEventListener('timeupdate', onTimeUpdate);
    audio.addEventListener('loadedmetadata', onLoadedMetadata);
    audio.addEventListener('ended', onEnded);
    audio.addEventListener('error', onError);

    return () => {
      audio.removeEventListener('play', onPlay);
      audio.removeEventListener('playing', onPlaying);
      audio.removeEventListener('pause', onPause);
      audio.removeEventListener('waiting', onWaiting);
      audio.removeEventListener('canplay', onCanPlay);
      audio.removeEventListener('timeupdate', onTimeUpdate);
      audio.removeEventListener('loadedmetadata', onLoadedMetadata);
      audio.removeEventListener('ended', onEnded);
      audio.removeEventListener('error', onError);
    };
  }, [skipToNext]);

  // Synchronize OS lock-screen / media controls via Media Session API
  useEffect(() => {
    if (typeof navigator === 'undefined' || !('mediaSession' in navigator)) return;
    const ms = navigator.mediaSession;

    if (!currentTrack || !trackContext) {
      ms.metadata = null;
      ms.playbackState = 'none';
      return;
    }

    const langLabel = canonicalLanguageLabel(
      currentTrack.language_code || trackContext.languageCode,
      trackContext.languageLabel || undefined,
    );
    const title = currentTrack.title?.trim() || trackContext.hymnTitle;
    const artist = [trackContext.hymnTitle, langLabel].filter(Boolean).join(' · ');

    if (typeof MediaMetadata !== 'undefined') {
      ms.metadata = new MediaMetadata({
        title,
        artist,
        album: 'Cantiques EUJC',
        artwork: [
          {src: '/pwa-192x192.png', sizes: '192x192', type: 'image/png'},
          {src: '/pwa-512x512.png', sizes: '512x512', type: 'image/png'},
        ],
      });
    }

    ms.playbackState = isPlaying ? 'playing' : 'paused';

    const setAction = (
      action: MediaSessionAction,
      handler: MediaSessionActionHandler | null,
    ) => {
      try {
        ms.setActionHandler(action, handler);
      } catch {
        // Some browsers do not support every action handler
      }
    };

    setAction('play', () => void togglePlayPause());
    setAction('pause', () => void togglePlayPause());
    setAction('stop', () => stopPlayback());
    setAction('previoustrack', () => void skipToPrevious());
    setAction('nexttrack', playlist.length > 1 ? () => void skipToNext() : null);
    setAction('seekto', (details) => {
      if (typeof details.seekTime === 'number') {
        seekTo(details.seekTime);
      }
    });
    setAction('seekbackward', (details) => {
      const offset = details.seekOffset ?? 10;
      seekTo(Math.max(0, (audioRef.current?.currentTime || 0) - offset));
    });
    setAction('seekforward', (details) => {
      const offset = details.seekOffset ?? 10;
      seekTo((audioRef.current?.currentTime || 0) + offset);
    });
  }, [
    currentTrack,
    trackContext,
    isPlaying,
    playlist.length,
    togglePlayPause,
    stopPlayback,
    skipToPrevious,
    skipToNext,
    seekTo,
  ]);

  useEffect(() => {
    if (
      typeof navigator === 'undefined' ||
      !('mediaSession' in navigator) ||
      typeof navigator.mediaSession.setPositionState !== 'function'
    ) {
      return;
    }
    if (!currentTrack || durationSec <= 0 || !Number.isFinite(durationSec)) return;
    try {
      navigator.mediaSession.setPositionState({
        duration: durationSec,
        playbackRate: playbackSpeed,
        position: Math.min(Math.max(0, positionSec), durationSec),
      });
    } catch {
      // Ignore position state errors during buffering
    }
  }, [currentTrack, durationSec, positionSec, playbackSpeed]);

  const value: AudioContextValue = {
    currentTrack,
    trackContext,
    playlist,
    isPlaying,
    isBuffering,
    positionSec,
    durationSec,
    playbackSpeed,
    errorMessage,
    offlineTrackIds,
    downloadingProgress,
    storageStats,
    playTrack,
    togglePlayPause,
    seekTo,
    skipToNext,
    skipToPrevious,
    cyclePlaybackSpeed,
    stopPlayback,
    syncOfflineStateForTracks,
    downloadTrackOffline,
    removeOfflineTrack,
    refreshStorageStats,
    clearStreamCache: clearStreamCacheAction,
    clearAllAudio: clearAllAudioAction,
  };

  return (
    <AudioContext.Provider value={value}>
      {children}
      <audio ref={audioRef} preload="metadata" className="hidden" aria-hidden="true" />
    </AudioContext.Provider>
  );
}

export function useAudio(): AudioContextValue {
  const ctx = useContext(AudioContext);
  if (!ctx) {
    throw new Error('useAudio must be used inside AudioProvider');
  }
  return ctx;
}
