# Setup et build sur Termux (Android ARM64)

## Contexte

Mise en place du projet **Cantiques EUJC** (PWA React/TypeScript + données partagées) sur Termux (Android ARM64).
Objectif : générer les données partagées, valider les types TypeScript, exécuter les tests et construire la PWA en local.

## Versions requises

- Node.js : `22` (ou version 22.x compatible avec Vite 8).
- Bun : `1.4.5`, épinglé dans `.bun-version` et `package.json` (`packageManager: bun@1.4.5`).
- Le lockfile de référence est `bun.lock`. Utiliser `bun install --frozen-lockfile` pour reproduire les dépendances sans le modifier.

## État vérifié

- `bun install --frozen-lockfile` : OK (Bun 1.4.5)
- `bun run data:build` : OK (`1 131` cantiques uniques / `1 260` versions, `37` recueils)
- `bun run data:validate` : OK (`37` catégories, `1 131` cantiques indexés, `5` langues UI)
- `bun run lint` (`tsc --noEmit`) : OK (TypeScript `^6.0.3`, compatible Android ARM64 / Termux)
- `bun run test` : commande de tests unitaires du dépôt.
- `bun run build` : OK (`vite@^8.3` + Workbox PWA, `dist/` avec Service Worker hors ligne)
- `assets/share/` : OK (4 thèmes : `theme-albatre-or`, `theme-sanctuaire`, `theme-cedre`, `theme-lin-laiton` × 8 formats JPG + logos SVG/PNG).

## Problèmes rencontrés et solutions appliquées

### 1. Conflit peer dependency `esbuild` / `vite@8`

Dépendances alignées dans `package.json` et `bun.lock`. Ne pas régénérer le lockfile avec npm.

### 2. Node.js cassé après upgrade Termux

Solution appliquée : `pkg reinstall nodejs` (Node.js 22+ recommandé pour Vite 8).

### 3. TypeScript incompatible Android ARM64

Le projet utilise TypeScript `^6.0.3`, compilateur JavaScript compatible avec Termux ARM64.

## Commandes de build

Depuis la racine du dépôt :

```bash
node --version
bun --version
bun install --frozen-lockfile
bun run data:build
bun run data:validate
bun run lint
bun run test
bun run build
bun run dev
```

## Synchronisation Android

Après une modification du corpus, des dictionnaires ou des assets partagés :

```bash
bun run android:sync
```

Avant un commit, vérifier `git status --short` et ne commiter que les fichiers générés attendus.
