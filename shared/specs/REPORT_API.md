# Report API Specification

- **Endpoint**: `POST https://lnk-studio.com/api/cantiques-reports`
- **Bot Protection**: Cloudflare Turnstile (`0x4AAAAAAEQr5WmuslOhzvrn`) passed via `'cf-turnstile-response'` when widget token is present.
- **Scopes**: `cantique`, `liste-lessons`, `liste-cantiques`, `liste-dimanche`, `liste-priere`, `global`.
- **Modes**: `signaler`, `correction`.
- **Types**: `orthographe`, `traduction`, `titre`, `couplet`, `refrain`, `bloc_a_supprimer`, `ordre`, `categorie`, `nom_incorrect`, `autre`.
- **Client Metadata**: `appVersion`, `platform` (`"pwa"` | `"android"` | `"ios"`).
