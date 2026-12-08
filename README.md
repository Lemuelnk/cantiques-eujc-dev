# Cantiques EUJC

> Le recueil numérique multilingue de l’Église Universelle de Jésus-Christ.

Cantiques EUJC est une application de consultation, de recherche et de lecture de cantiques, conçue pour le Web/PWA et Android. L’application privilégie l’accessibilité, la lecture hors ligne et une expérience adaptée au culte.

**Langues :** Tshiluba, Swahili, Lingala et Français.

## Fonctionnalités

- Recherche par numéro, titre et paroles.
- Consultation des recueils et des différentes versions linguistiques.
- Favoris, historique et préférences conservés localement.
- Lecture hors ligne des données téléchargées.
- Lecteur audio sur Web/PWA et Android lorsque des enregistrements sont disponibles.
- Partage de cantiques sous forme d’images ou de texte.
- Application Android native avec Kotlin, Jetpack Compose et Media3.

## Applications

- **Application Web :** https://cantiques-eujc.lnk-studio.com
- **Site du mainteneur :** https://lnk-studio.com

Les environnements de développement, outils d’administration et procédures d’exploitation ne sont pas documentés dans ce guide public.

## Démarrage local

### Prérequis

- Node.js 20 ou supérieur
- npm 10 ou supérieur

### Installation

```bash
git clone https://github.com/Lemuelnk/cantiques-eujc-dev.git
cd cantiques-eujc-dev
npm install
npm run dev
```

L’application de développement est disponible sur `http://localhost:3000`.

### Commandes utiles

| Commande | Description |
| --- | --- |
| `npm run dev` | Lance le serveur de développement |
| `npm run data:build` | Génère les données partagées et synchronise les ressources |
| `npm run data:validate` | Vérifie l’intégrité des données |
| `npm run platforms:sync` | Synchronise les tokens Android et iOS |
| `npm run android:sync` | Synchronise les ressources pour Android |
| `npm test` | Lance les tests unitaires |
| `npm run lint` | Vérifie le typage TypeScript |
| `npm run build` | Construit l’application Web |

## Structure du projet

- `src/` — application Web et logique métier
- `legacy-pwa/app/data/canonical/` — corpus canoniques utilisés comme source de données
- `shared/` — données, schémas, spécifications et tokens partagés
- `platforms/android/` — application Android native
- `platforms/ios/` — socle préparatoire iOS
- `scripts/` — génération, validation et synchronisation
- `tests/` — tests automatisés
- `docs/` — documentation technique destinée aux contributeurs

## Contribuer

Consultez [CONTRIBUTING.md](./CONTRIBUTING.md) avant de proposer une modification. Les corrections du corpus doivent être précises, sourcées lorsque possible et soumises à relecture.

Consultez également le [Code de conduite](./CODE_OF_CONDUCT.md) et la [politique de sécurité](./SECURITY.md).

## Licence et contenus

Le code logiciel est proposé sous licence MIT, selon les conditions et le périmètre définis dans [LICENSE](./LICENSE). Consultez aussi la [note sur les droits des contenus](./docs/LICENCE-DU-CODE-ET-DROITS-DES-CONTENUS.md).

**Attention :** la licence du code ne doit pas être interprétée comme une autorisation automatique de reproduire ou redistribuer les paroles, traductions, enregistrements audio, logos ou autres contenus tiers. Les droits et autorisations de ces ressources doivent être vérifiés séparément avant toute réutilisation.
