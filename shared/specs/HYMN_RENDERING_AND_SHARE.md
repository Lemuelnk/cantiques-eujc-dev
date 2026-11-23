# Hymn Rendering & Share Card Specification

## 1. Content Block Rendering Order
Render each `version.content[]` block in exact sequence:
- Skip blocks whose `lines` are empty after trimming.
- `verse` (and `source_block`): display right-aligned numeric gutter (`block.number` or sequential counter `1.`, `2.`, ...) + preserved lyric lines.
- `refrain`: subtle highlighted container using soft brass/accent tint (`--accent-brass-soft`), small uppercase label `REFRAIN`, medium-weight lines.
- `comment`: muted container using secondary surface (`--bg-page-alt`), italic annotation style, label `NOTE`.

## 2. Reading Comfort Rules
- Base lyrics size: `17px * textScale` (`0.85 | 1 | 1.15 | 1.3`), line-height `1.68`.
- Font choices: `open-sans`, `lora`, `atkinson`, `system`.
- Wake Lock (`navigator.wakeLock` on Web, `FLAG_KEEP_SCREEN_ON` on Android, `isIdleTimerDisabled` on iOS) respected when `keepScreenOn: true`.

## 3. Plain-Text Share Output
- Title (+ `N° X` when present)
- Language · Category
- Stanzas & Refrains separated cleanly with blank lines (`1. ...`, `Refrain : ...`)
- Footer attribution + canonical URL.

## 4. PNG Share Card Engine
- 8 aspect-ratio formats (`1:1`, `4:5`, `3:4`, `2:3`, `9:16`, `9:17`, `9:18`, `9:19`) at width `1080px` (auto-extends height cleanly when lyrics exceed standard box).
- Auto-format heuristic chooses the smallest ratio fitting total block count & character length.
- 4 palette themes (`cream` Albâtre, `midnight` Sanctuaire, `forest` Cèdre, `botanical` Lin & Laiton) sourced directly from `shared/tokens/design-tokens.json`.
