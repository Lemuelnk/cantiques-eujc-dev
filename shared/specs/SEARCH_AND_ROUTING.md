# Search and Routing Specification (Web / Android Kotlin / iOS Swift)

## 1. Canonical Normalization (`normalizeText`)
All platforms MUST normalize strings identically before indexing, matching, sorting, or highlighting:
1. Convert to string, apply Unicode **NFD** normalization.
2. Strip combining diacritical marks (`[\u0300-\u036f]`).
3. Replace punctuation/separators with spaces (retaining accented-stripped Latin letters and digits).
4. Collapse consecutive whitespace to a single space, trim, and lowercase.

## 2. Canonical Language Codes
- `fr`: Français
- `sw`: Swahili (covers raw `sw`, `kiswahili`)
- `lua`: Tshiluba (covers raw `lua`, `tshiluba`)
- `ln`: Lingala (covers raw `ln`, `lingala`)
- `autres`: Autres
- `unknown`: Inconnu

## 3. Deterministic `routeKey`
Given a hymn and its category's hymns list:
- Base key: trimmed `versions[0].source.number` if present and unique in the category; otherwise normalized slug of the primary title (or `hymn.id`).
- If duplicates share the same base key inside the same category, disambiguate deterministically with `-2`, `-3`, etc. or hymn ID suffix.
- Route lookup `findHymnInCorpus(corpus, key)` accepts BOTH `hymn.id` and `routeKey`.

## 4. Search Scoring & Facets
- Modes: `all` (Titres + Paroles + Numéro), `title` (Titres & N°), `content` (Paroles).
- Scoring precedence:
  1. Exact numeric match on `source.number` (+1000)
  2. Prefix numeric match (+600)
  3. Exact normalized title match (+900)
  4. Title prefix match (+500)
  5. Whole-word title match (+400)
  6. Partial title substring match (+250)
  7. Normalized lyrics match (+100)
- Facets: combinable `domain`, `category`, `language`, and `mode`.

## 5. Canonical Web Routes & Legacy Compatibility
- `/` : Accueil
- `/recherche?q=&mode=&domain=&category=&lang=` : Recherche
- `/bibliotheque?domain=` : Bibliothèque par domaine
- `/categorie/:categoryId` : Liste d'une rubrique
- `/cantique/:categoryId/:routeKey` : Lecteur de cantique
- `/favoris` : Favoris
- `/historique` : Historique récent (max 20)
- `/parametres` : Réglages, mode hors ligne & sauvegarde JSON
- `/plus` : Menu mobile
- `/apropos` : À propos & statistiques
- `/contribuer` : Contribuer
- `/signaler` : Signalement & correction
- Legacy query/HTML routes (`index.html`, `recherche.html`, `cantique.html?cat=&n=`, `lecons.html`, `dimanche.html`, `priere.html`, etc.) redirect transparently via client router.
