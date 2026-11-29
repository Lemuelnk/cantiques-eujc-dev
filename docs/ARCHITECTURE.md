# Architecture technique — Cantiques EUJC

Ce document décrit l’architecture multiplateforme de **Cantiques EUJC**, conçue pour partager une **source de vérité unique** (`shared/`) entre le **Web / PWA**, **Android (Kotlin)** et **iOS (Swift)**.

---

## 1. Vue d’ensemble du dépôt

```text
cantiques-eujc-dev/
├── .github/                      # Bannière sociale du dépôt & workflows éventuels
├── docs/                         # Guides d'installation, Termux & architecture
├── legacy-pwa/app/
│   ├── data/canonical/           # Source de vérité des 37 recueils JSON canoniques
│   └── assets/share/             # Source de synchronisation des visuels de partage
├── shared/                       # Socle commun Web / Android / iOS
│   ├── data/                     # catalog.json, stats.json, search-index.json (générés)
│   ├── i18n/                     # Dictionnaires UI (fr, en, sw, ln, kg) & guide de contribution
│   ├── schemas/                  # Schémas JSON (corpus, sauvegarde portable, signalements)
│   ├── specs/                    # Règles métier partagées (recherche, rendu, API)
│   └── tokens/design-tokens.json # Couleurs, typographie, formats et thèmes de partage
├── scripts/
│   ├── build-shared-data.mjs     # Compile shared/data/* et copie vers public/data/
│   ├── validate-shared.mjs       # Contrôle l'intégrité des corpus, index et tokens
│   └── sync-platforms.mjs        # Génère ThemeTokens.kt (Android) et ThemeTokens.swift (iOS)
├── platforms/
│   ├── android/shared-tokens/    # Tokens générés pour Jetpack Compose
│   └── ios/SharedTokens/         # Tokens générés pour SwiftUI
├── public/
│   ├── assets/logo/              # Emblème EUJC SVG (variantes claire et sombre)
│   ├── assets/share/             # 4 thèmes × 8 formats JPG + logos dédiés
│   ├── data/                     # Données JSON servies au runtime PWA
│   ├── favicon.* / pwa-*.png     # Icône minimaliste officielle & icône Apple Touch (180×180)
│   └── og-image.png              # Carte Open Graph (1200×630)
└── src/
    ├── core/                     # Logique pure TypeScript (recherche, texte, routage, Canvas)
    ├── services/                 # Contexte React, catalogue, stockage, signalement, hooks PWA
    ├── ui/                       # Shell adaptatif, routeur SPA, lecteur/modale de partage
    └── features/                 # Pages fonctionnelles (Accueil, Recueil, Cantique, Paramètres...)
```

---

## 2. Pipeline de données canoniques

1. Les cantiques résident dans `legacy-pwa/app/data/canonical/*.json` (`37` recueils, `1 746` cantiques uniques).
2. Avant chaque build Web, le hook npm `prebuild` exécute automatiquement `npm run data:build` puis `npm run data:validate`. Il est donc impossible de publier le bundle Web sans régénérer et contrôler les données.
3. `npm run data:build` (`scripts/build-shared-data.mjs`) :
   - Normalise les codes langues (`fr`, `sw`, `lua`, `ln`, `autres`) et retire les diacritiques pour l’indexation (`normalizedTitle`, `normalizedLyrics`).
   - Calcule des clés de route stables (`routeKey`).
   - Produit `catalog.json`, `stats.json` et `search-index.json` dans `shared/data/` et `public/data/`.
   - Synchronise `public/data/canonical/` et `public/assets/share/`.
4. `npm run data:validate` vérifie les tokens, les fichiers actifs et l’identité binaire entre chaque JSON canonique source et sa copie publique. Les fichiers supprimés de la source sont également retirés du dossier public lors de la génération.

---

## 3. Identité visuelle & Design Tokens

Les couleurs reposent sur deux ambiances complémentaires inspirées de l’emblème EUJC :
- **Clair — Albâtre & Encre Lapis** : fond `#F7F8FB`, surface `#FFFFFF`, accent lapis `#16428B`, laiton `#8E631F` / `#C89B47`.
- **Sombre — Sanctuaire Nocturne** : fond `#0B111D`, surface `#172238`, accent ciel `#75A4FF`, or patiné `#E5BF73`.

`shared/tokens/design-tokens.json` alimente simultanément :
- Le Web (`src/index.css` & `src/core/shareCanvas.ts`)
- Android (`platforms/android/shared-tokens/ThemeTokens.kt`)
- iOS (`platforms/ios/SharedTokens/ThemeTokens.swift`)

---

## 4. Studio de partage PNG & Assets

- `src/core/shareCanvas.ts` génère côté client des cartes haute résolution (`width = 1080px`, `pixelRatio = 2` sur formats standards) dans **8 proportions** (`1:1` à `9:19`, avec extension verticale automatique si le cantique est très long).
- Quatre thèmes visuels (`Albâtre & Or`, `Sanctuaire`, `Cèdre`, `Lin & Laiton`) associent chacun leurs fonds recadrés (`themes/theme-<slug>-<format>.jpg`) et leur logo adapté (`logo/logo-cantiques-eujc-<slug>.png`), complétés par un voile de contraste calibré pour garantir la lisibilité des paroles.

---

## 5. Stratégie Hors Ligne (PWA & iOS)

- Configuration dans `vite.config.ts` via `vite-plugin-pwa` (Workbox `autoUpdate`) :
  - **Précache installation** : bundle JS/CSS/HTML, `data/{catalog,stats,search-index}.json`, icônes et logos UI légers.
  - **Exclus du précache initial** : `assets/share/sources/**` et `assets/share/themes/**` pour préserver une installation rapide ; chaque fond consulté est mis en cache à la demande (`CacheFirst`, 60 jours).
  - **Corpus canoniques** (`public/data/canonical/*.json`) : stratégie `NetworkFirst` (réseau prioritaire, cache de secours hors ligne), avec un nouveau nom de cache `cantiques-canonical-v3` pour écarter les anciennes copies runtime ; bouton *« Télécharger tout le recueil hors ligne »* dans **Paramètres**.
- **Optimisation iOS** : `apple-touch-icon.png` (`180×180` opaque), `viewport-fit=cover`, `apple-mobile-web-app-status-bar-style="black-translucent"`, Wake Lock pendant la lecture, et navigation tactile sécurisée (`min-h-[44px]`).

---

## 6. Architecture cible Android & iOS (Phases 3 & 4)

Les applications natives consomment directement le dossier `shared/` sans serveur intermédiaire :
- **Android (`platforms/android/`)** : Kotlin + Jetpack Compose + Material 3, Room/FTS4 ou index JSON précompilé depuis `shared/data/`, export/import JSON compatible avec le Web (`schemaVersion: "2.0.0"`).
- **iOS (`platforms/ios/`)** : Swift 6 + SwiftUI, persistance SwiftData / JSON locale compatible `schemaVersion: "2.0.0"`, rendu Share Card via `ImageRenderer`.
- **Signalement unifié** : toutes les plateformes communiquent avec le même endpoint `POST https://lnk-studio.com/api/cantiques-reports` décrit dans `shared/specs/REPORT_API.md`.

---

## 7. Internationalisation (i18n) & Pistes audio futures

- **Socle i18n (`shared/i18n/`)** :
  - 5 langues d’interface supportées : **Français (`fr`)** (référence et repli automatique), **English (`en`)**, **Kiswahili (`sw`)**, **Lingála (`ln`)** et **Kikongo (`kg`)**, plus le mode `system`.
  - Les paroles et titres des cantiques restent strictement dans leur langue d’origine afin de ne jamais altérer le texte chanté.
  - La préférence `uiLanguage` est stockée dans `UserPreferences` et exportée dans la sauvegarde JSON portable.
- **Évolution audio optionnelle (sans lecteur UI pour l’instant)** :
  - `shared/schemas/canonical-corpus.schema.json` prévoit un tableau optionnel `audio?: AudioTrack[]` (`local_ref`, `hosted_audio`, `youtube_ref`) sur `Hymn` et `HymnVersion`.
  - Conformément aux choix produit (« recueil seulement » pour le lancement), aucun lecteur audio n’est affiché dans l’interface tant que la communauté n’en fait pas la demande. Pour une future intégration, privilégier des fichiers audio locaux (`<input type="file" accept="audio/*">` / IndexedDB) ou des flux MP3/AAC/OGG auto-hébergés plutôt que l’extraction audio cachée depuis YouTube (interdite par les conditions d’utilisation YouTube et bloquée sur mobile).
