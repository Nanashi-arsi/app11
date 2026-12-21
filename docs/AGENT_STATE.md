# Agent State

- Branch: `arena/c33f2486-app11`
- Current phase: Version 1.23 update complete (awaiting device/Gradle build verification)
- Previous commit: `a1197fe` (`Fix AvatarEditScreen onPick and update migration tests to v9`)
- Last changes (uncommitted until commit below):
  - Version bumped to `versionName = "1.23"`, `versionCode = 3` in `androidApp/build.gradle.kts` (About reads `versionName` dynamically)
  - Feature-flagged Combo (3/5/8 tasks/day -> +5/+10/+15% XP) and Prestige tree (Focus/Momentum/Mastery at 1/2/3 rebirths -> +3/+5/+7% XP): OFF by default in `GameRules.kt`, persisted in `SharedPreferences("app11_features")` in `GameViewModel.kt` (no DB migration, no `ModuleRegistry` changes)
  - Toggles added in `SettingsScreen.kt` ("Optional features" above About); minimal inline UI shown only when enabled (`CharacterScreen.kt` Combo line + boost labels, `RebirthScreen.kt` `PrestigeTreeSection`)
  - Unit tests added in `GameRulesTest.kt` for flags off (no effect) and flags on (tiers/nodes/bonuses)
  - `BrandStar.kt` extracts `buildBrandStarPath`; `SplashScreen.kt` renders white four-petal cross filling center->edges with theme primary (`#82CFFF` on Default, 520ms) and hands off cleanly in `MainActivity.kt`
  - `AvatarEditScreen.kt`: `HairPalette` and `OutfitPalette` reduced 6->4 presets so custom `+` swatch fits without scrolling; removed Star color section, `StarColorRow`, and `avatarStarColorLabel` (`Lang.kt`), keeping `avatarStarColor` domain field
- Known constraint: Java/Gradle/Android SDK unavailable in sandbox; static verification only
- Next step: Build and test on Android device/CI (`:shared:testDebugUnitTest`, `:androidApp:assembleDebug`)
