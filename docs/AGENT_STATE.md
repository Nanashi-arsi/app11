# Agent State

- Branch: `arena/c33f2486-app11`
- Current phase: Phase 25 complete — Simple mode, block toggles, character nickname, XP-only bar (static verified)
- Previous commits: `f7d7847` (v10 migration tests), `ed2c946` (DataBackupManager fix), `4307ef2` (Phase 24), `c6b0d06` (Phase iOS-3)
- Last changes:
  - Migration v10 -> v11 (`10.sqm`): `user_progress.nickname TEXT NOT NULL DEFAULT 'Novice'`; updated `user_progress.sq`, `Entities.kt`, `SharedModelCompat.kt`, `SqlDelightProfileRepository.kt`, `InMemoryGameStore.kt`, `DataBackupManager.kt`, `IosKoinHelper.kt`
  - Rules: `GameRules.NICKNAME_DEFAULT`, `NICKNAME_MAX_LENGTH = 24`, `normalizeNickname(raw)` (trim, collapse spaces, length cap, default fallback)
  - Display flags (`app11_features` `SharedPreferences`, no DB schema change): `simpleMode` (default `false`), `showCharacter`, `showRebirth`, `showTree`, `showAlbums`, `showChallenges`, `showThemes` (default `true`), with computed visibility getters on `GameUiState`
  - Android UI (RU/EN via `lang.t`, sentence case): `AvatarEditScreen.kt` edits/previews nickname; `CharacterScreen.kt` shows nickname + title or compact XP-only bar (`Level`, `currentXp / requiredXp XP`, progress bar) and hides Challenge when off; `CharacterDetailScreen.kt` uses dynamic tabs, hides edit pencil & avatar when character off; `PlansScreen.kt` hides boards when albums off; `SettingsScreen.kt` adds Display group (Simple mode + 6 toggles) and gates Themes/Modules/Optional groups
  - Tests updated: `MigrationFromRoomTest.kt`, `SqlCipherMigrationOnDeviceTest.kt` (v11 + `10.sqm` assertions), `GameRulesTest.kt` (`normalizeNickname`)
  - Zero changes to XP/rebirth/streak formulas, `ModuleRegistry`, theme palettes, or icon/splash
- Known constraint: Gradle/Java/Xcode unavailable in sandbox; static verification only
- Next step: Run Gradle tests & Android build (`:shared:testAndroidHostTest :androidApp:assembleDebug`) locally; port nickname & display toggles to iOS UI if desired
