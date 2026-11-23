# Architecture cible — Cantiques EUJC

## Principe directeur : Data-First & Spec-First

Pour que la PWA serve de socle fiable à **Android (Kotlin)** et **iOS (Swift)** sans réinventer la logique métier sur chaque plateforme :

1. **Données & Schémas agnostiques (`shared/`)**
   - Un seul format JSON normalisé pour les cantiques, validé par schéma.
   - Des règles identiques de tri, recherche et rendu des couplets/refrains documentées dans `shared/specs/`.
2. **Séparation stricte Logique / Interface dans `src/`**
   - `src/core/` : Fonctions pures TypeScript (recherche, parsing de couplets, tri, normalisation) — faciles à porter en Kotlin et Swift.
   - `src/services/` : Couche plateforme Web (IndexedDB, Service Worker, Wake Lock, Web Audio, Share API).
   - `src/features/` & `src/ui/` : Vues et composants React/Tailwind découplés des données brutes.
3. **Design Tokens communs (`shared/tokens/`)**
   - Même système de couleurs (clair, sombre, sépia/scène), typographie et espacements pour garantir une identité visuelle unifiée sur Web, Android et iOS.
