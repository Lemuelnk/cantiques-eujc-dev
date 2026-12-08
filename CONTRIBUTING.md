# Guide de contribution — Cantiques EUJC

Merci de contribuer à Cantiques EUJC. Le projet vise à rendre le recueil accessible sur Web/PWA et Android, avec une expérience fiable et utilisable hors ligne.

Avant toute contribution, lisez également le [Code de conduite](./CODE_OF_CONDUCT.md), la [Politique de sécurité](./SECURITY.md) et la [note sur les licences et les droits des contenus](./docs/LICENCE-DU-CODE-ET-DROITS-DES-CONTENUS.md).

## 1. Domaines de contribution

- **Corrections du corpus** : orthographe, ponctuation, couplets, refrains, numérotation et classement.
- **Traductions** : Tshiluba (`lua`), Swahili (`sw`), Lingala (`ln`), Français (`fr`) et autres langues.
- **Développement Web/PWA** : `src/`, `shared/`, `scripts/` et `tests/`.
- **Android** : `platforms/android/` (Kotlin, Jetpack Compose et Media3).
- **iOS** : `platforms/ios/` (socle préparatoire).
- **Accessibilité** : contraste, navigation clavier, lecteurs d’écran et affichage sur petits écrans.

## 2. Installation locale

### Prérequis

- Node.js 20 ou supérieur
- npm 10 ou supérieur

### Démarrage

```bash
git clone https://github.com/Lemuelnk/cantiques-eujc-dev.git
cd cantiques-eujc-dev
npm install
npm run dev
```

L’application est accessible sur `http://localhost:3000`.

## 3. Modifier le corpus

La source de vérité des corpus se trouve dans `legacy-pwa/app/data/canonical/`. Ne modifiez pas uniquement les fichiers générés dans `public/data/` ou `shared/data/`.

1. Modifiez le fichier JSON canonique concerné.
2. Respectez le format décrit dans `shared/specs/HYMN_RENDERING_AND_SHARE.md`.
3. Exécutez les commandes de génération et de validation :

```bash
npm run data:build
npm run data:validate
```

Pour les corrections de paroles ou de traductions, décrivez précisément le changement et fournissez une référence ou une source lorsque cela est possible. Les propositions de contenu sont soumises à relecture.

**Droits sur les contenus :** ne proposez que des textes, traductions, images ou enregistrements que vous êtes autorisé à soumettre. La licence MIT du code ne donne pas automatiquement de droits sur les paroles, traductions ou audios. Consultez la note sur les droits des contenus avant toute contribution de ce type.

## 4. Modifier les tokens et ressources

- Les paramètres visuels sont centralisés dans `shared/tokens/design-tokens.json`.
- Après une modification des tokens, exécutez `npm run platforms:sync`.
- Pour les ressources de partage, vérifiez leur présence dans les emplacements source et public attendus par le script de génération.

## 5. Vérifications avant une Pull Request

Exécutez les contrôles adaptés à votre changement :

```bash
npm run data:build
npm run data:validate
npm run platforms:sync
npm run android:sync
npm test
npm run lint
npm run build
```

Une Pull Request doit expliquer le problème, la solution, les fichiers concernés et les vérifications effectuées. N’incluez jamais de secrets, tokens, mots de passe, clés privées ou fichiers de signature.

## 6. Signaler un problème

- Ouvrez une [GitHub Issue](https://github.com/Lemuelnk/cantiques-eujc-dev/issues) pour une anomalie non sensible ou une proposition d’amélioration.
- Pour une vulnérabilité de sécurité, suivez exclusivement la procédure de [SECURITY.md](./SECURITY.md).
- Pour une correction du corpus, indiquez le cantique concerné, la langue, le passage actuel, la correction proposée et sa source si disponible.

