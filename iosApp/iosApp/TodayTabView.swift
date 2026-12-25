import SwiftUI
import Shared

struct TodayTabView: View {
    @ObservedObject var store: App11Store
    let palette: AppThemePalette
    var onOpenCharacter: () -> Void
    @State private var showCalendar = false
    @State private var collapsedTypes: Set<String> = TodayTabView.loadCollapsed()

    private let difficultyOrder = ["EASY", "MEDIUM", "HARD"]

    var body: some View {
        NavigationStack {
            ScrollView {
                if !store.module11Enabled {
                    ModuleDisabledCard(store: store, palette: palette)
                } else {
                    VStack(alignment: .leading, spacing: 14) {
                        // Compact profile card
                        if let p = store.progress {
                            let req = max(1, GameRules.shared.requiredXp(level: p.level))
                            let frac = min(1.0, max(0.0, Double(p.currentXp) / Double(req)))
                            Button(action: onOpenCharacter) {
                                HStack(spacing: 12) {
                                    AvatarViewSwift(draft: store.currentAvatar, size: 52)
                                    VStack(alignment: .leading, spacing: 4) {
                                        Text(store.t("Level \(p.level)", "Уровень \(p.level)"))
                                            .font(.headline)
                                            .foregroundColor(palette.onSurface)
                                        Text("\(p.currentXp) / \(req) XP · \(store.t("Streak \(store.activeStreak())d", "Серия \(store.activeStreak())д"))")
                                            .font(.caption)
                                            .foregroundColor(palette.textSecondary)
                                        ProgressView(value: frac)
                                            .tint(palette.primary)
                                    }
                                    Spacer()
                                    Image(systemName: "chevron.right")
                                        .font(.caption)
                                        .foregroundColor(palette.textTertiary)
                                }
                                .padding(14)
                                .background(palette.surface)
                                .clipShape(RoundedRectangle(cornerRadius: 16))
                            }
                            .buttonStyle(.plain)
                        }

                        // Active challenge card
                        if let challenge = store.activeChallenge {
                            HStack(spacing: 12) {
                                VStack(alignment: .leading, spacing: 4) {
                                    Text(challenge.title)
                                        .font(.subheadline.weight(.semibold))
                                        .foregroundColor(palette.onSurface)
                                    Text("\(challenge.daysDone) / \(challenge.durationDays) \(store.t("days", "дней"))")
                                        .font(.caption)
                                        .foregroundColor(palette.textSecondary)
                                }
                                Spacer()
                                Button(store.t("Check in", "Отметить")) {
                                    store.checkInChallenge()
                                }
                                .buttonStyle(.borderedProminent)
                                .tint(palette.primary)
                            }
                            .padding(14)
                            .background(palette.surface)
                            .clipShape(RoundedRectangle(cornerRadius: 14))
                        }

                        // Collapsible Easy/Medium/Hard task groups
                        if store.todayTasks.isEmpty {
                            Text(store.t("No tasks for today", "На сегодня задач нет"))
                                .font(.subheadline)
                                .foregroundColor(palette.textSecondary)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .padding(16)
                                .background(palette.surface)
                                .clipShape(RoundedRectangle(cornerRadius: 14))
                        } else {
                            ForEach(difficultyOrder, id: \.self) { typeName in
                                let items = store.todayTasks.filter { $0.type.name == typeName }
                                if !items.isEmpty {
                                    let isCollapsed = collapsedTypes.contains(typeName)
                                    VStack(spacing: 8) {
                                        Button {
                                            withAnimation(.easeInOut(duration: 0.2)) {
                                                if isCollapsed { collapsedTypes.remove(typeName) } else { collapsedTypes.insert(typeName) }
                                                Self.saveCollapsed(collapsedTypes)
                                            }
                                        } label: {
                                            HStack {
                                                Circle()
                                                    .fill(difficultyColor(typeName))
                                                    .frame(width: 8, height: 8)
                                                Text(store.localizedTaskType(typeName))
                                                    .font(.subheadline.weight(.semibold))
                                                    .foregroundColor(palette.onSurface)
                                                Spacer()
                                                Text("\(items.count)")
                                                    .font(.caption)
                                                    .foregroundColor(palette.textSecondary)
                                                Image(systemName: "chevron.down")
                                                    .font(.caption.weight(.semibold))
                                                    .foregroundColor(palette.textSecondary)
                                                    .rotationEffect(.degrees(isCollapsed ? -90 : 0))
                                            }
                                            .padding(.horizontal, 12)
                                            .padding(.vertical, 10)
                                            .background(palette.surface)
                                            .clipShape(RoundedRectangle(cornerRadius: 10))
                                        }
                                        .buttonStyle(.plain)

                                        if !isCollapsed {
                                            ForEach(items, id: \.id) { task in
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
                                                            Text("\(store.localizedBranch(task.branch.name)) · \(task.minutes) \(store.t("min", "мин"))")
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
                                }
                            }
                        }
                    }
                    .padding(16)
                }
            }
            .background(palette.background)
            .navigationTitle(store.t("Today", "Сегодня"))
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button { showCalendar = true } label: {
                        Image(systemName: "calendar")
                            .foregroundColor(palette.onSurface)
                    }
                    .accessibilityLabel(store.t("Calendar", "Календарь"))
                }
            }
            .sheet(isPresented: $showCalendar) {
                CalendarSheetView(store: store, palette: palette)
            }
            .refreshable { store.refresh() }
        }
    }

    private func difficultyColor(_ typeName: String) -> Color {
        switch typeName {
        case "HARD": return Color(red: 0.95, green: 0.51, blue: 0.51)
        case "MEDIUM": return Color(red: 0.92, green: 0.76, blue: 0.43)
        default: return Color(red: 0.44, green: 0.84, blue: 0.63)
        }
    }

    private static let prefsKey = "app11_ios_task_collapsed"
    private static func loadCollapsed() -> Set<String> {
        Set(UserDefaults.standard.stringArray(forKey: prefsKey) ?? [])
    }
    private static func saveCollapsed(_ keys: Set<String>) {
        UserDefaults.standard.set(Array(keys), forKey: prefsKey)
    }
}

struct CalendarSheetView: View {
    @ObservedObject var store: App11Store
    let palette: AppThemePalette
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        let cal = Calendar.current
        let now = Date()
        let comps = cal.dateComponents([.year, .month, .day], from: now)
        let year = comps.year ?? 2026
        let month = comps.month ?? 12
        let todayDay = comps.day ?? 1
        let firstDate = cal.date(from: DateComponents(year: year, month: month, day: 1)) ?? now
        let range = cal.range(of: .day, in: .month, for: firstDate) ?? 1..<32
        let weekday = cal.component(.weekday, from: firstDate)
        let shift = (weekday + 5) % 7
        let weekdays = store.isRussian ? ["Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"] : ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"]
        let cols = Array(repeating: GridItem(.flexible(), spacing: 4), count: 7)

        NavigationStack {
            VStack(spacing: 12) {
                Text(String(format: "%04d-%02d", year, month))
                    .font(.headline)
                    .foregroundColor(palette.onSurface)

                LazyVGrid(columns: cols, spacing: 6) {
                    ForEach(weekdays, id: \.self) { wd in
                        Text(wd)
                            .font(.caption2)
                            .foregroundColor(palette.textTertiary)
                    }
                    ForEach(0..<shift, id: \.self) { _ in
                        Color.clear.frame(height: 36)
                    }
                    ForEach(Array(range), id: \.self) { day in
                        let iso = String(format: "%04d-%02d-%02d", year, month, day)
                        let log = store.dayLog(for: iso)
                        let status = GameRules.shared.dayStatus(
                            total: log?.total ?? 0,
                            done: log?.done ?? 0,
                            isToday: day == todayDay
                        )
                        let dot = dotColor(status.name, isLight: palette.isLight)
                        VStack(spacing: 2) {
                            Text("\(day)")
                                .font(.caption.weight(day == todayDay ? .bold : .regular))
                                .foregroundColor(day == todayDay ? palette.onPrimary : palette.onSurface)
                                .frame(width: 26, height: 26)
                                .background(day == todayDay ? palette.primary : Color.clear)
                                .clipShape(Circle())
                            Circle()
                                .fill(dot ?? .clear)
                                .frame(width: 5, height: 5)
                        }
                        .frame(height: 36)
                    }
                }
                .padding()
                .background(palette.surface)
                .clipShape(RoundedRectangle(cornerRadius: 16))
                Spacer()
            }
            .padding(16)
            .background(palette.background)
            .navigationTitle(store.t("Calendar", "Календарь"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(store.t("Close", "Закрыть")) { dismiss() }
                }
            }
        }
    }

    private func dotColor(_ name: String, isLight: Bool) -> Color? {
        switch name {
        case "FULL": return isLight ? Color(red: 0.12, green: 0.62, blue: 0.33) : Color(red: 0.44, green: 0.84, blue: 0.63)
        case "PARTIAL": return isLight ? Color(red: 0.71, green: 0.46, blue: 0.0) : Color(red: 0.92, green: 0.76, blue: 0.43)
        case "MISSED": return isLight ? Color(red: 0.79, green: 0.20, blue: 0.17) : Color(red: 0.95, green: 0.51, blue: 0.51)
        default: return nil
        }
    }
}
