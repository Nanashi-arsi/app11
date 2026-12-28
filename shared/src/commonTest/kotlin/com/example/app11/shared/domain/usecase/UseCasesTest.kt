package com.example.app11.shared.domain.usecase

import com.example.app11.shared.domain.model.Branch
import com.example.app11.shared.domain.model.DailyTask
import com.example.app11.shared.domain.model.DayEvent
import com.example.app11.shared.domain.model.DayEventCategory
import com.example.app11.shared.domain.model.Glyph
import com.example.app11.shared.domain.model.TaskType
import com.example.app11.shared.domain.model.UserProgress
import com.example.app11.shared.domain.rules.GameRules
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Сценарии домена на in-memory реализации репозиториев (commonTest). */
class UseCasesTest {

    private val store = InMemoryGameStore()

    // Единственный движок геймификации: сценарии только эмитят в него события
    private val engine = com.example.app11.shared.domain.gamification.GamificationEngine(
        profile = store,
        achievements = store,
        tree = store,
        tasks = store
    )

    private val initialize = InitializeGameUseCase(store, store, store)
    private val logDay = LogDayUseCase(store, store, store, store, engine, store)
    private val addTask = AddTaskUseCase(store, store)
    private val updateTask = UpdateTaskUseCase(store, store)
    private val completeTask = CompleteTaskUseCase(store, store, store, engine, store)
    private val deleteTask = DeleteTaskUseCase(store, store, store, engine, store)
    private val createChallenge = CreateChallengeUseCase(store, store)
    private val abandonChallenge = AbandonChallengeUseCase(store, store)
    private val checkIn = CheckInChallengeUseCase(store, store, engine, store)
    private val rebirth = RebirthUseCase(store, engine, store)
    private val fillDemo = FillDemoDataUseCase(store, store, store, store, store, store, engine, store)
    private val calculateStreak = CalculateStreakUseCase()

    private val day1 = LocalDate(2026, 12, 10)
    private val day2 = LocalDate(2026, 12, 11)
    private val now = 1_800_000_000_000L

    /** Создаёт игрока и ветви, возвращает id задачи, видимой с [startDate]. */
    private fun newTask(
        title: String = "Задача",
        type: TaskType = TaskType.MEDIUM,
        branch: Branch = Branch.STUDY,
        difficulty: Int = 5,
        minutes: Int = 30,
        startDate: LocalDate = day1
    ): Long = store.insertTask(
        DailyTask(
            title = title, type = type, branch = branch, difficulty = difficulty,
            minutes = minutes, xpBase = 0, startDate = startDate.toString()
        )
    )

    // ===================== InitializeGameUseCase =====================

    @Test fun initialize_createsProfileAndBranches() {
        initialize()
        assertNotNull(store.getProgress())
        assertEquals(Branch.entries.size, store.branches.size)
        assertTrue(store.branches.all { it.tasksDone == 0 })
    }

    // ===================== CompleteTaskUseCase =====================

    @Test fun completeTask_grantsXpAndUnlocksFirstAchievement() {
        initialize()
        val taskId = newTask()

        val r = completeTask(taskId, day1, now)
        val p = store.getProgress()!!

        // baseXp = 25; серия 1 → 25 * 1.01 = 25.25 → 25
        assertEquals(25L, r.xp)
        assertEquals(1, r.newLevel)
        assertEquals(0, r.levelsGained)
        assertEquals(1, r.streak)
        assertEquals(listOf("FIRST_DAILY"), r.newAchievements.map { it.id })
        assertTrue(store.getTask(taskId)!!.isDone)
        assertEquals(1, store.getBranch(Branch.STUDY.name)!!.tasksDone)
        assertEquals(1, p.totalDailiesDone)
        assertEquals(day1.toString(), p.lastCompletionDate)
        assertEquals(1, p.streakDays)
        assertEquals(1, p.bestStreak)
        assertEquals(25L, p.totalXp)
        assertEquals(1, store.getDayLog(day1.toString())!!.done)
    }

    @Test fun completeTask_twice_isIgnored() {
        initialize()
        val taskId = newTask()
        completeTask(taskId, day1, now)
        val second = completeTask(taskId, day1, now)
        assertEquals(0L, second.xp)
        assertEquals(1, store.getProgress()!!.totalDailiesDone)
    }

    @Test fun completeTask_futureTask_isIgnored() {
        initialize()
        val taskId = newTask(startDate = day2)
        val r = completeTask(taskId, day1, now)
        assertEquals(0L, r.xp)
        assertFalse(store.getTask(taskId)!!.isDone)
    }

    @Test fun completeTask_thirdTaskGivesPerfectDayAndUnlocksTheme() {
        initialize()
        repeat(3) { newTask(title = "Задача $it") }

        completeTask(1, day1, now)
        completeTask(2, day1, now)
        val third = completeTask(3, day1, now)
        val p = store.getProgress()!!

        assertTrue(third.perfectDay)
        assertTrue(third.perfectBonusXp > 0)
        assertTrue(GameRules.THEME_MATRIX in third.newThemes)
        assertFalse(GameRules.THEME_AMBER in third.newThemes)
        assertEquals(1, p.perfectDays)
        assertEquals(day1.toString(), p.lastPerfectDate)
        assertTrue(third.newAchievements.any { it.id == "PERFECT_1" })
        val log = store.getDayLog(day1.toString())!!
        assertEquals(3, log.total); assertEquals(3, log.done)
    }

    @Test fun completeTask_streakGrowsOnNextDay() {
        initialize()
        logDay(day1)                     // первый запуск: запоминаем стартовую дату
        val taskId = newTask()
        completeTask(taskId, day1, now)

        logDay(day2)
        assertFalse(store.getProgress()!!.errorPending)     // вчера дейлик был выполнен
        assertFalse(store.getTask(taskId)!!.isDone)          // галочки сняты новым днём

        val r = completeTask(taskId, day2, now)
        val p = store.getProgress()!!
        assertEquals(2, r.streak)
        assertEquals(2, p.streakDays)
        assertEquals(2, p.bestStreak)
        // 25 * (1 + 0.01 * 2) = 25.5 → 26 (roundToLong)
        assertEquals(26L, r.xp)
    }

    // ===================== LogDayUseCase =====================

    @Test fun logDay_archivesUnfinishedAndSetsSystemError() {
        store.saveProgress(UserProgress(lastResetDate = "2026-12-09"))
        val taskId = newTask(startDate = LocalDate(2026, 12, 9))

        logDay(day1)
        val p = store.getProgress()!!

        assertEquals(day1.toString(), p.lastResetDate)
        assertTrue(p.errorPending)
        assertEquals(1, store.countTasksStartedBy("2026-12-09").let { store.getDayLog("2026-12-09")!!.total })
        assertEquals(0, store.getDayLog("2026-12-09")!!.done)
        assertFalse(store.getTask(taskId)!!.isDone)

        assertEquals(1, store.unfinished.size)
        assertEquals("2026-12-09", store.unfinished.single().missedDate)

        // Повторный вызов в тот же день ничего не дублирует
        logDay(day1)
        assertEquals(1, store.unfinished.size)
        assertTrue(store.getProgress()!!.errorPending)
    }

    @Test fun logDay_sameDayOrPastDate_doesNothing() {
        initialize()
        logDay(day1)                    // первый день: только запоминаем дату
        assertEquals(day1.toString(), store.getProgress()!!.lastResetDate)
        assertFalse(store.getProgress()!!.errorPending)

        logDay(day1)
        logDay(LocalDate(2026, 12, 9))   // дату перевели назад — защита от накрутки
        assertEquals(day1.toString(), store.getProgress()!!.lastResetDate)
    }

    // ===================== DeleteTaskUseCase =====================

    @Test fun deleteLastUnfinishedTask_makesDayPerfect() {
        initialize()
        repeat(4) { newTask(title = "Задача $it") }
        completeTask(1, day1, now)
        completeTask(2, day1, now)
        completeTask(3, day1, now)
        assertFalse(store.getProgress()!!.perfectDays > 0)

        val fourth = store.getTask(4)!!
        val r = deleteTask(fourth, day1, now)
        val p = store.getProgress()!!

        assertTrue(r.perfectDay)
        assertTrue(r.perfectBonusXp > 0)
        assertEquals(1, p.perfectDays)
        assertNull(store.getTask(4))
        val log = store.getDayLog(day1.toString())!!
        assertEquals(3, log.total); assertEquals(3, log.done)
    }

    // ===================== Add / Update =====================

    @Test fun addTask_appearsTomorrow_andXpIsComputed() {
        initialize()
        addTask("  Читать  ", " 20 страниц ", TaskType.EASY, Branch.BOOKS, 3, 25, day1)
        val t = store.tasks.single()
        assertEquals("Читать", t.title)
        assertEquals("20 страниц", t.note)
        assertEquals(day2.toString(), t.startDate)
        assertEquals(GameRules.dailyXp(TaskType.EASY, 3, 25, 1), t.xpBase)
    }

    @Test fun updateTask_recomputesXp_andIgnoresDoneTask() {
        initialize()
        val id = newTask(title = "Старое")
        val task = store.getTask(id)!!
        updateTask(task, "Новое", "заметка", TaskType.HARD, Branch.SPORT, 8, 60)
        val updated = store.getTask(id)!!
        assertEquals("Новое", updated.title)
        assertEquals(Branch.SPORT, updated.branch)
        assertEquals(GameRules.dailyXp(TaskType.HARD, 8, 60, 1), updated.xpBase)

        store.updateTask(updated.copy(isDone = true))
        updateTask(store.getTask(id)!!, "Ещё новее", "", TaskType.EASY, Branch.HOBBY, 1, 5)
        assertEquals("Новое", store.getTask(id)!!.title)     // выполненный не правим
    }

    // ===================== Challenge =====================

    @Test fun challenge_createCheckInAndComplete() {
        initialize()
        assertFalse(createChallenge("Мало дней", Branch.SPORT, 29, day1))
        assertTrue(createChallenge(" 30 дней спорта ", Branch.SPORT, 30, day1))
        assertFalse(createChallenge("Второй", Branch.STUDY, 30, day1))   // активный уже есть

        val first = checkIn(day1, now)
        assertEquals(1, store.getActiveChallenge()!!.daysDone)
        assertTrue(first.note!!.contains("1"))
        assertEquals(1, store.getBranch(Branch.SPORT.name)!!.tasksDone)

        // Повторно в тот же день — нельзя
        checkIn(day1, now)
        assertEquals(1, store.getActiveChallenge()!!.daysDone)

        // Отмечаем остальные 29 дней
        for (i in 1 until 30) checkIn(day1.plus(i, DateTimeUnit.DAY), now)

        assertNull(store.getActiveChallenge())
        val p = store.getProgress()!!
        assertEquals(1, p.challengesDone)
        assertEquals(30, store.getBranch(Branch.SPORT.name)!!.tasksDone)
        // 600 XP, баффов нет, серии нет → 600; уровни: 1→2 (100), 2→3 (283), остаток 217
        assertEquals(600L, p.totalXp)
        assertEquals(3, p.level)
        assertEquals(217L, p.currentXp)
        assertTrue(store.getAchievementIds().contains("CHALLENGE_1"))
    }

    @Test fun challenge_abandon_deletesActive() {
        initialize()
        createChallenge("Испытание", Branch.STUDY, 30, day1)
        abandonChallenge()
        assertNull(store.getActiveChallenge())
    }

    @Test fun challenge_checkInBeforeStart_isRejected() {
        initialize()
        createChallenge("Испытание", Branch.STUDY, 30, day2)
        val r = checkIn(day1, now)
        assertEquals(0, store.getActiveChallenge()!!.daysDone)
        assertEquals("Challenge has not started yet", r.note)
    }

    // ===================== Rebirth =====================

    @Test fun rebirth_resetsLevelGivesBuffAndAchievement() {
        store.saveProgress(UserProgress(level = 10, currentXp = 50, totalXp = 5000, maxLevelEver = 10, errorPending = true))

        val r = rebirth(now)
        val p = store.getProgress()!!

        assertEquals(1, p.level)
        assertEquals(0L, p.currentXp)
        assertEquals(1, p.rebirths)
        assertEquals(GameRules.buffExpiryAfterRebirth(now), p.buffExpiryTime)
        assertFalse(p.errorPending)
        assertEquals(1, r.newLevel)
        // maxLevelEver = 10 → заодно выдаются LVL_5 и LVL_10
        assertEquals(setOf("LVL_5", "LVL_10", "REBIRTH_1"), r.newAchievements.map { it.id }.toSet())
        assertTrue(r.note!!.contains("#1"))
    }

    @Test fun rebirth_deniedBelowRequiredLevel() {
        store.saveProgress(UserProgress(level = 9, maxLevelEver = 9))
        val r = rebirth(now)
        assertEquals(0, store.getProgress()!!.rebirths)
        assertEquals("Level 10 required", r.note)
    }

    // ===================== FillDemoData =====================

    @Test fun fillDemoData_onlyOnCleanProfile() {
        initialize()
        assertTrue(fillDemo(day1, now))
        val p = store.getProgress()!!
        assertEquals(7, p.level)
        assertEquals(4, store.countTasks())
        assertEquals(14, store.countDayLogs())
        assertEquals(35, p.totalDailiesDone)     // сумма pattern
        assertEquals(10, p.perfectDays)          // количество троек в pattern
        assertEquals(9, p.streakDays)
        assertEquals(9, p.bestStreak)
        assertTrue(store.getAchievementIds().isNotEmpty())
        assertEquals(47, store.totalBranchTasks())

        // Второй раз — профиль уже не чистый
        assertFalse(fillDemo(day1, now))
    }

    // ===================== CalculateStreakUseCase =====================

    @Test fun calculateStreak_activeAndAtRisk() {
        val p = UserProgress(streakDays = 4, lastCompletionDate = "2026-12-09", bestStreak = 4)

        val today = calculateStreak(p, LocalDate(2026, 12, 10))
        assertEquals(4, today.activeStreak)
        assertEquals(5, today.nextStreak)
        assertEquals(1.04, today.multiplier, 1e-9)
        assertTrue(today.atRisk)

        val missed = calculateStreak(p, LocalDate(2026, 12, 11))
        assertEquals(0, missed.activeStreak)
        assertEquals(1, missed.nextStreak)
        assertEquals(1.0, missed.multiplier, 1e-9)
        assertFalse(missed.atRisk)
    }

    @Test fun calculateStreak_noCompletionsYet() {
        val info = calculateStreak(UserProgress(), day1)
        assertEquals(0, info.activeStreak)
        assertEquals(1, info.nextStreak)
        assertFalse(info.atRisk)
    }

    // ===================== Phase 24: start date & day lock =====================

    @Test fun addTask_explicitStartDate_controlsVisibility() {
        initialize()
        val future = LocalDate(2026, 12, 15)
        addTask("Today item", "", TaskType.EASY, Branch.STUDY, 3, 15, day1, startDate = day1)
        addTask("Future item", "", TaskType.EASY, Branch.STUDY, 3, 15, day1, startDate = future)

        assertEquals(listOf("Today item"), store.getVisibleTasks(day1.toString()).map { it.title })
        assertEquals(2, store.getVisibleTasks(future.toString()).size)
    }

    @Test fun completeAndDeleteTask_preserveDayClosedFlag() {
        initialize()
        val t1 = newTask(startDate = day1)
        val t2 = newTask(startDate = day1)
        store.setDayClosed(day1.toString(), true)

        completeTask(t1, day1, now)
        assertTrue(store.getDayLog(day1.toString())!!.isClosed)

        deleteTask(store.getTask(t2)!!, day1, now)
        assertTrue(store.getDayLog(day1.toString())!!.isClosed)
    }

    @Test fun dayEvents_crudWorksInStore() {
        val id = store.insertDayEvent(
            DayEvent(
                date = day1.toString(),
                title = "Dentist",
                description = "Checkup",
                time = "10:30",
                icon = Glyph.CALENDAR,
                category = DayEventCategory.HEALTH,
                createdAt = now
            )
        )
        assertEquals(1, store.getDayEvents(day1.toString()).size)
        val created = store.getDayEvents(day1.toString()).first()
        store.updateDayEvent(created.copy(title = "Dentist visit", time = "11:00"))
        assertEquals("Dentist visit", store.getDayEvents(day1.toString()).first().title)
        assertEquals("11:00", store.getDayEvents(day1.toString()).first().time)
        store.deleteDayEvent(id)
        assertTrue(store.getDayEvents(day1.toString()).isEmpty())
    }

    // ===================== Quests / Chains =====================

    @Test fun quests_createProgressCompleteResetFail() {
        initialize()
        val createQuest = CreateQuestUseCase(store, store)
        val progressQuest = ProgressQuestUseCase(store, store, engine, store)
        val resetQuest = ResetQuestUseCase(store, store)
        val deleteQuest = DeleteQuestUseCase(store, store)

        val q = createQuest("Read daily", "10 pages", lengthDays = 3, targetPerDay = 1, today = day1, now = now)
        assertNotNull(q)
        assertEquals(3, q.lengthDays)
        assertEquals(GameRules.questRewardXp(3, 1), q.rewardXp)
        assertEquals(0, q.daysCompleted)

        // Cannot progress before daily target is met
        val xpBefore = store.getProgress()!!.totalXp
        assertEquals(0L, progressQuest(q.id, day1, now, requireTaskTarget = true).xp)

        // Day 1 complete -> QuestProgressed (+QUEST_STEP_XP)
        val t1 = addTask("Read", "", TaskType.EASY, Branch.BOOKS, 2, 15, day1)
        completeTask(t1, day1, now)
        val xpAfterTask = store.getProgress()!!.totalXp
        val r1 = progressQuest(q.id, day1, now, requireTaskTarget = true)
        assertEquals(GameRules.QUEST_STEP_XP, r1.xp)
        assertEquals(xpAfterTask + GameRules.QUEST_STEP_XP, store.getProgress()!!.totalXp)
        // Same day cannot be counted twice
        assertEquals(0L, progressQuest(q.id, day1, now, requireTaskTarget = true).xp)

        // Day 2 & Day 3 -> QuestCompleted (+rewardXp)
        val day2 = LocalDate(2026, 12, 11)
        val day3 = LocalDate(2026, 12, 12)
        val r2 = progressQuest(q.id, day2, now, requireTaskTarget = false)
        assertEquals(GameRules.QUEST_STEP_XP, r2.xp)
        val r3 = progressQuest(q.id, day3, now, requireTaskTarget = false)
        assertEquals(q.rewardXp, r3.xp)
        assertTrue(store.getQuestById(q.id)!!.completed)
        assertTrue(store.getProgress()!!.totalXp >= xpBefore + q.rewardXp)

        // Reset restores active state; fail marks failed; delete removes
        assertTrue(resetQuest.reset(q.id, day3))
        assertFalse(store.getQuestById(q.id)!!.completed)
        assertEquals(0, store.getQuestById(q.id)!!.daysCompleted)
        assertTrue(resetQuest.fail(q.id))
        assertTrue(store.getQuestById(q.id)!!.failed)
        deleteQuest(q.id)
        assertNull(store.getQuestById(q.id))
    }
}
