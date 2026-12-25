import SwiftUI
import WidgetKit

struct App11WidgetEntry: TimelineEntry {
    let date: Date
    let snapshot: WidgetSnapshot
}

struct App11WidgetProvider: TimelineProvider {
    func placeholder(in context: Context) -> App11WidgetEntry {
        App11WidgetEntry(date: Date(), snapshot: .placeholder)
    }

    func getSnapshot(in context: Context, completion: @escaping (App11WidgetEntry) -> Void) {
        let snap = WidgetSnapshotStore.load() ?? .placeholder
        completion(App11WidgetEntry(date: Date(), snapshot: snap))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<App11WidgetEntry>) -> Void) {
        let snap = WidgetSnapshotStore.load() ?? .placeholder
        let now = Date()
        let entry = App11WidgetEntry(date: now, snapshot: snap)
        let nextUpdate = Calendar.current.date(byAdding: .minute, value: 30, to: now) ?? now.addingTimeInterval(1800)
        completion(Timeline(entries: [entry], policy: .after(nextUpdate)))
    }
}

struct TodayWidgetView: View {
    let entry: App11WidgetEntry
    @Environment(\.widgetFamily) private var family

    private var snap: WidgetSnapshot { entry.snapshot }
    private var isRu: Bool { snap.languageCode == "ru" }
    private var palette: AppThemePalette { AppThemePalette.forId(snap.themeId) }

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 6) {
                BrandStarView(size: 16, color: palette.primary)
                Text(isRu ? "Сегодня" : "Today")
                    .font(.caption.weight(.semibold))
                    .foregroundColor(palette.textSecondary)
                Spacer()
                Text(isRu ? "\(snap.streakDays) дн." : "\(snap.streakDays)d")
                    .font(.caption2.weight(.semibold))
                    .foregroundColor(palette.primary)
            }

            if !snap.module11Enabled {
                Text(isRu ? "Модуль 11 выключен" : "Module 11 disabled")
                    .font(.caption)
                    .foregroundColor(palette.textSecondary)
            } else if snap.allDone {
                Text(isRu ? "Всё выполнено" : "All done")
                    .font(.headline)
                    .foregroundColor(palette.primary)
                Text("\(snap.doneTasks) / \(snap.totalTasks)")
                    .font(.caption)
                    .foregroundColor(palette.textSecondary)
            } else {
                Text("\(snap.doneTasks) / \(snap.totalTasks)")
                    .font(family == .systemSmall ? .title3.weight(.bold) : .title2.weight(.bold))
                    .foregroundColor(palette.onSurface)

                if let randomTask = snap.randomTaskTitle {
                    Text(randomTask)
                        .font(.caption)
                        .foregroundColor(palette.textSecondary)
                        .lineLimit(family == .systemSmall ? 2 : 3)
                } else {
                    Text(isRu ? "Нет задач на сегодня" : "No tasks scheduled")
                        .font(.caption)
                        .foregroundColor(palette.textTertiary)
                }
            }

            Spacer(minLength: 0)
        }
        .padding(12)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(palette.background)
    }
}

struct TodayWidget: Widget {
    let kind: String = "TodayWidget"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: App11WidgetProvider()) { entry in
            TodayWidgetView(entry: entry)
        }
        .configurationDisplayName("11 · Today")
        .description("Total tasks, random next task, streak, and All done status.")
        .supportedFamilies([.systemSmall, .systemMedium])
    }
}

struct CalendarWidgetView: View {
    let entry: App11WidgetEntry

    private var snap: WidgetSnapshot { entry.snapshot }
    private var isRu: Bool { snap.languageCode == "ru" }
    private var palette: AppThemePalette { AppThemePalette.forId(snap.themeId) }
    private var weekdays: [String] {
        isRu ? ["Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"] : ["M", "T", "W", "T", "F", "S", "S"]
    }

    var body: some View {
        let cols = Array(repeating: GridItem(.flexible(), spacing: 2), count: 7)
        VStack(alignment: .leading, spacing: 6) {
            HStack {
                BrandStarView(size: 14, color: palette.primary)
                Text(String(format: "%02d / %d", snap.month, snap.year))
                    .font(.caption.weight(.semibold))
                    .foregroundColor(palette.onSurface)
                Spacer()
                Text(isRu ? "Серия \(snap.streakDays) дн." : "Streak \(snap.streakDays)d")
                    .font(.caption2)
                    .foregroundColor(palette.textSecondary)
            }

            LazyVGrid(columns: cols, spacing: 2) {
                ForEach(0..<7, id: \.self) { idx in
                    Text(weekdays[idx])
                        .font(.system(size: 9, weight: .semibold))
                        .foregroundColor(palette.textTertiary)
                        .frame(maxWidth: .infinity)
                }
                ForEach(0..<snap.firstWeekdayOffset, id: \.self) { _ in
                    Color.clear.frame(height: 16)
                }
                ForEach(snap.monthDays, id: \.day) { item in
                    VStack(spacing: 1) {
                        Text("\(item.day)")
                            .font(.system(size: 9, weight: item.isToday ? .bold : .regular))
                            .foregroundColor(item.isToday ? palette.onPrimary : palette.onSurface)
                            .frame(width: 14, height: 14)
                            .background(item.isToday ? palette.primary : Color.clear)
                            .clipShape(Circle())
                        Circle()
                            .fill(dotColor(item.status) ?? .clear)
                            .frame(width: 4, height: 4)
                    }
                    .frame(height: 18)
                }
            }

            Spacer(minLength: 0)
        }
        .padding(10)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(palette.background)
    }

    private func dotColor(_ status: String) -> Color? {
        switch status {
        case "FULL": return palette.isLight ? Color(red: 0.14, green: 0.56, blue: 0.30) : Color(red: 0.29, green: 0.87, blue: 0.50)
        case "PARTIAL": return palette.isLight ? Color(red: 0.72, green: 0.50, blue: 0.04) : Color(red: 0.98, green: 0.75, blue: 0.14)
        case "MISSED": return palette.isLight ? Color(red: 0.78, green: 0.18, blue: 0.21) : Color(red: 0.97, green: 0.44, blue: 0.44)
        default: return nil
        }
    }
}

struct CalendarWidget: Widget {
    let kind: String = "CalendarWidget"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: App11WidgetProvider()) { entry in
            CalendarWidgetView(entry: entry)
        }
        .configurationDisplayName("11 · Calendar")
        .description("Monthly grid with daily completion status.")
        .supportedFamilies([.systemMedium, .systemLarge])
    }
}

@main
struct App11WidgetsBundle: WidgetBundle {
    var body: some Widget {
        TodayWidget()
        CalendarWidget()
    }
}
