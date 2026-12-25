import Foundation
#if canImport(WidgetKit)
import WidgetKit
#endif

struct WidgetDayEntry: Codable, Hashable {
    let day: Int
    /// Matches GameRules DayStatus.name: "NONE", "PENDING", "MISSED", "PARTIAL", "FULL"
    let status: String
    let isToday: Bool
}

struct WidgetSnapshot: Codable {
    let updatedAt: Double
    let languageCode: String
    let themeId: String
    let module11Enabled: Bool
    let totalTasks: Int
    let doneTasks: Int
    let randomTaskTitle: String?
    let streakDays: Int
    let allDone: Bool
    let year: Int
    let month: Int
    let todayDay: Int
    let firstWeekdayOffset: Int
    let monthDays: [WidgetDayEntry]

    static let appGroupId = "group.com.example.app11"
    static let storageKey = "app11_widget_snapshot_v1"

    static var placeholder: WidgetSnapshot {
        let cal = Calendar.current
        let now = Date()
        let year = cal.component(.year, from: now)
        let month = cal.component(.month, from: now)
        let day = cal.component(.day, from: now)
        let range = cal.range(of: .day, in: .month, for: now) ?? 1..<31
        var firstComps = DateComponents()
        firstComps.year = year
        firstComps.month = month
        firstComps.day = 1
        let weekday = cal.date(from: firstComps).map { cal.component(.weekday, from: $0) } ?? 2
        let offset = (weekday + 5) % 7
        let days = range.map { d in
            WidgetDayEntry(
                day: d,
                status: d < day ? (d % 3 == 0 ? "PARTIAL" : "FULL") : (d == day ? "PENDING" : "NONE"),
                isToday: d == day
            )
        }
        return WidgetSnapshot(
            updatedAt: now.timeIntervalSince1970,
            languageCode: "en",
            themeId: "DEFAULT",
            module11Enabled: true,
            totalTasks: 5,
            doneTasks: 3,
            randomTaskTitle: "Read 20 pages",
            streakDays: 7,
            allDone: false,
            year: year,
            month: month,
            todayDay: day,
            firstWeekdayOffset: offset,
            monthDays: days
        )
    }
}

enum WidgetSnapshotStore {
    private static func sharedDefaults() -> UserDefaults {
        UserDefaults(suiteName: WidgetSnapshot.appGroupId) ?? UserDefaults.standard
    }

    static func save(_ snapshot: WidgetSnapshot) {
        guard let data = try? JSONEncoder().encode(snapshot) else { return }
        sharedDefaults().set(data, forKey: WidgetSnapshot.storageKey)
        #if canImport(WidgetKit)
        WidgetCenter.shared.reloadAllTimelines()
        #endif
    }

    static func load() -> WidgetSnapshot? {
        guard let data = sharedDefaults().data(forKey: WidgetSnapshot.storageKey) else {
            return nil
        }
        return try? JSONDecoder().decode(WidgetSnapshot.self, from: data)
    }
}
