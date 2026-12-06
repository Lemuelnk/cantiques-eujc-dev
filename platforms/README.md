# Socle Multiplateforme — Android & iOS

Ce dossier regroupe les **bases communes** pour les déclinaisons natives de **Cantiques EUJC**, à partir de la source de vérité unique `shared/`.

## Principes communs
- **Source de vérité** :
  - Données canoniques (`37` catégories, `1 131` cantiques uniques / `1 260` versions) : `shared/data/` et `public/data/canonical/`
  - Traductions d’interface (`fr`, `en`, `sw`, `ln`, `kg`) : `shared/i18n/`
  - Tokens de design (couleurs Albâtre/Lapis/Laiton/Sanctuaire, échelles, cartes de partage) : `shared/tokens/design-tokens.json`
  - Spécifications fonctionnelles : `shared/specs/` (`SEARCH_AND_ROUTING.md`, `HYMN_RENDERING_AND_SHARE.md`, `USER_STORAGE_AND_SYNC.md`, `REPORT_API.md`)
- **Synchronisation des tokens et assets** :
  ```bash
  npm run platforms:sync
  npm run android:sync
  ```
  - `platforms:sync` génère `platforms/android/shared-tokens/ThemeTokens.kt` et `platforms/ios/SharedTokens/ThemeTokens.swift`.
  - `android:sync` synchronise `public/data/`, `shared/i18n/` et `public/assets/share/` vers `platforms/android/app/src/main/assets/`.
- **État des plateformes** :
  - **Android (`platforms/android/`)** : application native complète (lecteur, recherche, partage PNG, lecteur audio Media3 + cache hors ligne, OTA).
  - **iOS (`platforms/ios/`)** : socle préparatoire SwiftUI (implémentation complète prévue en Phase 4).
- **Sauvegarde portable inter-plateformes** :
  Web/PWA, Android et iOS utilisent exactement le même format JSON (`schemaVersion: "2.0.0"`) pour exporter/importer préférences, favoris et historique sans compte ni serveur.
- **API de signalement** :
  `POST https://lnk-studio.com/api/cantiques-reports` (ou `dev.lnk-studio.com` en DEV) avec `"platform": "android"` ou `"ios"`.
