# Zone de dépôt — PWA existante (`legacy-pwa/`)

Dépose ici **tout le contenu de ta PWA actuelle** (HTML, CSS, JS, JSON, service worker, manifest, images, icônes, fichiers audio, etc.) en conservant son arborescence d'origine.

### Exemple attendu
```text
legacy-pwa/
├── index.html
├── manifest.json / manifest.webmanifest
├── sw.js
├── css/
├── js/
├── data/          (tes fichiers JSON de cantiques)
└── assets/        (icônes, polices, médias...)
```

### Pourquoi un dossier séparé ?
- Il protège l'environnement Vite/React à la racine pendant la phase d'analyse.
- Il permet d'effectuer un **audit complet** du code, des données JSON et des fonctionnalités existantes sans mélange.
- Une fois l'audit validé et la migration terminée vers `src/` et `shared/`, ce dossier pourra être archivé ou supprimé proprement.
