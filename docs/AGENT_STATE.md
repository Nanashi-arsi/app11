# Agent state

Phase: Post-22 UI fixes complete (avatar gender, hair/eye layering, frame clipping, dark text contrast).
Last commit before this task: a243112 (Phase 20: Plans canvas (fullscreen, dotted grid, cards, links, zoom, edit connection)).

Known facts:
- Branch `arena/c33f2486-app11` contains Phases 13–22 (including Phase 19 Tree/Rebirth, Phase 20 Plans canvas, Phase 21 Settings/themes, Phase 22 `BrandStar`/states/Snackbar/animations) and the 4 post-22 UI fixes.
- `MainActivity.kt` sets `contentColor = MaterialTheme.colorScheme.onBackground` on `Scaffold(containerColor = Color.Transparent)` so default `LocalContentColor` is never `Color.Black`.
- `AvatarView.kt` visibly differentiates `male`/`female` via face/jaw proportions, neck/shoulder/collar silhouette, brows/blush/lashes, and short-hair shaping; lifts hair cap/fringe above `browY`/`eyeY` across all hair/eye combinations; clips bg/character/star to `avatarFramePath` and clamps glow & stroke strictly inside canvas bounds for all 4 shapes and 4 styles.
- `AvatarEditScreen.kt` sets explicit theme text roles (`onSurface`, `textSecondary`, `textTertiary`), wraps root in `LocalContentColor`, clips tile previews, and passes `frameShape`/`frameStyle` into `OptionAvatar`. `CharacterDetailScreen.kt` and `CharacterScreen.kt` replace remaining `AppColors.TextSecondary` tab/icon refs with `LocalAppColors.current.textSecondary`.
- Theme palette hex values (`AppColors.kt`), game logic, DB/SQLDelight, gamification, `ModuleRegistry`, theme unlocking, and icon/splash XML resources are untouched.

Open questions / next steps:
- Run `:androidApp:compileDebugKotlin`, verify avatar & dark text on device across all 7 themes, then address item 5 (theme palette tweaks if needed).
