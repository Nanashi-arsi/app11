package com.example.app11.shared.domain.usecase

import com.example.app11.shared.domain.gamification.GameEvent
import com.example.app11.shared.domain.gamification.GamificationEngine
import com.example.app11.shared.domain.model.DayLog
import com.example.app11.shared.domain.model.GainResult
import com.example.app11.shared.domain.repository.DayRepository
import com.example.app11.shared.domain.repository.GameTransaction
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.repository.TaskRepository
import com.example.app11.shared.domain.rules.GameRules
import kotlinx.datetime.LocalDate

/**
 * Выполнение дейлика. Всё в одной транзакции:
 *  1) пересчитываем базовый XP по текущему уровню и ставим галочку;
 *  2) записываем итог дня в календарь;
 *  3) эмитим [GameEvent.TaskCompleted] — XP, уровень, серия, идеальный день,
 *     ветвь дерева и ачивки начисляются в [GamificationEngine].
 */
class CompleteTaskUseCase(
    private val profile: ProfileRepository,
    private val tasks: TaskRepository,
    private val days: DayRepository,
    private val engine: GamificationEngine,
    private val tx: GameTransaction
) {
    operator fun invoke(taskId: Long, today: LocalDate, now: Long): GainResult = tx.run {
        val todayStr = today.toString()
        val task = tasks.getTask(taskId) ?: return@run GainResult()
        if (task.isDone) return@run GainResult()               // защита от двойного нажатия
        if (task.startDate > todayStr) return@run GainResult() // дейлик ещё не «наступил»
        val p = profile.getProgress() ?: return@run GainResult()

        // Базовый опыт пересчитываем по текущему уровню игрока: пока задача ждала
        // своего дня, уровень мог вырасти, и старый xpBase был бы занижен.
        val baseXp = GameRules.dailyXp(task.type, task.difficulty, task.minutes, p.level)
        val updatedTask = task.copy(isDone = true, xpBase = baseXp)
        tasks.updateTask(updatedTask)

        // Запоминаем итог дня для календаря (задачи уже с учётом этой галочки), не сбрасывая isClosed
        val visible = tasks.getVisibleTasks(todayStr)
        val isClosed = days.getDayLog(todayStr)?.isClosed ?: false
        days.saveDayLog(DayLog(todayStr, visible.size, visible.count { it.isDone }, isClosed))

        engine.emit(GameEvent.TaskCompleted(updatedTask, today, now))
    }
}
