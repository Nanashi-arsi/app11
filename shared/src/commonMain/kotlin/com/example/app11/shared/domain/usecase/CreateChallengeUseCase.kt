package com.example.app11.shared.domain.usecase

import com.example.app11.shared.domain.model.Branch
import com.example.app11.shared.domain.model.Challenge
import com.example.app11.shared.domain.repository.ChallengeRepository
import com.example.app11.shared.domain.repository.GameTransaction
import com.example.app11.shared.domain.rules.GameRules
import kotlinx.datetime.LocalDate

/**
 * Запуск «невозможного дейлика». true — если испытание создано:
 * дней не меньше минимума и активного испытания ещё нет.
 */
class CreateChallengeUseCase(
    private val challenges: ChallengeRepository,
    private val tx: GameTransaction
) {
    operator fun invoke(title: String, branch: Branch, days: Int, today: LocalDate): Boolean = tx.run {
        if (days < GameRules.CHALLENGE_MIN_DAYS) return@run false
        if (challenges.getActiveChallenge() != null) return@run false   // активный уже есть
        challenges.insertChallenge(
            Challenge(
                title = title.trim(), branch = branch, durationDays = days,
                startDate = today.toString(),
                rewardXp = GameRules.challengeReward(days)
            )
        )
        true
    }
}

/** Отмена испытания (если, например, ошиблись с числом дней). */
class AbandonChallengeUseCase(
    private val challenges: ChallengeRepository,
    private val tx: GameTransaction
) {
    operator fun invoke() = tx.run {
        challenges.getActiveChallenge()?.let { challenges.deleteChallenge(it) }
    }
}
