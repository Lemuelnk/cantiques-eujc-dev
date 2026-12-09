import {
  CheckCircle2,
  ExternalLink,
  GitPullRequest,
  Link as LinkIcon,
  Music,
  Search,
  Trash2,
  Upload,
  X,
} from 'lucide-react';
import React, {useEffect, useId, useMemo, useState} from 'react';
import {filterSearchItems, resolveSearchMatchVersion} from '../core/search';
import {canonicalLanguageLabel} from '../core/text';
import type {
  AudioTrack,
  AudioVariant,
  CanonicalCorpus,
  Hymn,
  SearchIndexItem,
} from '../core/types';
import {useApp} from '../services/AppContext';
import {
  AdminApiError,
  applyDirectAdminPatch,
  isSafeHttpsUrl,
  promoteAdminPendingAudio,
  uploadAdminAudioFile,
  type AdminApplyResponse,
} from '../services/adminReportService';
import {isAllowedAudioUrl} from '../services/audioService';
import {loadCorpusByCategory} from '../services/catalogService';

export interface AdminAudioInitialTarget {
  categoryId?: string | null;
  hymnId?: string | null;
  versionId?: string | null;
  reportId?: string | null;
  externalUrl?: string | null;
  pendingAudioR2Key?: string | null;
  title?: string | null;
  variant?: AudioVariant | null;
  durationSec?: number | null;
  attribution?: string | null;
  mimeType?: string | null;
  sizeBytes?: number | null;
}

const VARIANT_OPTIONS: Array<{value: AudioVariant; label: string}> = [
  {value: 'vocal', label: 'Chanté (vocal)'},
  {value: 'instrumental', label: 'Instrumental'},
  {value: 'choir', label: 'Chorale'},
  {value: 'accompaniment', label: 'Accompagnement'},
  {value: 'other', label: 'Autre'},
];

const HYMN_LEVEL_TARGET = '__hymn__';

function formatBytes(bytes?: number): string {
  if (!bytes || bytes <= 0) return '—';
  if (bytes < 1024 * 1024) {
    return `${Math.max(1, Math.round(bytes / 1024))} Ko`;
  }
  return `${(bytes / (1024 * 1024)).toFixed(1)} Mo`;
}

function formatDuration(sec?: number): string {
  if (!sec || sec <= 0) return '—';
  const m = Math.floor(sec / 60);
  const s = Math.floor(sec % 60);
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
}

export function AdminAudioPanel({
  token,
  initialTarget,
  onUnauthorized,
  onSuccess,
}: {
  token: string;
  initialTarget?: AdminAudioInitialTarget | null;
  onUnauthorized: (msg: string) => void;
  onSuccess: () => void;
}) {
  const {searchItems, ensureSearchIndexLoaded, showToast} = useApp();
  const baseId = useId();

  const [searchQuery, setSearchQuery] = useState('');
  const [selectedItem, setSelectedItem] = useState<SearchIndexItem | null>(null);
  const [corpus, setCorpus] = useState<CanonicalCorpus | null>(null);
  const [loadingCorpus, setLoadingCorpus] = useState(false);

  const [targetScope, setTargetScope] = useState<string>('');
  const [sourceMode, setSourceMode] = useState<'r2_file' | 'pending_r2' | 'external_url'>('r2_file');
  const [pendingR2Key, setPendingR2Key] = useState<string>('');
  const [pendingMimeType, setPendingMimeType] = useState<string | undefined>(undefined);
  const [pendingSizeBytes, setPendingSizeBytes] = useState<number | undefined>(undefined);
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [localPreviewUrl, setLocalPreviewUrl] = useState<string | null>(null);
  const [externalUrl, setExternalUrl] = useState('');
  const [trackTitle, setTrackTitle] = useState('');
  const [variant, setVariant] = useState<AudioVariant>('vocal');
  const [durationSec, setDurationSec] = useState<string>('');
  const [attribution, setAttribution] = useState('');
  const [license, setLicense] = useState('Usage cultuel EUJC');
  const [rightsVerified, setRightsVerified] = useState(true);
  const [reviewNote, setReviewNote] = useState('');

  const [uploading, setUploading] = useState(false);
  const [removingTrackId, setRemovingTrackId] = useState<string | null>(null);
  const [confirmRemoveId, setConfirmRemoveId] = useState<string | null>(null);
  const [result, setResult] = useState<AdminApplyResponse | null>(null);
  const [uploadedAudioUrl, setUploadedAudioUrl] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    ensureSearchIndexLoaded().catch(() => {
      // Handled gracefully
    });
  }, [ensureSearchIndexLoaded]);

  useEffect(() => {
    if (!initialTarget) return;
    if (initialTarget.pendingAudioR2Key) {
      setSourceMode('pending_r2');
      setPendingR2Key(initialTarget.pendingAudioR2Key.trim());
      setExternalUrl(
        initialTarget.externalUrl && isSafeHttpsUrl(initialTarget.externalUrl)
          ? initialTarget.externalUrl.trim()
          : '',
      );
      setPendingMimeType(initialTarget.mimeType || undefined);
      setPendingSizeBytes(initialTarget.sizeBytes || undefined);
    } else if (initialTarget.externalUrl && isSafeHttpsUrl(initialTarget.externalUrl)) {
      setSourceMode('external_url');
      setPendingR2Key('');
      setExternalUrl(initialTarget.externalUrl.trim());
    } else {
      setPendingR2Key('');
    }
    if (initialTarget.title) setTrackTitle(initialTarget.title);
    if (initialTarget.variant) setVariant(initialTarget.variant);
    if (initialTarget.durationSec && initialTarget.durationSec > 0) {
      setDurationSec(String(Math.round(initialTarget.durationSec)));
    }
    if (initialTarget.attribution) setAttribution(initialTarget.attribution);
  }, [initialTarget]);

  useEffect(() => {
    if (!initialTarget?.hymnId || searchItems.length === 0) return;
    const match = searchItems.find((item) => item.id === initialTarget.hymnId);
    if (match) {
      setSelectedItem(match);
    }
  }, [initialTarget, searchItems]);

  useEffect(() => {
    if (!selectedItem) {
      setCorpus(null);
      return;
    }
    setLoadingCorpus(true);
    loadCorpusByCategory(selectedItem.primaryCategory)
      .then((data) => setCorpus(data))
      .catch(() => setCorpus(null))
      .finally(() => setLoadingCorpus(false));
  }, [selectedItem]);

  useEffect(() => {
    return () => {
      if (localPreviewUrl) {
        URL.revokeObjectURL(localPreviewUrl);
      }
    };
  }, [localPreviewUrl]);

  const hymn: Hymn | null = useMemo(() => {
    if (!corpus || !selectedItem) return null;
    return corpus.hymns.find((h) => h.id === selectedItem.id) || null;
  }, [corpus, selectedItem]);

  useEffect(() => {
    if (!hymn) {
      setTargetScope('');
      return;
    }
    if (
      initialTarget?.hymnId === hymn.id &&
      initialTarget.versionId &&
      hymn.versions.some((v) => v.id === initialTarget.versionId)
    ) {
      setTargetScope(initialTarget.versionId);
    } else {
      setTargetScope(hymn.versions[0]?.id || HYMN_LEVEL_TARGET);
    }
  }, [hymn, initialTarget]);

  const activeVersion = useMemo(() => {
    if (!hymn || targetScope === HYMN_LEVEL_TARGET) return null;
    return hymn.versions.find((v) => v.id === targetScope) || hymn.versions[0] || null;
  }, [hymn, targetScope]);

  const existingTracks = useMemo(() => {
    if (!hymn) return [];
    const list: Array<{track: AudioTrack; ownerLabel: string; versionId?: string}> = [];
    for (const t of hymn.audio || []) {
      list.push({track: t, ownerLabel: 'Cantique (toutes versions)'});
    }
    for (const v of hymn.versions) {
      const lang = canonicalLanguageLabel(v.language?.code, v.language?.label);
      for (const t of v.audio || []) {
        list.push({track: t, ownerLabel: `Version ${lang}`, versionId: v.id});
      }
    }
    return list;
  }, [hymn]);

  const searchSuggestions = useMemo(() => {
    const q = searchQuery.trim();
    if (!q) return [];
    return filterSearchItems(searchItems, {query: q, mode: 'all'}).slice(0, 12);
  }, [searchItems, searchQuery]);

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0] || null;
    setErrorMsg(null);
    setResult(null);
    if (localPreviewUrl) {
      URL.revokeObjectURL(localPreviewUrl);
      setLocalPreviewUrl(null);
    }
    setSelectedFile(file);
    if (!file) return;

    const previewUrl = URL.createObjectURL(file);
    setLocalPreviewUrl(previewUrl);

    if (!trackTitle.trim()) {
      const cleanName = file.name.replace(/\.[^/.]+$/, '').replace(/[_-]+/g, ' ').trim();
      if (cleanName) setTrackTitle(cleanName);
    }

    const probe = document.createElement('audio');
    probe.preload = 'metadata';
    probe.src = previewUrl;
    probe.onloadedmetadata = () => {
      if (Number.isFinite(probe.duration) && probe.duration > 0) {
        setDurationSec(String(Math.round(probe.duration)));
      }
    };
  };

  const canSubmit = useMemo(() => {
    if (uploading || !hymn || !selectedItem) return false;
    if (sourceMode === 'r2_file') {
      return Boolean(selectedFile);
    }
    if (sourceMode === 'pending_r2') {
      return Boolean(pendingR2Key);
    }
    return isSafeHttpsUrl(externalUrl);
  }, [uploading, hymn, selectedItem, sourceMode, selectedFile, pendingR2Key, externalUrl]);

  const handleAddTrack = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!canSubmit || !hymn || !selectedItem) return;

    setUploading(true);
    setErrorMsg(null);
    setResult(null);
    setUploadedAudioUrl(null);

    try {
      const versionIdForPath = activeVersion?.id || 'global';
      const langCode = activeVersion?.language?.code || undefined;
      const parsedDuration = Number(durationSec);
      const cleanDuration =
        Number.isFinite(parsedDuration) && parsedDuration > 0 ? Math.round(parsedDuration) : undefined;

      let finalUrl = externalUrl.trim();
      let r2Key: string | undefined;
      let mimeType: string | undefined = pendingMimeType;
      let sizeBytes: number | undefined = pendingSizeBytes;
      let trackId = `aud-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 6)}`;

      if (sourceMode === 'r2_file' && selectedFile) {
        const up = await uploadAdminAudioFile(token, selectedFile, {
          categoryId: selectedItem.primaryCategory,
          hymnId: hymn.id,
          versionId: versionIdForPath,
          languageCode: langCode,
          trackId,
        });
        finalUrl = up.url;
        r2Key = up.r2Key;
        mimeType = up.mimeType || selectedFile.type || undefined;
        sizeBytes = up.sizeBytes || selectedFile.size;
        trackId = up.trackId || trackId;
        setUploadedAudioUrl(finalUrl);
      } else if (sourceMode === 'pending_r2' && pendingR2Key) {
        const promoted = await promoteAdminPendingAudio(token, {
          pendingR2Key,
          reportId: initialTarget?.reportId || undefined,
          categoryId: selectedItem.primaryCategory,
          hymnId: hymn.id,
          versionId: versionIdForPath,
          languageCode: langCode,
          trackId,
        });
        finalUrl = promoted.url;
        r2Key = promoted.r2Key;
        mimeType = promoted.mimeType || pendingMimeType;
        sizeBytes = promoted.sizeBytes || pendingSizeBytes;
        trackId = promoted.trackId || trackId;
        setUploadedAudioUrl(finalUrl);
      }

      const audioTrack: AudioTrack = {
        id: trackId,
        title: trackTitle.trim() || undefined,
        url: finalUrl,
        source_type: 'hosted_audio',
        ...(langCode ? {language_code: langCode} : {}),
        ...(cleanDuration ? {duration_sec: cleanDuration} : {}),
        ...(attribution.trim() ? {attribution: attribution.trim()} : {}),
        variant,
        ...(mimeType ? {mime_type: mimeType} : {}),
        ...(sizeBytes ? {size_bytes: sizeBytes} : {}),
        ...(license.trim() ? {license: license.trim()} : {}),
        rights_verified: rightsVerified,
        uploaded_at: new Date().toISOString(),
        ...(r2Key ? {r2_key: r2Key} : {}),
      };

      const res = await applyDirectAdminPatch(token, {
        type: 'audio_add_track',
        scope: 'cantique',
        categoryId: selectedItem.primaryCategory,
        cantiqueId: hymn.id,
        cantiqueTitle: activeVersion?.title || hymn.title,
        cantiqueNumber:
          activeVersion?.source?.number != null ? String(activeVersion.source.number) : undefined,
        languageCode: langCode,
        versionId: activeVersion ? activeVersion.id : undefined,
        audioTrack,
        reviewNote: reviewNote.trim() || `Ajout audio (${variant}) : ${audioTrack.title || trackId}`,
        ...(initialTarget?.reportId ? {sourceReportId: initialTarget.reportId} : {}),
      });

      setResult(res);
      setSelectedFile(null);
      setPendingR2Key('');
      setPendingMimeType(undefined);
      setPendingSizeBytes(undefined);
      if (localPreviewUrl) {
        URL.revokeObjectURL(localPreviewUrl);
        setLocalPreviewUrl(null);
      }
      setExternalUrl('');
      setTrackTitle('');
      setDurationSec('');
      showToast('Audio associé et PR créée sur GitHub !', 'success');
      onSuccess();
    } catch (err) {
      if (err instanceof AdminApiError && err.status === 401) {
        onUnauthorized('Jeton Admin expiré ou invalide.');
        return;
      }
      const msg = err instanceof Error ? err.message : 'Erreur lors de l’envoi audio.';
      setErrorMsg(msg);
      showToast(msg, 'error');
    } finally {
      setUploading(false);
    }
  };

  const handleRemoveTrack = async (trackId: string, versionId?: string) => {
    if (!hymn || !selectedItem) return;
    setRemovingTrackId(trackId);
    setErrorMsg(null);
    setResult(null);
    try {
      const res = await applyDirectAdminPatch(token, {
        type: 'audio_remove_track',
        scope: 'cantique',
        categoryId: selectedItem.primaryCategory,
        cantiqueId: hymn.id,
        cantiqueTitle: hymn.title,
        ...(versionId ? {versionId} : {}),
        trackId,
        reviewNote: reviewNote.trim() || `Suppression piste audio ${trackId}`,
      });
      setResult(res);
      setConfirmRemoveId(null);
      showToast('PR de suppression audio créée sur GitHub.', 'success');
      onSuccess();
    } catch (err) {
      if (err instanceof AdminApiError && err.status === 401) {
        onUnauthorized('Jeton Admin expiré ou invalide.');
        return;
      }
      const msg = err instanceof Error ? err.message : 'Suppression impossible.';
      setErrorMsg(msg);
      showToast(msg, 'error');
    } finally {
      setRemovingTrackId(null);
    }
  };

  return (
    <div className="space-y-5">
      {result && (
        <div className="rounded-2xl border border-emerald-500/35 bg-emerald-500/10 p-4 space-y-2">
          <div className="flex items-center gap-2 text-sm font-semibold text-emerald-700 dark:text-emerald-300">
            <CheckCircle2 className="h-4 w-4 shrink-0" />
            <span>Pull Request audio créée sur GitHub</span>
          </div>
          {result.change_description && (
            <p className="text-xs text-[var(--text-secondary)]">{result.change_description}</p>
          )}
          {uploadedAudioUrl && (
            <p className="break-all text-[11px] text-[var(--text-secondary)]">
              R2 URL : <code>{uploadedAudioUrl}</code>
            </p>
          )}
          <div className="flex flex-wrap items-center gap-3 text-xs">
            {result.pr_url && isSafeHttpsUrl(result.pr_url) && (
              <a
                href={result.pr_url}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1.5 rounded-lg bg-[var(--accent-primary)] px-3 py-1.5 font-semibold text-[var(--text-inverse)]"
              >
                <GitPullRequest className="h-3.5 w-3.5" />
                <span>Voir PR #{result.pr_number}</span>
                <ExternalLink className="h-3 w-3" />
              </a>
            )}
            {result.file_path && (
              <code className="rounded bg-[var(--bg-page)] px-2 py-1 text-[11px] text-[var(--text-secondary)]">
                {result.file_path}
              </code>
            )}
          </div>
        </div>
      )}

      {errorMsg && (
        <div className="rounded-xl border border-red-500/35 bg-red-500/10 px-4 py-3 text-xs font-medium text-red-700 dark:text-red-300">
          {errorMsg}
        </div>
      )}

      {/* Step 1: Select Hymn */}
      <div className="rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-5 space-y-4">
        <div className="flex items-center gap-2">
          <Music className="h-4 w-4 text-[var(--accent-primary)]" />
          <h2 className="text-sm font-bold text-[var(--text-primary)]">
            1. Sélectionner le cantique cible
          </h2>
        </div>

        {selectedItem ? (
          <div className="flex items-center justify-between gap-2 rounded-xl border border-[var(--accent-primary)]/40 bg-[var(--accent-primary-soft)] px-3 py-2.5 text-sm">
            <div className="min-w-0">
              <p className="truncate font-semibold text-[var(--text-primary)]">
                {selectedItem.number ? `N° ${selectedItem.number} · ` : ''}
                {selectedItem.title}
              </p>
              <p className="text-xs text-[var(--text-secondary)]">
                {selectedItem.primaryCategory} · {selectedItem.id}
              </p>
            </div>
            <button
              type="button"
              onClick={() => {
                setSelectedItem(null);
                setCorpus(null);
                setSearchQuery('');
              }}
              className="inline-flex h-8 w-8 items-center justify-center rounded-lg hover:bg-[var(--bg-elevated)]"
              aria-label="Changer de cantique"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        ) : (
          <div className="space-y-2">
            <div className="relative">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[var(--text-tertiary)]" />
              <input
                type="search"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Rechercher par numéro, titre ou paroles…"
                aria-label="Rechercher un cantique cible par numéro, titre ou paroles"
                className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] pl-9 pr-3 text-sm text-[var(--text-primary)]"
              />
            </div>
            {searchSuggestions.length > 0 && (
              <div className="max-h-56 divide-y divide-[var(--border-soft)] overflow-y-auto rounded-xl border border-[var(--border-soft)] bg-[var(--bg-page)]">
                {searchSuggestions.map((item) => {
                  const matchedVersion = resolveSearchMatchVersion(item, searchQuery);
                  const displayTitle = matchedVersion?.title || item.title;
                  const displayNumber = matchedVersion?.number || item.number;
                  return (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => setSelectedItem(item)}
                      className="flex w-full items-center justify-between gap-2 px-3 py-2 text-left text-xs hover:bg-[var(--bg-page-alt)]"
                    >
                      <span className="truncate font-semibold text-[var(--text-primary)]">
                        {displayNumber ? `N° ${displayNumber} · ` : ''}
                        {displayTitle}
                        {matchedVersion && matchedVersion.title !== item.title
                          ? ` (${item.title})`
                          : ''}
                      </span>
                      <span className="shrink-0 text-[11px] text-[var(--text-tertiary)]">
                        {item.primaryCategory}
                        {item.hasAudio ? ` · 🎧 ${item.audioCount || 1}` : ''}
                      </span>
                    </button>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {loadingCorpus && (
          <p className="text-xs text-[var(--text-secondary)]">Chargement du corpus canonique…</p>
        )}

        {hymn && (
          <div className="space-y-3 border-t border-[var(--border-soft)] pt-4">
            <p className="block text-xs font-semibold text-[var(--text-secondary)]">
              Version associée
            </p>
            <div className="flex flex-wrap gap-2" role="group" aria-label="Version associée">
              {hymn.versions.map((v) => {
                const active = targetScope === v.id;
                const count = v.audio?.length || 0;
                return (
                  <button
                    key={v.id}
                    type="button"
                    onClick={() => setTargetScope(v.id)}
                    className={`min-h-[36px] rounded-xl border px-3 text-xs font-semibold ${
                      active
                        ? 'border-[var(--accent-primary)] bg-[var(--accent-primary-soft)] text-[var(--accent-primary)]'
                        : 'border-[var(--border-soft)] bg-[var(--bg-page)] text-[var(--text-secondary)]'
                    }`}
                  >
                    {canonicalLanguageLabel(v.language?.code, v.language?.label)}
                    {count > 0 ? ` (${count})` : ''}
                  </button>
                );
              })}
              <button
                type="button"
                onClick={() => setTargetScope(HYMN_LEVEL_TARGET)}
                className={`min-h-[36px] rounded-xl border px-3 text-xs font-semibold ${
                  targetScope === HYMN_LEVEL_TARGET
                    ? 'border-[var(--accent-primary)] bg-[var(--accent-primary-soft)] text-[var(--accent-primary)]'
                    : 'border-[var(--border-soft)] bg-[var(--bg-page)] text-[var(--text-secondary)]'
                }`}
              >
                Commun au cantique (toutes langues)
                {(hymn.audio?.length || 0) > 0 ? ` (${hymn.audio?.length})` : ''}
              </button>
            </div>
          </div>
        )}
      </div>

      {/* Existing Audio Tracks */}
      {hymn && (
        <div className="rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-5 space-y-3">
          <h2 className="text-sm font-bold text-[var(--text-primary)]">
            2. Pistes audio existantes ({existingTracks.length})
          </h2>
          {existingTracks.length === 0 ? (
            <p className="text-xs text-[var(--text-secondary)]">
              Aucune piste audio n’est encore associée à ce cantique.
            </p>
          ) : (
            <div className="space-y-3">
              {existingTracks.map(({track, ownerLabel, versionId}) => (
                <div
                  key={`${versionId || 'hymn'}-${track.id}`}
                  className="rounded-xl border border-[var(--border-soft)] bg-[var(--bg-page)] p-3.5 space-y-2.5"
                >
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div className="space-y-0.5 min-w-0">
                      <p className="text-xs font-bold text-[var(--text-primary)]">
                        {track.title || 'Enregistrement audio'}{' '}
                        <span className="font-mono font-normal text-[var(--text-tertiary)]">
                          ({track.id})
                        </span>
                      </p>
                      <p className="text-[11px] text-[var(--text-secondary)]">
                        {ownerLabel} · {track.variant || 'other'} ·{' '}
                        {formatDuration(track.duration_sec)} · {formatBytes(track.size_bytes)}
                        {track.attribution ? ` · ${track.attribution}` : ''}
                      </p>
                    </div>

                    {confirmRemoveId === track.id ? (
                      <div className="flex items-center gap-1.5">
                        <button
                          type="button"
                          disabled={removingTrackId === track.id}
                          onClick={() => handleRemoveTrack(track.id, versionId)}
                          className="min-h-[32px] rounded-lg bg-red-600 px-2.5 text-[11px] font-semibold text-white"
                        >
                          {removingTrackId === track.id ? 'PR…' : 'Confirmer'}
                        </button>
                        <button
                          type="button"
                          onClick={() => setConfirmRemoveId(null)}
                          className="min-h-[32px] rounded-lg border border-[var(--border-soft)] px-2.5 text-[11px] font-semibold text-[var(--text-secondary)]"
                        >
                          Annuler
                        </button>
                      </div>
                    ) : (
                      <button
                        type="button"
                        onClick={() => setConfirmRemoveId(track.id)}
                        className="inline-flex min-h-[32px] items-center gap-1 rounded-lg border border-red-500/35 bg-red-500/10 px-2.5 text-[11px] font-semibold text-red-700 dark:text-red-300"
                      >
                        <Trash2 className="h-3 w-3" />
                        <span>Retirer (PR)</span>
                      </button>
                    )}
                  </div>

                  {track.source_type !== 'youtube_ref' && track.url && isAllowedAudioUrl(track.url) && (
                    <audio controls preload="metadata" src={track.url} className="w-full h-9" />
                  )}
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* Upload / Add New Track Form */}
      {hymn && selectedItem && (
        <form
          onSubmit={handleAddTrack}
          className="rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-5 space-y-4"
        >
          <h2 className="text-sm font-bold text-[var(--text-primary)]">
            3. Ajouter un enregistrement audio (Cloudflare R2)
          </h2>

          <div className="flex flex-wrap gap-2">
            {pendingR2Key && (
              <button
                type="button"
                onClick={() => setSourceMode('pending_r2')}
                className={`inline-flex min-h-[38px] items-center gap-1.5 rounded-xl border px-3 text-xs font-semibold ${
                  sourceMode === 'pending_r2'
                    ? 'border-[var(--accent-primary)] bg-[var(--accent-primary-soft)] text-[var(--accent-primary)]'
                    : 'border-[var(--border-soft)] bg-[var(--bg-page)] text-[var(--text-secondary)]'
                }`}
              >
                <Music className="h-3.5 w-3.5" />
                <span>Audio du signalement (quarantaine R2)</span>
              </button>
            )}
            <button
              type="button"
              onClick={() => setSourceMode('r2_file')}
              className={`inline-flex min-h-[38px] items-center gap-1.5 rounded-xl border px-3 text-xs font-semibold ${
                sourceMode === 'r2_file'
                  ? 'border-[var(--accent-primary)] bg-[var(--accent-primary-soft)] text-[var(--accent-primary)]'
                  : 'border-[var(--border-soft)] bg-[var(--bg-page)] text-[var(--text-secondary)]'
              }`}
            >
              <Upload className="h-3.5 w-3.5" />
              <span>Téléverser un fichier vers R2</span>
            </button>
            <button
              type="button"
              onClick={() => setSourceMode('external_url')}
              className={`inline-flex min-h-[38px] items-center gap-1.5 rounded-xl border px-3 text-xs font-semibold ${
                sourceMode === 'external_url'
                  ? 'border-[var(--accent-primary)] bg-[var(--accent-primary-soft)] text-[var(--accent-primary)]'
                  : 'border-[var(--border-soft)] bg-[var(--bg-page)] text-[var(--text-secondary)]'
              }`}
            >
              <LinkIcon className="h-3.5 w-3.5" />
              <span>URL HTTPS existante</span>
            </button>
          </div>

          {sourceMode === 'pending_r2' ? (
            <div className="space-y-2.5 rounded-xl border border-[var(--border-soft)] bg-[var(--bg-page)] p-3.5">
              <p className="text-xs font-semibold text-[var(--text-primary)]">
                Fichier en quarantaine prêt à être promu vers le stockage public R2
              </p>
              <p className="break-all text-[11px] text-[var(--text-secondary)]">
                Clé R2 : <code>{pendingR2Key}</code>
              </p>
              {isAllowedAudioUrl(externalUrl) && (
                <audio controls preload="metadata" src={externalUrl} className="w-full h-9" />
              )}
            </div>
          ) : sourceMode === 'r2_file' ? (
            <div className="space-y-2.5">
              <label
                htmlFor={`${baseId}-r2-file`}
                className="block text-xs font-semibold text-[var(--text-secondary)]"
              >
                Fichier audio (MP3 / M4A / AAC / OGG / OPUS — max 25 Mo recommandé) *
              </label>
              <input
                id={`${baseId}-r2-file`}
                type="file"
                accept="audio/*,.mp3,.m4a,.aac,.ogg,.opus,.wav"
                onChange={handleFileChange}
                className="block w-full rounded-xl border border-dashed border-[var(--border-strong)] bg-[var(--bg-page)] p-3 text-xs text-[var(--text-primary)]"
              />
              {selectedFile && (
                <p className="text-[11px] text-[var(--text-secondary)]">
                  Fichier : <strong>{selectedFile.name}</strong> ({formatBytes(selectedFile.size)}
                  {selectedFile.type ? ` · ${selectedFile.type}` : ''})
                </p>
              )}
              {localPreviewUrl && (
                <audio controls src={localPreviewUrl} className="w-full h-9" />
              )}
            </div>
          ) : (
            <div>
              <label
                htmlFor={`${baseId}-external-url`}
                className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]"
              >
                URL publique HTTPS du fichier audio *
              </label>
              <input
                id={`${baseId}-external-url`}
                type="url"
                value={externalUrl}
                onChange={(e) => setExternalUrl(e.target.value)}
                placeholder="https://audio.lnk-studio.com/cantiques/..."
                className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
              />
            </div>
          )}

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
            <div>
              <label
                htmlFor={`${baseId}-track-title`}
                className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]"
              >
                Titre de la piste
              </label>
              <input
                id={`${baseId}-track-title`}
                type="text"
                value={trackTitle}
                onChange={(e) => setTrackTitle(e.target.value)}
                placeholder="Ex. Interprétation chantée"
                className="min-h-[42px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-xs text-[var(--text-primary)]"
              />
            </div>
            <div>
              <label
                htmlFor={`${baseId}-variant`}
                className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]"
              >
                Variante
              </label>
              <select
                id={`${baseId}-variant`}
                value={variant}
                onChange={(e) => setVariant(e.target.value as AudioVariant)}
                className="min-h-[42px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-xs text-[var(--text-primary)]"
              >
                {VARIANT_OPTIONS.map((opt) => (
                  <option key={opt.value} value={opt.value}>
                    {opt.label}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label
                htmlFor={`${baseId}-duration`}
                className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]"
              >
                Durée (secondes)
              </label>
              <input
                id={`${baseId}-duration`}
                type="number"
                min={1}
                value={durationSec}
                onChange={(e) => setDurationSec(e.target.value)}
                placeholder="Auto"
                className="min-h-[42px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-xs text-[var(--text-primary)]"
              />
            </div>
          </div>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div>
              <label
                htmlFor={`${baseId}-attribution`}
                className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]"
              >
                Interprète / Chorale (attribution)
              </label>
              <input
                id={`${baseId}-attribution`}
                type="text"
                value={attribution}
                onChange={(e) => setAttribution(e.target.value)}
                placeholder="Ex. Chorale EUJC"
                className="min-h-[42px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-xs text-[var(--text-primary)]"
              />
            </div>
            <div>
              <label
                htmlFor={`${baseId}-license`}
                className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]"
              >
                Licence / Droits
              </label>
              <input
                id={`${baseId}-license`}
                type="text"
                value={license}
                onChange={(e) => setLicense(e.target.value)}
                placeholder="Ex. Usage cultuel EUJC"
                className="min-h-[42px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-xs text-[var(--text-primary)]"
              />
            </div>
          </div>

          <label className="inline-flex cursor-pointer items-center gap-2 text-xs text-[var(--text-primary)]">
            <input
              type="checkbox"
              checked={rightsVerified}
              onChange={(e) => setRightsVerified(e.target.checked)}
              className="h-4 w-4 rounded accent-[var(--accent-primary)]"
            />
            <span>Droits d’enregistrement et de diffusion vérifiés</span>
          </label>

          <div>
            <label
              htmlFor={`${baseId}-review-note`}
              className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]"
            >
              Note de modération (optionnel)
            </label>
            <input
              id={`${baseId}-review-note`}
              type="text"
              value={reviewNote}
              onChange={(e) => setReviewNote(e.target.value)}
              placeholder="Ex. Enregistrement validé pour la version swahili"
              className="min-h-[42px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-xs text-[var(--text-primary)]"
            />
          </div>

          <button
            type="submit"
            disabled={!canSubmit}
            className="flex min-h-[46px] w-full items-center justify-center gap-2 rounded-xl bg-[var(--accent-primary)] px-5 text-sm font-semibold text-[var(--text-inverse)] transition hover:bg-[var(--accent-primary-hover)] disabled:opacity-45"
          >
            <Upload className="h-4 w-4" />
            <span>
              {uploading
                ? sourceMode === 'r2_file'
                  ? 'Téléversement R2 & création de la PR…'
                  : sourceMode === 'pending_r2'
                    ? 'Promotion R2 & création de la PR…'
                    : 'Création de la PR…'
                : sourceMode === 'r2_file'
                  ? 'Téléverser vers R2 & Créer la PR'
                  : sourceMode === 'pending_r2'
                    ? 'Promouvoir vers R2 & Créer la PR'
                    : 'Associer URL & Créer la PR'}
            </span>
          </button>
        </form>
      )}
    </div>
  );
}
