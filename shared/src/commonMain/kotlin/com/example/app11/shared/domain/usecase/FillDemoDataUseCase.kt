package com.example.app11.shared.domain.usecase

import com.example.app11.shared.domain.gamification.GameEvent
import com.example.app11.shared.domain.gamification.GamificationEngine
import com.example.app11.shared.domain.model.Branch
import com.example.app11.shared.domain.model.DailyTask
import com.example.app11.shared.domain.model.DayLog
import com.example.app11.shared.domain.model.TaskType
import com.example.app11.shared.domain.model.TreeBranch
import com.example.app11.shared.domain.repository.AchievementRepository
import com.example.app11.shared.domain.repository.ChallengeRepository
import com.example.app11.shared.domain.repository.DayRepository
import com.example.app11.shared.domain.repository.GameTransaction
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.repository.TaskRepository
import com.example.app11.shared.domain.repository.TreeRepository
import com.example.app11.shared.domain.rules.GameRules
import com.example.app11.shared.domain.time.nowMillis
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * Демо-данные для показа проекта: задачи на сегодня, история календаря, серия, уровень.
 * Работает ТОЛЬКО на «чистом» профиле: ни одного выполненного дейлика, челленджа,
 * записи календаря, ачивки или прогресса ветвей. Так демо-режим не может затереть
 * настоящие данные.
 *
 * Заслуженные ачивки выдаёт [GamificationEngine] по событию [GameEvent.DemoDataFilled].
 */
class FillDemoDataUseCase(
    private val profile: ProfileRepository,
    private val tasks: TaskRepository,
    private val days: DayRepository,
    private val challenges: ChallengeRepository,
    private val achievements: AchievementRepository,
    private val tree: TreeRepository,
    private val engine: GamificationEngine,
    private val tx: GameTransaction
) {
    operator fun invoke(today: LocalDate, now: Long = nowMillis()): Boolean = tx.run {
        val p = profile.getProgress() ?: return@run false
        val profileIsDirty = p.totalDailiesDone > 0 || p.challengesDone > 0 ||
                p.lastCompletionDate != null || p.perfectDays > 0 || p.totalXp > 0 ||
                tasks.countTasks() > 0 || days.countDayLogs() > 0 || challenges.countChallenges() > 0 ||
                achievements.countAchievements() > 0 || tree.totalBranchTasks() > 0
        if (profileIsDirty) return@run false

        // 1) Четыре задачи, видимые уже сегодня
        data class D(val title: String, val type: TaskType, val branch: Branch, val diff: Int, val min: Int)
        listOf(
            D("Тренировка 30 минут", TaskType.HARD, Branch.SPORT, 7, 30),
            D("Решить 5 задач по информатике", TaskType.MEDIUM, Branch.STUDY, 5, 40),
            D("Рисовать 20 минут", TaskType.EASY, Branch.HOBBY, 3, 20),
            D("Читать 20 страниц", TaskType.EASY, Branch.BOOKS, 3, 25)
        ).forEach {
            tasks.insertTask(
                DailyTask(
                    title = it.title, type = it.type, branch = it.branch,
                    difficulty = it.diff, minutes = it.min,
                    xpBase = GameRules.dailyXp(it.type, it.diff, it.min, 7),
                    startDate = today.toString()
                )
            )
        }

        // 2) История за 14 дней: сколько задач из 3 выполнено (старые дни слева)
        val pattern = listOf(3, 3, 2, 3, 0, 3, 3, 1, 3, 3, 3, 3, 3, 2)
        pattern.forEachIndexed { index, done ->
            val date = today.minus((pattern.size - index).toLong(), DateTimeUnit.DAY)
            days.saveDayLog(DayLog(date.toString(), 3, done))
        }

        // 3) Серия и рекорд считаем из истории
        var run = 0; var best = 0
        pattern.forEach { done -> if (done > 0) { run++; best = maxOf(best, run) } else run = 0 }

        // 4) Прогресс игрока
        val updated = p.copy(
            level = 7, currentXp = 350, totalXp = 4200, maxLevelEver = 7,
            totalDailiesDone = pattern.sum(),
            perfectDays = pattern.count { it == 3 },
            streakDays = run, bestStreak = best,
            lastCompletionDate = today.minus(1, DateTimeUnit.DAY).toString()
        )
        profile.saveProgress(updated)

        // 5) Ветви дерева
        mapOf(Branch.SPORT to 12, Branch.STUDY to 20, Branch.HOBBY to 6, Branch.BOOKS to 9)
            .forEach { (b, n) -> tree.saveBranch(TreeBranch(b.name, n)) }

        // 6) Заслуженные ачивки выдаёт движок геймификации
        engine.emit(GameEvent.DemoDataFilled(today, now))
        true
    }
}
