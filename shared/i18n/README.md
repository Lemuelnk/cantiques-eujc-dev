# Internationalisation partagée (`shared/i18n/`)

Source de vérité unique des textes de l’interface utilisateur pour **Web / PWA**, **Android (Kotlin)** et **iOS (Swift)**.

## Langues prises en charge
- `fr` : Français *(langue de référence et de repli)*
- `en` : English
- `sw` : Kiswahili
- `ln` : Lingála
- `kg` : Kikongo

## Règles
1. Les clés suivent la notation pointée (`nav.home`, `settings.languageTitle`, etc.).
2. Toute nouvelle clé ajoutée dans l’interface doit obligatoirement exister dans `fr.json` (et idéalement `en.json`).
3. Si une clé est absente dans `sw.json`, `ln.json` ou `kg.json`, l’application bascule automatiquement vers `fr.json` sans jamais afficher de libellé vide.
4. Les paroles et titres des cantiques ne sont jamais traduits automatiquement par ce module : ils restent fidèles à la version linguistique sélectionnée par l’utilisateur.
5. Vérification automatique via `npm run data:validate`.
