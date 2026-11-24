# Setup et build sur Termux (Android ARM64)

## Contexte

Mise en place du projet eujc (refonte PWA React/TypeScript) sur Termux.
Objectif : generer les donnees partagees et builder la PWA.
Resultat : donnees OK, build Vite OK, lint TypeScript bloque.

## Etat final (mis a jour)

- npm install : OK (481 packages)
- data:build : OK (1746 cantiques, 37 recueils)
- data:validate : OK (37 categories, 1746 indexes)
- vite build : OK (dist/ avec Service Worker hors ligne)
- tsc (lint) : OK (resolu en passant a TypeScript ^6.0.3, pur JS compatible Android ARM64 / Termux)
- assets/share : OK (4 textures generees : theme-cream.jpg, theme-midnight.jpg, theme-forest.jpg, theme-botanical.jpg + logos vectoriels)

## Problemes rencontres et solutions appliquees

### 1. Conflit peer dependency esbuild / vite@8
Solution appliquee : `esbuild` passe a `^0.28.0`.

### 2. Node.js casse apres upgrade Termux
Solution appliquee : `pkg reinstall nodejs`.

### 3. TypeScript 7.0.2 incompatible Android ARM64
Cause : TypeScript 7 (compilateur natif Go) ne publie pas de binaire `@typescript/typescript-android-arm64`.
Solution appliquee : `typescript` passe a `^6.0.3` (100 % JavaScript, compatible Termux ARM64 et Linux/macOS/Windows).

### 4. Postinstall esbuild bloque par npm 12
Non bloquant ; si besoin : `npm install-scripts approve esbuild && npm rebuild esbuild`.

## Commandes de build

```bash
npm install
npm run data:build
npm run data:validate
npm run lint
npm run build
npm run dev
```

