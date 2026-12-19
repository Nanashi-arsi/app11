package com.example.app11.shared.domain.usecase

import com.example.app11.shared.domain.gamification.GameEvent
import com.example.app11.shared.domain.gamification.GamificationEngine
import com.example.app11.shared.domain.model.GainResult
import com.example.app11.shared.domain.model.Lang
import com.example.app11.shared.domain.repository.ChallengeRepository
import com.example.app11.shared.domain.repository.GameTransaction
import com.example.app11.shared.domain.repository.ProfileRepository
import kotlinx.datetime.LocalDate

/**
 * Кнопка «Отметить день» в челлендже. В сутки можно нажать один раз.
 * Сравнение с последней отметкой идёт через «<=», поэтому перевод даты назад
 * (вчера, позавчера) не даёт отметить один и тот же день повторно.
 *
 * Прогресс ветви и награда за завершение — в [GamificationEngine] по событию
 * [GameEvent.ChallengeCheckedIn]; сценарий добавляет только текстовое сообщение.
 */
class CheckInChallengeUseCase(
    private val profile: ProfileRepository,
    private val challenges: ChallengeRepository,
    private val engine: GamificationEngine,
    private val tx: GameTransaction
) {
    operator fun invoke(today: LocalDate, now: Long, lang: Lang = Lang.EN): GainResult = tx.run {
        val c = challenges.getActiveChallenge() ?: return@run GainResult()
        val todayStr = today.toString()
        if (todayStr < c.startDate)
            return@run GainResult(
                note = lang.t("[ERROR]: challenge has not started yet", "[ERROR]: испытание ещё не началось")
            )
        val last = c.lastCheckDate
        if (last != null && todayStr <= last)
            return@run GainResult(
                note = lang.t("[INFO]: today is already checked in", "[INFO]: сегодня день уже отмечен")
            )
        profile.getProgress() ?: return@run GainResult()

        val done = c.daysDone + 1
        val finished = done >= c.durationDays
        val updated = c.copy(daysDone = done, lastCheckDate = todayStr, isCompleted = finished)
        challenges.updateChallenge(updated)

        val gain = engine.emit(GameEvent.ChallengeCheckedIn(updated, today, now))
        if (!finished) return@run gain.copy(
            note = lang.t("[CHALLENGE]: day $done of ${c.durationDays}", "[CHALLENGE]: день $done из ${c.durationDays}")
        )
        gain.copy(
            note = lang.t(
                "[CHALLENGE COMPLETE]: the impossible is done",
                "[CHALLENGE COMPLETE]: невозможное выполнено"
            )
        )
    }
}
