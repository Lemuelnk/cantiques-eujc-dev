# Report API Specification

- **Endpoint**: URL HTTPS configurable via `VITE_REPORT_API_ENDPOINT` selon l’environnement de déploiement.
- **Bot Protection**: Cloudflare Turnstile configuré via variable d’environnement (`VITE_TURNSTILE_SITE_KEY`), jeton transmis dans `'cf-turnstile-response'`
- **Client Metadata**: `appVersion`, `platform` (`"pwa"` | `"android"` | `"ios"`).

## 1. Scopes (`scope`)
- `cantique` : Signalement, correction ou ajout ciblant un cantique et/ou une version précise.
- `liste-lessons` : Gestion des catégories du domaine *Leçons du Chemin*.
- `liste-dimanche` : Gestion des catégories du domaine *Cantiques du Dimanche*.
- `liste-priere` : Gestion des catégories du domaine *Cantiques de prière*.
- `liste-autres` : Gestion des catégories du domaine *Autres recueils*.
- `liste-cantiques` : Liste des cantiques à l’intérieur d’une catégorie donnée.
- `global` : Soumission communautaire globale (nouveau cantique, nouvelle catégorie, audio, bug technique, autre).

## 2. Modes (`mode`)
- `signaler` : Signaler une erreur ou anomalie sans fournir le texte corrigé complet.
- `correction` : Proposer une correction exacte ou structurelle (texte modifié, réordonnancement, déplacement, scission, fusion).
- `ajout` : Proposer un nouveau contenu (nouveau cantique, nouvelle version/traduction, bloc manquant, nouvelle catégorie, audio).

## 3. Types (`type`)

### Paroles & Blocs (`cantique`)
- `bloc_texte` : Texte ou orthographe incorrecte sur un couplet, refrain ou note.
- `bloc_manquant` : Un ou plusieurs couplets, refrains ou notes manquants (`missingBlocks[]` ou champs unitaires).
- `bloc_a_supprimer` : Un ou plusieurs blocs en trop ou doublons (`targetBlocks[]` ou bloc unitaire).
- `blocs_melanges` : Deux ou plusieurs blocs collés dans un même bloc (`couplet+couplet`, `refrain+couplet`, `note+couplet`, etc., découpables en `N >= 2` parties via `splitConfig.parts[]`).
- `bloc_type_incorrect` : Mauvais type attribué au bloc (`verse`, `refrain` ou `comment`).
- `ordre` : Mauvais ordre des blocs (couplets, refrains et notes inclus).

### Langue & Versions (`cantique`)
- `mauvaise_langue` : Mauvaise langue identifiée sur la version affichée.
- `version_mal_rattachee` : Cette version linguistique appartient à un autre cantique (dissocier / rattacher ailleurs).
- `fusion_cantique` : Ce cantique entier est une version dans une langue X d’un autre cantique existant (proposer une fusion).
- `nouvelle_version` : Proposer une traduction / version manquante pour ce cantique.

### Fiche, Titre & Classement (`cantique`)
- `titre` : Titre mal écrit ou incomplet.
- `numero` : Numéro ou référence erronée / manquante.
- `categorie` : Cantique classé dans la mauvaise catégorie.
- `cantiques_melanges` : Deux cantiques mélangés dans une même entrée (à scinder).
- `cantique_doublon` : Cantique en doublon ou qui n’existe pas.

### Catégories & Listes (`liste-lessons`, `liste-dimanche`, `liste-priere`, `liste-autres`, `liste-cantiques`)
- `nom_incorrect` : Nom de catégorie mal écrit ou incomplet.
- `categorie_manquante` : Catégorie absente.
- `categorie_en_trop` : Catégorie en trop, doublon ou inexistante.
- `categorie_ordre` : Mauvais ordre des catégories ou mauvais domaine.
- `cantique_en_trop` : Cantique en trop, doublon ou mal classé dans une liste.
- `cantique_ordre` : Mauvais ordre ou numérotation dans une catégorie.

### Soumissions globales & Technique (`global`, `liste-cantiques`)
- `nouveau_cantique` : Proposer un nouveau cantique complet.
- `audio_melodie` : Proposer un fichier audio (envoi `multipart/form-data` avec champs `payload` + `file`, max 25 Mo), un lien audio HTTPS ou signaler une erreur de mélodie.
- `bug_technique` : Problème technique, affichage, recherche, partage PNG ou hors ligne.
- `autre` : Autre signalement ou suggestion.

## 4. Champs structurés (optionnels selon `type`)
- **Contexte** : `cantiqueId`, `cantiqueTitle`, `cantiqueNumber`, `categoryId`, `categoryLabel`, `domainId`, `scopeContext`, `languageCode`, `versionId`.
- **Bloc(s) ciblé(s)** : `targetIndex`, `blockId`, `blockType`, `currentText`, `targetBlocks[]` (`{ index, blockId?, blockType?, currentText? }`).
- **Propositions** : `proposedText`, `proposedTitle`, `proposedNumber`, `expectedLanguage`, `expectedBlockType`, `insertPosition` (`start` | `after:<blockId>` | `after:new:<idx>` | `end`), `missingBlocks[]` (`{ expectedBlockType, insertPosition, proposedText? }`), `splitConfig` (`{ firstType, secondType, parts?: Array<{ blockType, text? }> }`), `audioMeta` (`{ variant?, title?, attribution?, durationSec?, mimeType?, sizeBytes?, originalFileName?, rightsConfirmed? }`), `targetCategory`, `targetDomain`, `targetHymnId`, `targetHymnTitle`, `duplicateReason`, `newOrder`.
- **Auteur** : `message`, `reporterName`, `reporterContact`.

## 5. Schémas JSON & Documentation détaillée
- Validation API & stockage backend (`ReportRecord`, `CorpusPatchOperation`) : `shared/schemas/report-submission.schema.json`
- Extension corpus canonique v1.1 (`merged_from`, `split_from`, `moved_from`, `redirects`) : `shared/schemas/canonical-corpus.schema.json`
- Documentation complète et matrice de validation : `docs/SCHEMA_ET_API_RAPPORTS.md`
