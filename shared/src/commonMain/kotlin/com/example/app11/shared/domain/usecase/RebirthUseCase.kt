package com.example.app11.shared.domain.usecase

import com.example.app11.shared.domain.gamification.GameEvent
import com.example.app11.shared.domain.gamification.GamificationEngine
import com.example.app11.shared.domain.model.GainResult
import com.example.app11.shared.domain.model.Lang
import com.example.app11.shared.domain.repository.GameTransaction
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.rules.GameRules

/**
 * Перерождение — «перезагрузка системы».
 * Сбрасывает уровень и опыт, увеличивает rebirths (постоянный множитель растёт сам),
 * включает временный бафф на 7 дней и убирает «системную ошибку».
 * Ачивки, идеальные дни и серия сохраняются; ачивки за перерождение выдаёт
 * [GamificationEngine] по событию [GameEvent.RebirthPerformed].
 */
class RebirthUseCase(
    private val profile: ProfileRepository,
    private val engine: GamificationEngine,
    private val tx: GameTransaction
) {
    operator fun invoke(now: Long, lang: Lang = Lang.EN): GainResult = tx.run {
        val p = profile.getProgress() ?: return@run GainResult()
        val need = GameRules.rebirthLevel(p.rebirths)
        if (p.level < need) return@run GainResult(
            note = lang.t("[DENIED]: level $need required", "[DENIED]: нужен уровень $need")
        )

        val updated = p.copy(
            level = 1,
            currentXp = 0,
            rebirths = p.rebirths + 1,
            buffExpiryTime = GameRules.buffExpiryAfterRebirth(now),
            errorPending = false
        )
        profile.saveProgress(updated)
        engine.emit(GameEvent.RebirthPerformed(now)).copy(
            note = lang.t(
                "[SYSTEM REBOOT]: rebirth #${updated.rebirths} complete",
                "[SYSTEM REBOOT]: перерождение #${updated.rebirths} выполнено"
            )
        )
    }
}
