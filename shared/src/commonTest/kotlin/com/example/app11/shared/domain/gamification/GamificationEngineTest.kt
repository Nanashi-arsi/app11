package com.example.app11.shared.domain.gamification

import com.example.app11.shared.domain.model.Achievement
import com.example.app11.shared.domain.model.Branch
import com.example.app11.shared.domain.model.Challenge
import com.example.app11.shared.domain.model.DailyTask
import com.example.app11.shared.domain.model.GainResult
import com.example.app11.shared.domain.model.TaskType
import com.example.app11.shared.domain.model.UserProgress
import com.example.app11.shared.domain.rules.GameRules
import com.example.app11.shared.domain.usecase.InMemoryGameStore
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Движок геймификации: сценарии эмитят события, движок начисляет XP,
 * повышает уровни, выдаёт ачивки и двигает ветви дерева.
 */
class GamificationEngineTest {

    private val store = InMemoryGameStore()
    private val engine = GamificationEngine(
        profile = store,
        achievements = store,
        tree = store,
        tasks = store
    )

    private val day = LocalDate(2026, 12, 10)
    private val dayStr = day.toString()
    private val now = 1_800_000_000_000L

    private fun profile(
        level: Int = 1,
        currentXp: Long = 0,
        totalXp: Long = 0,
        maxLevelEver: Int = 1,
        rebirths: Int = 0,
        totalDailiesDone: Int = 0,
        challengesDone: Int = 0,
        perfectDays: Int = 0,
        streakDays: Int = 0,
        bestStreak: Int = 0,
        lastCompletionDate: String? = null,
        lastPerfectDate: String? = null,
        buffExpiryTime: Long = 0
    ) = store.saveProgress(
        UserProgress(
            level = level, currentXp = currentXp, totalXp = totalXp, maxLevelEver = maxLevelEver,
            rebirths = rebirths, totalDailiesDone = totalDailiesDone, challengesDone = challengesDone,
            perfectDays = perfectDays, streakDays = streakDays, bestStreak = bestStreak,
            lastCompletionDate = lastCompletionDate, lastPerfectDate = lastPerfectDate,
            buffExpiryTime = buffExpiryTime
        )
    )

    private fun newTask(
        branch: Branch = Branch.STUDY,
        xpBase: Int = 25,
        isDone: Boolean = false
    ): DailyTask {
        val id = store.insertTask(
            DailyTask(
                title = "Задача", type = TaskType.MEDIUM, branch = branch,
                difficulty = 5, minutes = 30, xpBase = xpBase,
                startDate = dayStr, isDone = isDone
            )
        )
        return store.getTask(id)!!
    }

    private fun complete(task: DailyTask): GainResult {
        store.updateTask(task.copy(isDone = true))
        return engine.emit(GameEvent.TaskCompleted(task.copy(isDone = true), day, now))
    }

    // ===================== DayLogged =====================

    @Test fun dayLogged_givesNoXpAndNoAchievements() {
        profile()
        val r = engine.emit(GameEvent.DayLogged(day, now))
        assertEquals(0L, r.xp)
        assertEquals(0, r.levelsGained)
        assertTrue(r.newAchievements.isEmpty())
        assertEquals(0L, store.getProgress()!!.totalXp)
    }

    // ===================== TaskCompleted =====================

    @Test fun taskCompleted_awardsXpBranchAndFirstAchievement() {
        profile()
        val task = newTask(xpBase = 25, branch = Branch.STUDY)

        val r = complete(task)
        val p = store.getProgress()!!

        assertEquals(25L, r.xp)                 // 25 * 1.01 (серия 1) = 25.25 → 25
        assertEquals(1, r.newLevel)
        assertEquals(1, r.streak)
        assertEquals(listOf("FIRST_DAILY"), r.newAchievements.map { it.id })
        assertEquals(1, p.totalDailiesDone)
        assertEquals(dayStr, p.lastCompletionDate)
        assertEquals(1, p.streakDays)
        assertEquals(1, p.bestStreak)
        assertEquals(25L, p.totalXp)
        assertEquals(1, store.getBranch(Branch.STUDY.name)!!.tasksDone)
    }

    @Test fun taskCompleted_canRaiseSeveralLevelsAtOnce() {
        profile()
        val task = newTask(xpBase = 400)

        val r = complete(task)                  // 400 * 1.01 = 404 → 100 + 283 + 21
        val p = store.getProgress()!!

        assertEquals(404L, r.xp)
        assertEquals(3, r.newLevel)
        assertEquals(2, r.levelsGained)
        assertEquals(21L, p.currentXp)
        assertEquals(3, p.maxLevelEver)
    }

    @Test fun taskCompleted_appliesPassiveBuffAndStreakMultipliers() {
        profile(
            rebirths = 2, maxLevelEver = 10, totalXp = 5000, totalDailiesDone = 5,
            streakDays = 4, bestStreak = 4, lastCompletionDate = "2026-12-09",
            buffExpiryTime = now + 1_000
        )
        store.insertAchievement(Achievement("LVL_5", now))
        store.insertAchievement(Achievement("LVL_10", now))
        store.insertAchievement(Achievement("REBIRTH_1", now))
        val task = newTask(xpBase = 50)

        val r = complete(task)                  // 50 * 1.23 * 1.2 * 1.05 = 77.49 → 77
        val p = store.getProgress()!!

        assertEquals(77L, r.xp)
        assertEquals(5, r.streak)
        assertEquals(5, p.streakDays)
        assertEquals(5, p.bestStreak)
        assertEquals(5077L, p.totalXp)
        // «Первый коммит», «Разогрев» (3 дня подряд) и «Вторая перезагрузка»; уже полученные не дублируются
        assertEquals(
            setOf("FIRST_DAILY", "STREAK_3", "REBIRTH_2"),
            r.newAchievements.map { it.id }.toSet()
        )
        assertEquals(6, store.countAchievements())
    }

    @Test fun taskCompleted_perfectDayGivesBonusThemeAndAchievement() {
        profile()
        val first = newTask(xpBase = 25)
        val second = newTask(xpBase = 25)
        val third = newTask(xpBase = 25)

        val r1 = complete(first)
        val r2 = complete(second)
        val r3 = complete(third)
        val p = store.getProgress()!!

        assertFalse(r1.perfectDay)
        assertFalse(r2.perfectDay)
        assertTrue(r3.perfectDay)
        assertTrue(r3.perfectBonusXp > 0)
        assertEquals(listOf(GameRules.THEME_MATRIX), r3.newThemes)
        assertEquals(1, p.perfectDays)
        assertEquals(dayStr, p.lastPerfectDate)
        assertTrue(r3.newAchievements.any { it.id == "PERFECT_1" })
        assertEquals(3, p.totalDailiesDone)
    }

    @Test fun taskCompleted_doesNotUnlockAlreadyOwnedAchievement() {
        profile()
        store.insertAchievement(Achievement("FIRST_DAILY", now))
        val task = newTask(xpBase = 25)

        val r = complete(task)

        assertTrue(r.newAchievements.none { it.id == "FIRST_DAILY" })
        assertEquals(1, store.countAchievements())
    }

    // ===================== TaskDeleted =====================

    @Test fun taskDeleted_lastPendingTask_makesDayPerfect() {
        profile()
        repeat(3) { newTask(xpBase = 25, isDone = true) }
        val pending = newTask(xpBase = 25)
        assertEquals(4, store.getVisibleTasks(dayStr).size)

        store.deleteTask(pending)
        val r = engine.emit(GameEvent.TaskDeleted(day, now))
        val p = store.getProgress()!!

        assertTrue(r.perfectDay)
        assertTrue(r.perfectBonusXp > 0)
        assertEquals(listOf(GameRules.THEME_MATRIX), r.newThemes)
        assertEquals(1, p.perfectDays)
        assertEquals(dayStr, p.lastPerfectDate)
        assertTrue(r.newAchievements.any { it.id == "PERFECT_1" })
        assertEquals(3, store.getVisibleTasks(dayStr).size)
        assertTrue(store.getVisibleTasks(dayStr).all { it.isDone })
    }

    @Test fun taskDeleted_notAllDone_givesNothing() {
        profile()
        newTask(isDone = true)
        newTask(isDone = true)
        val pending = newTask()

        store.deleteTask(pending)
        val r = engine.emit(GameEvent.TaskDeleted(day, now))
        val p = store.getProgress()!!

        assertEquals(0L, r.xp)
        assertFalse(r.perfectDay)
        assertEquals(0, p.perfectDays)
        assertTrue(r.newAchievements.isEmpty())
    }

    @Test fun taskDeleted_perfectBonusIsNotGrantedTwiceOnSameDay() {
        profile(perfectDays = 1, lastPerfectDate = dayStr)
        newTask(isDone = true)
        newTask(isDone = true)
        val pending = newTask()

        store.deleteTask(pending)
        val r = engine.emit(GameEvent.TaskDeleted(day, now))

        assertEquals(0L, r.xp)
        assertFalse(r.perfectDay)
        assertEquals(1, store.getProgress()!!.perfectDays)
    }

    // ===================== ChallengeCheckedIn =====================

    private fun challenge(daysDone: Int, completed: Boolean = false) = Challenge(
        id = 1, title = "30 дней спорта", branch = Branch.SPORT, durationDays = 30,
        daysDone = daysDone, startDate = "2026-12-01", lastCheckDate = dayStr,
        rewardXp = 600, isCompleted = completed
    )

    @Test fun challengeCheckedIn_partialDay_growsOnlyBranch() {
        profile()

        val r = engine.emit(GameEvent.ChallengeCheckedIn(challenge(daysDone = 1), day, now))
        val p = store.getProgress()!!

        assertEquals(0L, r.xp)
        assertTrue(r.newAchievements.isEmpty())
        assertEquals(1, store.getBranch(Branch.SPORT.name)!!.tasksDone)
        assertEquals(0L, p.totalXp)
        assertEquals(0, p.challengesDone)
    }

    @Test fun challengeCheckedIn_finalDay_awardsRewardAndAchievement() {
        profile()

        val r = engine.emit(GameEvent.ChallengeCheckedIn(challenge(daysDone = 30, completed = true), day, now))
        val p = store.getProgress()!!

        // 600 XP, баффов и серии нет: уровни 1→2 (100), 2→3 (283), остаток 217
        assertEquals(600L, r.xp)
        assertEquals(3, r.newLevel)
        assertEquals(2, r.levelsGained)
        assertEquals(600L, p.totalXp)
        assertEquals(217L, p.currentXp)
        assertEquals(1, p.challengesDone)
        assertEquals(1, store.getBranch(Branch.SPORT.name)!!.tasksDone)
        assertTrue(r.newAchievements.any { it.id == "CHALLENGE_1" })
    }

    // ===================== RebirthPerformed =====================

    @Test fun rebirthPerformed_unlocksRebirthAndLevelAchievements() {
        profile(level = 1, currentXp = 0, totalXp = 5000, maxLevelEver = 10, rebirths = 1)

        val r = engine.emit(GameEvent.RebirthPerformed(now))
        val p = store.getProgress()!!

        assertEquals(1, r.newLevel)
        assertEquals(setOf("LVL_5", "LVL_10", "REBIRTH_1"), r.newAchievements.map { it.id }.toSet())
        assertEquals(5000L, p.totalXp)          // XP не начисляется и не сбрасывается движком
        assertEquals(3, store.countAchievements())
    }

    // ===================== DemoDataFilled =====================

    @Test fun demoDataFilled_unlocksEarnedAchievementsOnce() {
        profile(
            level = 7, currentXp = 350, totalXp = 4200, maxLevelEver = 7,
            totalDailiesDone = 35, perfectDays = 10, streakDays = 9, bestStreak = 9
        )

        val first = engine.emit(GameEvent.DemoDataFilled(day, now))
        val expected = setOf("FIRST_DAILY", "LVL_5", "PERFECT_1", "PERFECT_3", "STREAK_3", "STREAK_7")
        assertEquals(expected, first.newAchievements.map { it.id }.toSet())
        assertEquals(expected.size, store.countAchievements())

        // Повторное событие не дублирует ачивки
        val second = engine.emit(GameEvent.DemoDataFilled(day, now))
        assertTrue(second.newAchievements.isEmpty())
        assertEquals(expected.size, store.countAchievements())
    }

    // ===================== ReflectionDone =====================

    @Test fun reflectionDone_awardsXpWithoutLevelUp() {
        profile()

        val gain = engine.emit(GameEvent.ReflectionDone(moduleId = "7", depth = 7, now = now))

        assertEquals(GameRules.REFLECTION_XP.toLong(), gain.xp)
        assertEquals(0, gain.levelsGained)
        assertEquals(1, gain.newLevel)
        val p = store.getProgress()!!
        assertEquals(GameRules.REFLECTION_XP.toLong(), p.currentXp) // 70 < 100 — уровень 1
        assertEquals(GameRules.REFLECTION_XP.toLong(), p.totalXp)
        assertEquals(1, p.level)
    }

    @Test fun reflectionDone_appliesActiveBuff() {
        profile(buffExpiryTime = now + 60_000)

        val gain = engine.emit(GameEvent.ReflectionDone(moduleId = "7", depth = 7, now = now))

        assertEquals(84L, gain.xp, "70 × 1.2 активного баффа")
        assertEquals(84L, store.getProgress()!!.totalXp)
    }

    @Test fun reflectionDone_withoutProfileIsNoop() {
        val gain = engine.emit(GameEvent.ReflectionDone(moduleId = "7", depth = 7, now = now))

        assertEquals(0, gain.xp)
        assertEquals(0, gain.levelsGained)
    }
}
