package com.example.app11.shared.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.app11.shared.db.App11Database
import com.example.app11.shared.db.createApp11Database
import com.example.app11.shared.domain.gamification.GamificationEngine
import com.example.app11.shared.domain.model.Album
import com.example.app11.shared.domain.model.Appearance
import com.example.app11.shared.domain.model.Achievement
import com.example.app11.shared.domain.model.Branch
import com.example.app11.shared.domain.model.Challenge
import com.example.app11.shared.domain.model.DailyTask
import com.example.app11.shared.domain.model.DayLog
import com.example.app11.shared.domain.model.Lang
import com.example.app11.shared.domain.model.SevenWhySession
import com.example.app11.shared.domain.model.TaskType
import com.example.app11.shared.domain.model.TreeBranch
import com.example.app11.shared.domain.model.UnfinishedTask
import com.example.app11.shared.domain.model.UserProgress
import com.example.app11.shared.domain.repository.GameTransaction
import com.example.app11.shared.domain.rules.GameRules
import com.example.app11.shared.domain.usecase.AddTaskUseCase
import com.example.app11.shared.domain.usecase.CheckInChallengeUseCase
import com.example.app11.shared.domain.usecase.CompleteTaskUseCase
import com.example.app11.shared.domain.usecase.CreateChallengeUseCase
import com.example.app11.shared.domain.usecase.InitializeGameUseCase
import com.example.app11.shared.domain.usecase.LogDayUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Проверка SQLDelight-репозиториев на настоящей SQLite (JDBC in-memory, только JVM-host-тесты).
 * Схема создаётся из App11Database.Schema — та же, что пойдёт на Android/iOS.
 */
class SqlDelightRepositoriesTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: App11Database
    private lateinit var tx: GameTransaction
    private lateinit var profile: SqlDelightProfileRepository
    private lateinit var tasks: SqlDelightTaskRepository
    private lateinit var days: SqlDelightDayRepository
    private lateinit var achievements: SqlDelightAchievementRepository
    private lateinit var challenges: SqlDelightChallengeRepository
    private lateinit var tree: SqlDelightTreeRepository
    private lateinit var albums: SqlDelightAlbumRepository
    private lateinit var engine: GamificationEngine

    @BeforeTest
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        App11Database.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON", 0)
        db = createApp11Database(driver)
        tx = SqlDelightGameTransaction(db)
        profile = SqlDelightProfileRepository(db)
        tasks = SqlDelightTaskRepository(db)
        days = SqlDelightDayRepository(db)
        achievements = SqlDelightAchievementRepository(db)
        challenges = SqlDelightChallengeRepository(db)
        tree = SqlDelightTreeRepository(db)
        albums = SqlDelightAlbumRepository(db)
        engine = GamificationEngine(profile = profile, achievements = achievements, tree = tree, tasks = tasks)
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    @Test
    fun initializeGameCreatesProfileAndFourBranches() = runTest {
        InitializeGameUseCase(profile, tree, tx)()

        val p = profile.getProgress()
        assertNotNull(p)
        assertEquals(1, p.id)
        assertEquals(1, p.level)
        assertEquals(0, p.totalXp)
        assertEquals(
            Branch.entries.map { it.name }.sorted(),
            tree.observeBranches().first().map { it.branchId }.sorted()
        )
        assertEquals(0, tree.totalBranchTasks())

        // Повторный запуск ничего не ломает и не дублирует строки
        InitializeGameUseCase(profile, tree, tx)()
        assertEquals(Branch.entries.size, tree.observeBranches().first().size)
    }

    @Test
    fun profileRepositoryRoundTrip() = runTest {
        profile.saveProgress(
            UserProgress(
                level = 7, currentXp = 120, totalXp = 5120, rebirths = 2, maxLevelEver = 10,
                totalDailiesDone = 40, challengesDone = 1, lastResetDate = "2026-12-17",
                lastCompletionDate = "2026-12-17", lastPerfectDate = "2026-12-16",
                perfectDays = 3, streakDays = 4, bestStreak = 9,
                activeTheme = "MATRIX", mbtiType = "ENFP", buffExpiryTime = 5_000L,
                errorPending = true, avatarChosen = false, gender = "female",
                skinColor = 0xFFF1C27D, hairColor = 0xFF000000, hairStyle = 2, eyeStyle = 3,
                mouthStyle = 4, accessory = 5, outfitColor = 0xFF112233
            )
        )

        val loaded = profile.getProgress()!!
        assertEquals(7, loaded.level)
        assertEquals(5120, loaded.totalXp)
        assertEquals("ENFP", loaded.mbtiType)
        assertEquals(3, loaded.perfectDays)
        assertTrue(loaded.errorPending)
        assertFalse(loaded.avatarChosen)
        assertEquals(0xFF112233, loaded.outfitColor)
        assertEquals(loaded, profile.observeProgress().first())

        // Внешность: сохраняется и помечается как выбранная; остальные поля не теряются
        profile.setAppearance(
            Appearance(
                gender = "female", hairStyle = 4, accessory = 2, outfitColor = 0xFF445566,
                avatarFrameShape = "hexagon", avatarFrameStyle = "double",
                avatarGlowColor = "amber", avatarTitleId = "novice"
            )
        )
        val afterAppearance = profile.getProgress()!!
        assertTrue(afterAppearance.avatarChosen)
        assertEquals(4, afterAppearance.hairStyle)
        assertEquals(2, afterAppearance.accessory)
        assertEquals(0xFF445566, afterAppearance.outfitColor)
        assertEquals(5120, afterAppearance.totalXp)
        assertEquals("hexagon", afterAppearance.avatarFrameShape)
        assertEquals("double", afterAppearance.avatarFrameStyle)
        assertEquals("amber", afterAppearance.avatarGlowColor)
        assertEquals("novice", afterAppearance.avatarTitleId)

        // Неизвестные id рамки и свечения заменяются дефолтами при сохранении
        profile.setAppearance(Appearance(avatarFrameShape = "star", avatarGlowColor = "neon"))
        val fallback = profile.getProgress()!!
        assertEquals("circle", fallback.avatarFrameShape)
        assertEquals("primary", fallback.avatarGlowColor)

        // Закрытый титул (legend при level 7 / rebirths 2) не сохраняется
        profile.setAppearance(Appearance(avatarTitleId = "legend"))
        assertEquals("novice", profile.getProgress()!!.avatarTitleId)

        // MBTI: меняется только из списка
        profile.setMbti("INVALID")
        assertEquals("ENFP", profile.getProgress()!!.mbtiType)
        profile.setMbti("ISTP")
        assertEquals("ISTP", profile.getProgress()!!.mbtiType)

        // «Системная ошибка»: закрыли диалог — флаг сброшен
        profile.dismissError()
        assertFalse(profile.getProgress()!!.errorPending)

        // Истёкший бафф сгорает, активный остаётся
        profile.clearExpiredBuff(now = 4_000L)
        assertEquals(5_000L, profile.getProgress()!!.buffExpiryTime)
        profile.clearExpiredBuff(now = 5_000L)
        assertEquals(0L, profile.getProgress()!!.buffExpiryTime)
    }

    @Test
    fun avatarStarColorRoundTripAndFallback() = runTest {
        profile.saveProgress(UserProgress(avatarStarColor = "gold"))
        assertEquals("gold", profile.getProgress()!!.avatarStarColor)

        profile.setAvatarStarColor("cyan")
        assertEquals("cyan", profile.getProgress()!!.avatarStarColor)

        // Неизвестный id заменяется дефолтным при сохранении
        profile.setAvatarStarColor("neon")
        assertEquals("white", profile.getProgress()!!.avatarStarColor)

        // Внешность приходит со своим цветом звезды и сохраняется
        profile.setAppearance(Appearance(avatarStarColor = "purple"))
        assertEquals("purple", profile.getProgress()!!.avatarStarColor)

        // Обычная запись строки (upsert) тоже не теряет поле
        profile.saveProgress(profile.getProgress()!!.copy(avatarStarColor = "red"))
        assertEquals("red", profile.getProgress()!!.avatarStarColor)
        assertEquals(profile.getProgress(), profile.observeProgress().first())
    }

    @Test
    fun themeUnlockRulesInProfileRepository() {
        profile.saveProgress(UserProgress(perfectDays = 0))
        assertFalse(profile.setTheme(GameRules.THEME_MATRIX))
        assertTrue(profile.setTheme(GameRules.THEME_DEFAULT))
        assertEquals(GameRules.THEME_DEFAULT, profile.getProgress()!!.activeTheme)

        profile.saveProgress(profile.getProgress()!!.copy(perfectDays = 1))
        assertTrue(profile.setTheme(GameRules.THEME_MATRIX))
        assertFalse(profile.setTheme(GameRules.THEME_AMBER))
        assertEquals(GameRules.THEME_MATRIX, profile.getProgress()!!.activeTheme)

        profile.saveProgress(profile.getProgress()!!.copy(perfectDays = 3))
        assertTrue(profile.setTheme(GameRules.THEME_AMBER))
        assertEquals(GameRules.THEME_AMBER, profile.getProgress()!!.activeTheme)
    }

    @Test
    fun taskRepositoryCrudAndArchive() = runTest {
        val firstId = tasks.insertTask(
            DailyTask(
                title = "Бег", note = "30 минут", type = TaskType.MEDIUM, branch = Branch.SPORT,
                difficulty = 5, minutes = 30, xpBase = 42, startDate = "2026-12-17"
            )
        )
        tasks.insertTask(
            DailyTask(
                title = "Чтение", type = TaskType.EASY, branch = Branch.BOOKS,
                difficulty = 2, minutes = 15, xpBase = 10, startDate = "2026-12-18"
            )
        )
        assertTrue(firstId > 0)
        assertEquals(2, tasks.countTasks())
        assertEquals(1, tasks.countTasksStartedBy("2026-12-17"))
        assertEquals(2, tasks.countTasksStartedBy("2026-12-18"))
        assertEquals(2, tasks.getVisibleTasks("2026-12-18").size)
        assertEquals("Бег", tasks.getTask(firstId)!!.title)
        assertEquals(Branch.SPORT, tasks.getTask(firstId)!!.branch)
        assertNull(tasks.getTask(9_999L))

        // Отметили выполненным, потом сбросили новый день
        val done = tasks.getTask(firstId)!!.copy(isDone = true)
        tasks.updateTask(done)
        assertTrue(tasks.getTask(firstId)!!.isDone)
        tasks.resetAllDone()
        assertFalse(tasks.getTask(firstId)!!.isDone)

        // Наблюдаемый Flow видит актуальные данные
        assertEquals(listOf("Бег", "Чтение"), tasks.observeTasks().first().map { it.title })

        tasks.deleteTask(tasks.getTask(firstId)!!)
        assertEquals(1, tasks.countTasks())
        assertNull(tasks.getTask(firstId))

        // Архив «Невыполненные»
        tasks.insertUnfinished(
            UnfinishedTask(
                title = "Старая задача", note = "note", type = TaskType.HARD, branch = Branch.STUDY,
                difficulty = 8, minutes = 60, missedDate = "2026-12-15"
            )
        )
        val newerId = tasks.insertUnfinished(
            UnfinishedTask(
                title = "Новее", type = TaskType.EASY, branch = Branch.HOBBY,
                difficulty = 1, minutes = 5, missedDate = "2026-12-16"
            )
        )
        val archive = tasks.observeUnfinished().first()
        assertEquals(listOf("Новее", "Старая задача"), archive.map { it.title })   // missedDate DESC
        tasks.deleteUnfinished(archive.first { it.id == newerId })
        assertEquals(1, tasks.observeUnfinished().first().size)
        tasks.clearUnfinished()
        assertTrue(tasks.observeUnfinished().first().isEmpty())
    }

    @Test
    fun dayAchievementTreeAndChallengeRepositories() = runTest {
        // day_log: upsert по дате
        days.saveDayLog(DayLog("2026-12-17", total = 3, done = 1))
        days.saveDayLog(DayLog("2026-12-17", total = 3, done = 3))
        days.saveDayLog(DayLog("2026-12-18", total = 2, done = 0))
        assertEquals(2, days.countDayLogs())
        assertEquals(DayLog("2026-12-17", 3, 3), days.getDayLog("2026-12-17"))
        assertNull(days.getDayLog("2026-12-16"))
        assertEquals(2, days.observeDayLogs().first().size)

        // achievement: повторная вставка игнорируется
        achievements.insertAchievement(Achievement("FIRST_DAILY", 1000L))
        achievements.insertAchievement(Achievement("FIRST_DAILY", 2000L))
        achievements.insertAchievement(Achievement("LVL_5", 3000L))
        assertEquals(2, achievements.countAchievements())
        assertEquals(setOf("FIRST_DAILY", "LVL_5"), achievements.getAchievementIds().toSet())
        assertEquals(1000L, achievements.observeAchievements().first().first { it.id == "FIRST_DAILY" }.unlockedAt)

        // tree_branch: upsert, insertIfAbsent, сумма
        tree.insertBranchIfAbsent(TreeBranch("SPORT", 2))
        tree.insertBranchIfAbsent(TreeBranch("SPORT", 100))   // уже есть — не меняется
        assertEquals(2, tree.getBranch("SPORT")!!.tasksDone)
        tree.saveBranch(TreeBranch("SPORT", 5))
        tree.saveBranch(TreeBranch("STUDY", 7))
        assertEquals(5, tree.getBranch("SPORT")!!.tasksDone)
        assertEquals(12, tree.totalBranchTasks())
        assertEquals(2, tree.observeBranches().first().size)

        // challenge: активный, отметка, завершение, удаление
        val id = challenges.insertChallenge(
            Challenge(
                title = "30 дней спорта", branch = Branch.SPORT, durationDays = 30,
                startDate = "2026-12-01", rewardXp = 600
            )
        )
        assertEquals(1, challenges.countChallenges())
        val active = challenges.getActiveChallenge()!!
        assertEquals(id, active.id)
        assertEquals(Branch.SPORT, active.branch)
        assertEquals(active, challenges.observeChallenge().first())
        assertNull(challenges.lastChallengeCheckDate())

        challenges.updateChallenge(active.copy(daysDone = 1, lastCheckDate = "2026-12-01"))
        assertEquals("2026-12-01", challenges.lastChallengeCheckDate())

        // Завершённый челлендж не считается активным, но его дата отметки остаётся
        challenges.updateChallenge(active.copy(daysDone = 30, lastCheckDate = "2026-12-30", isCompleted = true))
        assertNull(challenges.getActiveChallenge())
        assertNull(challenges.observeChallenge().first())
        assertEquals("2026-12-30", challenges.lastChallengeCheckDate())
        assertEquals(1, challenges.countChallenges())

        challenges.deleteChallenge(active)
        assertEquals(0, challenges.countChallenges())
    }

    @Test
    fun albumRepositoryCrudLinksAndCascade() = runTest {
        albums.createAlbum("  Мои идеи  ")
        var list = albums.observeAlbums().first()
        assertEquals(listOf("Мои идеи"), list.map { it.title })
        val album = list.first()

        // blank-название заменяется на NEW_ALBUM
        albums.createAlbum("   ")
        list = albums.observeAlbums().first()
        assertEquals(2, list.size)
        assertTrue(list.any { it.title == "NEW_ALBUM" })

        albums.addCard(album.id, "  Карточка 1  ", 10f, 20f)
        albums.addCard(album.id, "   ", 30f, 40f)
        val cards = albums.observeCards(album.id).first()
        assertEquals(2, cards.size)
        assertEquals(listOf("Карточка 1", "idea"), cards.map { it.text })
        val (a, b) = cards

        albums.moveCard(a.id, 11f, 22f)
        albums.saveCard(albums.observeCards(album.id).first().first { it.id == a.id }.copy(description = "подробно"))
        val moved = albums.observeCards(album.id).first().first { it.id == a.id }
        assertEquals(11f, moved.x)
        assertEquals(22f, moved.y)
        assertEquals("подробно", moved.description)

        // Связи: сама с собой и дубликаты не создаются, в т.ч. в обратную сторону
        albums.addLink(album.id, a.id, a.id)
        albums.addLink(album.id, a.id, b.id)
        albums.addLink(album.id, a.id, b.id)
        albums.addLink(album.id, b.id, a.id)
        val link = albums.observeLinks(album.id).first().single()
        assertEquals(a.id, link.fromId)
        assertEquals(b.id, link.toId)
        assertEquals(0xFF888888, link.color)

        albums.setLinkColor(link.id, 0xFFFF0000)
        assertEquals(0xFFFF0000, albums.observeLinks(album.id).first().single().color)

        albums.deleteLink(link)
        assertTrue(albums.observeLinks(album.id).first().isEmpty())
        albums.addLink(album.id, a.id, b.id)

        // Удалили карточку — связи с ней ушли каскадом
        albums.deleteCard(b)
        assertEquals(1, albums.observeCards(album.id).first().size)
        assertTrue(albums.observeLinks(album.id).first().isEmpty())

        // Удалили альбом — его карточки ушли каскадом
        albums.deleteAlbum(album)
        assertTrue(albums.observeCards(album.id).first().isEmpty())
        assertEquals(listOf("NEW_ALBUM"), albums.observeAlbums().first().map { it.title })

        // Удаление несуществующего альбома/карточки не падает
        albums.deleteAlbum(Album(id = 999, title = "x", createdAt = 0))
    }

    @Test
    fun gameTransactionCommitsAndRollsBack() {
        profile.saveProgress(UserProgress(totalXp = 10))

        tx.run {
            profile.saveProgress(UserProgress(totalXp = 50))
            tree.saveBranch(TreeBranch("SPORT", 3))
        }
        assertEquals(50, profile.getProgress()!!.totalXp)
        assertEquals(3, tree.getBranch("SPORT")!!.tasksDone)

        // Исключение внутри блока откатывает всё, включая вложенные операции репозиториев
        assertFailsWith<IllegalStateException> {
            tx.run {
                profile.saveProgress(UserProgress(totalXp = 999))
                tasks.insertTask(
                    DailyTask(
                        title = "Откатится", type = TaskType.EASY, branch = Branch.STUDY,
                        difficulty = 1, minutes = 5, xpBase = 1, startDate = "2026-12-17"
                    )
                )
                throw IllegalStateException("boom")
            }
        }
        assertEquals(50, profile.getProgress()!!.totalXp)
        assertEquals(0, tasks.countTasks())
    }

    @Test
    fun completeTaskUseCaseWorksOverSqlDelight() {
        InitializeGameUseCase(profile, tree, tx)()
        val today = LocalDate(2026, 12, 17)
        AddTaskUseCase(profile, tasks)(
            title = "Пробежка", note = "", type = TaskType.MEDIUM, branch = Branch.SPORT,
            difficulty = 5, minutes = 30, today = today.minusDays(1)
        )
        val task = tasks.getVisibleTasks(today.toString()).single()
        val before = profile.getProgress()!!

        val gain = CompleteTaskUseCase(profile, tasks, days, engine, tx)(
            taskId = task.id, today = today, now = 1_000_000L
        )

        assertEquals(1, gain.streak)
        assertTrue(gain.xp > 0)
        val after = profile.getProgress()!!
        assertEquals(before.totalXp + gain.xp, after.totalXp)
        assertEquals(1, after.totalDailiesDone)
        assertEquals(today.toString(), after.lastCompletionDate)
        assertEquals("PERFECT_1" in achievements.getAchievementIds(), gain.perfectDay)
        assertEquals(1, tree.getBranch(Branch.SPORT.name)!!.tasksDone)
        assertTrue(tasks.getTask(task.id)!!.isDone)
        assertEquals(DayLog(today.toString(), total = 1, done = 1), days.getDayLog(today.toString()))

        // Повторное нажатие ничего не начисляет
        val again = CompleteTaskUseCase(profile, tasks, days, engine, tx)(
            taskId = task.id, today = today, now = 1_000_001L
        )
        assertEquals(0, again.xp)
        assertEquals(after.totalXp, profile.getProgress()!!.totalXp)
    }

    @Test
    fun logDayUseCaseWorksOverSqlDelight() = runTest {
        InitializeGameUseCase(profile, tree, tx)()
        // Первый запуск: просто запоминает дату
        val day1 = LocalDate(2026, 12, 16)
        LogDayUseCase(profile, tasks, days, challenges, engine, tx)(day1, now = 1000L)
        assertEquals("2026-12-16", profile.getProgress()!!.lastResetDate)

        // Дейлик появляется 17-го, но вчера (16-го) его ещё не видно
        AddTaskUseCase(profile, tasks)(
            title = "Учёба", note = "", type = TaskType.EASY, branch = Branch.STUDY,
            difficulty = 2, minutes = 15, today = day1
        )
        assertTrue(tasks.getVisibleTasks(day1.toString()).isEmpty())
        assertEquals("2026-12-17", tasks.getVisibleTasks("2026-12-17").single().startDate)

        // Следующий день (18-е): дейлик от 17-го не выполнен → архив, красный день, системная ошибка
        val day3 = LocalDate(2026, 12, 18)
        LogDayUseCase(profile, tasks, days, challenges, engine, tx)(day3, now = 2000L)

        val p = profile.getProgress()!!
        assertEquals("2026-12-18", p.lastResetDate)
        assertTrue(p.errorPending)
        assertEquals(DayLog("2026-12-17", total = 1, done = 0), days.getDayLog("2026-12-17"))
        val archive = tasks.observeUnfinished().first().single()
        assertEquals("Учёба", archive.title)
        assertEquals("2026-12-17", archive.missedDate)
        assertEquals(0, tree.getBranch(Branch.STUDY.name)!!.tasksDone)

        // Отметка челленджа вчера не даёт ошибки: проверим на чистом профиле
        profile.saveProgress(
            UserProgress(lastResetDate = "2026-12-17", lastCompletionDate = "2026-12-17")
        )
        LogDayUseCase(profile, tasks, days, challenges, engine, tx)(day3, now = 3000L)
        assertFalse(profile.getProgress()!!.errorPending)
    }

    @Test
    fun challengeUseCasesWorkOverSqlDelight() {
        InitializeGameUseCase(profile, tree, tx)()
        val start = LocalDate(2026, 12, 1)
        val create = CreateChallengeUseCase(challenges, tx)
        val checkIn = CheckInChallengeUseCase(profile, challenges, engine, tx)

        assertFalse(create("Мало дней", Branch.SPORT, days = 5, today = start))   // меньше минимума
        assertTrue(create("  Спорт 30  ", Branch.SPORT, days = 30, today = start))
        assertFalse(create("Второй", Branch.STUDY, days = 30, today = start))     // активный уже есть

        val active = challenges.getActiveChallenge()!!
        assertEquals("Спорт 30", active.title)
        assertEquals(GameRules.challengeReward(30), active.rewardXp)

        // Отметка дня: +1 день, ветвь +1, текст-подсказка
        val gain = checkIn(start, now = 1000L, lang = Lang.RU)
        assertEquals("день 1 из 30", gain.note!!.substringAfter(": "))
        assertEquals(1, challenges.getActiveChallenge()!!.daysDone)
        assertEquals("2026-12-01", challenges.getActiveChallenge()!!.lastCheckDate)
        assertEquals(1, tree.getBranch(Branch.SPORT.name)!!.tasksDone)

        // Повторно в тот же день — нельзя
        val repeat = checkIn(start, now = 2000L, lang = Lang.EN)
        assertEquals(0, repeat.xp)
        assertEquals(1, challenges.getActiveChallenge()!!.daysDone)
        assertEquals(1, tree.getBranch(Branch.SPORT.name)!!.tasksDone)

        // Отметки до старта и после — по одной в день; на 30-й день челлендж завершается
        val beforeStart = LocalDate(2026, 11, 30)
        assertEquals("Challenge has not started yet", checkIn(beforeStart, now = 3000L).note)
        for (day in 2..30) {
            val d = LocalDate(2026, 12, day)
            checkIn(d, now = 10_000L + day)
        }
        val done = challenges.getActiveChallenge()
        assertNull(done)                                           // завершён → не активен
        val p = profile.getProgress()!!
        assertEquals(1, p.challengesDone)
        assertTrue(p.totalXp >= GameRules.challengeReward(30))
        assertEquals(30, tree.getBranch(Branch.SPORT.name)!!.tasksDone)
        assertEquals("2026-12-30", challenges.lastChallengeCheckDate())
    }

    @Test
    fun sevenWhySessionsRoundTripOverSqlDelight() {
        val sevenWhy = SqlDelightSevenWhyRepository(db)
        val answers = listOf(
            "не выспался", "кавычки \"и\" перенос\nстроки",
            "ответ 3", "ответ 4", "ответ 5", "ответ 6", "ответ 7"
        )
        val session = SevenWhySession(
            id = "sw-1",
            question = "Почему опаздываю?",
            answers = answers,
            conclusion = "Вывод",
            createdAt = Instant.fromEpochMilliseconds(1_800_000_000_000L)
        )

        sevenWhy.create(session)
        assertEquals(session, sevenWhy.get("sw-1"))
        assertEquals(listOf(session), sevenWhy.list())

        // Черновик перезаписывается (INSERT OR REPLACE), вопрос и вывод меняются
        val draft = session.copy(conclusion = null, answers = answers.toMutableList().also { it[0] = "" }.toList())
        sevenWhy.create(draft)
        assertEquals(draft, sevenWhy.get("sw-1"))
        assertEquals(1, sevenWhy.list().size)

        sevenWhy.delete("sw-1")
        assertNull(sevenWhy.get("sw-1"))
        assertTrue(sevenWhy.list().isEmpty())
    }

    private fun LocalDate.minusDays(n: Int): LocalDate =
        minus(n, kotlinx.datetime.DateTimeUnit.DAY)
}
