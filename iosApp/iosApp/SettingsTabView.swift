import SwiftUI
import UniformTypeIdentifiers

struct BackupDocument: FileDocument {
    static var readableContentTypes: [UTType] { [.json] }
    var text: String

    init(text: String = "{}") {
        self.text = text
    }

    init(configuration: ReadConfiguration) throws {
        guard let data = configuration.file.regularFileContents,
              let content = String(data: data, encoding: .utf8) else {
            throw CocoaError(.fileReadCorruptFile)
        }
        self.text = content
    }

    func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper {
        FileWrapper(regularFileWithContents: Data(text.utf8))
    }
}

struct SettingsTabView: View {
    @ObservedObject var store: App11Store
    let palette: AppThemePalette
    @State private var showExporter = false
    @State private var showImporter = false
    @State private var exportDoc = BackupDocument()
    @State private var helpTopic: (title: String, body: String)? = nil
    @State private var dataStatus: String? = nil

    var body: some View {
        NavigationStack {
            List {
                // General & Language
                Section {
                    Picker(store.t("Language", "Язык"), selection: Binding(
                        get: { store.languageCode },
                        set: { store.setLanguage($0) }
                    )) {
                        Text("English").tag("en")
                        Text("Русский").tag("ru")
                    }
                    .pickerStyle(.segmented)
                } header: {
                    sectionHeader(store.t("General & language", "Общие и язык"), store.t("Choose interface language (English or Russian).", "Выберите язык интерфейса (английский или русский)."))
                }

                // Reminder & smart notifications
                Section {
                    Toggle(store.t("Daily reminder", "Ежедневное напоминание"), isOn: Binding(
                        get: { store.reminderEnabled },
                        set: { store.setReminder(enabled: $0, hour: store.reminderHour, minute: store.reminderMinute) }
                    ))
                    if store.reminderEnabled {
                        Stepper(value: Binding(
                            get: { store.reminderHour },
                            set: { store.setReminder(enabled: true, hour: $0, minute: store.reminderMinute) }
                        ), in: 0...23) {
                            Text(String(format: "%@: %02d:%02d", store.t("Time", "Время"), store.reminderHour, store.reminderMinute))
                        }
                    }
                    Toggle(store.t("Morning summary", "Утренняя сводка"), isOn: Binding(
                        get: { store.smartMorningEnabled },
                        set: { store.setSmartMorning($0) }
                    ))
                    Toggle(store.t("Streak at risk", "Риск потери серии"), isOn: Binding(
                        get: { store.smartStreakRiskEnabled },
                        set: { store.setSmartStreakRisk($0) }
                    ))
                    Toggle(store.t("Evening nudge", "Вечернее напоминание"), isOn: Binding(
                        get: { store.smartEveningEnabled },
                        set: { store.setSmartEvening($0) }
                    ))
                } header: {
                    sectionHeader(store.t("Reminders", "Напоминания"), store.t("Local reminder preferences (UNUserNotificationCenter scheduling pending on macOS).", "Локальные настройки напоминаний (планирование UNUserNotificationCenter на macOS)."))
                }

                // Modules
                Section {
                    Toggle(store.t("11 · Daily tracker", "11 · Ежедневник"), isOn: Binding(
                        get: { store.module11Enabled },
                        set: { store.setModuleEnabled(11, enabled: $0) }
                    ))
                    Toggle(store.t("7 · 7 whys", "7 · 7 почему"), isOn: Binding(
                        get: { store.module7Enabled },
                        set: { store.setModuleEnabled(7, enabled: $0) }
                    ))
                } header: {
                    sectionHeader(store.t("Modules", "Модули"), store.t("Enable or disable number modules without deleting your saved data.", "Включайте или отключайте модули без удаления данных."))
                }

                // Appearance
                Section {
                    ForEach(AppThemePalette.all, id: \.id) { item in
                        let unlocked = store.isThemeUnlocked(item.id)
                        Button {
                            store.selectTheme(item.id)
                        } label: {
                            HStack(spacing: 12) {
                                Circle().fill(item.primary).frame(width: 18, height: 18)
                                Text(AppThemePalette.displayName(item.id, isRussian: store.isRussian))
                                    .foregroundColor(unlocked ? palette.onSurface : palette.textTertiary)
                                Spacer()
                                if store.activeThemeId == item.id {
                                    Image(systemName: "checkmark").foregroundColor(palette.primary)
                                } else if !unlocked {
                                    Image(systemName: "lock").foregroundColor(palette.textTertiary)
                                }
                            }
                        }
                        .disabled(!unlocked)
                    }
                } header: {
                    sectionHeader(store.t("Appearance", "Оформление"), store.t("Unlock dark themes via perfect days; unlock Super light theme by completing a 30-day challenge.", "Тёмные темы открываются за идеальные дни; светлая Super — за 30-дневное испытание."))
                }

                // Data export/import (UIDocumentPicker via SwiftUI fileExporter/fileImporter)
                Section {
                    Button {
                        exportDoc = BackupDocument(text: store.exportBackupJson())
                        showExporter = true
                    } label: {
                        Label(store.t("Export data (JSON)", "Экспорт данных (JSON)"), systemImage: "square.and.arrow.up")
                    }
                    Button {
                        showImporter = true
                    } label: {
                        Label(store.t("Import data (JSON)", "Импорт данных (JSON)"), systemImage: "square.and.arrow.down")
                    }
                    if let status = dataStatus {
                        Text(status)
                            .font(.caption)
                            .foregroundColor(palette.textSecondary)
                    }
                } header: {
                    sectionHeader(store.t("Data", "Данные"), store.t("Portable JSON backup via Files / UIDocumentPicker. Completely offline, no encryption keys exported.", "Переносимый JSON-бэкап через Файлы / UIDocumentPicker. Полностью офлайн, без ключей шифрования."))
                }

                // About
                Section(store.t("About", "О приложении")) {
                    HStack(spacing: 12) {
                        BrandStarView(size: 36, color: palette.primary)
                        VStack(alignment: .leading, spacing: 2) {
                            Text("11")
                                .font(.headline)
                                .foregroundColor(palette.onSurface)
                            Text(store.t("Version 1.31 · Offline", "Версия 1.31 · Офлайн"))
                                .font(.caption)
                                .foregroundColor(palette.textSecondary)
                        }
                    }
                    Text(store.t(
                        "iOS SQLCipher integration is prepared via EncryptionConfig hook on macOS.",
                        "Интеграция SQLCipher на iOS подготовлена через EncryptionConfig на macOS."
                    ))
                    .font(.caption)
                    .foregroundColor(palette.textTertiary)
                }
            }
            .scrollContentBackground(.hidden)
            .background(palette.background)
            .navigationTitle(store.t("Settings", "Настройки"))
            .fileExporter(
                isPresented: $showExporter,
                document: exportDoc,
                contentType: .json,
                defaultFilename: "app11-backup.json"
            ) { result in
                switch result {
                case .success:
                    dataStatus = store.t("Backup exported", "Резервная копия сохранена")
                case .failure(let err):
                    dataStatus = err.localizedDescription
                }
            }
            .fileImporter(
                isPresented: $showImporter,
                allowedContentTypes: [.json]
            ) { result in
                switch result {
                case .success(let url):
                    let access = url.startAccessingSecurityScopedResource()
                    defer { if access { url.stopAccessingSecurityScopedResource() } }
                    do {
                        let raw = try String(contentsOf: url, encoding: .utf8)
                        if let err = store.importBackupJson(raw) {
                            dataStatus = err
                        } else {
                            dataStatus = store.t("Backup imported", "Резервная копия импортирована")
                        }
                    } catch {
                        dataStatus = error.localizedDescription
                    }
                case .failure(let err):
                    dataStatus = err.localizedDescription
                }
            }
            .alert(
                helpTopic?.title ?? "",
                isPresented: Binding(
                    get: { helpTopic != nil },
                    set: { if !$0 { helpTopic = nil } }
                )
            ) {
                Button(store.t("Close", "Закрыть"), role: .cancel) {}
            } message: {
                Text(helpTopic?.body ?? "")
            }
        }
    }

    private func sectionHeader(_ title: String, _ help: String) -> some View {
        HStack {
            Text(title)
            Spacer()
            Button {
                helpTopic = (title, help)
            } label: {
                Image(systemName: "questionmark.circle")
                    .font(.caption)
                    .foregroundColor(palette.textSecondary)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(store.t("Help", "Справка"))
        }
    }
}
