# Setup et build sur Termux (Android ARM64)

## Contexte

Mise en place du projet **Cantiques EUJC** (PWA React/TypeScript + données partagées) sur Termux (Android ARM64).
Objectif : générer les données partagées, valider les types TypeScript et construire la PWA en local.

## État vérifié

- `npm install` : OK
- `npm run data:build` : OK (`1 131` cantiques uniques / `1 260` versions, `37` recueils)
- `npm run data:validate` : OK (`37` catégories, `1 131` cantiques indexés, `5` langues UI)
- `npm run lint` (`tsc --noEmit`) : OK (résolu avec TypeScript `^6.0.3`, pur JS compatible Android ARM64 / Termux)
- `npm run build` (`vite@^8.3` + Workbox PWA) : OK (`dist/` avec Service Worker hors ligne)
- `assets/share/` : OK (4 thèmes : `theme-albatre-or`, `theme-sanctuaire`, `theme-cedre`, `theme-lin-laiton` × 8 formats JPG + logos SVG/PNG)

## Problèmes rencontrés et solutions appliquées

### 1. Conflit peer dependency `esbuild` / `vite@8`
Solution appliquée : `esbuild` passé à `^0.28.0`.

### 2. Node.js cassé après upgrade Termux
Solution appliquée : `pkg reinstall nodejs` (Node.js 22+ recommandé pour `vite@^8`).

### 3. TypeScript 7 incompatible Android ARM64
Cause : TypeScript 7 (compilateur natif Go) ne publie pas de binaire `@typescript/typescript-android-arm64`.
Solution appliquée : `typescript` épinglé à `^6.0.3` (100 % JavaScript, compatible Termux ARM64 et Linux/macOS/Windows).

### 4. Postinstall `esbuild` bloqué par npm
Non bloquant ; si besoin : `npm install-scripts approve esbuild && npm rebuild esbuild`.

## Commandes de build

```bash
npm install
npm run data:build
npm run data:validate
npm run lint
npm test
npm run build
npm run dev
```
