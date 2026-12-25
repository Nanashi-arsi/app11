# iosApp (SwiftUI + WidgetKit)

iOS port of `11` wired to the Kotlin Multiplatform `:shared` static framework (`Shared`). Offline only, no network calls.

## Setup on macOS / Xcode

1. Ensure Xcode 15+ (iOS 16+ SDK) and JDK 17+ are installed.
2. Verify the shared framework builds:
   ```bash
   ./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
   ```
3. Open `iosApp/iosApp.xcodeproj` in Xcode.
   - Main target: `iosApp` (`com.example.app11`), embeds `Shared.framework` via `./gradlew :shared:embedAndSignAppleFrameworkForXcode`.
   - Widget extension target: `App11Widgets` (`com.example.app11.widgets`), shares `WidgetSnapshotStore.swift`, `Theme.swift`, and `BrandStarView.swift`.
4. Set your Apple Developer **Team** under **Signing & Capabilities** for both `iosApp` and `App11Widgets`.
5. Keep the **App Groups** capability enabled with `group.com.example.app11` on both targets so Today and Calendar widgets read the latest snapshot.
6. Build and run on an iOS 16+ simulator or device.

## SQLCipher Integration (macOS)

`KeychainHelper.swift` generates and stores a 32-byte random hex key in iOS Keychain (`com.example.app11.sqlcipher`).
`IosSqlDelightDriverFactory.kt` defaults to `allowUnencryptedFallback = false` so an encrypted config never silently downgrades to plaintext.
In Settings > Data & security, **Allow unencrypted fallback (dev)** defaults to `true` until SQLCipher is linked.

To enable real database encryption on macOS:
1. Add a SQLCipher-enabled SQLite/SQLiter dependency (e.g., CocoaPods `SQLCipher` or SPM package with OpenSSL) to the shared iOS target.
2. Update `IosSqlDelightDriverFactory.createDriver()` to open the database with `PRAGMA key` / `sqlite3_key` using `encryptionConfig.key`.
3. Set `KeychainHelper.allowUnencryptedFallback` default to `false` and remove the dev fallback toggle for release builds.

## Current Features & TODOs

- **Notifications**: `NotificationScheduler.swift` schedules local `UNUserNotificationCenter` daily reminder + morning summary (09:00), streak-at-risk (19:00), and evening nudge (21:00) without network/APNs.
- **Widgets**: `TodayWidget` (`systemSmall`, `systemMedium`) and `CalendarWidget` (`systemMedium`, `systemLarge`) read `WidgetSnapshot` from App Group `group.com.example.app11`.
- **Plans & 7 whys**: Full daily CRUD, Daily vault (`UnfinishedTask` archive), Challenge create/check-in/abandon, interactive Boards/Canvas (`Album`/`AlbumCard`/`CardLink`), and Module 7 `7 whys` step-by-step reflection flow.
- **iOS 17+ WidgetKit note**: `TodayWidgetView` and `CalendarWidgetView` use `.background(palette.background)` for iOS 16 compatibility; add `.containerBackground(for: .widget)` when raising deployment target or gating on `#available(iOS 17.0, *)`.
- **Xcode verification**: `iosApp.xcodeproj/project.pbxproj` was generated statically without macOS/Xcode; run `xcodebuild` on macOS to verify file membership, signing, and Swift compiler checks (including `def.description_` / `card.description_` ObjC interop and `BGAppRefreshTask` if background notification refresh is desired).
