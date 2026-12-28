package com.example.app11.shared.di

import app.cash.sqldelight.db.SqlDriver
import com.example.app11.shared.db.App11Database
import com.example.app11.shared.db.EncryptionConfig
import com.example.app11.shared.db.IosSqlDelightDriverFactory
import com.example.app11.shared.domain.model.AchievementCatalog
import com.example.app11.shared.domain.model.AchievementDef
import com.example.app11.shared.domain.model.Album
import com.example.app11.shared.domain.model.AlbumCard
import com.example.app11.shared.domain.model.Appearance
import com.example.app11.shared.domain.model.Branch
import com.example.app11.shared.domain.model.CardLink
import com.example.app11.shared.domain.model.DailyTask
import com.example.app11.shared.domain.model.DayLog
import com.example.app11.shared.domain.model.GainResult
import com.example.app11.shared.domain.model.Lang
import com.example.app11.shared.domain.model.Mbti
import com.example.app11.shared.domain.model.SevenWhySession
import com.example.app11.shared.domain.model.TaskType
import com.example.app11.shared.domain.model.TreeBranch
import com.example.app11.shared.domain.model.UnfinishedTask
import com.example.app11.shared.domain.model.UserProgress
import com.example.app11.shared.domain.rules.GameRules
import com.example.app11.shared.domain.repository.AchievementRepository
import com.example.app11.shared.domain.repository.AlbumRepository
import com.example.app11.shared.domain.repository.ChallengeRepository
import com.example.app11.shared.domain.repository.DayRepository
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.repository.SevenWhyRepository
import com.example.app11.shared.domain.repository.TaskRepository
import com.example.app11.shared.domain.repository.TreeRepository
import com.example.app11.shared.domain.time.GameClock
import com.example.app11.shared.domain.time.IosGameClock
import com.example.app11.shared.domain.usecase.AbandonChallengeUseCase
import com.example.app11.shared.domain.usecase.AddTaskUseCase
import com.example.app11.shared.domain.usecase.CheckInChallengeUseCase
import com.example.app11.shared.domain.usecase.CompleteSevenWhyUseCase
import com.example.app11.shared.domain.usecase.CompleteTaskUseCase
import com.example.app11.shared.domain.usecase.CreateChallengeUseCase
import com.example.app11.shared.domain.usecase.DeleteTaskUseCase
import com.example.app11.shared.domain.usecase.InitializeGameUseCase
import com.example.app11.shared.domain.usecase.LogDayUseCase
import com.example.app11.shared.domain.usecase.RebirthUseCase
import com.example.app11.shared.domain.usecase.SaveSevenWhyAnswerUseCase
import com.example.app11.shared.domain.usecase.StartSevenWhyUseCase
import com.example.app11.shared.domain.usecase.UpdateTaskUseCase
import com.example.app11.shared.module.IosModuleStateStore
import com.example.app11.shared.module.Module11
import com.example.app11.shared.module.Module7
import com.example.app11.shared.module.ModuleRegistry
import com.example.app11.shared.module.ModuleStateStore
import com.example.app11.shared.storage.FileStorage
import com.example.app11.shared.storage.IosFileStorage
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

/**
 * Точка входа в общий DI-граф (:shared) для SwiftUI-приложения на iOS.
 * Предоставляет безопасный старт Koin, проверку открытия БД и удобные вызовы
 * доменных репозиториев, модульного реестра и use cases.
 */
object IosKoinHelper {

    private var koinInstance: Koin? = null
    private var lastError: String? = null

    fun start(
        encryptionKey: String? = null,
        storageRootPath: String? = null,
        allowUnencryptedFallback: Boolean = false
    ): String? {
        if (koinInstance != null) return lastError
        return try {
            val driverFactory = IosSqlDelightDriverFactory(
                encryptionConfig = EncryptionConfig(
                    key = encryptionKey,
                    allowUnencryptedFallback = allowUnencryptedFallback
                )
            )
            val platformModule = module {
                single { driverFactory }
                single<SqlDriver> { driverFactory.createDriver() }
                single { App11Database(get()) }
                single<GameClock> { IosGameClock() }
                single<ModuleStateStore> { IosModuleStateStore() }
                single<FileStorage> { IosFileStorage(rootPath = storageRootPath) }
            }
            val app = startKoin {
                modules(platformModule, sharedModule())
            }
            koinInstance = app.koin
            val driver = app.koin.get<SqlDriver>()
            driverFactory.verifyOpen(driver)
            app.koin.get<InitializeGameUseCase>()()
            lastError = null
            null
        } catch (t: Throwable) {
            lastError = "${t::class.simpleName ?: "Error"}: ${t.message ?: "database unavailable"}"
            lastError
        }
    }

    fun restart(
        encryptionKey: String? = null,
        storageRootPath: String? = null,
        allowUnencryptedFallback: Boolean = false
    ): String? {
        runCatching { koinInstance?.getOrNull<SqlDriver>()?.close() }
        runCatching { stopKoin() }
        koinInstance = null
        lastError = null
        return start(
            encryptionKey = encryptionKey,
            storageRootPath = storageRootPath,
            allowUnencryptedFallback = allowUnencryptedFallback
        )
    }

    fun isUsingUnencryptedFallback(): Boolean =
        koinInstance?.getOrNull<IosSqlDelightDriverFactory>()?.isUsingUnencryptedFallback ?: true

    fun verifyDatabase(): String? {
        val koin = koinInstance ?: return start()
        return try {
            val factory = koin.get<IosSqlDelightDriverFactory>()
            factory.verifyOpen(koin.get<SqlDriver>())
            lastError = null
            null
        } catch (t: Throwable) {
            lastError = "${t::class.simpleName ?: "Error"}: ${t.message ?: "database unavailable"}"
            lastError
        }
    }

    private fun koin(): Koin = checkNotNull(koinInstance) {
        "IosKoinHelper.start() must be called before accessing Shared dependencies"
    }

    // ---------- Репозитории и сервисы ----------
    val profileRepository: ProfileRepository get() = koin().get()
    val taskRepository: TaskRepository get() = koin().get()
    val dayRepository: DayRepository get() = koin().get()
    val challengeRepository: ChallengeRepository get() = koin().get()
    val achievementRepository: AchievementRepository get() = koin().get()
    val treeRepository: TreeRepository get() = koin().get()
    val albumRepository: AlbumRepository get() = koin().get()
    val sevenWhyRepository: SevenWhyRepository get() = koin().get()
    val moduleRegistry: ModuleRegistry get() = koin().get()
    val gameClock: GameClock get() = koin().get()
    val fileStorage: FileStorage get() = koin().get()

    // ---------- Use cases ----------
    val initializeGameUseCase: InitializeGameUseCase get() = koin().get()
    val logDayUseCase: LogDayUseCase get() = koin().get()
    val completeTaskUseCase: CompleteTaskUseCase get() = koin().get()
    val addTaskUseCase: AddTaskUseCase get() = koin().get()
    val updateTaskUseCase: UpdateTaskUseCase get() = koin().get()
    val deleteTaskUseCase: DeleteTaskUseCase get() = koin().get()
    val createChallengeUseCase: CreateChallengeUseCase get() = koin().get()
    val checkInChallengeUseCase: CheckInChallengeUseCase get() = koin().get()
    val abandonChallengeUseCase: AbandonChallengeUseCase get() = koin().get()
    val rebirthUseCase: RebirthUseCase get() = koin().get()
    val startSevenWhyUseCase: StartSevenWhyUseCase get() = koin().get()
    val saveSevenWhyAnswerUseCase: SaveSevenWhyAnswerUseCase get() = koin().get()
    val completeSevenWhyUseCase: CompleteSevenWhyUseCase get() = koin().get()

    // ---------- Удобные синхронные обёртки для SwiftUI ----------
    fun syncDay(): String {
        val snap = gameClock.sync()
        logDayUseCase(snap.today, snap.trustedWallMs)
        return snap.today.toString()
    }

    fun getProgress(): UserProgress? = profileRepository.getProgress()

    fun getTodayTasks(): List<DailyTask> {
        val today = gameClock.snapshot().today.toString()
        return taskRepository.getVisibleTasks(today)
    }

    fun getAllTasks(): List<DailyTask> = getTodayTasks()

    fun getSevenWhySessions(): List<SevenWhySession> = sevenWhyRepository.list()

    fun completeTask(taskId: Long): GainResult {
        val snap = gameClock.snapshot()
        return completeTaskUseCase(taskId, snap.today, snap.trustedWallMs)
    }

    fun addTask(
        title: String,
        note: String,
        typeName: String,
        branchName: String,
        difficulty: Int,
        minutes: Int
    ) {
        val type = TaskType.entries.firstOrNull { it.name == typeName } ?: TaskType.EASY
        val branch = Branch.entries.firstOrNull { it.name == branchName } ?: Branch.SPORT
        val today = gameClock.snapshot().today
        addTaskUseCase(title, note, type, branch, difficulty, minutes, today)
    }

    fun deleteTask(task: DailyTask) {
        val snap = gameClock.snapshot()
        deleteTaskUseCase(task, snap.today, snap.trustedWallMs)
    }

    fun updateTask(
        task: DailyTask,
        title: String,
        note: String,
        typeName: String,
        branchName: String,
        difficulty: Int,
        minutes: Int
    ) {
        val type = TaskType.entries.firstOrNull { it.name == typeName } ?: TaskType.EASY
        val branch = Branch.entries.firstOrNull { it.name == branchName } ?: Branch.SPORT
        updateTaskUseCase(task, title, note, type, branch, difficulty, minutes)
    }

    // ---------- Архив невыполненных задач ----------
    fun getUnfinishedTasks(): List<UnfinishedTask> =
        koin().get<App11Database>().unfinished_taskQueries.selectAllOrdered().executeAsList().map { row ->
            UnfinishedTask(
                id = row.id,
                title = row.title,
                note = row.note,
                type = TaskType.entries.firstOrNull { it.name == row.type } ?: TaskType.EASY,
                branch = Branch.entries.firstOrNull { it.name == row.branch } ?: Branch.SPORT,
                difficulty = row.difficulty.toInt(),
                minutes = row.minutes.toInt(),
                missedDate = row.missedDate
            )
        }

    fun deleteUnfinishedTask(task: UnfinishedTask) {
        taskRepository.deleteUnfinished(task)
    }

    fun clearUnfinishedTasks() {
        taskRepository.clearUnfinished()
    }

    // ---------- Испытание (30+ дней) ----------
    fun createChallenge(title: String, branchName: String, days: Int): Boolean {
        val branch = Branch.entries.firstOrNull { it.name == branchName } ?: Branch.SPORT
        return createChallengeUseCase(title, branch, days, gameClock.snapshot().today)
    }

    fun abandonChallenge() {
        abandonChallengeUseCase()
    }

    // ---------- Доски / альбомы ----------
    fun getAlbums(): List<Album> =
        koin().get<App11Database>().albumQueries.selectAllOrdered().executeAsList().map { row ->
            Album(id = row.id, title = row.title, createdAt = row.createdAt)
        }

    fun createAlbum(title: String) {
        albumRepository.createAlbum(title)
    }

    fun deleteAlbum(album: Album) {
        albumRepository.deleteAlbum(album)
    }

    fun getAlbumCards(albumId: Long): List<AlbumCard> =
        koin().get<App11Database>().album_cardQueries.selectByAlbum(albumId).executeAsList().map { row ->
            AlbumCard(
                id = row.id,
                albumId = row.albumId,
                text = row.text,
                description = row.description,
                x = row.x.toFloat(),
                y = row.y.toFloat()
            )
        }

    fun addAlbumCard(albumId: Long, text: String, x: Float, y: Float) {
        albumRepository.addCard(albumId, text, x, y)
    }

    fun moveAlbumCard(id: Long, x: Float, y: Float) {
        albumRepository.moveCard(id, x, y)
    }

    fun saveAlbumCard(card: AlbumCard) {
        albumRepository.saveCard(card)
    }

    fun deleteAlbumCard(card: AlbumCard) {
        albumRepository.deleteCard(card)
    }

    fun getCardLinks(albumId: Long): List<CardLink> =
        koin().get<App11Database>().card_linkQueries.selectByAlbum(albumId).executeAsList().map { row ->
            CardLink(
                id = row.id,
                albumId = row.albumId,
                fromId = row.fromId,
                toId = row.toId,
                color = row.color
            )
        }

    fun addCardLink(albumId: Long, fromId: Long, toId: Long) {
        albumRepository.addLink(albumId, fromId, toId)
    }

    fun deleteCardLink(link: CardLink) {
        albumRepository.deleteLink(link)
    }

    fun setCardLinkColor(id: Long, color: Long) {
        albumRepository.setLinkColor(id, color)
    }

    // ---------- Модуль 7: «7 почему» ----------
    fun startSevenWhy(question: String): SevenWhySession? =
        startSevenWhyUseCase(question, gameClock.snapshot().trustedWallMs)

    fun saveSevenWhyAnswer(session: SevenWhySession, index: Int, answer: String): SevenWhySession? =
        saveSevenWhyAnswerUseCase(session, index, answer)

    fun completeSevenWhy(session: SevenWhySession, conclusion: String?): GainResult =
        completeSevenWhyUseCase(session, conclusion, gameClock.snapshot().trustedWallMs)

    fun deleteSevenWhy(id: String) {
        sevenWhyRepository.delete(id)
    }

    // ---------- Дневник для календаря и виджетов ----------
    fun getAllDayLogs(): List<DayLog> =
        koin().get<App11Database>().day_logQueries.selectAll().executeAsList().map { row ->
            DayLog(
                date = row.date,
                total = row.total.toInt(),
                done = row.done.toInt(),
                isClosed = row.isClosed
            )
        }

    fun setTheme(themeId: String): Boolean = profileRepository.setTheme(themeId)

    fun setAppearance(
        gender: String,
        skinColor: Long,
        hairColor: Long,
        hairStyle: Int,
        eyeStyle: Int,
        mouthStyle: Int,
        accessory: Int,
        outfitColor: Long,
        outfitType: String,
        frameShape: String,
        frameStyle: String,
        glowColor: String,
        titleId: String,
        starColor: String,
        nickname: String = GameRules.NICKNAME_DEFAULT
    ) {
        val current = profileRepository.getProgress()
        val level = current?.level ?: 1
        val rebirths = current?.rebirths ?: 0
        val safeTitle = if (GameRules.avatarTitleUnlocked(titleId, level, rebirths)) {
            GameRules.normalizeAvatarTitle(titleId)
        } else {
            GameRules.AVATAR_TITLE_DEFAULT
        }
        profileRepository.setAppearance(
            Appearance(
                gender = if (gender == "female") "female" else "male",
                skinColor = GameRules.normalizeAvatarColor(skinColor, 0xFFF1C27DL),
                hairColor = GameRules.normalizeAvatarColor(hairColor, GameRules.HAIR_COLOR_DEFAULT),
                hairStyle = if (hairStyle in 0..9) hairStyle else 0,
                eyeStyle = if (eyeStyle in 0..4) eyeStyle else 0,
                mouthStyle = if (mouthStyle in 0..3) mouthStyle else 0,
                accessory = if (accessory in 0..7) accessory else 0,
                outfitColor = GameRules.normalizeAvatarColor(outfitColor, GameRules.OUTFIT_COLOR_DEFAULT),
                outfitType = GameRules.normalizeOutfitType(outfitType),
                avatarFrameShape = GameRules.normalizeFrameShape(frameShape),
                avatarFrameStyle = GameRules.normalizeFrameStyle(frameStyle),
                avatarGlowColor = GameRules.normalizeGlowColor(glowColor),
                avatarTitleId = safeTitle,
                avatarStarColor = GameRules.normalizeStarColor(starColor),
                nickname = GameRules.normalizeNickname(nickname)
            )
        )
    }

    fun setMbti(type: String) {
        if (type in Mbti.ALL) profileRepository.setMbti(type)
    }

    fun allMbtiTypes(): List<String> = Mbti.ALL

    fun getBranches(): List<TreeBranch> = Branch.entries.map { branch ->
        treeRepository.getBranch(branch.name) ?: TreeBranch(branch.name, 0)
    }

    fun getAchievementCatalog(): List<AchievementDef> = AchievementCatalog.all

    fun getUnlockedAchievementIds(): List<String> = achievementRepository.getAchievementIds()

    fun getDayLog(dateIso: String): DayLog? = dayRepository.getDayLog(dateIso)

    fun nowMillis(): Long = gameClock.snapshot().trustedWallMs

    fun checkInChallenge(): GainResult {
        val snap = gameClock.snapshot()
        val lang = if (currentLanguageCode() == Lang.RU.code) Lang.RU else Lang.EN
        return checkInChallengeUseCase(snap.today, snap.trustedWallMs, lang)
    }

    fun rebirth(): GainResult {
        val snap = gameClock.snapshot()
        val lang = if (currentLanguageCode() == Lang.RU.code) Lang.RU else Lang.EN
        return rebirthUseCase(snap.trustedWallMs, lang)
    }

    fun currentReminderEnabled(): Boolean =
        moduleRegistry.value(Module11.number, Module11.dailyReminder)

    fun currentReminderHour(): Int =
        moduleRegistry.value(Module11.number, Module11.reminderHour)

    fun currentReminderMinute(): Int =
        moduleRegistry.value(Module11.number, Module11.reminderMinute)

    fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        moduleRegistry.setValue(Module11.number, Module11.dailyReminder, enabled)
        moduleRegistry.setValue(Module11.number, Module11.reminderHour, hour.coerceIn(0, 23))
        moduleRegistry.setValue(Module11.number, Module11.reminderMinute, minute.coerceIn(0, 59))
    }

    /** Экспортирует профиль, задачи, дерево, ачивки и активный челлендж в переносимый JSON. */
    fun exportBackupJson(): String {
        val p = profileRepository.getProgress() ?: UserProgress()
        val today = gameClock.snapshot().today.toString()
        val tasks = taskRepository.getVisibleTasks(today)
        val branches = getBranches()
        val unlockedIds = getUnlockedAchievementIds()
        val activeChallenge = challengeRepository.getActiveChallenge()

        val root = buildJsonObject {
            put("formatVersion", 1)
            put("profile", buildJsonObject {
                put("level", p.level)
                put("currentXp", p.currentXp)
                put("totalXp", p.totalXp)
                put("rebirths", p.rebirths)
                put("maxLevelEver", p.maxLevelEver)
                put("totalDailiesDone", p.totalDailiesDone)
                put("challengesDone", p.challengesDone)
                put("perfectDays", p.perfectDays)
                put("streakDays", p.streakDays)
                put("bestStreak", p.bestStreak)
                put("activeTheme", p.activeTheme)
                put("mbtiType", p.mbtiType)
                put("gender", p.gender)
                put("skinColor", p.skinColor)
                put("hairColor", p.hairColor)
                put("hairStyle", p.hairStyle)
                put("eyeStyle", p.eyeStyle)
                put("mouthStyle", p.mouthStyle)
                put("accessory", p.accessory)
                put("outfitColor", p.outfitColor)
                put("outfitType", p.outfitType)
                put("avatarFrameShape", p.avatarFrameShape)
                put("avatarFrameStyle", p.avatarFrameStyle)
                put("avatarGlowColor", p.avatarGlowColor)
                put("avatarTitleId", p.avatarTitleId)
                put("avatarStarColor", p.avatarStarColor)
                put("nickname", p.nickname)
            })
            put("tasks", buildJsonArray {
                tasks.forEach { t ->
                    add(buildJsonObject {
                        put("title", t.title)
                        put("note", t.note)
                        put("type", t.type.name)
                        put("branch", t.branch.name)
                        put("difficulty", t.difficulty)
                        put("minutes", t.minutes)
                        put("xpBase", t.xpBase)
                        put("startDate", t.startDate)
                        put("isDone", t.isDone)
                    })
                }
            })
            put("tree", buildJsonArray {
                branches.forEach { b ->
                    add(buildJsonObject {
                        put("branchId", b.branchId)
                        put("tasksDone", b.tasksDone)
                    })
                }
            })
            put("achievements", buildJsonArray {
                unlockedIds.forEach { id ->
                    add(buildJsonObject { put("id", id) })
                }
            })
            if (activeChallenge != null) {
                put("activeChallenge", buildJsonObject {
                    put("title", activeChallenge.title)
                    put("branch", activeChallenge.branch.name)
                    put("durationDays", activeChallenge.durationDays)
                    put("daysDone", activeChallenge.daysDone)
                    put("startDate", activeChallenge.startDate)
                    put("rewardXp", activeChallenge.rewardXp)
                    put("isCompleted", activeChallenge.isCompleted)
                })
            }
        }
        return Json { prettyPrint = true }.encodeToString(JsonObject.serializer(), root)
    }

    /** Импортирует переносимый JSON-бэкап (formatVersion == 1). Возвращает null при успехе или текст ошибки. */
    fun importBackupJson(raw: String): String? = try {
        val root = Json.parseToJsonElement(raw).jsonObject
        val version = root["formatVersion"]?.jsonPrimitive?.intOrNull
            ?: return "Missing formatVersion"
        if (version != 1) return "Unsupported backup formatVersion: $version"

        val profileObj = root["profile"]?.jsonObject
        if (profileObj != null) {
            val base = profileRepository.getProgress() ?: UserProgress()
            val updated = base.copy(
                level = profileObj["level"]?.jsonPrimitive?.intOrNull ?: base.level,
                currentXp = profileObj["currentXp"]?.jsonPrimitive?.longOrNull ?: base.currentXp,
                totalXp = profileObj["totalXp"]?.jsonPrimitive?.longOrNull ?: base.totalXp,
                rebirths = profileObj["rebirths"]?.jsonPrimitive?.intOrNull ?: base.rebirths,
                maxLevelEver = profileObj["maxLevelEver"]?.jsonPrimitive?.intOrNull ?: base.maxLevelEver,
                totalDailiesDone = profileObj["totalDailiesDone"]?.jsonPrimitive?.intOrNull ?: base.totalDailiesDone,
                challengesDone = profileObj["challengesDone"]?.jsonPrimitive?.intOrNull ?: base.challengesDone,
                perfectDays = profileObj["perfectDays"]?.jsonPrimitive?.intOrNull ?: base.perfectDays,
                streakDays = profileObj["streakDays"]?.jsonPrimitive?.intOrNull ?: base.streakDays,
                bestStreak = profileObj["bestStreak"]?.jsonPrimitive?.intOrNull ?: base.bestStreak,
                activeTheme = profileObj["activeTheme"]?.jsonPrimitive?.contentOrNull ?: base.activeTheme,
                mbtiType = profileObj["mbtiType"]?.jsonPrimitive?.contentOrNull
                    ?.takeIf { it in Mbti.ALL } ?: base.mbtiType,
                gender = if (profileObj["gender"]?.jsonPrimitive?.contentOrNull == "female") "female" else "male",
                skinColor = GameRules.normalizeAvatarColor(
                    profileObj["skinColor"]?.jsonPrimitive?.longOrNull ?: base.skinColor,
                    base.skinColor
                ),
                hairColor = GameRules.normalizeAvatarColor(
                    profileObj["hairColor"]?.jsonPrimitive?.longOrNull ?: base.hairColor,
                    GameRules.HAIR_COLOR_DEFAULT
                ),
                hairStyle = profileObj["hairStyle"]?.jsonPrimitive?.intOrNull?.takeIf { it in 0..9 } ?: 0,
                eyeStyle = profileObj["eyeStyle"]?.jsonPrimitive?.intOrNull?.takeIf { it in 0..4 } ?: 0,
                mouthStyle = profileObj["mouthStyle"]?.jsonPrimitive?.intOrNull?.takeIf { it in 0..3 } ?: 0,
                accessory = profileObj["accessory"]?.jsonPrimitive?.intOrNull?.takeIf { it in 0..7 } ?: 0,
                outfitColor = GameRules.normalizeAvatarColor(
                    profileObj["outfitColor"]?.jsonPrimitive?.longOrNull ?: base.outfitColor,
                    GameRules.OUTFIT_COLOR_DEFAULT
                ),
                outfitType = GameRules.normalizeOutfitType(
                    profileObj["outfitType"]?.jsonPrimitive?.contentOrNull ?: base.outfitType
                ),
                avatarFrameShape = GameRules.normalizeFrameShape(
                    profileObj["avatarFrameShape"]?.jsonPrimitive?.contentOrNull ?: base.avatarFrameShape
                ),
                avatarFrameStyle = GameRules.normalizeFrameStyle(
                    profileObj["avatarFrameStyle"]?.jsonPrimitive?.contentOrNull ?: base.avatarFrameStyle
                ),
                avatarGlowColor = GameRules.normalizeGlowColor(
                    profileObj["avatarGlowColor"]?.jsonPrimitive?.contentOrNull ?: base.avatarGlowColor
                ),
                avatarTitleId = GameRules.normalizeAvatarTitle(
                    profileObj["avatarTitleId"]?.jsonPrimitive?.contentOrNull ?: base.avatarTitleId
                ),
                avatarStarColor = GameRules.normalizeStarColor(
                    profileObj["avatarStarColor"]?.jsonPrimitive?.contentOrNull ?: base.avatarStarColor
                ),
                nickname = GameRules.normalizeNickname(
                    profileObj["nickname"]?.jsonPrimitive?.contentOrNull ?: base.nickname
                )
            )
            profileRepository.saveProgress(updated)
        }

        root["tree"]?.jsonArray?.forEach { elem ->
            val obj = elem.jsonObject
            val branchId = obj["branchId"]?.jsonPrimitive?.contentOrNull ?: return@forEach
            if (Branch.entries.any { it.name == branchId }) {
                val count = obj["tasksDone"]?.jsonPrimitive?.intOrNull?.coerceAtLeast(0) ?: 0
                treeRepository.saveBranch(TreeBranch(branchId, count))
            }
        }

        root["tasks"]?.jsonArray?.forEach { elem ->
            val obj = elem.jsonObject
            val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (title.isEmpty()) return@forEach
            val typeName = obj["type"]?.jsonPrimitive?.contentOrNull
            val branchName = obj["branch"]?.jsonPrimitive?.contentOrNull
            val type = TaskType.entries.firstOrNull { it.name == typeName } ?: TaskType.EASY
            val branch = Branch.entries.firstOrNull { it.name == branchName } ?: Branch.SPORT
            val startDate = obj["startDate"]?.jsonPrimitive?.contentOrNull
                ?: gameClock.snapshot().today.toString()
            taskRepository.insertTask(
                DailyTask(
                    title = title,
                    note = obj["note"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    type = type,
                    branch = branch,
                    difficulty = obj["difficulty"]?.jsonPrimitive?.intOrNull?.coerceIn(1, 10) ?: 3,
                    minutes = obj["minutes"]?.jsonPrimitive?.intOrNull?.coerceAtLeast(1) ?: 10,
                    xpBase = obj["xpBase"]?.jsonPrimitive?.intOrNull?.coerceAtLeast(0) ?: 10,
                    startDate = startDate,
                    isDone = obj["isDone"]?.jsonPrimitive?.contentOrNull == "true"
                )
            )
        }
        null
    } catch (t: Throwable) {
        "${t::class.simpleName ?: "ImportError"}: ${t.message ?: "invalid backup"}"
    }

    fun currentLanguageCode(): String =
        moduleRegistry.value(Module11.number, Module11.language)

    fun setLanguageCode(code: String) {
        val valid = if (code == Lang.RU.code) Lang.RU.code else Lang.EN.code
        moduleRegistry.setValue(Module11.number, Module11.language, valid)
    }

    fun isModule11Enabled(): Boolean = moduleRegistry.isEnabled(Module11.number)
    fun isModule7Enabled(): Boolean = moduleRegistry.isEnabled(Module7.number)
    fun setModuleEnabled(number: Int, enabled: Boolean) {
        moduleRegistry.setEnabled(number, enabled)
    }
}
