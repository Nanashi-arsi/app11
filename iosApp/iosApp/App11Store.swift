import Foundation
import Shared

struct AvatarDraft: Equatable {
    var gender: String = "male"
    var skinColor: Int64 = 0xFFF1C27D
    var hairColor: Int64 = 0xFF6B4423
    var hairStyle: Int32 = 0
    var eyeStyle: Int32 = 0
    var mouthStyle: Int32 = 0
    var accessory: Int32 = 0
    var outfitColor: Int64 = 0xFF3B6EA5
    var outfitType: String = "tshirt"
    var frameShape: String = "circle"
    var frameStyle: String = "thin"
    var glowColor: String = "primary"
    var titleId: String = "novice"
    var starColor: String = "white"

    static func from(_ p: UserProgress?) -> AvatarDraft {
        guard let p = p else { return AvatarDraft() }
        return AvatarDraft(
            gender: p.gender,
            skinColor: p.skinColor,
            hairColor: p.hairColor,
            hairStyle: p.hairStyle,
            eyeStyle: p.eyeStyle,
            mouthStyle: p.mouthStyle,
            accessory: p.accessory,
            outfitColor: p.outfitColor,
            outfitType: p.outfitType,
            frameShape: p.avatarFrameShape,
            frameStyle: p.avatarFrameStyle,
            glowColor: p.avatarGlowColor,
            titleId: p.avatarTitleId,
            starColor: p.avatarStarColor
        )
    }
}

@MainActor
final class App11Store: ObservableObject {
    @Published var isReady: Bool = false
    @Published var dbError: String? = nil
    @Published var todayStr: String = ""
    @Published var languageCode: String = "en"
    @Published var progress: UserProgress? = nil
    @Published var todayTasks: [DailyTask] = []
    @Published var activeChallenge: Challenge? = nil
    @Published var branches: [TreeBranch] = []
    @Published var achievements: [AchievementDef] = []
    @Published var unlockedAchievementIds: Set<String> = []
    @Published var sevenWhySessions: [SevenWhySession] = []
    @Published var module11Enabled: Bool = true
    @Published var module7Enabled: Bool = true
    @Published var reminderEnabled: Bool = false
    @Published var reminderHour: Int = 20
    @Published var reminderMinute: Int = 0
    @Published var smartMorningEnabled: Bool = false
    @Published var smartStreakRiskEnabled: Bool = true
    @Published var smartEveningEnabled: Bool = false
    @Published var statusMessage: String? = nil

    private let helper = IosKoinHelper.shared
    private let defaults = UserDefaults.standard

    var isRussian: Bool { languageCode == "ru" }
    var activeThemeId: String { progress?.activeTheme ?? "DEFAULT" }
    var palette: AppThemePalette { AppThemePalette.forId(activeThemeId) }
    var currentAvatar: AvatarDraft { AvatarDraft.from(progress) }
    var allMbtiTypes: [String] { helper.allMbtiTypes() }

    func t(_ en: String, _ ru: String) -> String {
        isRussian ? ru : en
    }

    init() {
        loadSmartNotificationPrefs()
        bootstrap()
    }

    func bootstrap() {
        let error = helper.start(encryptionKey: nil, storageRootPath: nil)
        dbError = error
        if error == nil {
            refresh()
        }
        isReady = true
    }

    func retryDatabase() {
        let error = helper.restart(encryptionKey: nil, storageRootPath: nil)
        dbError = error
        if error == nil {
            refresh()
        }
    }

    func refresh() {
        guard dbError == nil else { return }
        if let err = helper.verifyDatabase() {
            dbError = err
            return
        }
        todayStr = helper.syncDay()
        languageCode = helper.currentLanguageCode()
        module11Enabled = helper.isModule11Enabled()
        module7Enabled = helper.isModule7Enabled()
        reminderEnabled = helper.currentReminderEnabled()
        reminderHour = Int(helper.currentReminderHour())
        reminderMinute = Int(helper.currentReminderMinute())
        progress = helper.getProgress()
        todayTasks = helper.getTodayTasks()
        activeChallenge = helper.challengeRepository.getActiveChallenge()
        branches = helper.getBranches()
        achievements = helper.getAchievementCatalog()
        unlockedAchievementIds = Set(helper.getUnlockedAchievementIds())
        sevenWhySessions = helper.getSevenWhySessions()
    }

    func completeTask(_ task: DailyTask) {
        guard !task.isDone else { return }
        let res = helper.completeTask(taskId: task.id)
        if res.xp > 0 {
            statusMessage = t("+\(res.xp) XP", "+\(res.xp) опыта")
        }
        refresh()
    }

    func addTask(
        title: String,
        note: String,
        typeName: String,
        branchName: String,
        difficulty: Int32,
        minutes: Int32
    ) {
        let trimmed = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }
        helper.addTask(
            title: trimmed,
            note: note,
            typeName: typeName,
            branchName: branchName,
            difficulty: difficulty,
            minutes: minutes
        )
        refresh()
    }

    func deleteTask(_ task: DailyTask) {
        helper.deleteTask(task: task)
        refresh()
    }

    func checkInChallenge() {
        let res = helper.checkInChallenge()
        if res.xp > 0 {
            statusMessage = t("+\(res.xp) XP", "+\(res.xp) опыта")
        }
        refresh()
    }

    func performRebirth() {
        _ = helper.rebirth()
        statusMessage = t("Rebirth complete", "Перерождение завершено")
        refresh()
    }

    func saveAppearance(_ draft: AvatarDraft) {
        helper.setAppearance(
            gender: draft.gender,
            skinColor: draft.skinColor,
            hairColor: draft.hairColor,
            hairStyle: draft.hairStyle,
            eyeStyle: draft.eyeStyle,
            mouthStyle: draft.mouthStyle,
            accessory: draft.accessory,
            outfitColor: draft.outfitColor,
            outfitType: draft.outfitType,
            frameShape: draft.frameShape,
            frameStyle: draft.frameStyle,
            glowColor: draft.glowColor,
            titleId: draft.titleId,
            starColor: draft.starColor
        )
        refresh()
    }

    func setMbti(_ type: String) {
        helper.setMbti(type: type)
        refresh()
    }

    func setLanguage(_ code: String) {
        helper.setLanguageCode(code: code)
        languageCode = helper.currentLanguageCode()
    }

    func setReminder(enabled: Bool, hour: Int, minute: Int) {
        helper.setReminder(enabled: enabled, hour: Int32(hour), minute: Int32(minute))
        reminderEnabled = helper.currentReminderEnabled()
        reminderHour = Int(helper.currentReminderHour())
        reminderMinute = Int(helper.currentReminderMinute())
    }

    func setSmartMorning(_ enabled: Bool) {
        smartMorningEnabled = enabled
        defaults.set(enabled, forKey: "app11_smart_morning")
    }

    func setSmartStreakRisk(_ enabled: Bool) {
        smartStreakRiskEnabled = enabled
        defaults.set(enabled, forKey: "app11_smart_streak")
    }

    func setSmartEvening(_ enabled: Bool) {
        smartEveningEnabled = enabled
        defaults.set(enabled, forKey: "app11_smart_evening")
    }

    private func loadSmartNotificationPrefs() {
        smartMorningEnabled = defaults.bool(forKey: "app11_smart_morning")
        if defaults.object(forKey: "app11_smart_streak") == nil {
            smartStreakRiskEnabled = true
        } else {
            smartStreakRiskEnabled = defaults.bool(forKey: "app11_smart_streak")
        }
        smartEveningEnabled = defaults.bool(forKey: "app11_smart_evening")
    }

    func dayLog(for dateIso: String) -> DayLog? {
        helper.getDayLog(dateIso: dateIso)
    }

    func exportBackupJson() -> String {
        helper.exportBackupJson()
    }

    func importBackupJson(_ raw: String) -> String? {
        let error = helper.importBackupJson(raw: raw)
        if error == nil {
            refresh()
            statusMessage = t("Backup imported", "Резервная копия импортирована")
        }
        return error
    }

    func nowMillis() -> Int64 { helper.nowMillis() }

    func activeStreak() -> Int32 {
        guard let p = progress else { return 0 }
        let daysSince = GameRules.shared.daysSince(lastIso: p.lastCompletionDate, todayIso: todayStr)
        return GameRules.shared.activeStreak(streak: p.streakDays, daysSinceLast: daysSince)
    }

    func isThemeUnlocked(_ themeId: String) -> Bool {
        let p = progress
        return GameRules.shared.isThemeUnlocked(
            themeId: themeId,
            perfectDays: p?.perfectDays ?? 0,
            challengesDone: p?.challengesDone ?? 0
        )
    }

    func selectTheme(_ themeId: String) {
        if helper.setTheme(themeId: themeId) {
            refresh()
        } else {
            statusMessage = t("Theme is locked", "Тема заблокирована")
        }
    }

    func setModuleEnabled(_ number: Int32, enabled: Bool) {
        helper.setModuleEnabled(number: number, enabled: enabled)
        refresh()
    }

    func branchCount(_ branchId: String) -> Int32 {
        branches.first { $0.branchId == branchId }?.tasksDone ?? 0
    }

    func localizedTaskType(_ typeName: String) -> String {
        switch typeName {
        case "MEDIUM": return t("Medium", "Средний")
        case "HARD": return t("Hard", "Сложный")
        default: return t("Easy", "Лёгкий")
        }
    }

    func localizedBranch(_ branchId: String) -> String {
        switch branchId {
        case "STUDY": return t("Study", "Учёба")
        case "HOBBY": return t("Hobby", "Хобби")
        case "BOOKS": return t("Books", "Книги")
        default: return t("Sport", "Спорт")
        }
    }

    func localizedOutfitType(_ id: String) -> String {
        switch id {
        case "hoodie": return t("Hoodie", "Худи")
        case "tank": return t("Tank top", "Майка")
        case "shirt": return t("Shirt", "Рубашка")
        case "sweater": return t("Sweater", "Свитер")
        case "jacket": return t("Jacket", "Куртка")
        case "suit": return t("Suit", "Костюм")
        case "dress": return t("Dress", "Платье")
        case "sport": return t("Sport", "Спорт")
        default: return t("T-shirt", "Футболка")
        }
    }

    func localizedTitle(_ id: String) -> String {
        switch id {
        case "seeker": return t("Seeker", "Искатель")
        case "master": return t("Master", "Мастер")
        case "legend": return t("Legend", "Легенда")
        default: return t("Novice", "Новичок")
        }
    }
}
