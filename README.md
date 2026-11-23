# Cantiques EUJC — Recueil Multiplateforme

Application numérique multilingue des cantiques de l’**Église Universelle de Jésus-Christ** (Swahili, Tshiluba, Lingala, Français), conçue autour d’un socle commun pour le **Web / PWA**, **Android (Kotlin)** et **iOS (Swift)**.

---

## Architecture du dépôt

```text
cantiques-eujc/
├── docs/                       # Guides d'utilisation, synchronisation & architecture
├── legacy-pwa/                 # Source d'import des corpus JSON canoniques & médias d'origine
│   └── app/
│       ├── data/canonical/     # Vos 37 fichiers JSON de cantiques à déposer ici
│       └── assets/share/       # (Optionnel) Fonds et logos PNG pour les cartes de partage
├── shared/                     # Source de vérité commune (Web, Android, iOS)
│   ├── data/                   # catalog.json, stats.json, search-index.json (générés)
│   ├── schemas/                # Schémas JSON de validation
│   ├── specs/                  # Spécifications fonctionnelles partagées (recherche, rendu, stockage, API)
│   └── tokens/                 # design-tokens.json (palette Albâtre/Lapis/Laiton & Sanctuaire Nocturne)
├── scripts/
│   ├── build-shared-data.mjs   # Génère shared/data/ et synchronise public/data/
│   └── validate-shared.mjs     # Vérifie la cohérence des tokens, index et corpus
├── public/                     # Actifs Web/PWA servis statiquement (manifeste, icônes, data/)
└── src/                        # Application React + TypeScript + VitePWA (Phase 2)
    ├── core/                   # Logique pure (normalisation, recherche, routage, rendu Canvas PNG)
    ├── services/               # Chargement du catalogue, stockage local, API signalement, hooks PWA
    ├── ui/                     # Shell adaptatif, routeur SPA, modales de partage & lecture
    └── features/               # Pages (Accueil, Recherche, Bibliothèque, Catégorie, Lecteur, etc.)
```

---

## Que faire maintenant ? (Démarrage rapide)

👉 Consultez le guide détaillé étape par étape : **[docs/GUIDE_MISE_EN_PLACE_DONNEES.md](./docs/GUIDE_MISE_EN_PLACE_DONNEES.md)**.

En résumé :
1. Déposez vos fichiers JSON canoniques dans `legacy-pwa/app/data/canonical/`.
2. Générez et synchronisez les données :
   ```bash
   npm run data:build
   npm run data:validate
   ```
3. Lancez ou compilez la PWA :
   ```bash
   npm run dev     # Serveur local sur le port 3000
   npm run build   # Build de production + Service Worker hors ligne
   npm run lint    # Vérification TypeScript
   ```

---

## Feuille de route multiplateforme

- [x] **Phase 1 — Socle partagé** : tokens, schémas, spécifications et pipeline de données (`shared/`, `scripts/`).
- [x] **Phase 2 — Refonte Web / PWA** : application React/TypeScript/VitePWA hors ligne avec palette révisée.
- [ ] **Phase 3 — Android (Kotlin / Jetpack Compose)** dans `platforms/android/` à partir de `shared/`.
- [ ] **Phase 4 — iOS (Swift / SwiftUI)** dans `platforms/ios/` à partir de `shared/`.
