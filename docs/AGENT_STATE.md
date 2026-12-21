# Agent state

Phase: 21.5–21.9 complete (Appearance gallery, 7 palettes, unlocking, Data & storage, About).
Last commit before this task: 52dab4a (Phase 21.1–21.4: Settings General, Language, Reminder, Modules).

Known facts:
- `AppColors.kt` gives all 7 themes (Default/Ocean/Sunset/Mono/Forest/Matrix/Amber) distinct full palettes (bg, surface, raised, primary, onPrimary, textPrimary/Secondary/Tertiary, outlineSubtle, nav, dialog, progressTrack/Fill, disabled). Exact external spec hex table was not in repo/prompt, so cohesive dark palettes were derived from Phase 15–18 themes.
- `AppTheme.kt` exposes `LocalAppColors` and maps all M3 darkColorScheme roles (`surfaceContainer*`, `outlineVariant`, `inverse*`, etc.); `Depth.kt`, `ConsoleDialog.kt`, `MainActivity.kt`, `TreeScreen.kt`, `RebirthScreen.kt`, and `SettingsScreen.kt` read active theme tokens (`LocalAppColors` / `MaterialTheme.colorScheme`).
- `SettingsScreen.kt` adds visual theme preview gallery (3/2-col, 96dp mockup tiles with mini brand star, 2dp selected border + 3dp gap + 16dp check), separate Unlockable themes (dimmed, 16dp lock, `x / N`, info dialog, tap-to-preview without applying), Storage dialog (real DB/cache sizes, no "Vacuum"), Obsidian import dialog, empty-profile-only Demo data, and About hero (52dp star, "11" 36sp, actual version, SQLCipher in Technical details).
- `GameRules`, DB/SQLDelight, gamification, `ModuleRegistry`, theme unlock rules, avatar logic, and icon/splash are untouched.
- No Java, Gradle, or Android SDK installed in this sandbox; verification is static only.

Open questions / next steps:
- Run `:androidApp:compileDebugKotlin` and test theme switching across all 7 themes + dialogs/sheets/bars/inputs on device or emulator.
- Replace palette hex values in `AppColors.kt` if an exact external spec hex table is supplied later.
