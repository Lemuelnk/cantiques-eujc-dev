# Guide de contribution — Cantiques EUJC

Merci de votre intérêt pour **Cantiques EUJC** ! Ce projet communautaire open source vise à offrir un recueil fiable, rapide, lisible et utilisable **hors ligne** sur **Web / PWA**, **Android** et **iOS**.

---

## 1. Domaines de contribution

1. **Paroles & Corrections de cantiques** (`legacy-pwa/app/data/canonical/*.json`) :
   - Corriger des coquilles d’orthographe ou de ponctuation.
   - Compléter des couplets ou refrains manquants.
   - Vérifier la numérotation et la catégorie d’origine.
2. **Traductions multilingues** :
   - Enrichir les versions en **Tshiluba (`lua`)**, **Swahili (`sw`)**, **Lingala (`ln`)**, **Français (`fr`)** et autres langues.
3. **Développement logiciel** :
   - **Web / PWA** : `src/` (React 19, TypeScript, Tailwind CSS v4, VitePWA) et `admin/` (interface Admin isolée).
   - **Android** : `platforms/android/` (Kotlin / Jetpack Compose + Media3 — Phase 3 implémentée).
   - **iOS** : `platforms/ios/` (Swift / SwiftUI — Phase 4 préparatoire).
   - **Outillage partagé & tests** : `scripts/`, `shared/` et `tests/`.
4. **Accessibilité & Ergonomie** :
   - Contraste, navigation clavier, lecteurs d’écran, affichage sur petits écrans.

---

## 2. Installation locale

### Prérequis
- **Node.js** `>= 20` et **npm** `>= 10` (compatible également avec Termux sur Android ARM64 ; voir [`docs/SETUP_TERMUX.md`](./docs/SETUP_TERMUX.md)).

### Démarrage
```bash
git clone https://github.com/Lemuelnk/cantiques-eujc-dev.git
cd cantiques-eujc-dev
npm install
npm run dev
```
L’application est accessible sur `http://localhost:3000`.

---

## 3. Modifier les cantiques (données canoniques)

> **Important** : Ne modifiez jamais uniquement `public/data/`. La source de vérité des corpus se trouve dans **`legacy-pwa/app/data/canonical/`**.

1. Modifiez le fichier JSON concerné dans `legacy-pwa/app/data/canonical/<categorie>.json`.
2. Respectez le format de blocs (`verse`, `refrain`, `comment`) décrit dans [`shared/specs/HYMN_RENDERING_AND_SHARE.md`](./shared/specs/HYMN_RENDERING_AND_SHARE.md).
3. Régénérez les index partagés et synchronisez `public/data/` :
   ```bash
   npm run data:build
   npm run data:validate
   ```

---

## 4. Modifier les tokens visuels ou icônes

- Les couleurs, échelles typographiques et paramètres de cartes de partage sont centralisés dans **`shared/tokens/design-tokens.json`**.
- Après toute modification des tokens, synchronisez les déclinaisons Android et iOS :
  ```bash
  npm run platforms:sync
  ```
- Si vous mettez à jour des ressources de partage, placez-les à la fois dans `public/assets/share/` et `legacy-pwa/app/assets/share/` afin que `npm run data:build` les préserve.

---

## 5. Vérifications obligatoires avant une Pull Request

Assurez-vous que toutes ces commandes réussissent sans erreur :

```bash
npm run data:validate
npm run platforms:sync
npm run android:sync
npm test
npm run lint
npm run build
```

### Bonnes pratiques de commit
- Utilisez des messages explicites, par exemple :
  - `data(lesson-5): corrige le refrain du cantique 42 en tshiluba`
  - `feat(reader): améliore la navigation clavier sur mobile`
  - `docs: précise la procédure Termux`

---

## 6. Signaler une anomalie ou proposer une amélioration

- Via l’application de développement : **[dev-cantiques-eujc.lnk-studio.com/signaler](https://dev-cantiques-eujc.lnk-studio.com/signaler?scope=global)**
- Via GitHub Issues sur ce dépôt.
- Contact mainteneur : `contact@lnk-studio.com` ([LNK Studio](https://lnk-studio.com)).
