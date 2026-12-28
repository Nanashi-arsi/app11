# QA Definition of Done — Project "11"

Legend:
- `[x]` — static-verified in repository (code/SQLite dry-run/delimiter checks; Gradle/device not run in sandbox)
- `[ ]` — needs physical device/emulator or local Gradle build
- `[bug]` — issue found during static inspection (see note)

Reference: `branch arena/c33f2486-app11`, schema `v12` (`1.sqm`–`11.sqm`), `versionName = "1.31"`, `versionCode = 4` (`androidApp/build.gradle.kts`).

---

## 1) Visual / Themes

Note: repository defines **8** themes (`GameRules.kt:58–65`, `AppTheme.kt:20–27`): Default, Matrix, Amber, Ocean, Sunset, Mono, Forest, Super (light).

- [x] All 8 theme palettes wired in `AppTheme.kt` (`THEME_DEFAULT`, `THEME_MATRIX`, `THEME_AMBER`, `THEME_OCEAN`, `THEME_SUNSET`, `THEME_MONO`, `THEME_FOREST`, `THEME_SUPER`)
- [x] Theme unlock gating (`perfectDays` for Matrix/Amber, `challengesDone >= 1` for Super) verified in `GameRules.kt`
- [ ] On-device contrast verification (WCAG AA readability) across all 8 themes, especially light `Super` theme
- [ ] `NavigationBar` colors, active indicator, and icons update immediately on theme switch
- [ ] `TopBar` / screen headers update immediately on theme switch
- [ ] `Snackbar` background/text/action contrast updates with theme
- [ ] Dialogs (`CalendarDialog`, `DayDetailDialog`, `ConfirmDialog`, `ObsidianImportDialog`, `AvatarEditScreen`) update with theme
- [ ] `Calendar` cells, active day ring, lock badge, and event dots update with theme
- [ ] `Chips` / segmented controls (start date `Today`/`Tomorrow`/`Custom`, event category, combo tiers, quest length `3–7`) update with theme
- [ ] `TextField` / `OutlinedTextField` (nickname, task title/note, event title/desc, quest form) border, label, cursor, and placeholder contrast across all 8 themes
- [ ] Disabled buttons/controls remain legible and visually distinct from enabled controls in all 8 themes
- [ ] `Canvas` drawings (`AvatarView`, `BrandStar`, `GlyphIcon`, tree nodes/edges, chevrons) update colors with theme
- [ ] Progress bars (`GradientProgress` for XP, XP-only bar, combo tiers, quests, prestige tree) update with theme

## 2) Screens / Adaptivity

- [ ] Width `320 dp`: no horizontal clipping/overlap on `Plans`, `Character`, `CharacterDetail`, `Rebirth`, `Settings`, `AvatarEdit`, `DayDetail`
- [ ] Width `360 dp`: normal layout, comfortable spacing, all buttons reachable
- [ ] Width `390–411 dp`: standard phone layout matches design expectations
- [ ] Width `600+ dp` (tablet/foldable): reasonable max widths, grids, and dialog sizing
- [ ] Font scale `100%`: baseline alignment and hierarchy
- [ ] Font scale `130%`: no clipped labels, wrapped badges remain neat
- [ ] Font scale `150%`: cards/rows grow cleanly, no overlapping controls
- [ ] Font scale `200%`: scrollable dialogs/sheets remain usable, bottom nav labels readable
- [ ] Long task / quest / challenge / event / nickname titles truncate (`Ellipsis`) or wrap without breaking card layout
- [ ] Empty profile state: empty states shown cleanly, Demo data option visible in Settings, first-run avatar editor works
- [ ] Filled profile state: full history, achievements, tree branches, rebirths, albums, quests render cleanly
- [ ] Many tasks (30+): smooth scrolling, no jank, grouped difficulties collapse/expand properly
- [x] RU/EN localization via `lang.t` used across Phase 24, 25, and 27 UI strings
- [x] `androidApp/src/main/java/com/example/app11/viewmodel/ObsidianImportViewModel.kt` errors localized via `lang.t` (`"Choose an Obsidian folder first"` / `"Сначала выбери папку Obsidian"`, and folder access error)
- [x] `androidApp/src/main/java/com/example/app11/ui/CharacterScreen.kt` `QuestCard` Fail label uses distinct RU wording `lang.t("Fail", "Провалить")` (distinct from Restart / `"Начать снова"`)
- [ ] Full visual RU/EN parity walk on device (ensure no untranslated or truncated Russian labels)

## 3) Features

- [x] Tasks with start date selector (`Today` / `Tomorrow` / `Custom` `DatePickerDialog`) wired to `AddTaskUseCase(..., startDate)`
- [ ] On-device task creation/editing/completion/deletion and queued upcoming tasks visibility
- [x] Day detail dialog with lock toggle (`day_log.isClosed`) and `day_event` CRUD; `CompleteTaskUseCase`/`DeleteTaskUseCase` preserve `isClosed`
- [ ] On-device `DayDetailDialog`: verify lock toggle disables add/edit/delete events, optional time, glyph picker, and category chips
- [x] Quests/chains (3–7 days): schema `quest` (`11.sqm`), `QuestRepository`, `QuestUseCases` (create, progress, reset/fail, delete), `GameEvent.QuestProgressed`/`QuestCompleted`, additive XP in `GamificationEngine`, `UseCasesTest.quests_createProgressCompleteResetFail`
- [ ] On-device quest flow: create 3–7d quest, target enforcement, count day check-in, completion reward XP, restart/fail/delete
- [x] Combo UI (`ComboStatusCard` in `CharacterScreen.kt`) gated by `comboEnabled` (default `false`); shows tiers `3 · +5%`, `5 · +10%`, `8 · +15%` and progress bar
- [ ] On-device Combo toggle: verify off = hidden & unchanged XP; on = card updates and bonuses apply
- [x] Prestige tree UI (`PrestigeTreeSection` in `RebirthScreen.kt` + summary card in `CharacterDetailScreen.kt`) gated by `prestigeEnabled` (default `false`); shows `Focus` / `Momentum` / `Mastery` nodes, rebirth requirements, active/locked states, bonuses
- [ ] On-device Prestige toggle: verify off = hidden & unchanged XP; on = nodes unlock at 1/2/3 rebirths and bonuses apply
- [ ] Rebirth flow on device (level requirement, buff activation, achievements, progress reset, passive multiplier update)
- [ ] Tree / MBTI screens on device (branch progress, MBTI selection persistence)
- [ ] Albums / infinite canvas boards on device (pan, zoom, grid toggle, card CRUD, links)
- [x] Obsidian import via SAF (`ObsidianImportViewModel.kt`, `ObsidianImportDialog` in `SettingsScreen.kt`) present
- [ ] On-device Obsidian import with a real vault folder (permissions, notes parsing, error handling)
- [x] Widgets (`TodayWidgetProvider.kt` with `WORK_TIMER` / `Chronometer` / `"✓ All done"`, `CalendarWidgetProvider.kt`) present
- [ ] On-device widgets: Today widget (timed task countdown, `All done` state, task tap), Calendar widget refresh
- [x] Notifications (`DailyReminder`, `SmartNotificationScheduler`, `SmartNotificationSettings`) present and wired in `SettingsScreen.kt`
- [ ] On-device notifications: Android 13+ `POST_NOTIFICATIONS` permission prompt, daily reminder delivery, smart notifications (max once/day/type)

## 4) Simple Mode / Block Toggles

- [x] `app11_features` `SharedPreferences` stores `simpleMode` (default `false`) and 6 individual toggles (`showCharacter`, `showRebirth`, `showTree`, `showAlbums`, `showChallenges`, `showThemes`, all default `true`) with zero DB schema change
- [x] `GameUiState` computed visibility properties: `characterVisible`, `rebirthVisible`, `treeVisible`, `albumsVisible`, `challengesVisible`, `themesVisible`, `modulesVisible` (`!simpleMode`)
- [x] Character off: hides avatar, frame, title, edit pencil, and first-run avatar editor; displays compact XP-only bar (`Level`, `currentXp / requiredXp XP`, `GradientProgress`)
- [x] Simple mode hides character, rebirth, tree, albums/boards, challenges/quests, themes, modules, and optional features groups; keeps Daily tasks, Calendar, and XP-only bar
- [x] Dynamic tabs in `CharacterDetailScreen.kt` filter `Progress` / `Tree` / `Rebirth`, hide `SecondaryTabRow` when 1 tab remains, and fall back to `Progress` when the active tab is hidden
- [x] All 3 bottom navigation tabs (`PLANS`, `CHARACTER`, `SETTINGS`) stay active so navigation cannot break
- [ ] On-device persistence check: toggle each switch, force-stop and relaunch app, confirm state preserved

## 5) Migrations

- [x] `9.sqm` (`v9 -> v10`): `day_log.isClosed` (`DEFAULT 0`) and `day_event` + `index_day_event_date` dry-run passed in Python `sqlite3`
- [x] `10.sqm` (`v10 -> v11`): `user_progress.nickname TEXT NOT NULL DEFAULT 'Novice'` (34 cols total) dry-run passed in Python `sqlite3`
- [x] `11.sqm` (`v11 -> v12`): `quest` table (12 cols) + `index_quest_completed` dry-run passed in Python `sqlite3`; matches `quest.sq`
- [x] `MigrationFromRoomTest.kt` updated to v12 with full synthetic v9 fixture (`day_log`, `user_progress`, all v9 tables), v10 fixture, v11 fixture, and 13-table fresh DB check; Python `sqlite3` simulations passed for `v6 -> v11`, `v7 -> v11`, `v9 -> v11`, `v10 -> v11`
- [x] `DataBackupManager.kt` exports/imports `day_log.isClosed`, `day_event`, `user_progress.nickname`, and optional `quests`
- [ ] Run `MigrationFromRoomTest` on JVM via Gradle (`:shared:testAndroidHostTest`)
- [ ] On-device encrypted migration test (`SqlCipherMigrationOnDeviceTest`: `v1 -> v12`, `v5 -> v12`, fresh `v12`)
- [ ] Manual upgrade test from an earlier installed APK build (confirm no data loss across app update)

## 6) Accessibility

- [x] `contentDescription` / semantics labels present across major icon controls (`GlyphIcon`, `CalendarDialog`, `AlbumsScreen`, `CharacterScreen`, `CharacterDetailScreen`, `SettingsScreen`, `AvatarEditScreen`, `TreeScreen`, `RebirthScreen`, `PlansScreen`)
- [ ] TalkBack full screen walkthrough (verify reading order, state announcements for locks/tabs/switches/progress bars, and no unlabeled controls)
- [x] Selected interactive rows already enforce `heightIn(min = 48.dp)` (`TreeScreen.kt:1011`, `SettingsScreen.kt:881`, `PlansScreen.kt:161`, `Depth.kt:166`, `CharacterScreen.kt:1138`)
- [ ] On-device touch target audit for compact controls (`48x48 dp`): quest length chips (`3–7`), quest `-`/`+`/action `TextButton`s, `ComboStatusCard` pills, calendar cells, board zoom controls
- [x] Reduce motion: in-app toggle (`Display` → `Reduce motion` / `Уменьшить анимации`, persisted in `app11_features`) + fallback to system `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` via `LocalReduceMotion` & `motionDuration(...)` (applied in `MainActivity`, `SettingsScreen`, `CharacterDetailScreen`)
- [ ] On-device check with Android Developer Options → Animator duration scale `Off` (verify transitions/animations respect system setting without freezing state)

## 7) Build / Release

- [x] Release shrinking configured in `androidApp/build.gradle.kts` (`isMinifyEnabled = true`, `isShrinkResources = true`, `applicationId = "com.example.app11"`, `versionCode = 4`, `versionName = "1.31"`)
- [ ] `:shared:testAndroidHostTest` passes locally (Gradle/Java unavailable in sandbox)
- [ ] `:androidApp:assembleDebug` succeeds locally
- [ ] `:androidApp:assembleRelease` succeeds locally (R8/ProGuard check with SQLCipher, SQLDelight, Koin, Compose)
- [ ] Verify release APK size, signature, and `versionCode`/`versionName` bump before distribution
- [ ] Smoke-test release APK install (fresh + upgrade) with offline-only network check (no unexpected internet permissions/requests)
