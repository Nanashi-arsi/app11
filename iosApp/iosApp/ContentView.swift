import SwiftUI
import Shared

struct RootView: View {
    @ObservedObject var store: App11Store
    @State private var showSplash = true
    @State private var selectedTab = 0

    var body: some View {
        let palette = store.palette
        ZStack {
            palette.background.ignoresSafeArea()

            if let error = store.dbError {
                DbErrorView(store: store, palette: palette, errorDetail: error)
            } else {
                TabView(selection: $selectedTab) {
                    TodayTabView(store: store, palette: palette)
                        .tabItem {
                            Label(store.t("Today", "Сегодня"), systemImage: "checkmark.circle")
                        }
                        .tag(0)

                    PlansTabView(store: store, palette: palette)
                        .tabItem {
                            Label(store.t("Plans", "Планы"), systemImage: "list.bullet")
                        }
                        .tag(1)

                    SettingsTabView(store: store, palette: palette)
                        .tabItem {
                            Label(store.t("Settings", "Настройки"), systemImage: "gearshape")
                        }
                        .tag(2)
                }
                .tint(palette.primary)
            }

            if showSplash {
                SplashView(palette: palette)
                    .transition(.opacity)
                    .zIndex(1)
            }
        }
        .preferredColorScheme(palette.isLight ? .light : .dark)
        .onAppear {
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.9) {
                withAnimation(.easeOut(duration: 0.28)) {
                    showSplash = false
                }
            }
        }
    }
}

private struct SplashView: View {
    let palette: AppThemePalette
    @State private var pulse = false

    var body: some View {
        ZStack {
            palette.background.ignoresSafeArea()
            VStack(spacing: 16) {
                BrandStarView(size: 72, color: palette.primary)
                    .scaleEffect(pulse ? 1.0 : 0.88)
                    .opacity(pulse ? 1.0 : 0.65)
                Text("11")
                    .font(.system(size: 20, weight: .semibold))
                    .foregroundColor(palette.onSurface)
            }
        }
        .onAppear {
            withAnimation(.easeOut(duration: 0.6)) {
                pulse = true
            }
        }
    }
}

private struct DbErrorView: View {
    @ObservedObject var store: App11Store
    let palette: AppThemePalette
    let errorDetail: String

    var body: some View {
        VStack(spacing: 16) {
            BrandStarView(size: 48, color: palette.error)
            Text(store.t("Database unavailable", "База данных недоступна"))
                .font(.headline)
                .foregroundColor(palette.onSurface)
            Text(errorDetail)
                .font(.caption)
                .foregroundColor(palette.textSecondary)
                .multilineTextAlignment(.center)
                .padding(.horizontal, 24)
            Button(store.t("Retry", "Повторить")) {
                store.retryDatabase()
            }
            .buttonStyle(.borderedProminent)
            .tint(palette.primary)
        }
        .padding()
    }
}

private struct ModuleDisabledCard: View {
    @ObservedObject var store: App11Store
    let palette: AppThemePalette

    var body: some View {
        VStack(spacing: 12) {
            Text(store.t("Module 11 is disabled", "Модуль 11 выключен"))
                .font(.headline)
                .foregroundColor(palette.onSurface)
            Text(store.t("Enable it to view daily tasks and plans.", "Включите его, чтобы видеть задачи и планы."))
                .font(.subheadline)
                .foregroundColor(palette.textSecondary)
                .multilineTextAlignment(.center)
            Button(store.t("Enable module 11", "Включить модуль 11")) {
                store.setModuleEnabled(11, enabled: true)
            }
            .buttonStyle(.borderedProminent)
            .tint(palette.primary)
        }
        .padding(24)
        .frame(maxWidth: .infinity)
        .background(palette.surface)
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .padding()
    }
}

private struct TodayTabView: View {
    @ObservedObject var store: App11Store
    let palette: AppThemePalette

    var body: some View {
        NavigationStack {
            ScrollView {
                if !store.module11Enabled {
                    ModuleDisabledCard(store: store, palette: palette)
                } else {
                    VStack(alignment: .leading, spacing: 16) {
                        if let p = store.progress {
                            HStack {
                                VStack(alignment: .leading, spacing: 4) {
                                    Text(store.t("Level \(p.level)", "Уровень \(p.level)"))
                                        .font(.title3.weight(.semibold))
                                        .foregroundColor(palette.onSurface)
                                    Text("\(p.currentXp) XP · \(store.t("Streak \(p.streakDays)d", "Серия \(p.streakDays)д"))")
                                        .font(.subheadline)
                                        .foregroundColor(palette.textSecondary)
                                }
                                Spacer()
                                BrandStarView(size: 32, color: palette.primary)
                            }
                            .padding(16)
                            .background(palette.surface)
                            .clipShape(RoundedRectangle(cornerRadius: 16))
                        }

                        if store.todayTasks.isEmpty {
                            Text(store.t("No tasks for today", "На сегодня задач нет"))
                                .font(.subheadline)
                                .foregroundColor(palette.textSecondary)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .padding(16)
                                .background(palette.surface)
                                .clipShape(RoundedRectangle(cornerRadius: 14))
                        } else {
                            ForEach(store.todayTasks, id: \.id) { task in
                                Button {
                                    store.completeTask(task)
                                } label: {
                                    HStack(spacing: 12) {
                                        Image(systemName: task.isDone ? "checkmark.circle.fill" : "circle")
                                            .foregroundColor(task.isDone ? palette.primary : palette.outline)
                                        VStack(alignment: .leading, spacing: 2) {
                                            Text(task.title)
                                                .font(.body)
                                                .foregroundColor(task.isDone ? palette.textSecondary : palette.onSurface)
                                            Text("\(store.localizedTaskType(task.type)) · \(store.localizedBranch(task.branch)) · \(task.minutes) \(store.t("min", "мин"))")
                                                .font(.caption)
                                                .foregroundColor(palette.textTertiary)
                                        }
                                        Spacer()
                                    }
                                    .padding(14)
                                    .background(palette.surface)
                                    .clipShape(RoundedRectangle(cornerRadius: 14))
                                }
                                .buttonStyle(.plain)
                            }
                        }
                    }
                    .padding(16)
                }
            }
            .background(palette.background)
            .navigationTitle(store.t("Today", "Сегодня"))
            .refreshable { store.refresh() }
        }
    }
}

private struct PlansTabView: View {
    @ObservedObject var store: App11Store
    let palette: AppThemePalette
    @State private var newTitle = ""

    var body: some View {
        NavigationStack {
            ScrollView {
                if !store.module11Enabled {
                    ModuleDisabledCard(store: store, palette: palette)
                } else {
                    VStack(alignment: .leading, spacing: 16) {
                        HStack(spacing: 8) {
                            TextField(
                                store.t("New daily task", "Новый дейлик"),
                                text: $newTitle
                            )
                            .textFieldStyle(.plain)
                            .padding(12)
                            .background(palette.surface)
                            .foregroundColor(palette.onSurface)
                            .clipShape(RoundedRectangle(cornerRadius: 12))

                            Button(store.t("Add", "Добавить")) {
                                store.addTask(
                                    title: newTitle,
                                    note: "",
                                    typeName: "EASY",
                                    branchName: "SPORT",
                                    difficulty: 3,
                                    minutes: 10
                                )
                                newTitle = ""
                            }
                            .buttonStyle(.borderedProminent)
                            .tint(palette.primary)
                        }

                        if let challenge = store.activeChallenge {
                            VStack(alignment: .leading, spacing: 4) {
                                Text(challenge.title)
                                    .font(.headline)
                                    .foregroundColor(palette.onSurface)
                                Text("\(challenge.daysDone) / \(challenge.durationDays) \(store.t("days", "дней"))")
                                    .font(.caption)
                                    .foregroundColor(palette.textSecondary)
                            }
                            .padding(14)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(palette.surface)
                            .clipShape(RoundedRectangle(cornerRadius: 14))
                        }

                        if store.module7Enabled {
                            VStack(alignment: .leading, spacing: 4) {
                                Text(store.t("7 whys", "7 почему"))
                                    .font(.headline)
                                    .foregroundColor(palette.onSurface)
                                Text(store.t("Sessions: \(store.sevenWhySessions.count)", "Сессии: \(store.sevenWhySessions.count)"))
                                    .font(.caption)
                                    .foregroundColor(palette.textSecondary)
                            }
                            .padding(14)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(palette.surface)
                            .clipShape(RoundedRectangle(cornerRadius: 14))
                        }
                    }
                    .padding(16)
                }
            }
            .background(palette.background)
            .navigationTitle(store.t("Plans", "Планы"))
        }
    }
}

private struct SettingsTabView: View {
    @ObservedObject var store: App11Store
    let palette: AppThemePalette

    var body: some View {
        NavigationStack {
            List {
                Section(store.t("Language", "Язык")) {
                    Picker(store.t("Language", "Язык"), selection: Binding(
                        get: { store.languageCode },
                        set: { store.setLanguage($0) }
                    )) {
                        Text("English").tag("en")
                        Text("Русский").tag("ru")
                    }
                    .pickerStyle(.segmented)
                }

                Section(store.t("Theme", "Тема")) {
                    ForEach(AppThemePalette.all, id: \.id) { item in
                        let unlocked = store.isThemeUnlocked(item.id)
                        Button {
                            store.selectTheme(item.id)
                        } label: {
                            HStack(spacing: 12) {
                                Circle()
                                    .fill(item.primary)
                                    .frame(width: 18, height: 18)
                                Text(AppThemePalette.displayName(item.id, isRussian: store.isRussian))
                                    .foregroundColor(unlocked ? palette.onSurface : palette.textTertiary)
                                Spacer()
                                if store.activeThemeId == item.id {
                                    Image(systemName: "checkmark")
                                        .foregroundColor(palette.primary)
                                } else if !unlocked {
                                    Image(systemName: "lock")
                                        .foregroundColor(palette.textTertiary)
                                }
                            }
                        }
                        .disabled(!unlocked)
                    }
                }

                Section(store.t("Modules", "Модули")) {
                    Toggle(
                        store.t("11 · Daily tracker", "11 · Ежедневник"),
                        isOn: Binding(
                            get: { store.module11Enabled },
                            set: { store.setModuleEnabled(11, enabled: $0) }
                        )
                    )
                    Toggle(
                        store.t("7 · 7 whys", "7 · 7 почему"),
                        isOn: Binding(
                            get: { store.module7Enabled },
                            set: { store.setModuleEnabled(7, enabled: $0) }
                        )
                    )
                }

                Section(store.t("Storage", "Хранилище")) {
                    Text(store.t(
                        "Offline SQLite (iOS SQLCipher integration pending on macOS).",
                        "Офлайн SQLite (подключение SQLCipher на iOS запланировано на macOS)."
                    ))
                    .font(.caption)
                    .foregroundColor(palette.textSecondary)
                }
            }
            .scrollContentBackground(.hidden)
            .background(palette.background)
            .navigationTitle(store.t("Settings", "Настройки"))
        }
    }
}
