# Base iOS — Cantiques EUJC (Phase 4)

## Cible & Stack retenues
- **Langage / UI** : Swift 5.10+ / SwiftUI (`NavigationStack`, `TabView`, `ShareLink`)
- **Cible minimum** : `iOS 16.0`
- **Architecture** : MVVM modulaire + Swift Package local `EUJCCore`
  - `EUJCCore` : modèles `Codable`, normalisation NFD (`.decomposedStringWithCanonicalMapping`), `computeRouteKey`, scoring de recherche et formatage texte identiques à `src/core/`.
  - `DataStore` : chargement asynchrone depuis `Bundle.main` (index mémoire rapide dès le lancement), `UserDefaults` pour les préférences, persistance JSON atomique dans `Application Support` pour favoris/récents + import/export `.fileExporter` / `.fileImporter` (`schemaVersion: "2.0.0"`).
  - `DesignSystem` : couleurs et échelles alimentées par `SharedTokens/ThemeTokens.swift`.
  - `Features` : `HomeView`, `SearchView`, `LibraryView`, `CategoryView`, `HymnReaderView` (avec `UIApplication.shared.isIdleTimerDisabled`), `FavoritesView`, `HistoryView`, `SettingsView`, `ReportView`.
- **Cartes de partage PNG** : rendu natif via SwiftUI `ImageRenderer` / `UIGraphicsImageRenderer` aux ratios `1:1` à `9:19` (`1080px`), partagé via `ShareLink` / `UIActivityViewController`.
