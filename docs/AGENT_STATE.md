# Agent State

- Branch: `arena/c33f2486-app11`
- Current phase: Settings help icons and pre-onboarding language pick complete (awaiting device/Gradle verification)
- Previous commit: `a5c22a7` (`Add smart notifications and onboarding`)
- Last changes (uncommitted until commit below):
  - `SettingsScreen.kt`: Added optional `helpDescription`/`onHelpClick` to `SettingsGroup` rendering a theme-colored 18dp circular `?` icon inside a 48dp touch target, opening compact `SettingsHelpDialog` (RU/EN) for 4 groups (`General`, `Modules`, `Data & storage`, `Optional features`)
  - `OnboardingScreen.kt`: Added `isLanguageChosen`/`markLanguageChosen` in `OnboardingPrefs` (`SharedPreferences("app11_onboarding")`) and `LanguagePickScreen` (`English` / `Русский`) using theme tokens and `BrandStar`
  - `MainActivity.kt`: Updated first-run flow to `splash -> language pick (if not chosen) -> onboarding -> main`, persisting chosen language via `gameVm.setLanguage(picked)` (`Module11.language`); subsequent runs skip straight to `main`
- Known facts: No DB migration, no `ModuleRegistry`/gamification/palette/icon changes; existing onboarding and smart notifications intact
- Known constraint: Java/Gradle/Android SDK unavailable in sandbox; static verification only
- Next step: Build with `./gradlew :androidApp:assembleDebug` and verify first-run language -> onboarding -> main flow and Settings help dialogs on device
