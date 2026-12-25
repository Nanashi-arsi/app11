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
    @Published var usingUnencryptedFallback: Bool = true
    @Published var keychainHasKey: Bool = false
    @Published var allowUnencryptedFallback: Bool = true
    @Published var todayStr: String = ""
    @Published var languageCode: String = "en"
    @Published var progress: UserProgress? = nil
    @Published var todayTasks: [DailyTask] = []
    @Published var unfinishedTasks: [UnfinishedTask] = []
    @Published var activeChallenge: Challenge? = nil
    @Published var albums: [Album] = []
    @Published var boardCards: [AlbumCard] = []
    @Published var boardLinks: [CardLink] = []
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
    @Published var notificationPermission: NotificationPermissionState = .notDetermined
    @Published var statusMessage: String? = nil

    private let helper = IosKoinHelper.shared
    private let defaults = UserDefaults.standard
    private var activeBoardId: Int64? = nil

    var isRussian: Bool { languageCode == "ru" }
    var activeThemeId: String { progress?.activeTheme ?? "DEFAULT" }
    var palette: AppThemePalette { AppThemePalette.forId(activeThemeId) }
    var currentAvatar: AvatarDraft { AvatarDraft.from(progress) }
    var allMbtiTypes: [String] { helper.allMbtiTypes() }

    func t(_ en: String, _ ru: String) -> String {
        isRussian ? ru : en
    }

    init() {
        allowUnencryptedFallback = KeychainHelper.allowUnencryptedFallback
        loadSmartNotificationPrefs()
        bootstrap()
        refreshNotificationPermission()
    }

    func bootstrap() {
        let key = KeychainHelper.getOrCreateKey()
        keychainHasKey = key != nil
        let allowFallback = KeychainHelper.allowUnencryptedFallback
        allowUnencryptedFallback = allowFallback
        let error = helper.start(
            encryptionKey: key,
            storageRootPath: nil,
            allowUnencryptedFallback: allowFallback
        )
        dbError = error
        usingUnencryptedFallback = helper.isUsingUnencryptedFallback()
        if error == nil {
            refresh()
        }
        isReady = true
    }

    func retryDatabase() {
        let key = KeychainHelper.getOrCreateKey()
        keychainHasKey = key != nil
        let allowFallback = KeychainHelper.allowUnencryptedFallback
        allowUnencryptedFallback = allowFallback
        let error = helper.restart(
            encryptionKey: key,
            storageRootPath: nil,
            allowUnencryptedFallback: allowFallback
        )
        dbError = error
        usingUnencryptedFallback = helper.isUsingUnencryptedFallback()
        if error == nil {
            refresh()
        }
    }

    func setAllowUnencryptedFallback(_ allow: Bool) {
        KeychainHelper.allowUnencryptedFallback = allow
        allowUnencryptedFallback = allow
        retryDatabase()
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
        unfinishedTasks = helper.getUnfinishedTasks()
        activeChallenge = helper.challengeRepository.getActiveChallenge()
        albums = helper.getAlbums()
        if let boardId = activeBoardId {
            boardCards = helper.getAlbumCards(albumId: boardId)
            boardLinks = helper.getCardLinks(albumId: boardId)
        }
        branches = helper.getBranches()
        achievements = helper.getAchievementCatalog()
        unlockedAchievementIds = Set(helper.getUnlockedAchievementIds())
        sevenWhySessions = helper.getSevenWhySessions()
        usingUnencryptedFallback = helper.isUsingUnencryptedFallback()
        syncWidgets()
        NotificationScheduler.syncAll(store: self)
    }

    // MARK: - Notifications
    func refreshNotificationPermission() {
        NotificationScheduler.permissionState { [weak self] state in
            self?.notificationPermission = state
        }
    }

    func requestNotificationPermission() {
        NotificationScheduler.requestPermission { [weak self] _ in
            guard let self = self else { return }
            self.refreshNotificationPermission()
            NotificationScheduler.syncAll(store: self)
        }
    }

    func setReminder(enabled: Bool, hour: Int, minute: Int) {
        helper.setReminder(enabled: enabled, hour: Int32(hour), minute: Int32(minute))
        reminderEnabled = helper.currentReminderEnabled()
        reminderHour = Int(helper.currentReminderHour())
        reminderMinute = Int(helper.currentReminderMinute())
        if enabled && notificationPermission == .notDetermined {
            requestNotificationPermission()
        } else {
            NotificationScheduler.syncAll(store: self)
        }
    }

    func setSmartMorning(_ enabled: Bool) {
        smartMorningEnabled = enabled
        defaults.set(enabled, forKey: "app11_smart_morning")
        if enabled && notificationPermission == .notDetermined {
            requestNotificationPermission()
        } else {
            NotificationScheduler.syncAll(store: self)
        }
    }

    func setSmartStreakRisk(_ enabled: Bool) {
        smartStreakRiskEnabled = enabled
        defaults.set(enabled, forKey: "app11_smart_streak")
        if enabled && notificationPermission == .notDetermined {
            requestNotificationPermission()
        } else {
            NotificationScheduler.syncAll(store: self)
        }
    }

    func setSmartEvening(_ enabled: Bool) {
        smartEveningEnabled = enabled
        defaults.set(enabled, forKey: "app11_smart_evening")
        if enabled && notificationPermission == .notDetermined {
            requestNotificationPermission()
        } else {
            NotificationScheduler.syncAll(store: self)
        }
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

    // MARK: - Tasks & Daily Vault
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

    func updateTask(
        _ task: DailyTask,
        title: String,
        note: String,
        typeName: String,
        branchName: String,
        difficulty: Int32,
        minutes: Int32
    ) {
        let trimmed = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }
        helper.updateTask(
            task: task,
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

    func restoreUnfinished(_ u: UnfinishedTask) {
        helper.addTask(
            title: u.title,
            note: u.note,
            typeName: u.type.name,
            branchName: u.branch.name,
            difficulty: u.difficulty,
            minutes: u.minutes
        )
        helper.deleteUnfinishedTask(task: u)
        refresh()
    }

    func deleteUnfinished(_ u: UnfinishedTask) {
        helper.deleteUnfinishedTask(task: u)
        refresh()
    }

    func clearUnfinished() {
        helper.clearUnfinishedTasks()
        refresh()
    }

    // MARK: - Challenge
    func createChallenge(title: String, branchName: String, days: Int32) -> Bool {
        let trimmed = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return false }
        let ok = helper.createChallenge(title: trimmed, branchName: branchName, days: days)
        if ok { refresh() }
        return ok
    }

    func abandonChallenge() {
        helper.abandonChallenge()
        refresh()
    }

    func checkInChallenge() {
        let res = helper.checkInChallenge()
        if res.xp > 0 {
            statusMessage = t("+\(res.xp) XP", "+\(res.xp) опыта")
        }
        refresh()
    }

    // MARK: - Boards / Albums
    func createAlbum(title: String) {
        let trimmed = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }
        helper.createAlbum(title: trimmed)
        refresh()
    }

    func deleteAlbum(_ album: Album) {
        if activeBoardId == album.id {
            activeBoardId = nil
            boardCards = []
            boardLinks = []
        }
        helper.deleteAlbum(album: album)
        refresh()
    }

    func loadBoard(albumId: Int64) {
        activeBoardId = albumId
        boardCards = helper.getAlbumCards(albumId: albumId)
        boardLinks = helper.getCardLinks(albumId: albumId)
    }

    func addAlbumCard(albumId: Int64, text: String, x: Float, y: Float) {
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }
        helper.addAlbumCard(albumId: albumId, text: trimmed, x: x, y: y)
        loadBoard(albumId: albumId)
    }

    func moveAlbumCard(albumId: Int64, id: Int64, x: Float, y: Float) {
        helper.moveAlbumCard(id: id, x: x, y: y)
        loadBoard(albumId: albumId)
    }

    func saveAlbumCard(_ card: AlbumCard, text: String, description: String) {
        let updated = AlbumCard(
            id: card.id,
            albumId: card.albumId,
            text: text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? card.text : text.trimmingCharacters(in: .whitespacesAndNewlines),
            description: description.trimmingCharacters(in: .whitespacesAndNewlines),
            x: card.x,
            y: card.y
        )
        helper.saveAlbumCard(card: updated)
        loadBoard(albumId: card.albumId)
    }

    func deleteAlbumCard(_ card: AlbumCard) {
        helper.deleteAlbumCard(card: card)
        loadBoard(albumId: card.albumId)
    }

    func addCardLink(albumId: Int64, fromId: Int64, toId: Int64) {
        helper.addCardLink(albumId: albumId, fromId: fromId, toId: toId)
        loadBoard(albumId: albumId)
    }

    func deleteCardLink(_ link: CardLink) {
        helper.deleteCardLink(link: link)
        loadBoard(albumId: link.albumId)
    }

    func setCardLinkColor(albumId: Int64, id: Int64, color: Int64) {
        helper.setCardLinkColor(id: id, color: color)
        loadBoard(albumId: albumId)
    }

    // MARK: - Module 7: 7 Whys
    func startSevenWhy(question: String) -> SevenWhySession? {
        let session = helper.startSevenWhy(question: question)
        if session != nil { refresh() }
        return session
    }

    func saveSevenWhyAnswer(session: SevenWhySession, index: Int, answer: String) -> SevenWhySession? {
        let updated = helper.saveSevenWhyAnswer(session: session, index: Int32(index), answer: answer)
        if updated != nil {
            sevenWhySessions = helper.getSevenWhySessions()
        }
        return updated
    }

    func completeSevenWhy(session: SevenWhySession, conclusion: String) {
        let trimmed = conclusion.trimmingCharacters(in: .whitespacesAndNewlines)
        let res = helper.completeSevenWhy(session: session, conclusion: trimmed.isEmpty ? nil : trimmed)
        if res.xp > 0 {
            statusMessage = t("+\(res.xp) XP", "+\(res.xp) опыта")
        }
        refresh()
    }

    func deleteSevenWhy(_ id: String) {
        helper.deleteSevenWhy(id: id)
        refresh()
    }

    // MARK: - Character, Tree, Language, Theme, Data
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
        syncWidgets()
        NotificationScheduler.syncAll(store: self)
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

    // MARK: - WidgetKit Snapshot Sync
    func syncWidgets() {
        let cal = Calendar.current
        let now = Date()
        let year = cal.component(.year, from: now)
        let month = cal.component(.month, from: now)
        let todayDay = cal.component(.day, from: now)
        let range = cal.range(of: .day, in: .month, for: now) ?? 1..<31
        var firstComps = DateComponents()
        firstComps.year = year
        firstComps.month = month
        firstComps.day = 1
        let weekday = cal.date(from: firstComps).map { cal.component(.weekday, from: $0) } ?? 2
        let offset = (weekday + 5) % 7

        let logsByDate = Dictionary(uniqueKeysWithValues: helper.getAllDayLogs().map { ($0.date, $0) })
        let monthDays: [WidgetDayEntry] = range.map { d in
            let iso = String(format: "%04d-%02d-%02d", year, month, d)
            let log = logsByDate[iso]
            let status = GameRules.shared.dayStatus(
                total: log?.total ?? 0,
                done: log?.done ?? 0,
                isToday: d == todayDay
            )
            return WidgetDayEntry(day: d, status: status.name, isToday: d == todayDay)
        }

        let total = todayTasks.count
        let done = todayTasks.filter { $0.isDone }.count
        let remaining = todayTasks.filter { !$0.isDone }
        let allDone = total > 0 && remaining.isEmpty
        let randomTitle = remaining.randomElement()?.title

        let snapshot = WidgetSnapshot(
            updatedAt: now.timeIntervalSince1970,
            languageCode: languageCode,
            themeId: activeThemeId,
            module11Enabled: module11Enabled,
            totalTasks: total,
            doneTasks: done,
            randomTaskTitle: randomTitle,
            streakDays: Int(activeStreak()),
            allDone: allDone,
            year: year,
            month: month,
            todayDay: todayDay,
            firstWeekdayOffset: offset,
            monthDays: monthDays
        )
        WidgetSnapshotStore.save(snapshot)
    }

    // MARK: - Localization Helpers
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
