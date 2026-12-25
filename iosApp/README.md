# iosApp (SwiftUI skeleton)

This folder contains the Phase iOS-1 SwiftUI skeleton wired to the Kotlin Multiplatform `:shared` framework (`Shared`).

## Setup on macOS / Xcode

1. Ensure Xcode (with iOS SDK) and JDK 17+ are installed.
2. Verify the shared framework builds:
   ```bash
   ./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
   ```
3. Create an Xcode iOS App project named `iosApp` pointing at `iosApp/iosApp/*.swift` and `iosApp/iosApp/Info.plist`.
4. Add a Run Script Build Phase before **Compile Sources**:
   ```bash
   cd "$SRCROOT/.."
   ./gradlew :shared:embedAndSignAppleFrameworkForXcode
   ```
5. Add `$(SRCROOT)/../shared/build/xcode-frameworks/$(CONFIGURATION)/$(SDK_NAME)` to **Framework Search Paths** and link `Shared.framework`.

## Current TODOs

- **iOS SQLCipher**: `NativeSqliteDriver` currently uses unencrypted system SQLite. `EncryptionConfig(key)` in `IosSqlDelightDriverFactory.kt` is prepared as a hook; link a SQLCipher-enabled SQLiter/OpenSSL build and store the passphrase in iOS Keychain.
- **Full feature parity**: expand SwiftUI screens for calendar dialog, character/avatar editor, tree, albums, rebirth, reminders, export/import, and WidgetKit home widgets in follow-up iOS phases.
- **7 whys UI**: Module 7 toggle and session count are wired; full interactive reflection flow comes in a later iOS phase.
