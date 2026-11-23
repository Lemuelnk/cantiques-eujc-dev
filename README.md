# Cantiques EUJC

Recueil des cantiques multiplateforme (**Web / PWA**, **Android Kotlin**, **iOS Swift**).

Ce repository est structuré pour :
1. **Accueillir et auditer** la PWA existante (HTML / CSS / JS / JSON) dans `legacy-pwa/`.
2. **Refondre et harmoniser** la version **Web / PWA** (à la racine `src/` + `public/`) afin qu'elle serve de **référence technique, fonctionnelle et visuelle**.
3. **Alimenter les clients natifs** (`platforms/android` et `platforms/ios`) via un socle partagé dans `shared/` (données normalisées, schémas JSON, design tokens, spécifications).

---

## Structure du repository

```text
.
├── legacy-pwa/            # Dépôt de la PWA actuelle (JS/HTML/CSS/JSON) pour audit
├── src/                   # Nouvelle Web/PWA refondue (React + TypeScript + Vite)
│   ├── core/              # Modèles métier, moteur de recherche, règles pures
│   ├── features/          # Modules fonctionnels (liste, lecteur, favoris, réglages...)
│   ├── services/          # Stockage offline, cache, audio, PWA
│   └── ui/                # Composants d'interface réutilisables
├── public/                # Assets statiques PWA (manifest, icônes, service worker)
├── shared/                # Source de vérité multiplateforme (Web + Kotlin + Swift)
│   ├── data/              # Jeux de données cantiques normalisés
│   ├── schemas/           # Contrats JSON Schema (cantique, recueil, index)
│   ├── tokens/            # Design tokens (couleurs, typographie, espacements, thèmes)
│   └── specs/             # Spécifications fonctionnelles & UX transverses
├── platforms/
│   ├── android/           # Client Android (Kotlin / Jetpack Compose)
│   └── ios/               # Client iOS (Swift / SwiftUI)
└── docs/                  # Grille d'audit et architecture multiplateforme
```

---

## Prochaines étapes

1. **Exporter ce repository vers GitHub.**
2. **Déposer l'ensemble de ta PWA actuelle** (fichiers `.html`, `.css`, `.js`, `.json`, `manifest`, `sw.js`, icônes, audio, etc.) dans le dossier `legacy-pwa/`.
3. **Pousser sur GitHub et effectuer le pull ici** pour lancer l'audit complet (voir `docs/AUDIT_CHECKLIST.md`).
