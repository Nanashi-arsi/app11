# Agent state

Phase: Free color picking and outfit types complete (migration `8.sqm`, v8 -> v9).
Last commit before this task: fedabca (Fix About subtitle lines and Challenge day dot visibility).

Known facts:
- Branch `arena/c33f2486-app11` contains Phases 13–22, post-22 fixes (`add1e73`, `9dc0171`, `04827b8`, `fedabca`), and free hair/outfit color picking + 5 outfit types.
- `hairColor` and `outfitColor` are already `Long` ARGB integers in SQLDelight — no column type migration needed; `GameRules` adds `normalizeAvatarColor`, `parseHexColor`, and `formatHexColor`.
- `8.sqm` migrates `user_progress` v8 -> v9 by adding `outfitType TEXT NOT NULL DEFAULT 'tshirt'`; `user_progress.sq`, `Entities.kt`, `SharedModelCompat.kt`, `SqlDelightProfileRepository.kt`, `InMemoryGameStore.kt`, and `GameRules.kt` (`OUTFIT_TYPES`, `normalizeOutfitType`) are updated.
- `AvatarView.kt` renders `tshirt`, `hoodie`, `tank`, `shirt`, and `sweater` for both genders; `CharacterScreen`, `CharacterDetailScreen`, and `AvatarEditScreen` pass `outfitType`.
- `AvatarEditScreen.kt` adds `Outfit type` preview tiles and a custom color swatch opening `ColorPickerDialog` (24-swatch grid, RGB sliders, `#RRGGBB` input, optional non-blocking contrast warning).
- Theme palettes, game logic, XP, `ModuleRegistry`, theme unlocking, and icon/splash XML resources are untouched.

Open questions / next steps:
- Run `:shared:testDebugUnitTest`, `:androidApp:compileDebugKotlin`, and device QA (migration 8 -> 9, custom colors, all 5 outfits × both genders × 7 themes).
