import {ArrowDown, ArrowLeft, ArrowUp, CheckCircle2, Send} from 'lucide-react';
import React, {useEffect, useMemo, useState} from 'react';
import type {Hymn, ReportMode, ReportScope, ReportType} from '../core/types';
import {useApp} from '../services/AppContext';
import {loadCorpusByCategory} from '../services/catalogService';
import {APP_VERSION, submitReport} from '../services/reportService';
import {useRouter} from '../ui/router';

const SCOPE_LABELS: Record<ReportScope, string> = {
  cantique: 'Cantique',
  'liste-lessons': 'Liste des leçons du Chemin',
  'liste-cantiques': 'Liste de cantiques',
  'liste-dimanche': 'Cantiques du Dimanche',
  'liste-priere': 'Cantiques de prière',
  global: 'Application Cantiques EUJC',
};

const TYPE_OPTIONS: Array<{
  id: ReportType;
  label: string;
  scopes: ReportScope[];
  hint: string;
}> = [
  {
    id: 'orthographe',
    label: 'Orthographe',
    scopes: ['cantique'],
    hint: 'Indiquez le mot mal orthographié et sa correction.',
  },
  {
    id: 'couplet',
    label: 'Couplet',
    scopes: ['cantique'],
    hint: 'Sélectionnez le couplet concerné et précisez la correction.',
  },
  {
    id: 'refrain',
    label: 'Refrain',
    scopes: ['cantique'],
    hint: 'Sélectionnez le refrain concerné et indiquez la version juste.',
  },
  {
    id: 'titre',
    label: 'Titre',
    scopes: ['cantique'],
    hint: 'Le titre affiché est incomplet ou incorrect.',
  },
  {
    id: 'traduction',
    label: 'Langue / Traduction',
    scopes: ['cantique'],
    hint: 'Précisez la langue attendue ou la correction linguistique.',
  },
  {
    id: 'ordre',
    label: 'Ordre des blocs',
    scopes: ['cantique'],
    hint: 'Réordonnez les couplets ou refrains ci-dessous.',
  },
  {
    id: 'categorie',
    label: 'Mauvaise catégorie',
    scopes: ['cantique'],
    hint: 'Indiquez dans quelle catégorie ce cantique devrait figurer.',
  },
  {
    id: 'bloc_a_supprimer',
    label: 'Bloc en trop',
    scopes: ['cantique'],
    hint: 'Sélectionnez le bloc doublon ou parasite à retirer.',
  },
  {
    id: 'nom_incorrect',
    label: 'Nom de catégorie incorrect',
    scopes: ['liste-lessons', 'liste-cantiques', 'liste-dimanche', 'liste-priere'],
    hint: 'Proposez l’intitulé exact pour cette rubrique.',
  },
  {
    id: 'autre',
    label: 'Autre problème',
    scopes: ['cantique', 'liste-lessons', 'liste-cantiques', 'liste-dimanche', 'liste-priere', 'global'],
    hint: 'Décrivez précisément le problème constaté.',
  },
];

export function ReportPage() {
  const {params, goBack} = useRouter();
  const {catalog, showToast} = useApp();

  const rawScope = params.get('scope') as ReportScope | null;
  const hymnId = params.get('hymn') || '';
  const categoryId = params.get('category') || '';
  const versionIdParam = params.get('version') || '';

  const scope: ReportScope =
    rawScope && rawScope in SCOPE_LABELS
      ? rawScope
      : hymnId
        ? 'cantique'
        : 'global';

  const [hymn, setHymn] = useState<Hymn | null>(null);
  const [selectedType, setSelectedType] = useState<ReportType | null>(null);
  const [mode, setMode] = useState<ReportMode>('signaler');
  const [selectedBlockIdx, setSelectedBlockIdx] = useState<string>('');
  const [targetCategory, setTargetCategory] = useState<string>('');
  const [proposedText, setProposedText] = useState('');
  const [message, setMessage] = useState('');
  const [reporterName, setReporterName] = useState('');
  const [reporterContact, setReporterContact] = useState('');
  const [orderIds, setOrderIds] = useState<string[]>([]);
  const [submitting, setSubmitting] = useState(false);
  const [submitted, setSubmitted] = useState(false);

  useEffect(() => {
    if (scope !== 'cantique' || !hymnId || !categoryId) return;
    loadCorpusByCategory(categoryId)
      .then((corpus) => {
        const found = corpus.hymns.find((h) => h.id === hymnId) || null;
        setHymn(found);
      })
      .catch(() => setHymn(null));
  }, [scope, hymnId, categoryId]);

  const activeVersion = useMemo(() => {
    if (!hymn) return null;
    if (versionIdParam) {
      return hymn.versions.find((v) => v.id === versionIdParam) || hymn.versions[0] || null;
    }
    return hymn.versions[0] || null;
  }, [hymn, versionIdParam]);

  const blocks = activeVersion?.content || [];

  useEffect(() => {
    if (selectedType === 'ordre') {
      const verseIds = blocks
        .filter((b) => (b.type === 'verse' || b.type === 'source_block') && b.id)
        .map((b) => b.id);
      setOrderIds(verseIds);
    }
  }, [selectedType, blocks]);

  const visibleTypes = TYPE_OPTIONS.filter((t) => t.scopes.includes(scope));
  const selectedTypeObj = visibleTypes.find((t) => t.id === selectedType);

  const selectableBlocks = useMemo(() => {
    if (!selectedType) return [];
    const wanted =
      selectedType === 'bloc_a_supprimer'
        ? ['verse', 'source_block', 'refrain', 'comment']
        : selectedType === 'couplet'
          ? ['verse', 'source_block']
          : selectedType === 'refrain'
            ? ['refrain']
            : [];
    if (wanted.length === 0) return [];
    return blocks
      .map((b, idx) => ({block: b, idx}))
      .filter((item) => wanted.includes(item.block.type));
  }, [blocks, selectedType]);

  const currentSelectedBlock =
    selectedBlockIdx !== '' ? blocks[Number(selectedBlockIdx)] || null : null;

  const moveOrder = (pos: number, dir: -1 | 1) => {
    const target = pos + dir;
    if (target < 0 || target >= orderIds.length) return;
    const copy = [...orderIds];
    [copy[pos], copy[target]] = [copy[target], copy[pos]];
    setOrderIds(copy);
  };

  const canSubmit = useMemo(() => {
    if (!selectedType || submitting) return false;
    if (selectableBlocks.length > 0 && selectedBlockIdx === '') return false;
    if (selectedType === 'categorie' && !targetCategory) return false;
    if (selectedType === 'nom_incorrect') return proposedText.trim().length >= 3;
    if (selectedType === 'ordre') return orderIds.length >= 2;
    if (mode === 'correction') return proposedText.trim().length >= 5;
    return message.trim().length >= 5;
  }, [
    selectedType,
    submitting,
    selectableBlocks.length,
    selectedBlockIdx,
    targetCategory,
    proposedText,
    orderIds.length,
    mode,
    message,
  ]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedType || !canSubmit) return;

    setSubmitting(true);
    try {
      const res = await submitReport({
        scope,
        mode: selectedType === 'nom_incorrect' || selectedType === 'ordre' ? 'correction' : mode,
        type: selectedType,
        cantiqueId: hymn?.id || (hymnId || undefined),
        cantiqueTitle: activeVersion?.title || hymn?.title,
        categoryId: categoryId || undefined,
        scopeContext: scope === 'liste-cantiques' && categoryId ? categoryId : undefined,
        languageCode: activeVersion?.language?.code,
        versionId: activeVersion?.id,
        targetIndex: selectedBlockIdx !== '' ? Number(selectedBlockIdx) : undefined,
        blockId: currentSelectedBlock?.id,
        currentText: currentSelectedBlock ? currentSelectedBlock.lines.join('\n') : undefined,
        proposedText:
          selectedType === 'categorie'
            ? targetCategory
            : proposedText.trim() || undefined,
        newOrder: selectedType === 'ordre' ? JSON.stringify(orderIds) : undefined,
        message: message.trim() || undefined,
        reporterName: reporterName.trim() || undefined,
        reporterContact: reporterContact.trim() || undefined,
        appVersion: APP_VERSION,
        platform: 'pwa',
        'cf-turnstile-response': null,
      });

      if (res.ok) {
        setSubmitted(true);
        showToast('Signalement transmis. Merci !', 'success');
      } else {
        showToast(res.error || 'Envoi impossible pour le moment.', 'error');
      }
    } catch {
      showToast('Erreur réseau lors de l’envoi du signalement.', 'error');
    } finally {
      setSubmitting(false);
    }
  };

  if (submitted) {
    return (
      <div className="mx-auto max-w-xl px-4 py-12 text-center space-y-5">
        <CheckCircle2 className="mx-auto h-12 w-12 text-[#1F6F50] dark:text-[#59C99B]" />
        <h1 className="font-display text-2xl font-bold text-[var(--text-primary)]">
          Merci pour votre contribution
        </h1>
        <p className="text-sm text-[var(--text-secondary)]">
          Votre signalement a été transmis à l’équipe de modération.
        </p>
        <button
          type="button"
          onClick={() => goBack('/')}
          className="inline-flex min-h-[46px] items-center rounded-xl bg-[var(--accent-primary)] px-6 text-sm font-semibold text-[var(--text-inverse)]"
        >
          Retourner au recueil
        </button>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-2xl px-4 py-6 sm:px-6 space-y-6">
      <div className="flex items-start gap-3">
        <button
          type="button"
          onClick={() => goBack('/')}
          className="flex min-h-[44px] min-w-[44px] shrink-0 items-center justify-center rounded-xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] text-[var(--text-primary)]"
          aria-label="Retour"
        >
          <ArrowLeft className="h-5 w-5" />
        </button>
        <div>
          <h1 className="font-display text-2xl font-bold text-[var(--text-primary)]">
            Signaler ou corriger
          </h1>
          <p className="mt-1 text-sm text-[var(--text-secondary)]">
            {hymn ? `${activeVersion?.title || hymn.title} · ` : ''}
            {SCOPE_LABELS[scope]}
          </p>
        </div>
      </div>

      <form onSubmit={handleSubmit} className="space-y-6">
        {/* Step 1: Type */}
        <section className="rounded-3xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-4 space-y-4 sm:p-5">
          <p className="text-xs font-semibold uppercase tracking-wider text-[var(--text-tertiary)]">
            1. Nature du signalement
          </p>
          <div className="grid grid-cols-2 gap-2 sm:grid-cols-3">
            {visibleTypes.map((opt) => {
              const active = selectedType === opt.id;
              return (
                <button
                  key={opt.id}
                  type="button"
                  aria-pressed={active}
                  onClick={() => {
                    setSelectedType(opt.id);
                    setSelectedBlockIdx('');
                  }}
                  className={`min-h-[44px] rounded-xl border px-3 py-2 text-left text-xs font-semibold leading-snug transition ${
                    active
                      ? 'border-[var(--accent-primary)] bg-[var(--accent-primary-soft)] text-[var(--accent-primary)]'
                      : 'border-[var(--border-soft)] bg-[var(--bg-page-alt)] text-[var(--text-secondary)] hover:border-[var(--border-strong)]'
                  }`}
                >
                  {opt.label}
                </button>
              );
            })}
          </div>
        </section>

        {/* Step 2: Details */}
        {selectedType && (
          <section className="rounded-3xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-4 space-y-4 sm:p-5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <p className="text-xs font-semibold uppercase tracking-wider text-[var(--text-tertiary)]">
                2. Précisions
              </p>

              {selectedType !== 'ordre' && selectedType !== 'nom_incorrect' && (
                <div className="flex flex-wrap rounded-xl border border-[var(--border-soft)] bg-[var(--bg-page-alt)] p-0.5 text-xs font-semibold">
                  <button
                    type="button"
                    aria-pressed={mode === 'signaler'}
                    onClick={() => setMode('signaler')}
                    className={`min-h-[44px] rounded-lg px-3 py-1 transition sm:px-3.5 ${
                      mode === 'signaler'
                        ? 'bg-[var(--bg-elevated)] text-[var(--accent-primary)] shadow-sm'
                        : 'text-[var(--text-secondary)]'
                    }`}
                  >
                    Signaler
                  </button>
                  <button
                    type="button"
                    aria-pressed={mode === 'correction'}
                    onClick={() => setMode('correction')}
                    className={`min-h-[44px] rounded-lg px-3 py-1 transition sm:px-3.5 ${
                      mode === 'correction'
                        ? 'bg-[var(--bg-elevated)] text-[var(--accent-primary)] shadow-sm'
                        : 'text-[var(--text-secondary)]'
                    }`}
                  >
                    Proposer une correction
                  </button>
                </div>
              )}
            </div>

            {selectedTypeObj && (
              <p className="rounded-xl bg-[var(--bg-page-alt)] px-3.5 py-2.5 text-xs text-[var(--text-secondary)]">
                {selectedTypeObj.hint}
              </p>
            )}

            {selectableBlocks.length > 0 && (
              <div>
                <label className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]">
                  Bloc concerné *
                </label>
                <select
                  value={selectedBlockIdx}
                  onChange={(e) => setSelectedBlockIdx(e.target.value)}
                  className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
                >
                  <option value="">— Choisir —</option>
                  {selectableBlocks.map(({block, idx}) => (
                    <option key={block.id || idx} value={idx}>
                      {block.type === 'refrain'
                        ? 'Refrain'
                        : block.type === 'comment'
                          ? `Note ${block.number || idx + 1}`
                          : `Couplet ${block.number || idx + 1}`}
                    </option>
                  ))}
                </select>
                {currentSelectedBlock && (
                  <p className="mt-2 whitespace-pre-line rounded-xl bg-[var(--bg-page-alt)] p-3 text-xs text-[var(--text-secondary)]">
                    {currentSelectedBlock.lines.join('\n')}
                  </p>
                )}
              </div>
            )}

            {selectedType === 'categorie' && (
              <div>
                <label className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]">
                  Catégorie suggérée *
                </label>
                <select
                  value={targetCategory}
                  onChange={(e) => setTargetCategory(e.target.value)}
                  className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
                >
                  <option value="">— Choisir une catégorie —</option>
                  {(catalog?.categories || [])
                    .filter((c) => c.status === 'active' && c.id !== categoryId)
                    .map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.label}
                      </option>
                    ))}
                </select>
              </div>
            )}

            {selectedType === 'ordre' && orderIds.length > 0 && (
              <div className="space-y-2">
                {orderIds.map((id, pos) => {
                  const blk = blocks.find((b) => b.id === id);
                  return (
                    <div
                      key={id}
                      className="flex items-center justify-between gap-3 rounded-xl border border-[var(--border-soft)] bg-[var(--bg-page)] px-3.5 py-2.5"
                    >
                      <div className="min-w-0 flex-1">
                        <p className="text-xs font-bold text-[var(--accent-primary)]">
                          {pos + 1}. Couplet {blk?.number || ''}
                        </p>
                        <p className="truncate text-xs text-[var(--text-secondary)]">
                          {blk?.lines?.[0] || ''}
                        </p>
                      </div>
                      <div className="flex gap-1.5">
                        <button
                          type="button"
                          disabled={pos === 0}
                          onClick={() => moveOrder(pos, -1)}
                          className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-lg border border-[var(--border-soft)] disabled:opacity-35"
                          aria-label="Monter"
                        >
                          <ArrowUp className="h-4 w-4" />
                        </button>
                        <button
                          type="button"
                          disabled={pos === orderIds.length - 1}
                          onClick={() => moveOrder(pos, 1)}
                          className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-lg border border-[var(--border-soft)] disabled:opacity-35"
                          aria-label="Descendre"
                        >
                          <ArrowDown className="h-4 w-4" />
                        </button>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}

            {(mode === 'correction' || selectedType === 'nom_incorrect') &&
              selectedType !== 'ordre' &&
              selectedType !== 'categorie' && (
                <div>
                  <label className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]">
                    {selectedType === 'nom_incorrect' ? 'Nouveau nom proposé *' : 'Texte corrigé *'}
                  </label>
                  <textarea
                    rows={4}
                    value={proposedText}
                    onChange={(e) => setProposedText(e.target.value)}
                    placeholder="Saisissez le texte exact corrigé…"
                    className="w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] p-3 text-sm text-[var(--text-primary)]"
                  />
                </div>
              )}

            {selectedType !== 'nom_incorrect' && (
              <div>
                <label className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]">
                  Description {mode === 'signaler' && selectedType !== 'ordre' ? '*' : '(optionnel)'}
                </label>
                <textarea
                  rows={3}
                  value={message}
                  onChange={(e) => setMessage(e.target.value)}
                  placeholder="Expliquez brièvement le problème constaté…"
                  className="w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] p-3 text-sm text-[var(--text-primary)]"
                />
              </div>
            )}

            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div>
                <label className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]">
                  Votre nom (optionnel)
                </label>
                <input
                  type="text"
                  value={reporterName}
                  onChange={(e) => setReporterName(e.target.value)}
                  className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
                />
              </div>
              <div>
                <label className="mb-1.5 block text-xs font-semibold text-[var(--text-secondary)]">
                  Email ou téléphone (optionnel)
                </label>
                <input
                  type="text"
                  value={reporterContact}
                  onChange={(e) => setReporterContact(e.target.value)}
                  className="min-h-[44px] w-full rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page)] px-3 text-sm text-[var(--text-primary)]"
                />
              </div>
            </div>

            <button
              type="submit"
              disabled={!canSubmit}
              className="flex min-h-[48px] w-full items-center justify-center gap-2 rounded-xl bg-[var(--accent-primary)] px-5 text-sm font-semibold text-[var(--text-inverse)] transition hover:bg-[var(--accent-primary-hover)] disabled:opacity-45"
            >
              <Send className="h-4 w-4" />
              <span>{submitting ? 'Envoi en cours…' : 'Envoyer le signalement'}</span>
            </button>
          </section>
        )}
      </form>
    </div>
  );
}
