# Guide pas à étape — Mise en place et synchronisation des données

Ce guide explique tranquillement, étape par étape, comment remettre vos données de cantiques dans l’application, vérifier que tout est propre, puis continuer vers la suite (Android Kotlin / iOS Swift).

---

## 1. Où en est-on actuellement ?

- **Le socle partagé (`shared/`)** et **toute la nouvelle application Web/PWA (`src/`)** sont prêts et compilent sans erreur.
- **La palette graphique** a été revue autour de l’emblème EUJC :
  - Jour : *Albâtre & Encre Lapis* (`#F7F8FB`, `#16428B`, laiton `#8E631F`).
  - Nuit : *Sanctuaire Nocturne* (`#0B111D`, `#75A4FF`, laiton `#E5BF73`).
- **Ce qui manque uniquement** : vos fichiers de paroles (`canonical/*.json`) qui étaient dans `legacy-pwa/`. Par sécurité, aucune fausse parole ni aucun faux compteur n’a été inventé dans le code.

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

Une fois vos fichiers copiés dans `legacy-pwa/`, ouvrez un terminal à la racine du projet et lancez :

```bash
npm run data:build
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
npm run data:validate
```

Vous devez voir un message de confirmation indiquant le nombre exact de catégories, de cantiques indexés et de fichiers canoniques présents dans `public/data/canonical/`.

---

## 5. Étape 4 — Tester l’application Web / PWA

1. Vérifiez le TypeScript et le build de production (avec Service Worker hors ligne) :
   ```bash
   npm run lint && npm run build
   ```
2. Ou lancez en développement local :
   ```bash
   npm run dev
   ```
3. Vérifiez dans le navigateur :
   - **Accueil** : les compteurs s’affichent et la recherche trouve vos cantiques.
   - **Bibliothèque / Catégories** : toutes les leçons et rubriques sont cliquables.
   - **Lecteur** : changement de langue, police, taille, mode sombre/clair, bouton *Garder l’écran allumé*, *Favoris*, et **Studio de partage** (copie texte + téléchargement image PNG).
   - **Paramètres** : bouton *« Télécharger tout le recueil hors ligne »* + export/import JSON.

---

## 6. Étape 5 — Pour la suite (Android Kotlin & iOS Swift)

Une fois que la PWA est validée avec vos vraies données :
1. Faites un **commit + push sur GitHub** (pour sauvegarder `shared/`, `src/`, `public/` et `docs/`).
2. Vous pourrez ensuite demander :
   - **Phase 3** : création de l’application **Android (Kotlin / Jetpack Compose)** dans `platforms/android/` qui consommera directement `shared/data/` et `shared/tokens/design-tokens.json`.
   - **Phase 4** : création de l’application **iOS (Swift / SwiftUI)** dans `platforms/ios/` sur la même source de vérité.
