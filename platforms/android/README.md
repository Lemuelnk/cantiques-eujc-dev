# Base Android — Cantiques EUJC (Phase 3)

## Cible & Stack retenues
- **Langage / UI** : Kotlin 2.x + Jetpack Compose + Material 3 (stylisé via `ThemeTokens.kt`)
- **Min SDK** : `24` (Android 7.0) · **Target SDK** : `35`
- **Architecture** : Clean Architecture + MVVM (`StateFlow`)
  - `:core:model` & `:core:text` : normalisation NFD (`java.text.Normalizer`), `computeRouteKey`, scoring de recherche et formatage texte identiques à `src/core/`.
  - `:core:data` : chargement des JSON embarqués dans `assets/data/` + index mémoire rapide (ou Room FTS5), `DataStore<Preferences>` pour les réglages, persistance locale pour favoris/récents et import/export JSON (`schemaVersion: "2.0.0"`).
  - `:core:design` : thème Material 3 alimenté par `shared-tokens/ThemeTokens.kt`.
  - `:feature:*` : `Home`, `Search`, `Library`, `Category`, `HymnReader` (avec `FLAG_KEEP_SCREEN_ON`), `Favorites`, `History`, `Settings`, `Report`.
- **Cartes de partage PNG** : rendu off-screen via `android.graphics.Canvas` + `StaticLayout` aux ratios `1:1` à `9:19` (`1080px`), partagé via `FileProvider` et `Intent.ACTION_SEND`.
