# Guide complet de configuration DEV, API, Admin & Bascule PROD

Ce document rassemble la configuration **étape par étape** des environnements de développement et de production pour **Cantiques EUJC** et le site **LNK Studio** (qui héberge l’API de réception des signalements et l’interface d’administration avec automatisation des corrections).

> **Socle actif dans `cantiques-eujc-dev` :**
> - `src/services/reportService.ts` lit `VITE_REPORT_API_ENDPOINT` et `VITE_TURNSTILE_SITE_KEY` (avec bascule automatique vers `https://dev.lnk-studio.com/api/cantiques-reports` sur les domaines DEV).
> - `src/features/ReportPage.tsx` intègre le widget **Cloudflare Turnstile** (`src/ui/TurnstileWidget.tsx`) avec thème clair/sombre synchronisé et jeton transmis dans `'cf-turnstile-response'`.
> - `.github/workflows/ci-data-sync.yml` régénère et valide automatiquement `shared/data/*` et `public/data/*` dès qu’un fichier canonique est modifié par l’Admin.
> - `src/services/catalogService.ts` et `src/features/HymnPage.tsx` gèrent les `aliases[]` et `redirects[]` après fusion ou déplacement d’un cantique.

---

## 1. Cartographie des environnements (DEV vs PROD)

Il est impératif de garder une **isolation totale** entre la préproduction (`dev`) et la production (`prod`) : domaines, bases de données, secrets et dépôts GitHub ne doivent jamais se croiser.

| Composant | Environnement **DEV (Tests)** | Environnement **PROD (Public)** |
| --- | --- | --- |
| **Appli — Dépôt GitHub** | `Lemuelnk/cantiques-eujc-dev` | `Lemuelnk/cantiques-eujc` |
| **Appli — Cloudflare Pages** | `cantiques-eujc-dev` | `cantiques-eujc` |
| **Appli — Domaine** | `https://dev-cantiques-eujc.lnk-studio.com` | `https://cantiques-eujc.lnk-studio.com` |
| **Site & Admin — Dépôt GitHub** | `Lnk-studio-dev` | Dépôt prod `lnk-studio` |
| **Site & Admin — Cloudflare Pages** | `lnk-studio-dev` | Projet prod `lnk-studio` |
| **Site & Admin — Domaine** | `https://dev.lnk-studio.com` | `https://lnk-studio.com` |
| **Endpoint API Signalements** | `POST https://dev.lnk-studio.com/api/cantiques-reports` | `POST https://lnk-studio.com/api/cantiques-reports` |
| **Page Admin** | `https://dev.lnk-studio.com/admin/cantiques` | `https://lnk-studio.com/admin/cantiques` |
| **Base de données** | Cloudflare D1 `cantiques-reports-dev` | Cloudflare D1 `cantiques-reports-prod` |
| **Indexation moteurs** | Bloquée (`noindex, nofollow`) | Autorisée |

---

## 2. Étape 1 — Configuration GitHub

### 2.1 Autoriser Cloudflare Pages sur les deux dépôts DEV
Sur GitHub (**Settings → Applications → Installed GitHub Apps → Cloudflare Pages → Configure**) :
1. Si vous utilisez *Only select repositories*, vérifiez que les deux dépôts suivants sont cochés :
   - `cantiques-eujc-dev`
   - `Lnk-studio-dev`
2. Vérifiez que la branche principale active (ex. `main`) existe sur chaque dépôt et contient au moins un commit depuis l’association avec Cloudflare.

### 2.2 Créer un Token GitHub dédié à l’automatisation (côté Admin uniquement)
Pour que la page Admin sur `dev.lnk-studio.com` puisse modifier, valider, fusionner ou supprimer des entrées directement dans les fichiers JSON du recueil (`legacy-pwa/app/data/canonical/*.json`) :

1. Aller sur GitHub : **Settings → Developer settings → Personal access tokens → Fine-grained tokens → Generate new token**.
2. Paramètres recommandés pour le token **DEV** :
   - **Token name** : `lnk-studio-admin-cantiques-dev`
   - **Expiration** : 90 jours (ou selon votre politique)
   - **Repository access** : *Only select repositories* → sélectionner **uniquement `cantiques-eujc-dev`** (jamais `cantiques-eujc` pendant les tests !).
   - **Repository permissions** :
     - `Contents` : **Read and write** (lire les JSON canoniques, créer une branche ou commiter le JSON patché).
     - `Pull requests` : **Read and write** (ouvrir une PR automatique de modération si mode PR choisi).
     - `Metadata` : **Read-only** (obligatoire par défaut).
3. Copier le token généré et le stocker **uniquement** dans les variables secrètes de Cloudflare (`lnk-studio-dev`), jamais dans le code source ni dans le frontend React.
4. En **PROD**, vous créerez un **second** token (`lnk-studio-admin-cantiques-prod`) limité uniquement au dépôt `cantiques-eujc`.

---

## 3. Étape 2 — Configuration Cloudflare (Pages, DNS, Turnstile, D1, Access)

### 3.1 Projet Cloudflare Pages `cantiques-eujc-dev` (Application PWA)
Dans **Cloudflare Dashboard → Workers & Pages → `cantiques-eujc-dev` → Settings** :

1. **Builds & deployments** :
   - **Production branch** : `main` (ou le nom exact de votre branche de dev).
   - **Build command** : `npm install && npm run build` *(si vous utilisez Bun : `bun install && bun run build`, car `bun.lock` est présent)*.
   - **Build output directory** : `dist`
   - **Root directory** : *(vide / racine)*
2. **Environment variables (Production & Preview)** :
   - `NODE_VERSION` = `22` *(obligatoire pour `vite@^8` et `typescript@^6`)*
   - `VITE_APP_ENV` = `development`
   - `VITE_REPORT_API_ENDPOINT` = `https://dev.lnk-studio.com/api/cantiques-reports`
   - `VITE_TURNSTILE_SITE_KEY` = `<SITE_KEY_DEV>` *(voir § 3.4)*
3. **Custom domains** :
   - Ajouter `dev-cantiques-eujc.lnk-studio.com` (Cloudflare crée automatiquement le CNAME sur la zone `lnk-studio.com`).
4. **Règle d’en-tête HTTP recommandée (optionnel mais propre)** :
   - Ajouter `X-Robots-Tag: noindex, nofollow` sur `dev-cantiques-eujc.lnk-studio.com` via Transform Rules ou `public/_headers`.

> **Important (Routage SPA Cloudflare Pages) :**
> Ne créez **pas** de règle `/* /index.html 200` dans `_redirects` (elle provoque des boucles sur Cloudflare Pages) et ne mettez **pas** de fichier `404.html` dans `public/`. Tant qu’il n’y a pas de `404.html` dans `dist/`, Cloudflare Pages renvoie automatiquement `/index.html` pour toutes les routes SPA (`/cantique/...`, `/signaler`, etc.).

---

### 3.2 Projet Cloudflare Pages `lnk-studio-dev` (Site web + API + Page Admin)
Dans **Cloudflare Dashboard → Workers & Pages → `lnk-studio-dev`** :

1. **Domaine personnalisé** : ajouter `dev.lnk-studio.com`.
2. **Base de données Cloudflare D1** :
   - Aller dans **Storage & Databases → D1 SQL Database → Create** :
     - Nom DEV : `cantiques-reports-dev`
     - (Plus tard pour PROD : `cantiques-reports-prod`)
   - Dans **`lnk-studio-dev` → Settings → Bindings → Add → D1 Database** :
     - Variable name : `DB`
     - D1 database : `cantiques-reports-dev`
3. **Variables d’environnement et Secrets sur `lnk-studio-dev`** :

| Variable / Secret | Type | Valeur DEV | Rôle |
| --- | --- | --- | --- |
| `APP_ENV` | Plaintext | `development` | Identifie l’environnement |
| `ALLOWED_ORIGINS` | Plaintext | `https://dev-cantiques-eujc.lnk-studio.com,http://localhost:3000` | Origines CORS autorisées (+ `*.pages.dev` en test si besoin) |
| `GITHUB_OWNER` | Plaintext | `Lemuelnk` | Propriétaire du dépôt cible |
| `GITHUB_REPO` | Plaintext | `cantiques-eujc-dev` | Dépôt cible des corrections auto |
| `GITHUB_BASE_BRANCH` | Plaintext | `main` | Branche de base du recueil |
| `GITHUB_TOKEN` | **Secret** | `github_pat_...` (token DEV § 2.2) | Écriture dans `cantiques-eujc-dev` |
| `TURNSTILE_SECRET_KEY` | **Secret** | `<SECRET_KEY_DEV>` | Vérification anti-bot côté serveur |
| `CANONICAL_CATALOG_URL` | Plaintext | `https://dev-cantiques-eujc.lnk-studio.com/data/catalog.json` | Permet à l’Admin de parcourir les cantiques en direct |
| `ADMIN_WEBHOOK_SECRET` | **Secret** | Chaîne aléatoire 32+ octets | Optionnel : sécurise le webhook GitHub Action → Admin (`applied`) |

*(Note : si vous n’utilisez pas Cloudflare Zero Trust devant `/admin`, ajoutez aussi `ADMIN_PASSWORD_HASH` / `SESSION_SECRET`, mais Cloudflare Access reste fortement recommandé — voir § 3.5.)*

---

### 3.3 DNS sur la zone `lnk-studio.com`
Vérifier dans **Cloudflare → `lnk-studio.com` → DNS → Records** :

| Type | Name | Target | Proxy | Environnement |
| --- | --- | --- | --- | --- |
| `CNAME` | `dev-cantiques-eujc` | `cantiques-eujc-dev.pages.dev` | Proxied (orange) | Appli DEV |
| `CNAME` | `dev` | `lnk-studio-dev.pages.dev` | Proxied (orange) | Site + Admin DEV |
| `CNAME` | `cantiques-eujc` | `cantiques-eujc.pages.dev` | Proxied (orange) | Appli PROD |

---

### 3.4 Configuration Cloudflare Turnstile (Anti-spam)
La clé actuellement visible dans le code est `0x4AAAAAAEQr5WmuslOhzvrn`.

Dans **Cloudflare Dashboard → Turnstile** :
1. **Option recommandée (clé dédiée DEV)** :
   - Créer un widget `Cantiques EUJC - DEV` (mode *Managed* ou *Invisible*).
   - **Hostname Management** : ajouter `dev-cantiques-eujc.lnk-studio.com`, `dev.lnk-studio.com`, `localhost` et éventuellement `cantiques-eujc-dev.pages.dev`.
   - Copier la **Site Key** dans `VITE_TURNSTILE_SITE_KEY` (`cantiques-eujc-dev`) et la **Secret Key** dans `TURNSTILE_SECRET_KEY` (`lnk-studio-dev`).
2. **En tests automatisés / local uniquement**, Cloudflare fournit des clés de test officielles :
   - Site Key toujours valide : `1x00000000000000000000AA`
   - Secret Key toujours valide : `1x0000000000000000000000000000000AA`
   - Secret Key qui force un échec (pour tester l’erreur `403`) : `2x0000000000000000000000000000000AA`
3. **Côté API (`POST /api/cantiques-reports`)** :
   - Appeler `https://challenges.cloudflare.com/turnstile/v0/siteverify` avec `secret` (`TURNSTILE_SECRET_KEY`) et `response` (`payload['cf-turnstile-response']`).
   - Rejeter (`403`) si `success !== true` ou si le `hostname` retourné ne fait pas partie des origines autorisées.

---

### 3.5 Sécurisation de la page Admin (`/admin`) avec Cloudflare Zero Trust (Access)
La solution la plus robuste et rapide à maintenir pour protéger `https://dev.lnk-studio.com/admin` et `https://dev.lnk-studio.com/api/admin/*` :

1. Aller dans **Cloudflare Zero Trust → Access → Applications → Add an application → Self-hosted**.
2. **Application domain** :
   - Subdomain : `dev` · Domain : `lnk-studio.com` · Path : `admin`
   - Ajouter un deuxième chemin ou une deuxième règle pour `dev.lnk-studio.com/api/admin`.
3. **Policy** :
   - Action : `Allow`
   - Include → `Emails` : ajouter uniquement vos adresses administrateur (ex. `contact@lnk-studio.com`, votre adresse personnelle).
4. **Authentication** : activer *One-time PIN* (code par e-mail) ou *Google / GitHub Login*.
5. **Côté backend `/api/admin/*`** :
   - Vérifier la présence et la signature JWT de l’en-tête `Cf-Access-Jwt-Assertion` envoyé par Cloudflare Access afin d’enregistrer l’identifiant du modérateur (`reviewedBy`) dans chaque action d’audit.
   - *(En parallèle, bloquer toute requête `/api/admin/*` sans JWT valide, même si quelqu’un accède à l’URL brute `*.pages.dev`.)*

---

## 4. Étape 3 — Ce qu’il faut implémenter sur le site `Lnk-studio-dev`

Cette section décrit tout ce qui doit exister sur **`Lnk-studio-dev`** (`dev.lnk-studio.com`) pour recevoir, trier, modifier, valider, supprimer les signalements et automatiser les corrections.

### 4.1 Schéma de base de données (Cloudflare D1 / SQLite)

```sql
-- 1. Table principale des signalements & propositions (alignée sur ReportRecord)
CREATE TABLE IF NOT EXISTS cantiques_reports (
  id TEXT PRIMARY KEY,                     -- UUID v4
  schema_version TEXT NOT NULL DEFAULT '2.0.0',
  status TEXT NOT NULL DEFAULT 'pending',  -- pending | triaged | in_review | approved | applied | rejected | duplicate
  priority TEXT NOT NULL DEFAULT 'normal', -- low | normal | high
  dedup_fingerprint TEXT NOT NULL,
  duplicate_count INTEGER NOT NULL DEFAULT 1,

  -- Champs clés indexés pour filtrage rapide dans l'admin
  scope TEXT NOT NULL,
  mode TEXT NOT NULL,
  type TEXT NOT NULL,
  cantique_id TEXT,
  cantique_title TEXT,
  cantique_number TEXT,
  category_id TEXT,
  domain_id TEXT,
  language_code TEXT,
  version_id TEXT,
  target_hymn_id TEXT,
  platform TEXT NOT NULL,
  app_version TEXT NOT NULL,

  -- Payload complet validé (ReportSubmissionInput JSON)
  submission_json TEXT NOT NULL,

  -- Données éventuellement modifiées par l'admin avant application
  edited_submission_json TEXT,
  patch_operations_json TEXT,              -- CorpusPatchOperation[] prêt à appliquer

  -- Modération & traçabilité
  reviewed_by TEXT,
  reviewed_at TEXT,
  review_note TEXT,
  applied_batch_id TEXT,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_reports_status_created ON cantiques_reports(status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_reports_fingerprint ON cantiques_reports(dedup_fingerprint, status);
CREATE INDEX IF NOT EXISTS idx_reports_cantique ON cantiques_reports(cantique_id);

-- 2. Lots d'application automatique vers GitHub (PR ou commits)
CREATE TABLE IF NOT EXISTS cantiques_patch_batches (
  id TEXT PRIMARY KEY,                     -- ex: batch-2026-11-24-001
  environment TEXT NOT NULL,               -- development | production
  target_repo TEXT NOT NULL,               -- Lemuelnk/cantiques-eujc-dev
  branch_name TEXT NOT NULL,
  commit_sha TEXT,
  pr_number INTEGER,
  pr_url TEXT,
  status TEXT NOT NULL,                    -- queued | pr_open | merged | failed
  operations_count INTEGER NOT NULL,
  report_ids_json TEXT NOT NULL,
  error_message TEXT,
  created_by TEXT NOT NULL,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL
);

-- 3. Journal d'audit complet (modifications, validations, suppressions, éditions directes)
CREATE TABLE IF NOT EXISTS cantiques_moderation_audit (
  id TEXT PRIMARY KEY,
  report_id TEXT,                          -- NULL si correction manuelle directe sans signalement
  actor TEXT NOT NULL,                     -- email Cloudflare Access
  action TEXT NOT NULL,                    -- created | edited | approved | rejected | duplicate | applied | deleted | direct_patch
  before_json TEXT,
  after_json TEXT,
  note TEXT,
  created_at TEXT NOT NULL
);
```

---

### 4.2 API Backend à déployer sur `Lnk-studio-dev`

#### A. Endpoint public — Réception des signalements
- **`POST /api/cantiques-reports`**
  1. Vérifier `Origin` contre `ALLOWED_ORIGINS` + répondre proprement au preflight `OPTIONS` (CORS).
  2. Vérifier le token Turnstile (`cf-turnstile-response`) auprès de Cloudflare.
  3. Appliquer un rate-limit par IP (ex. max 15 envois / 10 min par IP).
  4. Valider le JSON entrant selon `shared/schemas/report-submission.schema.json` et la matrice conditionnelle de `docs/SCHEMA_ET_API_RAPPORTS.md` (§ 4.B).
  5. Calculer `dedupFingerprint` = SHA-256 de `${scope}|${type}|${cantiqueId}|${versionId}|${blockId}|${targetHymnId}|${proposedTitle}|${proposedText}`.
  6. Si un enregistrement non clôturé (`pending`, `triaged`, `in_review`, `approved`) possède déjà le même `dedupFingerprint` :
     - Incrémenter `duplicate_count = duplicate_count + 1`, mettre à jour `updated_at`.
     - Retourner `201 Created` avec `{ ok: true, reportId: existingId, status: "duplicate", duplicateOf: existingId }`.
  7. Sinon insérer une nouvelle ligne (`status: "pending"`) et retourner `201 Created` avec `{ ok: true, reportId, status: "pending" }`.

#### B. Endpoints protégés Admin (`/api/admin/cantiques-reports*`)
Tous protégés par `Cf-Access-Jwt-Assertion` :

| Méthode & Route | Rôle |
| --- | --- |
| `GET /api/admin/cantiques-reports` | Liste paginée avec filtres (`status`, `scope`, `type`, `categoryId`, `priority`, `q`) + compteurs par statut |
| `GET /api/admin/cantiques-reports/:id` | Détail d’un signalement + données actuelles du cantique/catégorie récupérées depuis GitHub + suggestions de patch auto-générées |
| `PATCH /api/admin/cantiques-reports/:id` | **Modifier** le texte proposé, le type, la langue cible, l’opération de patch, la priorité, le statut ou la note admin (journalisé dans `cantiques_moderation_audit`) |
| `DELETE /api/admin/cantiques-reports/:id` | **Supprimer** un signalement (spam/erreur) avec trace dans `cantiques_moderation_audit` |
| `POST /api/admin/cantiques-reports/:id/apply` | **Valider & automatiser** un signalement précis vers GitHub (`cantiques-eujc-dev`) |
| `POST /api/admin/cantiques-reports/apply-batch` | **Valider & automatiser** plusieurs signalements approuvés en un seul commit / une seule PR |
| `POST /api/admin/cantiques-direct-patch` | **Créer & appliquer une correction directe depuis l’Admin** sans attendre de signalement utilisateur (ex. corriger un couplet, fusionner deux cantiques, renommer une catégorie) |
| `GET /api/admin/cantiques-catalog` | Proxy lecture sur `cantiques-eujc-dev` (catégories & cantiques) pour alimenter le sélecteur de correction directe dans l’Admin |
| `POST /api/admin/cantiques-batches/webhook` | Optionnel : appelé par GitHub Actions après fusion pour passer les signalements du lot de `approved` à `applied` |

---

### 4.3 Comment fonctionne le système d’automatisation (Admin → GitHub → Cloudflare Pages)

Pour garantir qu’aucune modification automatique ne casse la PWA, **l’Admin ne modifie pas `public/data/` directement**. Il patche la **source de vérité** (`legacy-pwa/app/data/canonical/*.json`), et le pipeline du dépôt régénère le reste :

```text
[Page Admin dev.lnk-studio.com (HTML5 / CSS3 / JS Vanilla)]
   │  1. Clic sur "Valider & Appliquer" (en 1 clic) ou "Correction directe"
   ▼
[Cloudflare Pages Functions sur Lnk-studio-dev]
   │  2. Traduit le signalement (ou l'édition admin) en CorpusPatchOperation[]
   │  3. Lit les JSON canoniques cibles via GitHub Contents API (cantiques-eujc-dev)
   │  4. Applique le patch en mémoire (blocs, titres, fusion aliases/merged_from/redirects, etc.)
   │  5. Vérifie l'intégrité JSON (IDs uniques, versions non vides, types de blocs valides)
   │  6. Commit direct en 1 clic sur `main` (avec le SHA du fichier pour éviter tout conflit)
   ▼
[GitHub Actions `.github/workflows/ci-data-sync.yml` sur cantiques-eujc-dev]
   │  7. Exécute automatiquement :
   │     - `npm run data:build` (régénère shared/data/* + public/data/*)
   │     - `npm run data:validate` (contrôle les 37 corpus et index)
   │     - commit `[skip ci]` des données dérivées + `npm run lint && npm run build`
   │     - appel du secret `CLOUDFLARE_DEPLOY_HOOK` pour déclencher Cloudflare Pages
   ▼
[Cloudflare Pages `cantiques-eujc-dev`]
   │  8. Déploie automatiquement la nouvelle version sur dev-cantiques-eujc.lnk-studio.com
   │  9. Met à jour les signalements concernés à `status = "applied"` dans D1
```

#### Opérations supportées par le moteur de patch automatique (`CorpusPatchOperation`)
Le moteur côté `Lnk-studio-dev` doit savoir traduire chaque `type` du signalement en patch JSON canonique :

1. **Paroles & blocs** :
   - `bloc_texte` → `update_block_lines` (remplace `lines` du bloc ciblé).
   - `bloc_manquant` → `insert_block` (insère un bloc `verse`/`refrain`/`comment` à `start`, `end` ou `after:<blockId>`).
   - `bloc_a_supprimer` → `delete_block` (supprime le bloc et réindexe proprement).
   - `blocs_melanges` → `split_block` (scinde un bloc en 2 selon `splitConfig` et `splitAtLine`).
   - `bloc_type_incorrect` → `change_block_type` (`verse` ↔ `refrain` ↔ `comment`).
   - `ordre` → `reorder_blocks` (réordonne `content[]` selon `newOrder`).
2. **Langues & fusions** :
   - `mauvaise_langue` → `update_version_language` (`language.code`, `language.label`, `language.status = 'corrected'`).
   - `fusion_cantique` → `merge_hymns` + `delete_hymn` + entrée dans `redirects[]` (`from_hymn_id → to_hymn_id`, `aliases[]`, `merged_from[]`).
   - `version_mal_rattachee` → `move_version_to_hymn` ou `detach_version_as_hymn` (avec `moved_from`).
   - `nouvelle_version` → `add_hymn_version`.
3. **Fiche & catégories** :
   - `titre` / `numero` → `update_hymn_metadata`.
   - `categorie` → `move_hymn_category` (entre deux fichiers JSON canoniques + entrée dans `redirects[]`).
   - `cantiques_melanges` → `split_hymn` (crée le 2e cantique avec `split_from`).
   - `cantique_doublon` / `cantique_en_trop` → `delete_hymn` (+ `redirects[]` si doublon) ou `move_hymn_category`.
   - `nouveau_cantique` → `create_hymn`.
   - `nom_incorrect` / `categorie_manquante` / `categorie_en_trop` / `categorie_ordre` → édition de la taxonomie / métadonnées du recueil concerné.

> **Important (`CLOUDFLARE_DEPLOY_HOOK` sur `cantiques-eujc-dev`) :**
> Sur GitHub, les commits poussés par `GITHUB_TOKEN` (comme le commit automatique `[skip ci]` des fichiers `shared/data/*` et `public/data/*` dans `.github/workflows/ci-data-sync.yml`) ne déclenchent pas seuls un nouveau build Cloudflare Pages. Créez un **Deploy Hook** dans Cloudflare Pages (`cantiques-eujc-dev` → *Settings → Builds & deployments → Deploy hooks*), puis ajoutez son URL dans le secret GitHub **`CLOUDFLARE_DEPLOY_HOOK`** du dépôt `cantiques-eujc-dev` : le workflow le déclenchera automatiquement après chaque synchronisation.

---

### 4.4 Interface Admin recommandée sur `dev.lnk-studio.com/admin/cantiques`

1. **Tableau de bord & File de triage** :
   - Compteurs : *En attente*, *En cours*, *Approuvés (prêts à appliquer)*, *Appliqués*, *Rejetés*.
   - Tri par `duplicate_count` décroissant pour traiter en priorité les erreurs signalées par plusieurs fidèles.
   - Filtres par `scope`, `type`, `categoryId`, `platform` (`pwa` / `android` / `ios`) et recherche texte.
2. **Panneau de traitement détaillé d’un signalement** :
   - **Vue Avant / Après (diff)** : compare le texte actuel du cantique en base GitHub avec la proposition de l’utilisateur.
   - **Édition inline avant validation** : l’administrateur peut corriger une faute dans la proposition utilisateur (titre, numéro, langue, texte, position) avant de cliquer sur *Valider*.
   - **Aperçu du patch JSON généré** : affiche l’opération `CorpusPatchOperation` exacte qui sera exécutée.
   - **Barre d’actions** :
     - `Enregistrer modification` (`PATCH`)
     - `Approuver (lot)` (`status = 'approved'`)
     - `Valider & Appliquer maintenant` (`POST .../apply`)
     - `Rejeter` (avec motif interne)
     - `Supprimer` (avec confirmation)
3. **Onglet « Correction directe (sans signalement) »** :
   - Recherche d’un cantique ou d’une catégorie depuis `CANONICAL_CATALOG_URL`.
   - Formulaire rapide : corriger un bloc, ajouter une version, changer de langue, fusionner deux cantiques, déplacer de catégorie ou créer un nouveau cantique.
   - Génère le même `CorpusPatchOperation` et le même flux GitHub PR / commit + audit.
4. **Onglet « Historique des lots & Audit »** :
   - Liste des PR / commits créés par l’automatisation avec lien GitHub direct, statut du build et historique de qui a modifié/validé/supprimé quoi.

---

## 5. Étape 4 — Plan de tests complet en environnement DEV

Avant toute bascule en production, validez chaque point dans l’ordre ci-dessous :

### Phase A — Infrastructure & Sécurité
1. **Déploiements initiaux** :
   - `https://dev-cantiques-eujc.lnk-studio.com` charge la PWA (vérifier absence d’erreurs console, `noindex` présent, partage PNG affiche `dev-cantiques-eujc.lnk-studio.com`).
   - `https://dev.lnk-studio.com` charge le site en refonte.
   - `https://dev.lnk-studio.com/admin/cantiques` demande bien l’authentification Cloudflare Access et bloque tout accès non autorisé (`401`/`403` sur `/api/admin/*` sans session).
2. **CORS & Turnstile** :
   - Un `POST /api/cantiques-reports` depuis `dev-cantiques-eujc.lnk-studio.com` reçoit les bons en-têtes CORS.
   - Un appel sans token Turnstile valide retourne `403`.
   - Un appel avec token Turnstile valide retourne `201 Created`.

### Phase B — Réception & Déduplication des signalements
3. **Tester au moins 1 cas par famille** depuis `dev-cantiques-eujc.lnk-studio.com` :
   - Paroles : `bloc_texte`, `bloc_manquant`, `bloc_a_supprimer`, `blocs_melanges`, `bloc_type_incorrect`, `ordre`.
   - Langues & Fusions : `mauvaise_langue`, `version_mal_rattachee`, `fusion_cantique`, `nouvelle_version`.
   - Métadonnées & Listes : `titre`, `numero`, `categorie`, `cantiques_melanges`, `nom_incorrect`, `categorie_manquante`, `cantique_en_trop`.
   - Global : `nouveau_cantique`, `bug_technique`.
4. **Tester la déduplication** : envoyer 2 fois le même signalement → vérifier qu’un seul ticket existe en D1 avec `duplicate_count = 2`.

### Phase C — Admin (Modification, Suppression, Automatisation)
5. **Modifier un signalement dans l’Admin** : éditer une coquille dans `proposedText` → sauvegarder → recharger → vérifier que la modification et l’entrée d’audit sont persistées.
6. **Supprimer un signalement test** : cliquer sur *Supprimer* → vérifier sa disparition de la file et sa trace dans `cantiques_moderation_audit`.
7. **Automatisation unitaire (PR / Commit)** :
   - Prendre un signalement `bloc_texte` → cliquer sur *Valider & Appliquer*.
   - Vérifier que la PR/branche apparaît sur `Lemuelnk/cantiques-eujc-dev`, que GitHub Actions exécute `data:build` + `data:validate` sans erreur, et qu’après merge Cloudflare Pages déploie le texte corrigé sur `dev-cantiques-eujc.lnk-studio.com`.
8. **Automatisation de fusion (`fusion_cantique`)** :
   - Tester la fusion d’un cantique test `A` vers `B` → vérifier dans le JSON que `B.aliases`, `B.merged_from` et `redirects[]` sont bien écrits, et que l’ouverture de l’ancienne URL/favori de `A` dans la PWA redirige bien vers `B` sans perte.
9. **Correction directe depuis l’Admin** : modifier un titre ou un couplet directement depuis l’Admin sans signalement → vérifier le commit, le rebuild et l’affichage final dans la PWA.
10. **Mode hors ligne & PWA iOS/Android** : après déploiement de la correction, vérifier que le Service Worker (`autoUpdate`) met bien à jour le cache et affiche les nouvelles données.

---

## 6. Étape 5 — Checklist de bascule DEV → PROD

Une fois les 10 phases de tests validées à 100 % :

1. **Sur Cloudflare PROD (`lnk-studio` / `cantiques-reports-prod`)** :
   - Créer la base D1 `cantiques-reports-prod` et exécuter les migrations SQL (§ 4.1).
   - Créer le token GitHub PROD limité uniquement à `Lemuelnk/cantiques-eujc`.
   - Configurer le widget Turnstile PROD autorisant `cantiques-eujc.lnk-studio.com` et `lnk-studio.com`.
   - Mettre `ALLOWED_ORIGINS = https://cantiques-eujc.lnk-studio.com` (sans domaine `-dev`), `GITHUB_REPO = cantiques-eujc`, `CANONICAL_CATALOG_URL = https://cantiques-eujc.lnk-studio.com/data/catalog.json`.
   - Configurer Cloudflare Access sur `https://lnk-studio.com/admin` et `/api/admin/*`.
2. **Sur le dépôt PROD (`Lemuelnk/cantiques-eujc`)** :
   - Adapter les identifiants `dev-cantiques-eujc.lnk-studio.com` → `cantiques-eujc.lnk-studio.com` et `cantiques-eujc-dev` → `cantiques-eujc` (et retirer `<meta name="robots" content="noindex, nofollow" />` de `index.html`).
   - Vérifier les variables Cloudflare Pages de `cantiques-eujc` :
     - `NODE_VERSION = 22`
     - `VITE_REPORT_API_ENDPOINT = https://lnk-studio.com/api/cantiques-reports`
     - `VITE_TURNSTILE_SITE_KEY = <SITE_KEY_PROD>`
3. **Vérification finale post-bascule** :
   - Envoyer un vrai signalement de test depuis `https://cantiques-eujc.lnk-studio.com`, le vérifier dans `https://lnk-studio.com/admin/cantiques`, puis le supprimer proprement.
   - Vérifier que `dev-cantiques-eujc.lnk-studio.com` continue de pointer uniquement vers `dev.lnk-studio.com` pour vos évolutions futures.

---

## 7. Architecture retenue pour le dépôt `Lnk-studio-dev` (HTML5 / CSS3 / JS Vanilla)

Pour le site `Lnk-studio-dev` hébergé sur **Cloudflare Pages** avec **Cloudflare D1** et **automatisation en 1 clic** :

```text
Lnk-studio-dev/
├── admin/
│   ├── cantiques.html                 # Page Admin HTML5 (file de triage, éditeur Avant/Après, correction directe)
│   ├── cantiques.css                  # Styles CSS3 modulaires (thème LNK Studio, diff visuel, responsive)
│   └── cantiques.js                   # JavaScript Vanilla ES6 (appels /api/admin/*, édition, 1 clic apply)
├── functions/
│   ├── api/
│   │   ├── cantiques-reports.js       # POST public : CORS + Turnstile + validation + dédup + D1
│   │   └── admin/
│   │       ├── _middleware.js         # Vérification Cf-Access-Jwt-Assertion sur /api/admin/*
│   │       ├── cantiques-catalog.js   # GET lecture catalogue/corpus depuis GitHub
│   │       ├── cantiques-direct-patch.js # POST correction directe sans signalement
│   │       └── cantiques-reports/
│   │           ├── index.js           # GET liste filtrée + compteurs
│   │           └── [id].js            # GET détail / PATCH modifier / DELETE supprimer / POST apply (1 clic)
│   └── _lib/
│       ├── github-patcher.js          # Lecture/écriture GitHub Contents API + moteur CorpusPatchOperation
│       └── report-validator.js        # Validation des 24 types de signalements
├── migrations/
│   └── 0001_cantiques_reports.sql     # Création des tables D1 (cantiques_reports, batches, audit)
└── wrangler.toml                      # Binding D1 (`DB`) pour tests locaux `wrangler pages dev`
```

> **Note sur les `Clean URLs` Cloudflare Pages :** avec `/admin/cantiques.html`, Cloudflare Pages sert automatiquement la page à l’adresse `https://dev.lnk-studio.com/admin/cantiques`.

