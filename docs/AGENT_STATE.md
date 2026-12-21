# Agent state

Phase: Post-22 fixes complete (version 1.19, cap/hair clipping, avatar star removed).
Last commit before this task: 9dc0171 (Restore FrameStylePreview for AvatarEditScreen).

Known facts:
- Branch `arena/c33f2486-app11` contains Phases 13–22, post-22 avatar/UI fixes (`add1e73`, `9dc0171`), and version 1.19 + hat/hair clipping + avatar star removal.
- `androidApp/build.gradle.kts` sets `versionCode = 2` and `versionName = "1.19"` (About reads it dynamically; not hardcoded elsewhere).
- `AvatarView.kt` removes the four-point star from behind/above the avatar while keeping `avatarStarPath` and `BrandStar` elsewhere; hides top hair/curls and trims back hair below the cap brim when `accessory == 3`, and widens the cap and headphones headband across all hairstyles and both genders.
- `MainActivity.kt` sets `Scaffold` `contentColor = MaterialTheme.colorScheme.onBackground`; `AvatarEditScreen`, `CharacterDetailScreen`, and `CharacterScreen` use `LocalAppColors.current` text roles.
- Theme palettes (`AppColors.kt`), game logic, DB/SQLDelight, gamification, `ModuleRegistry`, theme unlocking, and icon/splash XML resources are untouched.

Open questions / next steps:
- Await item 3 from the user; run `:androidApp:compileDebugKotlin` and device QA across all 7 themes, hair × headwear × gender combos, and dark text contrast.
