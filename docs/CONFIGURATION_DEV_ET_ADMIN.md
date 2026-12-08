# Guide complet de configuration DEV, API, Admin & Bascule PROD

Ce document rassemble la configuration **étape par étape** des environnements de développement et de production pour **Cantiques EUJC** et le site **LNK Studio** (qui héberge l’API de réception des signalements et l’interface d’administration avec automatisation des corrections).

> **Socle actif dans `cantiques-eujc-dev` :**
> - `src/services/reportService.ts` lit `VITE_REPORT_API_ENDPOINT` et `VITE_TURNSTILE_SITE_KEY`. L'endpoint DEV est configuré explicitement dans Cloudflare Pages ; aucune clé Turnstile de production ne doit servir de fallback dans le build DEV.
> - `src/features/ReportPage.tsx` intègre le widget **Cloudflare Turnstile** (`src/ui/TurnstileWidget.tsx`) avec thème clair/sombre synchronisé et jeton transmis dans `'cf-turnstile-response'`.
> - `.github/workflows/ci-data-sync.yml` régénère et valide automatiquement `shared/data/*` et `public/data/*` dès qu’un fichier canonique est modifié par l’Admin.
> - `src/services/catalogService.ts` et `src/features/HymnPage.tsx` gèrent les `aliases[]` et `redirects[]` après fusion ou déplacement d’un cantique.

## État réel de l'intégration (vérifié le 25 novembre 2026)

Cette section fait foi lorsqu'une ancienne section de ce guide décrit une architecture future différente du code actuellement présent.

- L'API active est `POST/GET https://dev.lnk-studio.com/api/cantiques-reports` (avec `OPTIONS` pour le preflight). L'interface Admin actuelle appelle ce même endpoint et s'authentifie avec `Authorization: Bearer <REVIEW_ADMIN_TOKEN>`.
- Le binding D1 actif dans LNK Studio DEV est `REVIEWS_DB`, relié à `lnk-dt-reviews-dev`. La table `cantiques_reports` y est créée/migrée par la Function. Ne pas créer ni configurer une seconde base `cantiques-reports-dev` / un binding `DB` pour cette implémentation.
- Le backend vérifie le secret Turnstile nommé `TURNSTILE_SECRET` (pas `TURNSTILE_SECRET_KEY`). La clé publique est fournie à la PWA par `VITE_TURNSTILE_SITE_KEY`.
- L'action Admin « Appliquer » ouvre une Pull Request GitHub. Dans l'environnement DEV, elle utilise exclusivement `CANTIQUES_GITHUB_TOKEN` et la cible `Lemuelnk/cantiques-eujc-dev@main`, contrôlée par `APP_ENV=development`, `GITHUB_OWNER=Lemuelnk`, `GITHUB_REPO=cantiques-eujc-dev` et `GITHUB_BASE_BRANCH=main`. Toute configuration différente est rejetée avant l'appel GitHub.
- Le token de synchronisation du site LNK Studio (`SITE_GITHUB_TOKEN`) est distinct et ne sert jamais à l'intégration Cantiques.
- CORS autorise l'origine PWA DEV `https://dev-cantiques-eujc.lnk-studio.com` et le domaine Pages `https://cantiques-eujc-refonte.pages.dev`.
- La vérification du hostname Turnstile et la protection Cloudflare Access/JWT ne sont pas considérées comme implémentées par le code actuel ; elles restent des tâches de sécurité ultérieures. Ne pas présenter les sections de conception ci-dessous comme des endpoints ou contrôles déjà opérationnels.

Les sections d'architecture détaillée plus bas qui décrivent `/api/admin/cantiques-reports*`, `Cf-Access-Jwt-Assertion`, le binding `DB`, les tables de lots/audit ou l'application directe sur `main` sont des pistes de conception et non l'API actuellement livrée.

---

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
| `CANTIQUES_GITHUB_TOKEN` | **Secret** | PAT dédié (token DEV § 2.2) | Lecture/écriture du dépôt DEV et création de PR |
| `TURNSTILE_SECRET` | **Secret** | `<SECRET_KEY_DEV>` | Vérification anti-bot côté serveur |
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
La Site Key publique n’est jamais codée en dur dans le dépôt : elle est injectée au build via `VITE_TURNSTILE_SITE_KEY` (voir § 3.1 et le journal opérationnel ci-dessous).

Dans **Cloudflare Dashboard → Turnstile** :
1. **Option recommandée (clé dédiée DEV)** :
   - Créer un widget `Cantiques EUJC - DEV` (mode *Managed* ou *Invisible*).
   - **Hostname Management** : ajouter `dev-cantiques-eujc.lnk-studio.com`, `dev.lnk-studio.com`, `localhost` et éventuellement `cantiques-eujc-dev.pages.dev`.
   - Copier la **Site Key** dans `VITE_TURNSTILE_SITE_KEY` (`cantiques-eujc-dev`) et la **Secret Key** dans `TURNSTILE_SECRET` (`lnk-studio-dev`).
2. **En tests automatisés / local uniquement**, Cloudflare fournit des clés de test officielles :
   - Site Key toujours valide : `1x00000000000000000000AA`
   - Secret Key toujours valide : `1x0000000000000000000000000000000AA`
   - Secret Key qui force un échec (pour tester l’erreur `403`) : `2x0000000000000000000000000000000AA`
3. **Côté API (`POST /api/cantiques-reports`)** :
   - Appeler `https://challenges.cloudflare.com/turnstile/v0/siteverify` avec `secret` (`TURNSTILE_SECRET`) et `response` (`payload['cf-turnstile-response']`).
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



## Journal opérationnel DEV — 25 novembre 2026

Cette section complète l'état de l'intégration ci-dessus. Les statuts reflètent les contrôles réellement effectués ; une configuration enregistrée ou un build réussi ne vaut pas validation de bout en bout.

### 1. Lecture initiale et problèmes identifiés

- Inspection de l'API réellement présente dans `Lemuelnk/lnk-studio-dev` : endpoint unique `/api/cantiques-reports`, binding `REVIEWS_DB`, table `cantiques_reports`, authentification Admin par Bearer token `REVIEW_ADMIN_TOKEN`.
- Les anciennes sections de ce guide qui décrivent `/api/admin/cantiques-reports*`, le binding `DB`, une base `cantiques-reports-dev`, `TURNSTILE_SECRET_KEY` ou une authentification Access JWT ne décrivent pas l'implémentation active. Elles sont conservées comme pistes d'architecture future et ne doivent pas être utilisées comme procédure opérationnelle actuelle.
- L'API backend attend `TURNSTILE_SECRET`, et non `TURNSTILE_SECRET_KEY`.
- Le frontend avait un fallback codé en dur vers la Site Key Turnstile de production lorsque `VITE_TURNSTILE_SITE_KEY` était absente. Ce comportement risquait de mélanger les environnements.
- Les projets Pages DEV ne possédaient initialement aucune variable d'environnement configurée dans les scopes Production et Preview.
- L'intégration GitHub doit utiliser un PAT Cantiques distinct du PAT de synchronisation du site LNK Studio.

### 2. Modifications de code P0 côté API LNK Studio DEV

Branche : `chore/dev-environment-bootstrap`.

| Fichier | Commit | Changement |
| --- | --- | --- |
| `functions/api/_lib/github-cantiques.js` | `3353ba70069dae79e9e957692dc0861850cb02bf` | Configuration GitHub explicite par environnement et garde-fou DEV/PROD |
| `functions/api/_lib/github-site.js` | `57b0fdad26cb2d154d55d0630a3910185d93c2ae` | Suppression du fallback vers `GITHUB_TOKEN` |
| `functions/api/cantiques-reports.js` | `ec54ea751503d603cd2faeaeb00fb1aa3cfabc89` | Utilisation exclusive de `CANTIQUES_GITHUB_TOKEN` pour appliquer un signalement |
| `functions/api/_lib/admin-auth.js` | `7955681dc08be12904cd93e55fa104a3d9e9fced` | Ajout des origines Cantiques DEV et Pages DEV à la liste CORS |
| `.env.example` | `36bac7bc848ae1096aecc83c7b5fbb431a175be7` | Documentation des variables et séparation des tokens |
| `docs/ENVIRONNEMENT-DEV.md` | `7ab07623b38fb56cc08c7c65efb5da838be5faab` | Documentation du P0 initial |

Le garde-fou accepte uniquement `Lemuelnk/cantiques-eujc-dev@main` avec `APP_ENV=development`, et uniquement `Lemuelnk/cantiques-eujc@main` avec `APP_ENV=production`. Toute autre combinaison est rejetée avant l'appel GitHub.

### 3. Modifications frontend Turnstile DEV

Branche : `fix/dev-turnstile-key-isolation`.

| Fichier | Commit | Changement |
| --- | --- | --- |
| `src/services/reportService.ts` | `b4d52da73e047403ca49daa24ff1b9669d56c5c6` | Suppression de la Site Key de production codée en fallback ; valeur vide si la variable DEV manque |
| `src/ui/TurnstileWidget.tsx` | `629e6f0f5a3cfc841941eda4f2b5a108448edd70` | Le widget s'arrête en état d'erreur si aucune Site Key n'est configurée |

Le fichier `.env.example` doit garder `VITE_TURNSTILE_SITE_KEY=` vide. La Site Key DEV est injectée uniquement dans les paramètres Cloudflare Pages DEV ; elle n'est pas commitée dans le dépôt.

### 4. Configuration Cloudflare Pages vérifiée

Les variables publiques suivantes ont été enregistrées dans les scopes **Production et Preview** du projet Pages `cantiques-eujc-dev` :

| Variable | Valeur |
| --- | --- |
| `NODE_VERSION` | `22` |
| `VITE_APP_ENV` | `development` |
| `VITE_REPORT_API_ENDPOINT` | `https://dev.lnk-studio.com/api/cantiques-reports` |

Côté projet Pages `lnk-studio-dev`, les variables suivantes ont été enregistrées dans les scopes Production et Preview :

| Variable | Valeur |
| --- | --- |
| `APP_ENV` | `development` |
| `GITHUB_OWNER` | `Lemuelnk` |
| `GITHUB_REPO` | `cantiques-eujc-dev` |
| `GITHUB_BASE_BRANCH` | `main` |

Le binding D1 `REVIEWS_DB` vers `lnk-dt-reviews-dev` a été conservé. Attention : « Production » désigne ici le scope de déploiement du projet Pages DEV, pas le site public de production.

**Secrets toujours à configurer manuellement** dans les scopes Production et Preview de `lnk-studio-dev` : `CANTIQUES_GITHUB_TOKEN`, `SITE_GITHUB_TOKEN`, `REVIEW_ADMIN_TOKEN`, `IP_HASH_SALT`, `TURNSTILE_SECRET`. Ajouter aussi `VITE_TURNSTILE_SITE_KEY` dans les scopes Production et Preview de `cantiques-eujc-dev`, depuis un widget Turnstile DEV autorisant `dev-cantiques-eujc.lnk-studio.com`. Aucune valeur secrète n'a été créée ou consultée dans cette étape.

### 5. Déploiements et résultats de vérification

- Build Preview de la branche `fix/dev-turnstile-key-isolation` : succès Cloudflare, déploiement `d5a3efaa`, URL `https://d5a3efaa.cantiques-eujc-refonte.pages.dev`.
- Le détail Cloudflare du déploiement Cantiques indique le succès des étapes queued, initialize, clone_repo, build et deploy.
- Preview LNK Studio : le retry `43e83462` sur `chore/dev-environment-bootstrap` a ensuite terminé avec succès. Les étapes queued, initialize, clone_repo, build et deploy sont toutes confirmées en succès.
- Aucun test réel du formulaire, de la vérification Turnstile, de l'insertion D1, de l'authentification Admin ou de la création de Pull Request n'a encore été exécuté.
- Aucune branche `main`, aucun domaine de production, aucune base de production et aucun secret de production n'ont été modifiés.

### 6. Prochaine séquence obligatoire

1. Ajouter les secrets listés ci-dessus dans Cloudflare, sans les communiquer dans le chat ni les commiter.
2. Créer le widget Turnstile DEV et configurer sa Site Key dans `cantiques-eujc-dev` et son Secret Key dans `lnk-studio-dev`.
3. Recontrôler les déploiements après ajout des variables/secrets.
4. Tester un signalement DEV : CORS, validation Turnstile, écriture D1 et lecture Admin.
5. Tester l'action Admin « Appliquer » et confirmer qu'elle ouvre une PR uniquement dans `Lemuelnk/cantiques-eujc-dev`.
6. Consigner les résultats, les erreurs, les corrections et les identifiants de commits/PR/déploiements dans les deux journaux opérationnels.

Documentation complémentaire LNK Studio : dépôt `Lemuelnk/lnk-studio-dev`, branche `chore/dev-environment-bootstrap`, fichier `docs/ENVIRONNEMENT-DEV.md`.



### 7. Mise à jour du binding D1 du scope Production Pages DEV — 25 novembre 2026

Le contrôle Cloudflare réalisé après les opérations précédemment consignées a révélé que le scope **Production** du projet Pages `lnk-studio-dev` utilisait encore l'UUID de la base D1 publique. Le scope Preview était déjà correctement relié à la base DEV.

Après validation explicite, seul le binding `REVIEWS_DB` du scope Production du projet Pages `lnk-studio-dev` a été corrigé :

| Paramètre | Avant | Après |
| --- | --- | --- |
| Projet Pages | `lnk-studio-dev` | `lnk-studio-dev` |
| Scope | Production | Production |
| Binding | `REVIEWS_DB` | `REVIEWS_DB` |
| UUID D1 | `e9bd5828-bc4d-4531-841f-4273f1239ff4` (base publique `lnk-dt-reviews`) | `b7d9928f-6b97-4150-9502-3e55b18d2a50` (base DEV `lnk-dt-reviews-dev`) |

#### Vérification après modification

Une nouvelle lecture de la configuration Cloudflare confirme que Production et Preview du projet Pages DEV pointent tous deux vers `lnk-dt-reviews-dev`. Les variables d'environnement Production, le binding AI et la date de compatibilité ont été préservés.

**Rectification importante :** la phrase précédente de la section 4 (« Le binding D1 REVIEWS_DB vers lnk-dt-reviews-dev a été conservé ») était incomplète et erronée pour le scope Production : seul Preview était correctement configuré avant cette correction. Le scope Production a maintenant été aligné.

#### Périmètre et limites

- Aucune requête de modification n'a été exécutée sur les données ou le schéma des bases D1.
- La base publique `lnk-dt-reviews` n'a pas été modifiée ni supprimée.
- Le projet Pages public `lnk-studio`, ses domaines et ses bindings n'ont pas été ciblés.
- Aucun déploiement n'a été déclenché par cette modification de configuration.
- La nouvelle configuration a été confirmée par relecture API, mais son utilisation par un runtime nouvellement déployé et les tests fonctionnels restent à valider séparément.

Le détail technique et l'historique complet de cette correction sont consignés dans `Lemuelnk/lnk-studio-dev`, fichier `docs/ENVIRONNEMENT-DEV.md`.


### 2026-11-25 — Réconciliation des branches et isolation de la clé Turnstile

- Comparaison GitHub avec `main` : `docs/dev-api-p0-alignment` est en avance de 3 commits et `fix/dev-turnstile-key-isolation` est en avance de 2 commits ; les deux branches sont basées sur le `main` courant (aucun retard détecté).
- Contrôle de `.env.example` sur `fix/dev-turnstile-key-isolation` : l'ancienne Site Key publique de production était encore présente. Elle a été remplacée par une valeur vide. La clé DEV réelle doit être fournie par le widget Turnstile DEV via la configuration Cloudflare Pages, jamais commitée.
- La branche `docs/dev-api-p0-alignment` avait déjà un `.env.example` correctement vide et documentant l'interdiction de réutiliser la clé PROD.
- Les deux branches restent séparées pour revue ; aucune fusion dans `main` n'a été effectuée.
- La configuration Cloudflare Pages `cantiques-eujc-dev` doit encore recevoir la Site Key DEV dans ses scopes Production et Preview. Le secret serveur correspondant reste `TURNSTILE_SECRET` dans `lnk-studio-dev`. Aucune valeur secrète n'est copiée dans Git.
- Les anciennes sections de ce guide qui décrivent une seconde base `cantiques-reports-dev`, le binding `DB`, des routes `/api/admin/*` ou une protection Access/JWT ne décrivent pas le code actuellement déployé. La section « État réel de l'intégration » en tête du document prévaut ; ces passages historiques doivent être lus comme conception future, pas comme procédure active.
- Aucun test fonctionnel de soumission, Turnstile, D1, Admin ou création de PR n'est déclaré réussi à ce stade.



---

## 8. État consolidé, travaux restants et critères de clôture — 25 novembre 2026

Cette section est le relevé opérationnel le plus récent. Elle complète les étapes de conception plus anciennes. Les descriptions historiques de routes, bindings, bases ou protections qui ne correspondent pas au code courant ne constituent pas une configuration active.

### 8.1 Cartographie des deux applications DEV

| Élément | PWA Cantiques DEV | API/Admin LNK Studio DEV |
| --- | --- | --- |
| Dépôt | `Lemuelnk/cantiques-eujc-dev` | `Lemuelnk/lnk-studio-dev` |
| Pages | `cantiques-eujc-dev` | `lnk-studio-dev` |
| URL | `https://dev-cantiques-eujc.lnk-studio.com` | `https://dev.lnk-studio.com` |
| Endpoint de signalement | `https://dev.lnk-studio.com/api/cantiques-reports` | `/api/cantiques-reports` |
| Base de signalements | — | `lnk-dt-reviews-dev` via `REVIEWS_DB` |

Les domaines et dépôts publics restent séparés : `cantiques-eujc.lnk-studio.com`, `lnk-studio.com`, `Lemuelnk/cantiques-eujc`, `Lemuelnk/site-lnk_dt` et la base `lnk-dt-reviews` ne sont pas des cibles de test.

### 8.2 Travaux réalisés côté PWA

- Le service de signalement lit `VITE_REPORT_API_ENDPOINT` et utilise l'endpoint DEV lorsqu'il est configuré.
- La clé Turnstile n'est plus une clé de production codée en fallback : `VITE_TURNSTILE_SITE_KEY` est lue depuis l'environnement et reste vide si elle n'est pas fournie.
- Le composant Turnstile interrompt son initialisation et passe en état d'erreur si aucune Site Key n'est configurée.
- Le fichier `.env.example` ne contient plus la Site Key publique de production ; la variable est laissée vide.
- Les corrections sont regroupées avec le journal opérationnel dans la branche `docs/dev-environment-operations-log`.
- Dernier compare GitHub : branche en avance de 8 commits sur `main`, sans retard. Elle contient les modifications de `docs/dev-api-p0-alignment`, de `fix/dev-turnstile-key-isolation` et le journal documentaire consolidé.

### 8.3 Travaux réalisés côté API/Admin LNK Studio DEV

- L'API de signalement est `functions/api/cantiques-reports.js`.
- Les helpers concernés sont `functions/api/_lib/github-cantiques.js`, `github-site.js` et `admin-auth.js`.
- La configuration du dépôt cible Cantiques dépend de `APP_ENV`, `GITHUB_OWNER`, `GITHUB_REPO` et `GITHUB_BASE_BRANCH`.
- Garde-fou de destination : DEV accepte uniquement `Lemuelnk/cantiques-eujc-dev@main`; PROD accepte uniquement `Lemuelnk/cantiques-eujc@main`.
- Le token d'application Cantiques est `CANTIQUES_GITHUB_TOKEN`. Le token du site utilise `SITE_GITHUB_TOKEN`, sans fallback croisé vers `GITHUB_TOKEN`.
- Les origines CORS du PWA DEV et de ses previews autorisées ont été ajoutées.
- Le binding D1 des scopes Production et Preview du projet Pages `lnk-studio-dev` a été corrigé au niveau de la configuration projet pour viser `lnk-dt-reviews-dev`. La métadonnée d'un déploiement effectif doit néanmoins être vérifiée avant toute écriture D1.

### 8.4 État Cloudflare connu — ne pas confondre configuration et runtime

**Projet Pages `cantiques-eujc-dev`**

- Variables publiques Production et Preview précédemment relues : `NODE_VERSION=22`, `VITE_APP_ENV=development`, `VITE_REPORT_API_ENDPOINT=https://dev.lnk-studio.com/api/cantiques-reports`.
- `VITE_TURNSTILE_SITE_KEY` n'était pas présente dans le dernier état connu. La vraie Site Key du widget DEV doit être fournie et configurée dans les deux scopes. Aucune clé n'est inventée ou copiée depuis PROD.

**Projet Pages `lnk-studio-dev`**

- Les variables publiques DEV de Production ont été relues.
- Les cinq secrets applicatifs étaient présents dans le dernier contrôle du scope Production ; leurs valeurs sont masquées et ne sont pas consignées.
- Le dernier GET consigné retournait un objet `preview.env_vars` vide. La présence des variables et secrets Preview reste donc à vérifier ; une précédente tentative de mise à jour Preview avait retourné HTTP 400.
- Le binding D1 projet Production et Preview a été relu avec l'UUID DEV. Cependant, un déploiement antérieur avait encore exposé l'UUID public dans ses métadonnées. Il faut contrôler le prochain déploiement et confirmer son binding runtime avant tout test d'écriture.

### 8.5 Déploiements et validation réelle

- Des builds/deploys Preview Cloudflare ont été rapportés en succès pour la branche API LNK Studio et pour la branche PWA Turnstile.
- Ces succès prouvent que les étapes Cloudflare de build et de déploiement ont abouti pour ces révisions ; ils ne prouvent pas que le parcours utilisateur complet fonctionne.
- Aucun test end-to-end n'est déclaré réussi pour la soumission d'un signalement, la validation Turnstile serveur, l'écriture/lecture D1, l'accès Admin ou la création d'une PR.
- Aucun test d'écriture ne doit être tenté tant que le binding du déploiement actif n'est pas confirmé sur la base DEV.

### 8.6 Travaux restants — ordre recommandé

1. [ ] Intégrer les changements documentés et les corrections frontend dans `main` du dépôt DEV après revue du diff.
2. [ ] Créer un widget Turnstile dédié au hostname `dev-cantiques-eujc.lnk-studio.com`.
3. [ ] Ajouter sa Site Key comme variable `VITE_TURNSTILE_SITE_KEY` dans Production et Preview de `cantiques-eujc-dev`.
4. [ ] Ajouter le secret correspondant comme `TURNSTILE_SECRET` dans Production et Preview de `lnk-studio-dev`, sans le copier dans Git.
5. [ ] Recontrôler les variables/secrets Preview de `lnk-studio-dev` ; le dernier état API connu était vide.
6. [ ] Après un déploiement DEV autorisé, vérifier les métadonnées et confirmer le binding D1 runtime vers `lnk-dt-reviews-dev`.
7. [ ] Tester le formulaire : origine CORS, validation d'entrée, Turnstile, réponse API et insertion dans D1 DEV.
8. [ ] Tester l'Admin : authentification Bearer, liste des signalements et action « Appliquer ».
9. [ ] Confirmer qu'une action « Appliquer » ouvre une PR uniquement dans `Lemuelnk/cantiques-eujc-dev`, jamais dans le dépôt public.
10. [ ] Consigner les résultats et identifiants de commits, PR et déploiements dans ce journal et dans `Lemuelnk/lnk-studio-dev/docs/ENVIRONNEMENT-DEV.md`.

### 8.7 Sécurité et règles d'exploitation

- Ne jamais réutiliser les clés Turnstile, tokens GitHub ou secrets de production.
- Ne jamais consigner les valeurs de secrets dans les fichiers, commits, issues ou messages.
- Ne jamais exécuter de migration ou de requête d'écriture sur la D1 publique.
- Garder le code DEV et les cibles GitHub DEV explicitement isolés.
- Ne pas confondre commit, merge, build, déploiement et validation fonctionnelle.
- Les projets Pages publics et leurs domaines ne font pas partie de cette opération.


### 2026-11-25 — Correction CI du Deploy Hook Cloudflare

- Le run GitHub Actions #18 (`45689137427`) sur `main` a échoué avant la création de tout job (`total_count=0`). Le déploiement Cloudflare Pages Cantiques DEV distinct (`02586e44-f885-4042-9b47-46f1104868df`) était en succès ; il ne valide pas le workflow CI.
- L'audit statique de `.github/workflows/ci-data-sync.yml` a identifié une expression invalide : la condition du step Deploy Hook référençait directement `secrets.CLOUDFLARE_DEPLOY_HOOK` dans `if`. Le contexte `secrets` n'est pas disponible dans les expressions `if` des steps GitHub Actions.
- Première correction : le secret avait été placé au niveau du job pour contourner la référence directe à `secrets` dans `if`. La revue Codex a signalé à juste titre que cela exposait le Deploy Hook à toutes les étapes du job, dont `npm ci`, lint et build.
- Correction de suivi sur la même branche : suppression de l'environnement au niveau du job ; le secret `CLOUDFLARE_DEPLOY_HOOK` est maintenant injecté uniquement dans l'étape Deploy Hook sous le nom `DEPLOY_HOOK`. La condition `if` ne référence que `steps.commit-derived.outputs.pushed == 'true'`, puis le shell vérifie que la variable n'est pas vide avant l'appel `curl`.
- Le secret reste masqué, n'est ni lu ni modifié par cette opération et n'est disponible dans aucune étape d'installation, validation, lint ou build.
- Validation statique à effectuer après relecture du fichier distant ; aucun run GitHub Actions n'est encore déclaré réussi pour cette révision. La PR reste ouverte et non fusionnée.
- Aucun déploiement manuel, changement Cloudflare, changement de production ou modification de base D1 effectué.
---

## 9. Interface Admin intégrée dans la PWA (`/admin`) — 25 novembre 2026

Conformément au choix d’architecture validé entre `cantiques-eujc-dev` et `lnk-studio-dev` :
- **Interface Admin UI** : implémentée dans cette PWA sur la route lazy-loadée **`/admin`** (`src/features/AdminPage.tsx`, `src/features/AdminDirectPatchPanel.tsx`, `src/services/adminReportService.ts`), absente de la navigation publique.
- **Backend unique** : `https://dev.lnk-studio.com/api/cantiques-reports` (`lnk-studio-dev` + D1 `REVIEWS_DB` → `lnk-dt-reviews-dev`), avec authentification `Authorization: Bearer <REVIEW_ADMIN_TOKEN>` (conservé uniquement en mémoire de session).
- **Actions couvertes par `/admin`** :
  - `GET /api/cantiques-reports` : file filtrable par statut (`new`, `read`, `in_progress`, `resolved`, `rejected`), type, scope, source (`pwa` / `admin_direct`) + compteurs.
  - Comparaison en direct avec le corpus canonique chargé dans l’application.
  - `PATCH /api/cantiques-reports?id=<uuid>` : édition des champs de proposition et modération.
  - `DELETE /api/cantiques-reports?id=<uuid>` : suppression avec confirmation inline.
  - `POST /api/cantiques-reports` (`action: "apply"` et `action: "apply_direct"`) : ouverture de PR automatique sur `Lemuelnk/cantiques-eujc-dev@main` (résolution via `shared/data/catalog.json` → `legacy-pwa/app/data/canonical/...`).
- **Turnstile PWA** : le widget Turnstile de `ReportPage` attend le secret serveur **`CANTIQUES_TURNSTILE_SECRET`** (avec fallback `TURNSTILE_SECRET`) côté `lnk-studio-dev` et **`VITE_TURNSTILE_SITE_KEY`** côté Cloudflare Pages `cantiques-eujc-dev`.

---

## 10. Évolutions intégrées (Lots P0 à P3 & Stockage Audio R2)

En complément du journal initial du 25 novembre 2026 ci-dessus, les jalons suivants sont désormais intégrés :

- **Durcissement sécurité backend (Lot P0 côté `lnk-studio-dev`)** :
  - Validation stricte du `hostname` Turnstile contre les domaines autorisés de l’environnement (rejet HTTP `403`, domaines locaux limités à `DEV`).
  - Prise en charge de la vérification JWT Cloudflare Access (`REQUIRE_CF_ACCESS` activable) tout en conservant le Bearer token pendant la transition, et propagation de l’identité `reviewed_by`.
  - Action `pr_merged_webhook` sécurisée par secret temps constant (`ADMIN_WEBHOOK_SECRET`) et garde-fou d’environnement pour clôturer automatiquement les signalements liés aux PR fusionnées.
  - En-têtes HTTP de sécurité (`X-Content-Type-Options: nosniff`, `Vary: Origin`, `Cache-Control: no-store`) et masquage des erreurs internes D1/GitHub/R2.
- **Audio Cloudflare R2 & domaine dédié** :
  - Stockage des pistes MP3 sur Cloudflare R2 servi via le sous-domaine `https://audio.lnk-studio.com` (CORS autorisé pour la PWA).
  - Référencement dans `Hymn.audio[]` / `HymnVersion.audio[]` (schéma canonique `1.1`) avec comptage automatique `hasAudio` / `audioCount` généré par `scripts/build-shared-data.mjs`.
- **Lecteurs audio & synchronisation (Lots P2–P3)** :
  - **Admin PWA (`/admin/`)** : modération des signalements + gestion d’upload audio vers R2 et patch direct des fichiers canoniques.
  - **Web PWA (`src/`)** : lecteur persistant (`AudioContext`, `audioService`, `HymnAudioPlayerCard`, `GlobalMiniPlayer`), Media Session API, streaming `Range` (`cantiques-audio-stream-v1`) et téléchargement hors ligne contrôlé (`cantiques-audio-offline-v1`).
  - **Android (`platforms/android/`)** : service Media3 (`CantiquesAudioService`), cache hors ligne (`AudioCacheManager`), et synchronisation des assets via `npm run android:sync`.
  - **iOS (`platforms/ios/`)** : reste en Phase 4 préparatoire.
