# Задачи для macOS (iOS-часть «11»)

Этап 8 (модульная платформа: `NumberModule`, `SettingDescriptor`, `ModuleRegistry`) их не блокирует.
На Windows iOS-таргеты из `shared/build.gradle.kts` не собираются; `iosMain` проверен только
предварительной компиляцией `konanc -target ios_arm64` (без Xcode и линковки фреймворка).

## 1. Собрать `:shared` под iOS в Xcode (macOS)

- [ ] `./gradlew :shared:linkDebugFrameworkIosSimulatorArm64` (и `iosArm64`) на Mac с Xcode.
- [ ] Убедиться, что `iosMain` компилируется и линкуется с `sqldelight-native-driver` / `sqliter`:
  `IosSqlDelightDriverFactory`, `IosFileStorage`, `IosGameClock`, `Platform.ios.kt`.
- [ ] Создать `:iosApp` (SwiftUI/UIKit) и подключить статический фреймворк `Shared`.
- [ ] Прогнать общие тесты на iOS-симуляторе (`iosSimulatorArm64Test`), включая новые тесты
  модульной платформы (`shared/src/commonTest/.../module/`).

## 2. SQLCipher для iOS

- [ ] `IosSqlDelightDriverFactory` сейчас использует `NativeSqliteDriver` (системный SQLite),
  файл `app11.db` **не зашифрован**. Нужно шифрование, как SQLCipher на Android:
  SQLiter с `DatabaseConfiguration.Encryption(key = ...)` (SQLCipher-сборка SQLiter/OpenSSL)
  или другой SQLCipher-совместимый драйвер SQLDelight.
- [ ] Ключ хранить в Keychain (аналог `DbKeyProvider` + Android Keystore), а не в открытом виде.
- [ ] Проверить: заголовок файла не `SQLite format 3`; существующая база открывается; WAL,
  `checkpoint`/`vacuum`; миграция v1→v5 через те же `.sqm` (схема и версия 5 не меняются).
- [ ] Тест на симуляторе/устройстве, аналогичный `SqlCipherMigrationOnDeviceTest`.

## 3. UIDocumentPicker и папка Obsidian

- [ ] В `iosApp` (или платформенном мосте) подключить `UIDocumentPickerViewController`
  (выбор папки, `UTType.folder`, без копирования) и `UIDocumentPickerDelegate`.
- [ ] Сохранить security-scoped bookmark (`bookmarkDataWithOptions`, `startAccessingSecurityScopedResource`)
  в `NSUserDefaults` — аналог `tree_uri` в `SharedPreferences("app11_obsidian")`.
- [ ] Резолвить bookmark в путь/URL и передавать в `IosFileStorage(rootPath = ...)`;
  импорт заметок — через общий `ObsidianVault` (`commonMain`).
- [ ] Проверить на устройстве/симуляторе: импорт `Documents/ObsidianVault` (вложенные папки,
  `.md`), повторный импорт после перезапуска процесса, отзыв доступа, файлы в iCloud Drive.
- [ ] При необходимости добавить в `IosFileStorage` `NSFileCoordinator` для iCloud-файлов
  (сейчас чтение/запись идут напрямую через `NSFileManager` под security-scoped доступом).

## 4. IosGameClock

- [ ] Проверить на симуляторе и устройстве `CLOCK_MONOTONIC_RAW_APPROX` (continuous time),
  `sysctl kern.boottime`, запись anchor в `NSUserDefaults`, поведение после перезагрузки
  и перевода часов (логика `ClockGuard` общая, покрыта commonTest).
- [ ] Добавить платформенный тест на iOS (или тест через инъекцию часов).

## 5. DI и состояние модульной платформы на iOS

- [ ] DI-модуль `iosApp`: `sharedModule()` + платформенные биндинги —
  `IosSqlDelightDriverFactory`, `IosGameClock`, `ModuleStateStore`, файловое хранилище.
- [ ] Реализовать `ModuleStateStore` для iOS на `NSUserDefaults` (контракт в
  `shared/src/commonMain/.../module/ModuleStateStore.kt` уже готов; ключи по аналогии с
  `AndroidModuleStateStore`: `module.<number>.enabled`, `module.<number>.setting.<key>`).
- [ ] Подключить schema-driven экран настроек модулей (общий для Android/iOS) — после
  реализации UI на Android.
