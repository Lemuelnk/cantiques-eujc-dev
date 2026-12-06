# User Storage & Cross-Platform Backup Specification

## 1. Local Storage Keys (Web v1/v2 Compatibility)
- `cantiques-eujc-preferences`: `{ theme: 'light'|'dark'|'system', textScale: 0.85|1|1.15|1.3, font: 'system'|'open-sans'|'lora'|'atkinson', keepScreenOn: boolean, uiLanguage?: 'system'|'fr'|'en'|'sw'|'ln'|'kg' }`
- `cantiques-eujc-favoris`: `Array<{ id: string, category: string, ts: number }>` (also accepts legacy string IDs cleanly on read)
- `cantiques-eujc-recents`: `Array<{ id: string, category: string, ts: number }>` (capped at 20 most recent unique hymn IDs)

## 2. Portable Backup JSON Schema
```json
{
  "schemaVersion": "2.0.0",
  "exportedAt": "2026-11-23T10:00:00.000Z",
  "preferences": { ... },
  "favorites": [ { "id": "...", "category": "...", "ts": 0 } ],
  "recents": [ { "id": "...", "category": "...", "ts": 0 } ]
}
```
Android Kotlin and iOS Swift apps MUST emit and parse this identical JSON backup format so users can transfer favorites, history, and reading preferences across platforms offline.
