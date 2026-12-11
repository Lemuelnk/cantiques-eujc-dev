import {
  ArrowDown,
  ArrowUp,
  CheckCircle2,
  ExternalLink,
  GitPullRequest,
  Plus,
  Search,
  Send,
  Trash2,
  X,
} from 'lucide-react';
import React, {useEffect, useId, useMemo, useState} from 'react';
import {filterSearchItems, resolveSearchMatchVersion} from '../core/search';
import {canonicalLanguageLabel} from '../core/text';
import type {CanonicalCorpus, Hymn, SearchIndexItem} from '../core/types';
import {useApp} from '../services/AppContext';
import {
  AdminApiError,
  applyDirectAdminPatch,
  isSafeHttpsUrl,
  type AdminApplyResponse,
} from '../services/adminReportService';
import {loadCorpusByCategory} from '../services/catalogService';
import type {
  MissingBlockProposal,
  SplitBlockPart,
  TargetBlockRef,
} from '../services/reportService';

const DIRECT_TYPES = [
  {id: 'bloc_texte', label: 'Corriger un bloc (couplet / refrain / note)'},
  {id: 'bloc_manquant', label: 'Ajouter des blocs manquants'},
  {id: 'bloc_a_supprimer', label: 'Supprimer des blocs en trop'},
  {id: 'blocs_melanges', label: 'Scinder des blocs mélangés'},
  {id: 'bloc_type_incorrect', label: 'Changer le type d’un bloc'},
  {id: 'ordre', label: 'Réordonner les blocs'},
  {id: 'titre', label: 'Corriger le titre du cantique'},
  {id: 'numero', label: 'Corriger le numéro'},
  {id: 'mauvaise_langue', label: 'Corriger la langue de la version'},
  {id: 'nom_incorrect', label: 'Renommer une catégorie'},
] as const;

type DirectType = (typeof DIRECT_TYPES)[number]['id'];

const LANGUAGE_CHOICES = [
  {code: 'lua', label: 'Tshiluba'},
  {code: 'sw', label: 'Swahili'},
  {code: 'ln', label: 'Lingala'},
  {code: 'fr', label: 'Français'},
  {code: 'autres', label: 'Autres langues'},
];

const BLOCK_TYPE_CHOICES = [
  {value: 'verse', label: 'Couplet'},
  {value: 'refrain', label: 'Refrain'},
  {value: 'comment', label: 'Note'},
];

function blockLabel(block: {type: string; number?: string | number | null}, index: number) {
  if (block.type === 'refrain') return 'Refrain';
  if (block.type === 'comment') return `Note${block.number ? ` ${block.number}` : ''}`;
  return `Couplet ${block.number || index + 1}`;
}

export function AdminDirectPatchPanel({
  token,
  onUnauthorized,
  onSuccess,
}: {
  token: string;
  onUnauthorized: (msg: string) => void;
  onSuccess: () => void;
}) {
  const {catalog, searchItems, ensureSearchIndexLoaded, showToast} = useApp();
  const baseId = useId();

  const [directType, setDirectType] = useState<DirectType>('bloc_texte');
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedItem, setSelectedItem] = useState<SearchIndexItem | null>(null);
  const [corpus, setCorpus] = useState<CanonicalCorpus | null>(null);
  const [loadingCorpus, setLoadingCorpus] = useState(false);

  const [selectedCategoryId, setSelectedCategoryId] = useState('');
  const [selectedVersionId, setSelectedVersionId] = useState('');
  const [selectedBlockIdx, setSelectedBlockIdx] = useState<string>('');
  const [selectedBlockIndices, setSelectedBlockIndices] = useState<number[]>([]);

  const [proposedText, setProposedText] = useState('');
  const [proposedTitle, setProposedTitle] = useState('');
  const [proposedNumber, setProposedNumber] = useState('');
  const [expectedLanguage, setExpectedLanguage] = useState('lua');
  const [expectedBlockType, setExpectedBlockType] = useState('verse');
  const [missingBlocks, setMissingBlocks] = useState<MissingBlockProposal[]>([
    {expectedBlockType: 'verse', insertPosition: 'end', proposedText: ''},
  ]);
  const [splitParts, setSplitParts] = useState<SplitBlockPart[]>([
    {blockType: 'verse', text: ''},
    {blockType: 'refrain', text: ''},
  ]);
  const [orderIds, setOrderIds] = useState<string[]>([]);
  const [reviewNote, setReviewNote] = useState('');

  const [submitting, setSubmitting] = useState(false);
  const [result, setResult] = useState<AdminApplyResponse | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    ensureSearchIndexLoaded().catch(() => {
      // Handled gracefully
    });
  }, [ensureSearchIndexLoaded]);

  useEffect(() => {
    if (directType === 'nom_incorrect' || !selectedItem) {
      if (directType !== 'nom_incorrect') {
        setCorpus(null);
      }
      return;
    }
    setLoadingCorpus(true);
    loadCorpusByCategory(selectedItem.primaryCategory)
      .then((data) => {
        setCorpus(data);
      })
      .catch(() => setCorpus(null))
      .finally(() => setLoadingCorpus(false));
  }, [directType, selectedItem]);

  const hymn: Hymn | null = useMemo(() => {
    if (!corpus || !selectedItem) return null;
    return corpus.hymns.find((h) => h.id === selectedItem.id) || null;
  }, [corpus, selectedItem]);

  useEffect(() => {
    if (!hymn) {
      setSelectedVersionId('');
      setSelectedBlockIdx('');
      return;
    }
    const firstVer = hymn.versions[0];
    setSelectedVersionId(firstVer?.id || '');
    setSelectedBlockIdx('');
    setProposedTitle(firstVer?.title || hymn.title || '');
    setProposedNumber(
      firstVer?.source?.number != null ? String(firstVer.source.number) : '',
    );
  }, [hymn]);

  const activeVersion = useMemo(() => {
    if (!hymn) return null;
    return hymn.versions.find((v) => v.id === selectedVersionId) || hymn.versions[0] || null;
  }, [hymn, selectedVersionId]);

  const blocks = useMemo(() => activeVersion?.content || [], [activeVersion]);

  useEffect(() => {
    setOrderIds(blocks.map((b) => b.id));
    setSelectedBlockIdx('');
    setSelectedBlockIndices([]);
  }, [blocks]);

  const selectedBlock = useMemo(() => {
    if (selectedBlockIdx === '') return null;
    return blocks[Number(selectedBlockIdx)] || null;
  }, [blocks, selectedBlockIdx]);

  useEffect(() => {
    if (!selectedBlock) return;
    if (directType === 'bloc_texte') {
      setProposedText(selectedBlock.lines.join('\n'));
    } else if (directType === 'blocs_melanges') {
      setSplitParts([
        {
          blockType: selectedBlock.type === 'refrain' ? 'refrain' : 'verse',
          text: selectedBlock.lines.join('\n'),
        },
        {blockType: 'refrain', text: ''},
      ]);
    }
  }, [selectedBlock, directType]);

  useEffect(() => {
    if (directType === 'nom_incorrect' && selectedCategoryId) {
      const cat = catalog?.categories.find((c) => c.id === selectedCategoryId);
      setProposedText(cat?.title || '');
    }
  }, [directType, selectedCategoryId, catalog]);

  const searchSuggestions = useMemo(() => {
    const q = searchQuery.trim();
    if (!q) return [];
    return filterSearchItems(searchItems, {query: q, mode: 'all'}).slice(0, 12);
  }, [searchItems, searchQuery]);

  const moveOrderItem = (index: number, delta: -1 | 1) => {
    const nextIdx = index + delta;
    if (nextIdx < 0 || nextIdx >= orderIds.length) return;
    const copy = [...orderIds];
    const [moved] = copy.splice(index, 1);
    copy.splice(nextIdx, 0, moved);
    setOrderIds(copy);
  };

  const canSubmit = useMemo(() => {
    if (submitting) return false;
    if (directType === 'nom_incorrect') {
      return Boolean(selectedCategoryId && proposedText.trim().length >= 2);
    }
    if (!hymn || !activeVersion || !selectedItem) return false;

    switch (directType) {
      case 'bloc_texte':
        return selectedBlockIdx !== '' && proposedText.trim().length >= 2;
      case 'bloc_manquant':
        return (
          missingBlocks.length > 0 &&
          missingBlocks.every(
            (b) =>
              Boolean(b.expectedBlockType && b.insertPosition) &&
              (b.proposedText || '').trim().length >= 2,
          )
        );
      case 'bloc_a_supprimer':
        return selectedBlockIndices.length > 0;
      case 'blocs_melanges':
        return (
          selectedBlockIdx !== '' &&
          splitParts.length >= 2 &&
          splitParts.every((p) => Boolean(p.blockType) && (p.text || '').trim().length >= 2)
        );
      case 'bloc_type_incorrect':
        return (
          selectedBlockIdx !== '' &&
          Boolean(expectedBlockType) &&
          expectedBlockType !== selectedBlock?.type
        );
      case 'ordre':
        return orderIds.length >= 2;
      case 'titre':
        return proposedTitle.trim().length >= 2;
      case 'numero':
        return proposedNumber.trim().length >= 1;
      case 'mauvaise_langue':
        return Boolean(expectedLanguage);
      default:
        return false;
    }
  }, [
    submitting,
    directType,
    selectedCategoryId,
    proposedText,
    hymn,
    activeVersion,
    selectedItem,
    selectedBlockIdx,
    selectedBlockIndices.length,
    expectedBlockType,
    missingBlocks,
    splitParts,
    selectedBlock?.type,
    orderIds.length,
    proposedTitle,
    proposedNumber,
    expectedLanguage,
  ]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!canSubmit) return;

    setSubmitting(true);
    setErrorMsg(null);
    setResult(null);

    const payload: Record<string, unknown> = {
      type: directType,
      scope: directType === 'nom_incorrect' ? 'categorie' : 'cantique',
      reporterName: 'Admin',
      reviewNote: reviewNote.trim() || undefined,
    };

    if (directType === 'nom_incorrect') {
      const cat = catalog?.categories.find((c) => c.id === selectedCategoryId);
      payload.categoryId = selectedCategoryId;
      payload.categoryLabel = cat?.title;
      payload.currentText = cat?.title;
      payload.proposedText = proposedText.trim();
      payload.scopeContext = selectedCategoryId;
    } else if (hymn && activeVersion && selectedItem) {
      payload.categoryId = selectedItem.primaryCategory;
      payload.cantiqueId = hymn.id;
      payload.cantiqueTitle = activeVersion.title || hymn.title;
      payload.cantiqueNumber =
        activeVersion.source?.number != null ? String(activeVersion.source.number) : undefined;
      payload.languageCode = activeVersion.language?.code;
      payload.versionId = activeVersion.id;

      if (directType === 'bloc_a_supprimer') {
        const sortedIndices = [...selectedBlockIndices].sort((a, b) => a - b);
        const targets: TargetBlockRef[] = sortedIndices
          .map((idx): TargetBlockRef | null => {
            const blk = blocks[idx];
            if (!blk) return null;
            return {
              index: idx,
              blockId: blk.id,
              blockType: blk.type,
              currentText: blk.lines.join('\n'),
            };
          })
          .filter((entry): entry is TargetBlockRef => entry !== null);
        if (targets[0]) {
          payload.targetIndex = targets[0].index;
          payload.blockId = targets[0].blockId;
          payload.blockType = targets[0].blockType;
          payload.currentText =
            targets.length > 1
              ? targets
                  .map((t) => {
                    const blk = blocks[t.index];
                    return `[${blk ? blockLabel(blk, t.index) : `Bloc ${t.index + 1}`}]\n${t.currentText || ''}`;
                  })
                  .join('\n\n---\n\n')
              : targets[0].currentText;
        }
        payload.targetBlocks = targets;
      } else if (selectedBlock && selectedBlockIdx !== '') {
        payload.targetIndex = Number(selectedBlockIdx);
        payload.blockId = selectedBlock.id;
        payload.blockType = selectedBlock.type;
        payload.currentText = selectedBlock.lines.join('\n');
      }

      if (directType === 'bloc_texte') {
        payload.proposedText = proposedText.trim();
      }
      if (directType === 'bloc_manquant') {
        const cleaned = missingBlocks.map((b) => ({
          expectedBlockType: b.expectedBlockType,
          insertPosition: b.insertPosition,
          proposedText: (b.proposedText || '').trim(),
        }));
        payload.missingBlocks = cleaned;
        payload.expectedBlockType = cleaned[0]?.expectedBlockType;
        payload.insertPosition = cleaned[0]?.insertPosition;
        payload.proposedText =
          cleaned.length === 1
            ? cleaned[0]?.proposedText
            : cleaned
                .map((b, i) => {
                  const roleLabel =
                    BLOCK_TYPE_CHOICES.find((c) => c.value === b.expectedBlockType)?.label ||
                    b.expectedBlockType;
                  return `[Bloc manquant #${i + 1} · ${roleLabel}]\n${b.proposedText}`;
                })
                .join('\n\n---\n\n');
      }
      if (directType === 'blocs_melanges') {
        const cleaned = splitParts.map((p) => ({
          blockType: p.blockType,
          text: (p.text || '').trim(),
        }));
        payload.proposedText = cleaned.map((p) => p.text).join('\n---\n');
        payload.splitConfig = {
          firstType: cleaned[0]?.blockType || 'verse',
          secondType: cleaned[1]?.blockType || 'refrain',
          parts: cleaned,
        };
      }
      if (directType === 'bloc_type_incorrect') {
        payload.expectedBlockType = expectedBlockType;
      }
      if (directType === 'ordre') {
        payload.newOrder = JSON.stringify(orderIds);
      }
      if (directType === 'titre') {
        payload.currentText = activeVersion.title || hymn.title;
        payload.proposedTitle = proposedTitle.trim();
        payload.proposedText = proposedTitle.trim();
      }
      if (directType === 'numero') {
        payload.currentText =
          activeVersion.source?.number != null ? String(activeVersion.source.number) : '';
        payload.proposedNumber = proposedNumber.trim();
      }
      if (directType === 'mauvaise_langue') {
        payload.expectedLanguage = expectedLanguage;
      }
    }

    try {
      const res = await applyDirectAdminPatch(token, payload);
      setResult(res);
      showToast('PR créée et correction archivée.', 'success');
      onSuccess();
    } catch (err) {
      if (err instanceof AdminApiError && err.status === 401) {
        onUnauthorized('Jeton Admin expiré ou invalide.');
        return;
      }
      const msg = err instanceof Error ? err.message : 'Erreur lors de la création de la PR.';
      setErrorMsg(msg);
      showToast(msg, 'error');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-5">
      {result && (
        <div className="rounded-2xl border border-emerald-500/35 bg-emerald-500/10 p-4 space-y-2">
          <div className="flex items-center gap-2 text-sm font-semibold text-emerald-700 dark:text-emerald-300">
            <CheckCircle2 className="h-4 w-4 shrink-0" />
            <span>Pull Request créée et archivée dans D1</span>
          </div>
          {result.change_description && (
            <p className="text-xs text-[var(--text-secondary)]">{result.change_description}</p>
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

      <div className="rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-5 space-y-4">
        <div>
          <label
            htmlFor={`${baseId}-direct-type`}
            className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]"
          >
            1. Type de correction directe
          </label>
          <select
            id={`${baseId}-direct-type`}
            value={directType}
            onChange={(e) => {
              setDirectType(e.target.value as DirectType);
              setResult(null);
              setErrorMsg(null);
            }}
            className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
          >
            {DIRECT_TYPES.map((dt) => (
              <option key={dt.id} value={dt.id}>
                {dt.label}
              </option>
            ))}
          </select>
        </div>

        {directType === 'nom_incorrect' ? (
          <div>
            <label
              htmlFor={`${baseId}-category`}
              className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]"
            >
              2. Catégorie à renommer
            </label>
            <select
              id={`${baseId}-category`}
              value={selectedCategoryId}
              onChange={(e) => setSelectedCategoryId(e.target.value)}
              className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
            >
              <option value="">-- Choisir une catégorie --</option>
              {(catalog?.categories || [])
                .filter((c) => c.status === 'active')
                .map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.shortLabel} - {c.title}
                  </option>
                ))}
            </select>
          </div>
        ) : (
          <div className="space-y-2">
            {selectedItem ? (
              <p className="block text-xs font-semibold text-[var(--text-secondary)]">
                2. Cantique cible
              </p>
            ) : (
              <label
                htmlFor={`${baseId}-hymn-search`}
                className="block text-xs font-semibold text-[var(--text-secondary)]"
              >
                2. Cantique cible
              </label>
            )}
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
              <>
                <div className="relative">
                  <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[var(--text-tertiary)]" />
                  <input
                    id={`${baseId}-hymn-search`}
                    type="search"
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                    placeholder="Rechercher par numéro, titre ou paroles…"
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
                          </span>
                        </button>
                      );
                    })}
                  </div>
                )}
              </>
            )}
          </div>
        )}

        {loadingCorpus && (
          <p className="text-xs text-[var(--text-secondary)]">Chargement du corpus canonique…</p>
        )}

        {hymn && activeVersion && directType !== 'nom_incorrect' && (
          <div className="space-y-4 border-t border-[var(--border-soft)] pt-4">
            {hymn.versions.length > 1 && (
              <div>
                <p className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]">
                  Version linguistique ({hymn.versions.length})
                </p>
                <div
                  className="flex flex-wrap gap-2"
                  role="group"
                  aria-label="Version linguistique"
                >
                  {hymn.versions.map((v) => (
                    <button
                      key={v.id}
                      type="button"
                      onClick={() => setSelectedVersionId(v.id)}
                      className={`min-h-[36px] rounded-xl border px-3 text-xs font-semibold ${
                        v.id === activeVersion.id
                          ? 'border-[var(--accent-primary)] bg-[var(--accent-primary-soft)] text-[var(--accent-primary)]'
                          : 'border-[var(--border-soft)] bg-[var(--bg-page)] text-[var(--text-secondary)]'
                      }`}
                    >
                      {canonicalLanguageLabel(v.language?.code, v.language?.label)}
                    </button>
                  ))}
                </div>
              </div>
            )}

            {(directType === 'bloc_texte' ||
              directType === 'blocs_melanges' ||
              directType === 'bloc_type_incorrect') && (
              <div>
                <label
                  htmlFor={`${baseId}-block-select`}
                  className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]"
                >
                  Bloc concerné *
                </label>
                <select
                  id={`${baseId}-block-select`}
                  value={selectedBlockIdx}
                  onChange={(e) => setSelectedBlockIdx(e.target.value)}
                  className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
                >
                  <option value="">-- Choisir un bloc --</option>
                  {blocks.map((blk, i) => (
                    <option key={blk.id} value={String(i)}>
                      {blockLabel(blk, i)} : {(blk.lines[0] || '').slice(0, 55)}
                    </option>
                  ))}
                </select>
              </div>
            )}

            {directType === 'bloc_a_supprimer' && (
              <div className="space-y-2">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <p className="text-xs font-semibold text-[var(--text-secondary)]">
                    Blocs à supprimer * ({selectedBlockIndices.length}{' '}
                    {selectedBlockIndices.length > 1 ? 'sélectionnés' : 'sélectionné'})
                  </p>
                  {selectedBlockIndices.length > 0 && (
                    <button
                      type="button"
                      onClick={() => setSelectedBlockIndices([])}
                      className="text-xs font-semibold text-[var(--accent-primary)] hover:underline"
                    >
                      Tout désélectionner
                    </button>
                  )}
                </div>
                <div className="space-y-2">
                  {blocks.map((blk, i) => {
                    const checked = selectedBlockIndices.includes(i);
                    return (
                      <label
                        key={blk.id}
                        className={`flex cursor-pointer items-start gap-2.5 rounded-xl border p-3 transition ${
                          checked
                            ? 'border-[var(--accent-primary)] bg-[var(--accent-primary-soft)]/50'
                            : 'border-[var(--border-soft)] bg-[var(--bg-page)]'
                        }`}
                      >
                        <input
                          type="checkbox"
                          checked={checked}
                          onChange={() =>
                            setSelectedBlockIndices((prev) =>
                              prev.includes(i)
                                ? prev.filter((item) => item !== i)
                                : [...prev, i].sort((a, b) => a - b),
                            )
                          }
                          className="mt-0.5 h-4 w-4 shrink-0 accent-[var(--accent-primary)]"
                        />
                        <div className="min-w-0 flex-1 space-y-1">
                          <p className="text-xs font-bold text-[var(--accent-primary)]">
                            {blockLabel(blk, i)}
                          </p>
                          <p className="whitespace-pre-line text-xs text-[var(--text-secondary)]">
                            {blk.lines.join('\n')}
                          </p>
                        </div>
                      </label>
                    );
                  })}
                </div>
              </div>
            )}

            {directType === 'bloc_manquant' && (
              <div className="space-y-3">
                {missingBlocks.map((item, itemIdx) => (
                  <div
                    key={itemIdx}
                    className="space-y-3 rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-page-alt)] p-3.5"
                  >
                    {missingBlocks.length > 1 && (
                      <div className="flex items-center justify-between gap-2">
                        <span className="text-xs font-bold text-[var(--accent-primary)]">
                          Bloc manquant #{itemIdx + 1}
                        </span>
                        <button
                          type="button"
                          onClick={() =>
                            setMissingBlocks((prev) => {
                              const next = prev.filter((_, idx) => idx !== itemIdx);
                              return next.map((entry, idx) => {
                                if (entry.insertPosition.startsWith('after:new:')) {
                                  const refIdx = Number(
                                    entry.insertPosition.slice('after:new:'.length),
                                  );
                                  if (!Number.isFinite(refIdx) || refIdx >= idx) {
                                    return {
                                      ...entry,
                                      insertPosition: idx === 0 ? 'end' : `after:new:${idx - 1}`,
                                    };
                                  }
                                }
                                return entry;
                              });
                            })
                          }
                          className="inline-flex min-h-[32px] items-center gap-1 rounded-lg px-2 text-xs font-semibold text-red-600 hover:bg-red-500/10 dark:text-red-400"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                          <span>Retirer</span>
                        </button>
                      </div>
                    )}

                    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                      <div>
                        <label
                          htmlFor={`${baseId}-missing-type-${itemIdx}`}
                          className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]"
                        >
                          Type de bloc à insérer *
                        </label>
                        <select
                          id={`${baseId}-missing-type-${itemIdx}`}
                          value={item.expectedBlockType}
                          onChange={(e) => {
                            const val = e.target.value;
                            setMissingBlocks((prev) =>
                              prev.map((entry, idx) =>
                                idx === itemIdx ? {...entry, expectedBlockType: val} : entry,
                              ),
                            );
                          }}
                          className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
                        >
                          {BLOCK_TYPE_CHOICES.map((c) => (
                            <option key={c.value} value={c.value}>
                              {c.label}
                            </option>
                          ))}
                        </select>
                      </div>
                      <div>
                        <label
                          htmlFor={`${baseId}-missing-pos-${itemIdx}`}
                          className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]"
                        >
                          Emplacement *
                        </label>
                        <select
                          id={`${baseId}-missing-pos-${itemIdx}`}
                          value={item.insertPosition}
                          onChange={(e) => {
                            const val = e.target.value;
                            setMissingBlocks((prev) =>
                              prev.map((entry, idx) =>
                                idx === itemIdx ? {...entry, insertPosition: val} : entry,
                              ),
                            );
                          }}
                          className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
                        >
                          <option value="start">Au tout début</option>
                          {blocks.map((blk, i) => (
                            <option key={blk.id} value={`after:${blk.id}`}>
                              Après : {blockLabel(blk, i)}
                            </option>
                          ))}
                          {itemIdx > 0 &&
                            Array.from({length: itemIdx}, (_, prevIdx) => (
                              <option key={`new-${prevIdx}`} value={`after:new:${prevIdx}`}>
                                Juste après le bloc manquant #{prevIdx + 1}
                              </option>
                            ))}
                          <option value="end">À la fin</option>
                        </select>
                      </div>
                    </div>

                    <div>
                      <label
                        htmlFor={`${baseId}-missing-text-${itemIdx}`}
                        className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]"
                      >
                        {missingBlocks.length > 1
                          ? `Texte du bloc manquant #${itemIdx + 1} (1 ligne par vers) *`
                          : 'Texte exact (1 ligne par vers) *'}
                      </label>
                      <textarea
                        id={`${baseId}-missing-text-${itemIdx}`}
                        rows={4}
                        value={item.proposedText || ''}
                        onChange={(e) => {
                          const val = e.target.value;
                          setMissingBlocks((prev) =>
                            prev.map((entry, idx) =>
                              idx === itemIdx ? {...entry, proposedText: val} : entry,
                            ),
                          );
                        }}
                        placeholder="Saisissez le texte exact…"
                        className="w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] p-3 text-sm leading-relaxed text-[var(--text-primary)]"
                      />
                    </div>
                  </div>
                ))}

                <button
                  type="button"
                  onClick={() =>
                    setMissingBlocks((prev) => [
                      ...prev,
                      {
                        expectedBlockType: prev[prev.length - 1]?.expectedBlockType || 'verse',
                        insertPosition: `after:new:${prev.length - 1}`,
                        proposedText: '',
                      },
                    ])
                  }
                  className="inline-flex min-h-[42px] items-center gap-1.5 rounded-xl border border-dashed border-[var(--border-strong)] bg-[var(--bg-page)] px-3.5 text-xs font-semibold text-[var(--accent-primary)] hover:border-[var(--accent-primary)]"
                >
                  <Plus className="h-4 w-4" />
                  <span>Ajouter un autre bloc manquant</span>
                </button>
              </div>
            )}

            {directType === 'blocs_melanges' && (
              <div className="space-y-3">
                <p className="block text-xs font-semibold text-[var(--text-secondary)]">
                  Découper en {splitParts.length} blocs *
                </p>

                {splitParts.map((part, partIdx) => (
                  <div
                    key={partIdx}
                    className="space-y-2.5 rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-page-alt)] p-3.5"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-bold text-[var(--accent-primary)]">
                        Partie #{partIdx + 1}
                      </span>
                      {splitParts.length > 2 && (
                        <button
                          type="button"
                          onClick={() =>
                            setSplitParts((prev) => prev.filter((_, idx) => idx !== partIdx))
                          }
                          className="inline-flex min-h-[30px] items-center gap-1 rounded-lg px-2 text-xs font-semibold text-red-600 hover:bg-red-500/10 dark:text-red-400"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                          <span>Retirer</span>
                        </button>
                      )}
                    </div>

                    <div>
                      <label
                        htmlFor={`${baseId}-split-type-${partIdx}`}
                        className="mb-1 block text-xs font-semibold text-[var(--text-secondary)]"
                      >
                        Type de la partie #{partIdx + 1} *
                      </label>
                      <select
                        id={`${baseId}-split-type-${partIdx}`}
                        value={part.blockType}
                        onChange={(e) => {
                          const val = e.target.value;
                          setSplitParts((prev) =>
                            prev.map((entry, idx) =>
                              idx === partIdx ? {...entry, blockType: val} : entry,
                            ),
                          );
                        }}
                        className="min-h-[42px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
                      >
                        {BLOCK_TYPE_CHOICES.map((c) => (
                          <option key={c.value} value={c.value}>
                            {c.label}
                          </option>
                        ))}
                      </select>
                    </div>

                    <div>
                      <label
                        htmlFor={`${baseId}-split-text-${partIdx}`}
                        className="mb-1 block text-xs font-semibold text-[var(--text-secondary)]"
                      >
                        Texte exact de la partie #{partIdx + 1} (1 ligne par vers) *
                      </label>
                      <textarea
                        id={`${baseId}-split-text-${partIdx}`}
                        rows={4}
                        value={part.text || ''}
                        onChange={(e) => {
                          const val = e.target.value;
                          setSplitParts((prev) =>
                            prev.map((entry, idx) =>
                              idx === partIdx ? {...entry, text: val} : entry,
                            ),
                          );
                        }}
                        placeholder={`Texte de la partie #${partIdx + 1}…`}
                        className="w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] p-3 text-sm leading-relaxed text-[var(--text-primary)]"
                      />
                    </div>
                  </div>
                ))}

                <button
                  type="button"
                  onClick={() =>
                    setSplitParts((prev) => [...prev, {blockType: 'verse', text: ''}])
                  }
                  className="inline-flex min-h-[42px] items-center gap-1.5 rounded-xl border border-dashed border-[var(--border-strong)] bg-[var(--bg-page)] px-3.5 text-xs font-semibold text-[var(--accent-primary)] hover:border-[var(--accent-primary)]"
                >
                  <Plus className="h-4 w-4" />
                  <span>Ajouter une autre partie</span>
                </button>
              </div>
            )}

            {directType === 'bloc_type_incorrect' && (
              <div>
                <label
                  htmlFor={`${baseId}-expected-block-type`}
                  className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]"
                >
                  Nouveau type de bloc *
                </label>
                <select
                  id={`${baseId}-expected-block-type`}
                  value={expectedBlockType}
                  onChange={(e) => setExpectedBlockType(e.target.value)}
                  className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
                >
                  {BLOCK_TYPE_CHOICES.map((c) => (
                    <option key={c.value} value={c.value}>
                      {c.label}
                    </option>
                  ))}
                </select>
              </div>
            )}

            {directType === 'ordre' && orderIds.length > 0 && (
              <div className="space-y-2">
                <p className="block text-xs font-semibold text-[var(--text-secondary)]">
                  Ordre des blocs *
                </p>
                <div className="divide-y divide-[var(--border-soft)] rounded-xl border border-[var(--border-soft)] bg-[var(--bg-page)]">
                  {orderIds.map((id, i) => {
                    const blk = blocks.find((b) => b.id === id);
                    if (!blk) return null;
                    return (
                      <div key={id} className="flex items-center justify-between gap-2 px-3 py-2">
                        <div className="min-w-0 text-xs">
                          <span className="font-semibold text-[var(--accent-primary)]">
                            {blockLabel(blk, i)}
                          </span>
                          <p className="truncate text-[var(--text-secondary)]">
                            {blk.lines[0] || ''}
                          </p>
                        </div>
                        <div className="flex shrink-0 gap-1">
                          <button
                            type="button"
                            onClick={() => moveOrderItem(i, -1)}
                            disabled={i === 0}
                            aria-label={`Monter ${blockLabel(blk, i)}`}
                            className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-[var(--border-soft)] disabled:opacity-30"
                          >
                            <ArrowUp className="h-3.5 w-3.5" />
                          </button>
                          <button
                            type="button"
                            onClick={() => moveOrderItem(i, 1)}
                            disabled={i === orderIds.length - 1}
                            aria-label={`Descendre ${blockLabel(blk, i)}`}
                            className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-[var(--border-soft)] disabled:opacity-30"
                          >
                            <ArrowDown className="h-3.5 w-3.5" />
                          </button>
                        </div>
                      </div>
                    );
                  })}
                </div>
              </div>
            )}

            {directType === 'titre' && (
              <div>
                <label
                  htmlFor={`${baseId}-proposed-title`}
                  className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]"
                >
                  Nouveau titre *
                </label>
                <input
                  id={`${baseId}-proposed-title`}
                  type="text"
                  value={proposedTitle}
                  onChange={(e) => setProposedTitle(e.target.value)}
                  className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
                />
              </div>
            )}

            {directType === 'numero' && (
              <div>
                <label
                  htmlFor={`${baseId}-proposed-number`}
                  className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]"
                >
                  Nouveau numéro *
                </label>
                <input
                  id={`${baseId}-proposed-number`}
                  type="text"
                  value={proposedNumber}
                  onChange={(e) => setProposedNumber(e.target.value)}
                  className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
                />
              </div>
            )}

            {directType === 'mauvaise_langue' && (
              <div>
                <label
                  htmlFor={`${baseId}-expected-language`}
                  className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]"
                >
                  Langue exacte de cette version * (actuelle :{' '}
                  {canonicalLanguageLabel(
                    activeVersion.language?.code,
                    activeVersion.language?.label,
                  )}
                  )
                </label>
                <select
                  id={`${baseId}-expected-language`}
                  value={expectedLanguage}
                  onChange={(e) => setExpectedLanguage(e.target.value)}
                  className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
                >
                  {LANGUAGE_CHOICES.map((l) => (
                    <option key={l.code} value={l.code}>
                      {l.label} ({l.code})
                    </option>
                  ))}
                </select>
              </div>
            )}
          </div>
        )}

        {(directType === 'bloc_texte' || directType === 'nom_incorrect') && (
          <div>
            <label
              htmlFor={`${baseId}-proposed-text`}
              className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]"
            >
              {directType === 'nom_incorrect'
                ? 'Nouveau nom de la catégorie *'
                : 'Texte exact (1 ligne par vers) *'}
            </label>
            <textarea
              id={`${baseId}-proposed-text`}
              rows={directType === 'nom_incorrect' ? 2 : 5}
              value={proposedText}
              onChange={(e) => setProposedText(e.target.value)}
              placeholder="Saisissez le texte exact…"
              className="w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] p-3 text-sm leading-relaxed text-[var(--text-primary)]"
            />
          </div>
        )}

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
            placeholder="Ex. Correction d’orthographe vérifiée sur le recueil imprimé"
            className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
          />
        </div>

        <button
          type="submit"
          disabled={!canSubmit}
          className="flex min-h-[46px] w-full items-center justify-center gap-2 rounded-xl bg-[var(--accent-primary)] px-5 text-sm font-semibold text-[var(--text-inverse)] transition hover:bg-[var(--accent-primary-hover)] disabled:opacity-45"
        >
          <Send className="h-4 w-4" />
          <span>{submitting ? 'Création de la PR…' : 'Appliquer & Ouvrir la PR'}</span>
        </button>
      </div>
    </form>
  );
}
