package com.example.app11.shared.domain.usecase

import com.example.app11.shared.domain.gamification.GameEvent
import com.example.app11.shared.domain.gamification.GamificationEngine
import com.example.app11.shared.domain.model.DailyTask
import com.example.app11.shared.domain.model.DayLog
import com.example.app11.shared.domain.model.GainResult
import com.example.app11.shared.domain.repository.DayRepository
import com.example.app11.shared.domain.repository.GameTransaction
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.repository.TaskRepository
import kotlinx.datetime.LocalDate

/**
 * Удаляем дейлик и пересчитываем сегодняшнюю запись календаря.
 *
 * Если после удаления невыполненного дейлика оставшиеся задачи дня оказались
 * все выполненными (и их достаточно для «идеального дня»), день становится
 * идеальным — награду и темы выдаёт [GamificationEngine] по событию
 * [GameEvent.TaskDeleted], чтобы календарь и прогресс не расходились.
 * Повторно за тот же день бонус не начисляется (lastPerfectDate).
 */
class DeleteTaskUseCase(
    private val profile: ProfileRepository,
    private val tasks: TaskRepository,
    private val days: DayRepository,
    private val engine: GamificationEngine,
    private val tx: GameTransaction
) {
    operator fun invoke(task: DailyTask, today: LocalDate, now: Long): GainResult = tx.run {
        val ds = today.toString()
        profile.getProgress() ?: return@run GainResult()
        tasks.deleteTask(task)
        val visible = tasks.getVisibleTasks(ds)
        val isClosed = days.getDayLog(ds)?.isClosed ?: false
        days.saveDayLog(DayLog(ds, visible.size, visible.count { it.isDone }, isClosed))

        engine.emit(GameEvent.TaskDeleted(today, now))
    }
}
