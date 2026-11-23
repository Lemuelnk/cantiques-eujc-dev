# Setup et build sur Termux (Android ARM64)

## Contexte

Mise en place du projet eujc (refonte PWA React/TypeScript) sur Termux.
Objectif : generer les donnees partagees et builder la PWA.
Resultat : donnees OK, build Vite OK, lint TypeScript bloque.

## Etat final

- npm install : OK (481 packages)
- data:build : OK (1746 cantiques, 37 recueils)
- data:validate : OK (37 categories, 1746 indexes)
- vite build : OK (dist/ ~6.6 Mo)
- tsc (lint) : ECHEC (TypeScript 7 incompatible Android ARM64)

## Problemes rencontres

### 1. Conflit peer dependency esbuild / vite@8

Erreur : peerOptional esbuild ^0.27.0 || ^0.28.0 from vite@8.3.8,
mais package.json demandait esbuild ^0.25.0.

Solution : npm pkg set devDependencies.esbuild=^0.28.0

### 2. Node.js casse apres upgrade Termux

Erreur : CANNOT LINK EXECUTABLE node: library libicui18n.so.78 not found.

Cause : paquet nodejs-lts casse apres mise a jour systeme.

Solution : pkg reinstall nodejs (remplace nodejs-lts par nodejs v26.13.1).

### 3. TypeScript 7.0.2 incompatible Android ARM64

Erreur : Unable to resolve @typescript/typescript-android-arm64.

Cause : TypeScript 7 (compilateur natif Go) ne publie pas de binaire
pour Android ARM64.

Solution proposee : retrograder typescript vers ^6.0.0.
NON APPLIQUEE (limite data mobile, tsc non bloquant pour vite build).

### 4. Postinstall esbuild bloque par npm 12

Avertissement : install-scripts blocked for esbuild (postinstall).
Non bloquant : vite build a reussi malgre cela.

Solution si necessaire : npm install-scripts approve esbuild puis npm rebuild esbuild.

## Modifications effectuees

- package.json : esbuild ^0.25.0 -> ^0.28.0
- legacy-pwa/app/data/canonical/ : 37 JSON copies depuis cantiques-eujc
- shared/data/ et public/data/ : generes par data:build
- public/data/canonical/ : 37 JSON copies automatiquement

## Commandes de build

npm install
npm run data:build
npm run data:validate
npm run lint
npm run build
npm run dev

## Environnement

- Node.js v26.13.1 (Termux)
- npm 12.2.3
- esbuild 0.28.2
- TypeScript 7.0.2 (incompatible, a retrograder)

## Prochaines etapes

1. Sur une machine non-Android (ou avec plus de data) :
   npm pkg set devDependencies.typescript=^6.0.0
   npm install
   npm run lint
2. Tester la PWA : npm run dev puis http://localhost:3000
3. Commit + push du dist/ si build valide
