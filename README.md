<div align="center">
  <img src=".github/social-preview.png" alt="Cantiques EUJC — Le recueil dans votre poche" width="100%" />

  <h1>Cantiques EUJC — Le recueil dans votre poche</h1>

  <p>
    Recueil numérique multilingue et open source des cantiques de l’<strong>Église Universelle de Jésus-Christ</strong><br />
    <strong>Tshiluba · Swahili · Lingala · Français</strong> — conçu pour le culte, la prière et l’étude, 100 % utilisable hors ligne.
  </p>

  <p>
    <a href="https://dev-cantiques-eujc.lnk-studio.com"><strong>Aperçu Développement (PWA)</strong></a> ·
    <a href="https://cantiques-eujc.lnk-studio.com">Production</a> ·
    <a href="./docs/ARCHITECTURE.md">Architecture</a> ·
    <a href="./CONTRIBUTING.md">Contribuer</a> ·
    <a href="./LICENSE">Licence MIT</a>
  </p>
</div>

---

## Aperçu du projet

**Cantiques EUJC** est une initiative communautaire développée pour préserver et rendre facilement accessibles les cantiques de l’Église Universelle de Jésus-Christ sur tous les écrans :

- **Web / PWA (développement)** : [dev-cantiques-eujc.lnk-studio.com](https://dev-cantiques-eujc.lnk-studio.com) — refonte active de la version en production ([cantiques-eujc.lnk-studio.com](https://cantiques-eujc.lnk-studio.com)), installable sur Android, iOS et ordinateur, avec fonctionnement hors ligne complet et lecteur audio intégré.
- **Android (Kotlin / Jetpack Compose)** : application native complète dans `platforms/android/` à partir de `shared/` (lecteur Media3, cache audio hors ligne et mises à jour OTA).
- **iOS (Swift / SwiftUI)** : socle préparatoire dans `platforms/ios/` à partir de `shared/`.

### Chiffres du recueil
- **1 131** cantiques uniques (**1 260** versions) organisés en **37** recueils actifs (*Leçons du Chemin*, *Cantiques du Dimanche*, *Cantiques de prière*, *Autres recueils*).
- **4** langues principales (**Tshiluba**, **Swahili**, **Lingala**, **Français**) + variantes linguistiques en cours de classement.

---

## Fonctionnalités principales

- **Recherche instantanée sans accents** : par numéro, titre ou paroles, avec filtre par langue et par domaine.
- **Lecteur pensé pour le culte** :
  - Changement de langue directement dans le cantique lorsque plusieurs versions existent.
  - Mode clair (*Albâtre & Encre Lapis*) et mode sombre (*Sanctuaire Nocturne*).
  - Choix de typographie (`Open Sans`, `Lora`, `Atkinson Hyperlegible`, `Système`) et taille du texte (`0.85×` à `1.3×`).
  - Option **Garder l’écran allumé** (Wake Lock) pendant la lecture.
  - Navigation fluide *Cantique précédent / suivant* au sein du recueil.
- **Lecteur audio hybride (Android natif & Web PWA)** :
  - Hébergement audio centralisé sur Cloudflare R2 (`https://audio.lnk-studio.com`) sans embarquer les fichiers dans l’APK ni le bundle PWA.
  - Lecture native en arrière-plan et contrôles sur écran verrouillé (`Media3` sur Android, `Media Session API` + mini-lecteur persistant sur Web PWA), contrôle de vitesse (`0.85× / 1× / 1.25×`) et choix de variante audio.
  - Téléchargement explicite et mise en cache automatique pour l’écoute hors ligne ; les cantiques sans enregistrement affichent normalement leurs paroles.
- **Studio de partage illustré (PNG & texte)** :
  - Génération locale d’images haute définition dans **8 formats** (`1:1` à `9:19`) et **4 thèmes** (*Albâtre & Or*, *Sanctuaire*, *Cèdre*, *Lin & Laiton*).
  - Copie formatée des paroles et partage natif.
- **100 % Hors ligne & données portables** :
  - Mise en cache complète du recueil en un clic depuis *Paramètres* et gestion du stockage audio local.
  - Sauvegarde / restauration des favoris, de l’historique et des préférences en JSON (`schemaVersion: "2.0.0"`), sans compte ni pistage.

---

## Démarrage rapide (Développement)

### Prérequis
- Node.js `>= 20` et npm `>= 10` (compatible Linux, macOS, Windows et Android via [Termux](./docs/SETUP_TERMUX.md)).

### Installation et commandes
```bash
git clone https://github.com/Lemuelnk/cantiques-eujc-dev.git
cd cantiques-eujc-dev
npm install
```

| Commande | Rôle |
| --- | --- |
| `npm run dev` | Démarre le serveur de développement sur le port `3000` |
| `npm run data:build` | Génère `shared/data/*` et synchronise `public/data/` + `assets/share/` |
| `npm run data:validate` | Vérifie l’intégrité des tokens, index et 37 corpus canoniques |
| `npm run platforms:sync` | Génère `ThemeTokens.kt` (Android) et `ThemeTokens.swift` (iOS) |
| `npm run android:sync` | Copie données, traductions i18n et visuels vers `platforms/android/app/src/main/assets/` |
| `npm test` | Exécute la suite de tests unitaires TypeScript (`tests/*.test.ts`) |
| `npm run lint` | Vérifie le typage TypeScript (`tsc --noEmit`) |
| `npm run build` | Compile la PWA de production + Service Worker dans `dist/` |

---

## Documentation complémentaire

- **[docs/ARCHITECTURE.md](./docs/ARCHITECTURE.md)** — Architecture technique, pipeline `shared/`, stratégie hors ligne et feuille de route Android/iOS.
- **[docs/SCHEMA_ET_API_RAPPORTS.md](./docs/SCHEMA_ET_API_RAPPORTS.md)** — Extension du schéma canonique (fusions, scissions), stockage backend et types de validation de l’API des rapports.
- **[docs/CONFIGURATION_DEV_ET_ADMIN.md](./docs/CONFIGURATION_DEV_ET_ADMIN.md)** — Guide étape par étape : configuration DEV/PROD (GitHub, Cloudflare, Turnstile, D1, Access), page Admin `Lnk-studio-dev`, automatisation et plan de tests.
- **[docs/GUIDE_MISE_EN_PLACE_DONNEES.md](./docs/GUIDE_MISE_EN_PLACE_DONNEES.md)** — Guide étape par étape pour importer et synchroniser les corpus JSON.
- **[docs/SETUP_TERMUX.md](./docs/SETUP_TERMUX.md)** — Notes d’environnement et build sur mobile Android (Termux ARM64).
- **[CONTRIBUTING.md](./CONTRIBUTING.md)** — Comment proposer des corrections de paroles, traductions ou évolutions logicielles.
- **[CODE_OF_CONDUCT.md](./CODE_OF_CONDUCT.md)** — Charte de bienveillance communautaire.

---

## Feuille de route multiplateforme

- [x] **Phase 1 — Socle partagé** : tokens (`shared/tokens/`), schémas (`shared/schemas/`), spécifications (`shared/specs/`) et scripts de synchronisation (`scripts/`).
- [x] **Phase 2 — Web / PWA** : application React + TypeScript + VitePWA hors ligne (incluant lecteur audio persistant, Media Session, cache hors ligne et espace Admin isolé `/admin/`).
- [x] **Phase 3 — Android (Kotlin / Jetpack Compose)** : application native hors ligne dans `platforms/android/` (lecteur Media3, cache audio, partage PNG et mises à jour OTA).
- [ ] **Phase 4 — iOS (Swift / SwiftUI)** dans `platforms/ios/` (socle préparatoire).

---

## Crédits & Contact

Projet communautaire pour l’**Église Universelle de Jésus-Christ** — développé par **[LNK Studio](https://lnk-studio.com)**.

- **Environnement de développement (Cloudflare Pages `cantiques-eujc-dev`)** : [https://dev-cantiques-eujc.lnk-studio.com](https://dev-cantiques-eujc.lnk-studio.com)
- **Production (`cantiques-eujc`)** : [https://cantiques-eujc.lnk-studio.com](https://cantiques-eujc.lnk-studio.com)
- **Site LNK Studio** : [https://lnk-studio.com](https://lnk-studio.com)
- **Contact** : `contact@lnk-studio.com`

---

## Licence

Distribué sous licence **[MIT](./LICENSE)**. Les contributions de la communauté sont les bienvenues !
