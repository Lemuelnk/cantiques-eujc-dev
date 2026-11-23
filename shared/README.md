# Socle partagé multiplateforme (`shared/`)

Ce dossier constitue la **source de vérité unique (Single Source of Truth)** partagée entre :
- **Web / PWA** (`src/`)
- **Android Kotlin** (`platforms/android/`)
- **iOS Swift** (`platforms/ios/`)

## Contenu prévu (généré/normalisé après l'audit)

- `data/` : Données des cantiques nettoyées, indexées et versionnées.
- `schemas/` : Contrats **JSON Schema** stricts permettant de générer/valider les modèles en TypeScript, Kotlin (`kotlinx.serialization`) et Swift (`Codable`).
- `tokens/` : **Design tokens** agnostiques (couleurs clair/sombre, échelles typographiques, espacements, rayons) exportables vers CSS/Tailwind, Android Compose et iOS SwiftUI.
- `specs/` : Règles métier transverses (recherche insensible aux accents/numéros, formatage des strophes/refrains, persistance des favoris, lecture hors-ligne).
