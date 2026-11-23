# Checklist d'audit — Cantiques EUJC

Cette grille servira de base dès que la PWA existante aura été déposée dans `legacy-pwa/` et récupérée via GitHub.

## 1. Inventaire & Architecture
- Cartographie des fichiers HTML, CSS, JS, JSON et assets.
- Identification des dépendances externes (polices, icônes, librairies CDN, médias).
- Repérage de la dette technique (code dupliqué, variables globales, couplage DOM/logique).

## 2. Modèle de données (JSON des cantiques)
- Structure des entrées (numéro, titre, strophes, refrain, auteur, tonalité, catégories/thèmes, tags, audio/partitions).
- Cohérence typographique, encodage UTF-8, gestion des sauts de ligne et caractères spéciaux.
- Doublons, champs manquants ou hétérogènes à normaliser vers `shared/schemas/` et `shared/data/`.

## 3. Fonctionnalités & Règles métier
- Recherche (par numéro, titre, paroles, insensible aux accents/casse).
- Navigation, filtres/catégories, favoris, historique, playlists/cultes, partage.
- Personnalisation de lecture (taille de police, mode nuit/clair, défilement, garder l'écran allumé).

## 4. Capacités PWA & Hors-ligne
- Audit du `manifest` (nom, icônes maskable, `start_url`, `display`, `theme_color`).
- Audit du Service Worker (stratégie de cache, mise à jour de version, fallback offline).
- Stockage local (`localStorage` vs `IndexedDB`) et stratégie de migration des préférences/favoris utilisateurs.

## 5. UI / UX & Accessibilité
- Ergonomie mobile-first (utilisation d'une main, lisibilité en salle peu éclairée).
- Contraste, hiérarchie typographique, responsive desktop/tablette/mobile.
- Extraction des tokens visuels vers `shared/tokens/`.
