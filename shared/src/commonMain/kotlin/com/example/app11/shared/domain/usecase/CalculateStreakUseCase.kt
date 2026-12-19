package com.example.app11.shared.domain.usecase

import com.example.app11.shared.domain.model.UserProgress
import com.example.app11.shared.domain.rules.GameRules
import kotlinx.datetime.LocalDate

/**
 * Чистый расчёт серии дней для экрана:
 *  - activeStreak — серия, которую показываем (пропущенный день её «сжигает»);
 *  - nextStreak — какой она станет после выполнения дейлика сегодня;
 *  - multiplier — множитель серии к опыту;
 *  - atRisk — вчера выполняли, сегодня ещё нет.
 */
class CalculateStreakUseCase {

    data class StreakInfo(
        val activeStreak: Int,
        val nextStreak: Int,
        val multiplier: Double,
        val atRisk: Boolean
    )

    operator fun invoke(progress: UserProgress, today: LocalDate): StreakInfo {
        val daysSince = GameRules.daysSince(progress.lastCompletionDate, today.toString())
        val active = GameRules.activeStreak(progress.streakDays, daysSince)
        return StreakInfo(
            activeStreak = active,
            nextStreak = GameRules.nextStreak(progress.streakDays, daysSince),
            multiplier = GameRules.streakMultiplier(active),
            atRisk = GameRules.streakAtRisk(active, daysSince)
        )
    }
}
