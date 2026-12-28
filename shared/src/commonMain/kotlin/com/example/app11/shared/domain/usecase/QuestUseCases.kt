package com.example.app11.shared.domain.usecase

import com.example.app11.shared.domain.gamification.GameEvent
import com.example.app11.shared.domain.gamification.GamificationEngine
import com.example.app11.shared.domain.model.GainResult
import com.example.app11.shared.domain.model.Quest
import com.example.app11.shared.domain.repository.GameTransaction
import com.example.app11.shared.domain.repository.QuestRepository
import com.example.app11.shared.domain.repository.TaskRepository
import com.example.app11.shared.domain.rules.GameRules
import kotlinx.datetime.LocalDate

/** Создать и запустить новый квест / цепочку длиной 3–7 дней. */
class CreateQuestUseCase(
    private val quests: QuestRepository,
    private val tx: GameTransaction
) {
    operator fun invoke(
        title: String,
        description: String,
        lengthDays: Int,
        targetPerDay: Int,
        today: LocalDate,
        now: Long
    ): Quest? = tx.run {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return@run null
        val len = GameRules.normalizeQuestLength(lengthDays)
        val target = GameRules.normalizeQuestTarget(targetPerDay)
        val reward = GameRules.questRewardXp(len, target)
        val draft = Quest(
            title = cleanTitle,
            description = description.trim(),
            lengthDays = len,
            targetPerDay = target,
            startDate = today.toString(),
            daysCompleted = 0,
            lastProgressDate = null,
            completed = false,
            failed = false,
            rewardXp = reward,
            createdAt = now
        )
        val id = quests.insertQuest(draft)
        draft.copy(id = id)
    }
}

/**
 * Засчитать сегодняшний шаг квеста.
 *
 * Проверяет, что квест активен, сегодня ещё не засчитывался и выполнено достаточно дейликов
 * (`doneToday >= targetPerDay`), если [requireTaskTarget] == true.
 * При завершении последнего дня эмитит [GameEvent.QuestCompleted], иначе [GameEvent.QuestProgressed].
 */
class ProgressQuestUseCase(
    private val quests: QuestRepository,
    private val tasks: TaskRepository,
    private val engine: GamificationEngine,
    private val tx: GameTransaction
) {
    operator fun invoke(
        questId: Long,
        today: LocalDate,
        now: Long,
        requireTaskTarget: Boolean = true
    ): GainResult = tx.run {
        val q = quests.getQuestById(questId) ?: return@run GainResult()
        if (q.completed || q.failed) return@run GainResult()
        val todayStr = today.toString()
        if (q.lastProgressDate == todayStr) return@run GainResult()

        if (requireTaskTarget) {
            val doneToday = tasks.getVisibleTasks(todayStr).count { it.isDone }
            if (doneToday < q.targetPerDay) return@run GainResult()
        }

        val nextDone = (q.daysCompleted + 1).coerceAtMost(q.lengthDays)
        val finished = nextDone >= q.lengthDays
        val updated = q.copy(
            daysCompleted = nextDone,
            lastProgressDate = todayStr,
            completed = finished
        )
        quests.updateQuest(updated)
        if (finished) {
            engine.emit(GameEvent.QuestCompleted(updated, today, now))
        } else {
            engine.emit(GameEvent.QuestProgressed(updated, today, now))
        }
    }
}

/** Сбросить прогресс квеста или пометить его проваленным. */
class ResetQuestUseCase(
    private val quests: QuestRepository,
    private val tx: GameTransaction
) {
    fun reset(questId: Long, today: LocalDate): Boolean = tx.run {
        val q = quests.getQuestById(questId) ?: return@run false
        quests.updateQuest(
            q.copy(
                startDate = today.toString(),
                daysCompleted = 0,
                lastProgressDate = null,
                completed = false,
                failed = false
            )
        )
        true
    }

    fun fail(questId: Long): Boolean = tx.run {
        val q = quests.getQuestById(questId) ?: return@run false
        if (q.completed || q.failed) return@run false
        quests.updateQuest(q.copy(failed = true))
        true
    }
}

/** Удалить квест. */
class DeleteQuestUseCase(
    private val quests: QuestRepository,
    private val tx: GameTransaction
) {
    operator fun invoke(questId: Long) = tx.run {
        quests.deleteQuest(questId)
    }
}
