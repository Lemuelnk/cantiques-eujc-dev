# Schéma de données, modération & API des rapports (`Cantiques EUJC`)

Ce document de référence définit l’extension du schéma canonique, le modèle de stockage backend et les types d’objets de l’API de signalement configurée pour l’application pour recevoir, valider, stocker et appliquer les signalements, corrections, ajouts et demandes de fusion.

> **Fichiers de référence associés :**
> - Schéma JSON du corpus canonique (v1.1) : [`shared/schemas/canonical-corpus.schema.json`](../shared/schemas/canonical-corpus.schema.json)
> - Schéma JSON de validation API & enregistrements backend : [`shared/schemas/report-submission.schema.json`](../shared/schemas/report-submission.schema.json)
> - Spécification résumée multiplateforme : [`shared/specs/REPORT_API.md`](../shared/specs/REPORT_API.md)

---

## 1. Cas couverts par l’application (sans redondance)

### A. Catégories & Domaines (`liste-lessons`, `liste-dimanche`, `liste-priere`, `liste-autres`)
- `nom_incorrect` : Nom de catégorie mal écrit ou incomplet.
- `categorie_manquante` : Leçon ou rubrique absente du recueil.
- `categorie_en_trop` : Catégorie en doublon ou qui n’existe pas.
- `categorie_ordre` : Mauvais ordre dans le domaine ou rubrique classée dans le mauvais domaine.

### B. Liste de cantiques d’une catégorie (`liste-cantiques`)
- `nouveau_cantique` : Cantique manquant dans la rubrique (proposer un ajout).
- `cantique_en_trop` : Cantique en doublon, inexistant ou appartenant à une autre catégorie.
- `cantique_ordre` : Numérotation erronée ou mauvais ordre dans la liste.
- `nom_incorrect` : Nom de cette catégorie incorrect.

### C. Cantique précis (`cantique`)
1. **Paroles & Blocs** *(sur la version sélectionnée)* :
   - `bloc_texte` : Texte ou orthographe incorrecte sur un couplet, refrain ou note (`verse`, `refrain`, `comment`, `source_block`).
   - `bloc_manquant` : Un ou plusieurs couplets, refrains ou notes manquants avec emplacement précis (`start`, `after:<blockId>`, `after:new:<idx>`, `end`).
   - `bloc_a_supprimer` : Un ou plusieurs blocs en trop ou doublons.
   - `blocs_melanges` : Deux ou plusieurs blocs collés ensemble (`couplet+couplet`, `refrain+couplet`, `note+couplet`, etc., découpables en `N >= 2` parties).
   - `bloc_type_incorrect` : Mauvais type attribué au bloc (`verse` ↔ `refrain` ↔ `comment`).
   - `ordre` : Mauvais ordre des blocs (couplets, refrains et notes inclus).
2. **Langue & Versions** :
   - `mauvaise_langue` : Mauvaise langue identifiée sur la version affichée.
   - `version_mal_rattachee` : Cette version linguistique appartient à un autre cantique (à rattacher ailleurs ou détacher comme cantique distinct).
   - `fusion_cantique` : Ce cantique entier est une version dans une langue X d’un autre cantique existant (demande de fusion).
   - `nouvelle_version` : Proposer une traduction / version manquante pour ce cantique.
3. **Titre, N° & Classement** :
   - `titre` : Titre mal écrit, incomplet ou premier vers pris à tort comme titre.
   - `numero` : Numéro ou référence erronée / manquante.
   - `categorie` : Cantique classé dans la mauvaise catégorie.
   - `cantiques_melanges` : Deux cantiques mélangés dans une même entrée (à scinder).
   - `cantique_doublon` : Cantique en doublon ou inexistant.

### D. Soumissions globales & Technique (`global`)
- `nouveau_cantique` : Proposer un nouveau cantique complet.
- `categorie_manquante` : Proposer une nouvelle catégorie.
- `audio_melodie` : Proposer un lien audio de référence ou signaler une erreur de mélodie.
- `bug_technique` : Problème d’affichage, de recherche, de partage PNG ou de mode hors ligne.
- `autre` : Autre remarque ou suggestion.

---

## 2. Extension du schéma des corpus canoniques (`1.0` → `1.1`)

Référence : [`shared/schemas/canonical-corpus.schema.json`](../shared/schemas/canonical-corpus.schema.json).

Le schéma canonique reste 100 % rétrocompatible avec la version `1.0` et ajoute la traçabilité des **fusions**, **scissions**, **déplacements de versions** et **redirections d’identifiants** (pour préserver les favoris locaux, l’historique et les URL partagées).

### A. Provenance de fusion et scission sur `Hymn`
```ts
export interface MergeProvenance {
  source_hymn_id: string;
  source_category_id?: string;
  source_title?: string;
  version_ids?: string[];
  merged_at: string; // ISO 8601
  report_id?: string;
}

export interface SplitProvenance {
  source_hymn_id: string;
  source_category_id?: string;
  split_at: string; // ISO 8601
  report_id?: string;
}

export interface HymnV11 {
  schema_version?: '1.0' | '1.1';
  id: string;
  title: string;
  status?: string;
  aliases?: string[];             // Anciens hymn.id fusionnés dans cette entrée
  merged_from?: MergeProvenance[];
  split_from?: SplitProvenance;
  versions: HymnVersionV11[];
}
```

### B. Provenance et revue sur `HymnVersion`
```ts
export interface HymnVersionV11 {
  id: string;
  language: {
    code: string;
    label: string;
    status?: 'confirmed' | 'auto' | 'corrected';
    detection?: string;
  };
  title?: string;
  source?: {
    file?: string;
    position?: number | null;
    number?: string | number | null;
    section?: string;
    reference?: string | null;
    updated_from?: string;
  };
  taxonomy?: Record<string, unknown>;
  content: ContentBlock[];
  moved_from?: {
    source_hymn_id: string;
    source_category_id?: string;
    moved_at: string;
    report_id?: string;
  };
  moderation?: {
    last_reviewed_at?: string;
    resolved_report_ids?: string[];
  };
}
```

### C. Table de redirection au niveau du corpus (`redirects[]`)
```ts
export interface HymnRedirect {
  from_hymn_id: string;
  from_category_id?: string;
  to_hymn_id: string;
  to_category_id?: string;
  reason: 'merged' | 'moved_category' | 'deduplicated';
  updated_at: string;
  report_id?: string;
}
```

---

## 3. Stockage et workflow de traitement backend (`ReportRecord`)

Référence : [`shared/schemas/report-submission.schema.json`](../shared/schemas/report-submission.schema.json) (`$defs.ReportRecord`).

```ts
export type ReportWorkflowStatus =
  | 'pending'
  | 'triaged'
  | 'in_review'
  | 'approved'
  | 'applied'
  | 'rejected'
  | 'duplicate';

export type CorpusPatchOpType =
  | 'update_block_lines'
  | 'insert_block'
  | 'delete_block'
  | 'split_block'
  | 'change_block_type'
  | 'reorder_blocks'
  | 'update_version_language'
  | 'move_version_to_hymn'
  | 'detach_version_as_hymn'
  | 'merge_hymns'
  | 'add_hymn_version'
  | 'update_hymn_metadata'
  | 'move_hymn_category'
  | 'split_hymn'
  | 'delete_hymn'
  | 'create_hymn'
  | 'rename_category'
  | 'create_category'
  | 'delete_category'
  | 'reorder_categories'
  | 'add_audio_track'
  | 'remove_audio_track';

export interface CorpusPatchOperation {
  op: CorpusPatchOpType;
  categoryId?: string;
  hymnId?: string;
  versionId?: string;
  blockId?: string;
  targetHymnId?: string;
  targetCategoryId?: string;
  payload?: Record<string, unknown>;
}

export interface AudioSubmissionMeta {
  variant?: 'vocal' | 'instrumental' | 'choir' | 'accompaniment' | 'other';
  title?: string;
  attribution?: string;
  durationSec?: number;          // 1..7200
  mimeType?: string;
  sizeBytes?: number;            // 1..26214400 (25 Mo)
  originalFileName?: string;
  rightsConfirmed?: boolean;
}

export interface ReportRecord {
  id: string;                        // UUID v4 généré par le serveur
  schemaVersion: '2.0.0';
  status: ReportWorkflowStatus;
  priority: 'low' | 'normal' | 'high';
  dedupFingerprint: string;          // Hash(scope + type + cantiqueId + versionId + blockId + targetHymnId)
  duplicateCount: number;            // Incrémenté si plusieurs utilisateurs signalent le même élément
  createdAt: string;
  updatedAt: string;
  submission: ReportSubmissionInput;
  audioUrl?: string;                 // URL HTTPS R2 (quarantaine puis catalogue public après promotion)
  audioR2Key?: string;               // pending-reports/<env>/<reportId>.<ext> puis cantiques/...
  audioMeta?: AudioSubmissionMeta;
  resolution?: {
    reviewedBy?: string;
    reviewedAt?: string;
    reviewNote?: string;
    patchOperations?: CorpusPatchOperation[];
    appliedBatchId?: string;
  };
}
```

### Exemple de traitement d’une fusion (`fusion_cantique`)
1. L’API reçoit `scope: "cantique"`, `type: "fusion_cantique"`, `cantiqueId: A`, `targetHymnId: B`, `expectedLanguage: "lua"`.
2. Le rapport est enregistré avec `status: "pending"` et une empreinte `dedupFingerprint`.
3. À l’approbation par la modération, le backend génère les opérations atomiques :
   - `merge_hymns` : déplace les versions de `A` vers `B` (avec `language.code = expectedLanguage`, `language.status = "corrected"` et `moved_from`), ajoute `A` dans `B.aliases` et `B.merged_from`.
   - `delete_hymn` + entrée dans `redirects[]` (`A → B`, `reason: "merged"`).

---

## 4. Objets API pour la réception et la validation (`POST /api/cantiques-reports`)

### A. Payload entrant (`ReportSubmissionInput`)
```ts
export type PlatformClient = 'pwa' | 'android' | 'ios';
export type BlockRole = 'verse' | 'refrain' | 'comment' | 'source_block';
export type CanonicalLanguage = 'fr' | 'sw' | 'lua' | 'ln' | 'autres';
export type DuplicateReason = 'duplicate' | 'nonexistent' | 'wrong_category' | 'standalone';

export interface TargetBlockRef {
  index: number;
  blockId?: string;
  blockType?: BlockRole;
  currentText?: string;
}

export interface MissingBlockProposal {
  expectedBlockType: BlockRole;
  insertPosition: string; // 'start' | 'end' | 'after:<blockId>' | 'after:new:<idx>'
  proposedText?: string;
}

export interface SplitBlockPart {
  blockType: BlockRole;
  text?: string;
}

export interface BlockSplitConfig {
  firstType: BlockRole;
  secondType: BlockRole;
  parts?: SplitBlockPart[]; // >= 2 parties (rétrocompatible avec firstType/secondType)
  splitAtLine?: number;
}

export interface ReportSubmissionInput {
  scope:
    | 'cantique'
    | 'liste-lessons'
    | 'liste-cantiques'
    | 'liste-dimanche'
    | 'liste-priere'
    | 'liste-autres'
    | 'global';
  mode: 'signaler' | 'correction' | 'ajout';
  type: ReportType;

  // Contexte cible
  cantiqueId?: string;
  cantiqueTitle?: string;
  cantiqueNumber?: string;
  categoryId?: string;
  categoryLabel?: string;
  domainId?: 'lessons' | 'sunday' | 'prayer' | 'a-classer';
  scopeContext?: string;
  languageCode?: string;
  versionId?: string;

  // Bloc(s) ciblé(s)
  targetIndex?: number;
  blockId?: string;
  blockType?: BlockRole;
  currentText?: string;
  targetBlocks?: TargetBlockRef[];

  // Propositions structurées
  proposedText?: string;
  proposedTitle?: string;
  proposedNumber?: string;
  expectedLanguage?: CanonicalLanguage;
  expectedBlockType?: BlockRole;
  insertPosition?: string;         // 'start' | 'end' | 'after:<blockId>' | 'after:new:<idx>'
  missingBlocks?: MissingBlockProposal[];
  splitConfig?: BlockSplitConfig;
  targetCategory?: string;
  targetDomain?: 'lessons' | 'sunday' | 'prayer' | 'a-classer';
  targetHymnId?: string;
  targetHymnTitle?: string;
  duplicateReason?: DuplicateReason;
  newOrder?: string;               // JSON.stringify(string[])
  audioMeta?: AudioSubmissionMeta;

  // Auteur & métadonnées client
  message?: string;
  reporterName?: string;
  reporterContact?: string;
  appVersion: string;
  platform: PlatformClient;
  'cf-turnstile-response'?: string | null;
}
```

### B. Règles de validation conditionnelle côté serveur

| `type` | Champs requis / contrôles backend |
| --- | --- |
| `bloc_texte` | `cantiqueId`, `versionId`, `targetIndex >= 0` ; en `correction` : `proposedText` (≥ 3 car.), en `signaler` : `message` (≥ 5 car.) |
| `bloc_manquant` | `cantiqueId`, `versionId`, et soit `missingBlocks[]` (≥ 1 élément avec `expectedBlockType`, `insertPosition`, et si `ajout` : `proposedText` ≥ 3 car. sur chaque élément ; si `signaler` : `message` ≥ 5 car.), soit champs unitaires `expectedBlockType`, `insertPosition` + `proposedText` (≥ 3 car.) / `message` (≥ 5 car.) |
| `bloc_a_supprimer` | `cantiqueId`, `versionId`, et soit `targetBlocks[]` (≥ 1 élément avec `index >= 0` ou `blockId`), soit `targetIndex >= 0` |
| `blocs_melanges` | `cantiqueId`, `versionId`, `targetIndex >= 0`, (`splitConfig.parts[]` avec `>= 2` éléments `{ blockType, text? }` ou `splitConfig.firstType` + `splitConfig.secondType` ; et si textes fournis, `parts[i].text` ou `proposedText` séparé par `---` avec `>= 2` parties non vides) |
| `bloc_type_incorrect` | `cantiqueId`, `versionId`, `targetIndex >= 0`, `expectedBlockType` ≠ `blockType` |
| `ordre` | `cantiqueId`, `versionId`, `newOrder` (tableau JSON valide d’au moins 2 IDs) |
| `mauvaise_langue` | `cantiqueId`, `versionId`, `expectedLanguage` ≠ `languageCode` |
| `version_mal_rattachee` | `cantiqueId`, `versionId`, et (`duplicateReason === 'standalone'` ou `targetHymnId` ou `message` ≥ 5 car.) |
| `fusion_cantique` | `cantiqueId`, `expectedLanguage`, et (`targetHymnId` ≠ `cantiqueId` ou `message` ≥ 5 car.) |
| `nouvelle_version` | `cantiqueId`, `expectedLanguage`, `proposedText` (≥ 10 car.) |
| `titre` | `cantiqueId` ; en `correction` : `proposedText` (≥ 2 car.), sinon `message` (≥ 5 car.) |
| `numero` | `cantiqueId` ; en `correction` : `proposedNumber` (≥ 1 car.), sinon `message` (≥ 5 car.) |
| `categorie` | `cantiqueId`, `targetCategory` |
| `cantiques_melanges` | `cantiqueId`, et (`targetIndex >= 0` ou `message` ≥ 5 car.) |
| `cantique_doublon` | `cantiqueId`, `duplicateReason` (`duplicate` \| `nonexistent`) + (`targetHymnId` ou `message` ≥ 5 car.) |
| `nom_incorrect` | (`categoryId` ou `targetCategory`), + (`proposedText` ≥ 2 car. en `correction` ou `message` ≥ 5 car.) |
| `categorie_manquante` | `targetDomain`, `proposedText` (≥ 2 car.) |
| `categorie_en_trop` | `targetCategory`, `duplicateReason` (`duplicate` \| `nonexistent`) |
| `categorie_ordre` | `newOrder` (≥ 2 IDs) ou (`targetCategory` + `targetDomain`) |
| `cantique_en_trop` | `categoryId`, (`targetHymnId` ou `message` ≥ 5 car.), et si `duplicateReason === 'wrong_category'` alors `targetCategory` |
| `cantique_ordre` | `categoryId`, et (`targetHymnId` + (`proposedNumber` ou `message` ≥ 5 car.)) ou `message` ≥ 5 car. |
| `nouveau_cantique` | `targetCategory`, `expectedLanguage`, `proposedTitle` (≥ 2 car.), `proposedText` (≥ 10 car.) |
| `audio_melodie` | Soit en JSON : `proposedText` (≥ 5 car.) ou `message` (≥ 5 car.) ; soit en `multipart/form-data` (`payload` JSON + `file`) : `audioMeta.rightsConfirmed === true`, fichier `<= 25 Mo` (`26 214 400` octets, sinon `413`) avec validation conjointe extension + MIME + en-tête binaire (`mp3`, `m4a`, `aac`, `ogg`, `opus`, `wav`, `flac`, `webm`, sinon `415`). Stockage initial en quarantaine R2 `pending-reports/<env>/<reportId>.<ext>` (`Content-Disposition: attachment`, `Cache-Control: private, no-store`), puis promotion Admin via `POST ?action=audio_promote` vers `cantiques/<categoryId>/<hymnId>/<versionId>/<trackId>.<ext>` avant `apply_direct`. |
| `bug_technique` / `autre` | `message` (≥ 5 car.) |

### C. Réponse normalisée de l’API (`ReportSubmissionResponse`)
```ts
export interface ReportSubmissionResponse {
  ok: boolean;
  reportId?: string;
  status?: 'pending' | 'duplicate';
  duplicateOf?: string;
  error?: string;
  validationErrors?: Array<{
    field: string;
    message: string;
  }>;
}
```
- **`201 Created`** : `{ ok: true, reportId, status }`.
- **`400 Bad Request`** : `{ ok: false, error, validationErrors }`.
- **`403 Forbidden` / `429 Too Many Requests`** : échec Turnstile (ou hostname invalide) ou limitation de débit.
- **`413 Payload Too Large` / `415 Unsupported Media Type`** : fichier audio supérieur à `25 Mo` ou signature/MIME/extension non autorisée.
