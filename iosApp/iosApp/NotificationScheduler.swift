import Foundation
import Shared
import UserNotifications

enum NotificationPermissionState: String {
    case notDetermined
    case denied
    case authorized
    case provisional
    case ephemeral

    var isAllowed: Bool {
        self == .authorized || self == .provisional || self == .ephemeral
    }
}

/// Offline local notification scheduler using UNUserNotificationCenter.
/// Schedules daily reminder and optional smart notifications without network/APNs.
enum NotificationScheduler {
    static let dailyId = "app11.daily"
    static let morningId = "app11.smart.morning"
    static let streakRiskId = "app11.smart.streak_risk"
    static let eveningId = "app11.smart.evening"

    private static let managedIds = [dailyId, morningId, streakRiskId, eveningId]

    static func permissionState(completion: @escaping (NotificationPermissionState) -> Void) {
        UNUserNotificationCenter.current().getNotificationSettings { settings in
            let state: NotificationPermissionState
            switch settings.authorizationStatus {
            case .authorized: state = .authorized
            case .denied: state = .denied
            case .provisional: state = .provisional
            case .ephemeral: state = .ephemeral
            default: state = .notDetermined
            }
            DispatchQueue.main.async {
                completion(state)
            }
        }
    }

    static func requestPermission(completion: @escaping (Bool) -> Void) {
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge]) { granted, _ in
            DispatchQueue.main.async {
                completion(granted)
            }
        }
    }

    static func clearAll() {
        UNUserNotificationCenter.current().removePendingNotificationRequests(withIdentifiers: managedIds)
    }

    @MainActor
    static func syncAll(store: App11Store) {
        let center = UNUserNotificationCenter.current()
        center.removePendingNotificationRequests(withIdentifiers: managedIds)

        let anyEnabled = store.module11Enabled && (
            store.reminderEnabled ||
            store.smartMorningEnabled ||
            store.smartStreakRiskEnabled ||
            store.smartEveningEnabled
        )
        guard anyEnabled else { return }

        let total = store.todayTasks.count
        let done = store.todayTasks.filter { $0.isDone }.count
        let left = max(0, total - done)
        let streak = store.activeStreak()
        let isRu = store.isRussian
        let dailyHour = store.reminderHour
        let dailyMinute = store.reminderMinute
        let hasPendingChallenge: Bool = {
            guard let c = store.activeChallenge else { return false }
            return c.lastCheckDate != store.todayStr
        }()

        let wantsDaily = store.reminderEnabled
        let wantsMorning = store.smartMorningEnabled
        let wantsStreakRisk = store.smartStreakRiskEnabled
        let wantsEvening = store.smartEveningEnabled

        center.getNotificationSettings { settings in
            guard settings.authorizationStatus == .authorized ||
                  settings.authorizationStatus == .provisional ||
                  settings.authorizationStatus == .ephemeral else {
                return
            }

            if wantsDaily {
                let title = isRu ? "Ежедневные задачи" : "Daily tasks"
                let body: String
                if left > 0 {
                    body = isRu ? "Осталось задач на сегодня: \(left)." : "Tasks remaining today: \(left)."
                } else {
                    body = isRu ? "Все задачи на сегодня выполнены." : "All tasks completed for today."
                }
                scheduleRepeating(
                    center: center,
                    id: dailyId,
                    hour: dailyHour,
                    minute: dailyMinute,
                    title: title,
                    body: body
                )
            }

            if wantsMorning {
                let title = isRu ? "Утренняя сводка" : "Morning summary"
                let body = isRu
                    ? "Сегодня задач: \(total). Серия: \(streak) дн."
                    : "Tasks today: \(total). Current streak: \(streak)d."
                scheduleRepeating(
                    center: center,
                    id: morningId,
                    hour: 9,
                    minute: 0,
                    title: title,
                    body: body
                )
            }

            if wantsStreakRisk && streak >= 3 && done == 0 {
                let title = isRu ? "Сохраните серию" : "Keep your streak going"
                let body = isRu
                    ? "Серия из \(streak) дн. ждёт хотя бы одну задачу сегодня."
                    : "Your \(streak)-day streak is waiting for one task today."
                scheduleOnceTodayOrTomorrow(
                    center: center,
                    id: streakRiskId,
                    hour: 19,
                    minute: 0,
                    title: title,
                    body: body
                )
            }

            if wantsEvening && (left > 0 || hasPendingChallenge) {
                let title = isRu ? "Вечернее напоминание" : "Evening nudge"
                let body: String
                if left == 1 {
                    body = isRu
                        ? "Осталась 1 задача до идеального дня."
                        : "1 task left to complete a perfect day."
                } else if left > 1 {
                    body = isRu
                        ? "Осталось задач: \(left). Загляните перед сном."
                        : "\(left) tasks left today. Check in before bed."
                } else {
                    body = isRu
                        ? "Не забудьте отметить день в испытании."
                        : "Don't forget to check in your active challenge."
                }
                scheduleOnceTodayOrTomorrow(
                    center: center,
                    id: eveningId,
                    hour: 21,
                    minute: 0,
                    title: title,
                    body: body
                )
            }
        }
    }

    private static func scheduleRepeating(
        center: UNUserNotificationCenter,
        id: String,
        hour: Int,
        minute: Int,
        title: String,
        body: String
    ) {
        let content = UNMutableNotificationContent()
        content.title = title
        content.body = body
        content.sound = .default

        var comps = DateComponents()
        comps.hour = max(0, min(23, hour))
        comps.minute = max(0, min(59, minute))

        let trigger = UNCalendarNotificationTrigger(dateMatching: comps, repeats: true)
        let request = UNNotificationRequest(identifier: id, content: content, trigger: trigger)
        center.add(request)
    }

    private static func scheduleOnceTodayOrTomorrow(
        center: UNUserNotificationCenter,
        id: String,
        hour: Int,
        minute: Int,
        title: String,
        body: String
    ) {
        let cal = Calendar.current
        let now = Date()
        var comps = cal.dateComponents([.year, .month, .day], from: now)
        comps.hour = hour
        comps.minute = minute
        comps.second = 0

        guard let target = cal.date(from: comps), target > now else {
            return
        }

        let content = UNMutableNotificationContent()
        content.title = title
        content.body = body
        content.sound = .default

        let triggerComps = cal.dateComponents([.year, .month, .day, .hour, .minute], from: target)
        let trigger = UNCalendarNotificationTrigger(dateMatching: triggerComps, repeats: false)
        let request = UNNotificationRequest(identifier: id, content: content, trigger: trigger)
        center.add(request)
    }
}
