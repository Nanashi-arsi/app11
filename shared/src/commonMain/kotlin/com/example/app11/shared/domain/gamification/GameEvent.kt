package com.example.app11.shared.domain.gamification

import com.example.app11.shared.domain.model.Challenge
import com.example.app11.shared.domain.model.DailyTask
import com.example.app11.shared.domain.model.Quest
import kotlinx.datetime.LocalDate

/**
 * События домена для геймификации.
 *
 * Сценарии (use cases) меняют своё состояние (дейлики, календарь, челленджи) и эмитят
 * событие в [GamificationEngine]; сами XP, уровни и ачивки не считают.
 *
 * Событие SkillLearned из ТЗ здесь нет: в «11» нет изучения навыков — их нечем эмитить.
 * ReflectionDone эмитит модуль 7 («7 почему») при завершении сессии.
 */
sealed interface GameEvent {
    /** Момент события (epoch ms). */
    val now: Long

    /** Начался новый игровой день (после сброса галочек и архивации вчерашних задач). */
    data class DayLogged(val today: LocalDate, override val now: Long) : GameEvent

    /** Дейлик выполнен; [task] уже сохранён с `isDone = true` и пересчитанным `xpBase`. */
    data class TaskCompleted(
        val task: DailyTask,
        val today: LocalDate,
        override val now: Long
    ) : GameEvent

    /** Дейлик удалён; в БД его уже нет. */
    data class TaskDeleted(
        val today: LocalDate,
        override val now: Long
    ) : GameEvent

    /**
     * День в челлендже отмечен; [challenge] уже сохранён.
     * Если `challenge.isCompleted == true` — это был последний день, челлендж пройден.
     */
    data class ChallengeCheckedIn(
        val challenge: Challenge,
        val today: LocalDate,
        override val now: Long
    ) : GameEvent

    /** Завершённая рефлексия «7 почему»: [moduleId] — номер модуля, [depth] — глубина (7). */
    data class ReflectionDone(val moduleId: String, val depth: Int, override val now: Long) : GameEvent

    /** Игрок переродился; профиль уже сохранён со сброшенным уровнем и опытом. */
    data class RebirthPerformed(override val now: Long) : GameEvent

    /** Заполнены демо-данные; профиль уже сохранён. */
    data class DemoDataFilled(
        val today: LocalDate,
        override val now: Long
    ) : GameEvent

    /** Засчитан очередной день квеста (цепочка ещё идёт). */
    data class QuestProgressed(
        val quest: Quest,
        val today: LocalDate,
        override val now: Long
    ) : GameEvent

    /** Квест полностью выполнен. */
    data class QuestCompleted(
        val quest: Quest,
        val today: LocalDate,
        override val now: Long
    ) : GameEvent
}
