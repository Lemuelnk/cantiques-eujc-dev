# Guide pas à pas — Mise en place et synchronisation des données

Ce guide explique tranquillement, étape par étape, comment remettre vos données de cantiques dans l’application, vérifier que tout est propre, puis continuer vers la suite (Android Kotlin / iOS Swift).

---

## 1. Où en est-on actuellement ?

- **Le socle partagé (`shared/`)**, **la PWA Web (`src/`)** et **l’application Android (`platforms/android/`)** sont implémentés et synchronisés autour des **37 fichiers canoniques** (`1 131` cantiques uniques / `1 260` versions) déjà présents dans `legacy-pwa/app/data/canonical/`.
- **La palette graphique** suit les tokens EUJC (`shared/tokens/design-tokens.json`) :
  - Jour : *Albâtre & Encre Lapis* (`#F7F8FB`, `#16428B`, laiton `#8E631F`).
  - Nuit : *Sanctuaire Nocturne* (`#0B111D`, `#75A4FF`, laiton `#E5BF73`).
- Utilisez la procédure ci-dessous à chaque ajout ou mise à jour en masse de fichiers dans `legacy-pwa/app/data/canonical/` ou `legacy-pwa/app/assets/share/`.

---

## 2. Étape 1 — Remettre vos fichiers sources au bon endroit

Depuis votre dépôt GitHub ou votre copie locale de l’ancienne PWA :

### A. Les cantiques (obligatoire)
Copiez tous vos fichiers `.json` canoniques (les 37 fichiers par leçon/catégorie) dans :

```text
legacy-pwa/app/data/canonical/
```

Exemple attendu :
```text
legacy-pwa/app/data/canonical/
├── lesson-1.json
├── lesson-2.json
├── ...
├── dimanche-louange.json
├── priere-invocation.json
└── a-classer-francais.json
```

### B. Les visuels de cartes de partage (optionnel)
Si vous souhaitez utiliser vos textures d’arrière-plan et logos pour le studio de partage PNG, copiez votre ancien dossier `assets/share/` vers :

```text
legacy-pwa/app/assets/share/
├── themes/   (ex: theme-albatre-or-1x1.jpg, theme-sanctuaire-9x16.jpg, ...)
└── logo/     (ex: logo-cantiques-eujc-albatre-or.png, logo-cantiques-eujc-sanctuaire.png, ...)
```

*(Note : si ce dossier n’est pas présent, l’application génère déjà des cartes PNG propres avec les couleurs de la palette.)*

---

## 3. Étape 2 — Générer les fichiers partagés et synchroniser la PWA

Installez d'abord les dépendances de façon reproductible :

```bash
bun install --frozen-lockfile
```

Le lockfile de référence est `bun.lock` : n'utilisez pas `npm install` pour l'actualiser.

Une fois vos fichiers copiés dans `legacy-pwa/`, ouvrez un terminal à la racine du projet (Node.js 22 et Bun 1.4.5) et lancez :

```bash
bun run data:build
```

**Ce que fait cette commande automatiquement :**
1. Lit tous les fichiers dans `legacy-pwa/app/data/canonical/*.json`.
2. Calcule les clés de route déterministes (`routeKey`), normalise les titres/paroles (sans accents) et unifie les codes langues (`fr`, `sw`, `lua`, `ln`, `autres`).
3. Génère 3 fichiers propres dans `shared/data/` **et** les copie dans `public/data/` :
   - `catalog.json` (domaines + toutes les rubriques avec compteurs réels)
   - `stats.json` (statistiques globales du recueil)
   - `search-index.json` (index de recherche rapide multi-langues)
4. Copie tous vos fichiers de cantiques dans `public/data/canonical/`.
5. Copie `legacy-pwa/app/assets/share/` (si présent) vers `public/assets/share/`.

---

## 4. Étape 3 — Vérifier que tout est valide

Lancez ensuite la validation :

```bash
bun run data:validate
```

Vous devez voir un message de confirmation indiquant le nombre exact de catégories, de cantiques indexés et de fichiers canoniques présents dans `public/data/canonical/`.

---

## 5. Étape 4 — Tester l’application Web / PWA

1. Vérifiez le TypeScript, les tests unitaires et le build de production (avec Service Worker hors ligne) :
   ```bash
   bun run lint && bun run test && bun run build
   ```
2. Ou lancez en développement local :
   ```bash
   bun run dev
   ```
3. Vérifiez dans le navigateur :
   - **Accueil** : les compteurs s’affichent et la recherche trouve vos cantiques.
   - **Bibliothèque / Catégories** : toutes les leçons et rubriques sont cliquables.
   - **Lecteur** : changement de langue, police, taille, mode sombre/clair, bouton *Garder l’écran allumé*, *Favoris*, et **Studio de partage** (copie texte + téléchargement image PNG).
   - **Paramètres** : bouton *« Télécharger tout le recueil hors ligne »* + export/import JSON.

---

## 6. Étape 5 — Synchronisation Android & suite iOS

1. Pour mettre à jour les assets embarqués de l’application **Android (Phase 3 implémentée)** dans `platforms/android/app/src/main/assets/` après une régénération des données :
   ```bash
   bun run android:sync
   ```
2. Faites un **commit + push sur GitHub** (pour sauvegarder `legacy-pwa/`, `shared/`, `src/`, `public/`, `platforms/` et `docs/`).
3. **Phase 4 (préparatoire)** : implémentation de l’application **iOS (Swift / SwiftUI)** dans `platforms/ios/` sur la même source de vérité `shared/`.
