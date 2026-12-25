import Foundation
import Shared

@MainActor
final class App11Store: ObservableObject {
    @Published var isReady: Bool = false
    @Published var dbError: String? = nil
    @Published var todayStr: String = ""
    @Published var languageCode: String = "en"
    @Published var progress: UserProgress? = nil
    @Published var todayTasks: [DailyTask] = []
    @Published var activeChallenge: Challenge? = nil
    @Published var sevenWhySessions: [SevenWhySession] = []
    @Published var module11Enabled: Bool = true
    @Published var module7Enabled: Bool = true
    @Published var statusMessage: String? = nil

    private let helper = IosKoinHelper.shared

    var isRussian: Bool { languageCode == "ru" }
    var activeThemeId: String { progress?.activeTheme ?? "DEFAULT" }
    var palette: AppThemePalette { AppThemePalette.forId(activeThemeId) }

    func t(_ en: String, _ ru: String) -> String {
        isRussian ? ru : en
    }

    init() {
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
        progress = helper.getProgress()
        todayTasks = helper.getTodayTasks()
        activeChallenge = helper.challengeRepository.getActiveChallenge()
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

    func setLanguage(_ code: String) {
        helper.setLanguageCode(code: code)
        languageCode = helper.currentLanguageCode()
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

    func localizedTaskType(_ type: TaskType) -> String {
        switch type.name {
        case "MEDIUM": return t("Medium", "Средний")
        case "HARD": return t("Hard", "Сложный")
        default: return t("Easy", "Лёгкий")
        }
    }

    func localizedBranch(_ branch: Branch) -> String {
        switch branch.name {
        case "STUDY": return t("Study", "Учёба")
        case "HOBBY": return t("Hobby", "Хобби")
        case "BOOKS": return t("Books", "Книги")
        default: return t("Sport", "Спорт")
        }
    }
}
