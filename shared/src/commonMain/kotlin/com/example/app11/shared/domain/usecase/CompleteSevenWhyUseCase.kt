package com.example.app11.shared.domain.usecase

import com.example.app11.shared.domain.gamification.GameEvent
import com.example.app11.shared.domain.gamification.GamificationEngine
import com.example.app11.shared.domain.model.GainResult
import com.example.app11.shared.domain.model.SevenWhySession
import com.example.app11.shared.domain.repository.GameTransaction
import com.example.app11.shared.domain.repository.SevenWhyRepository

/**
 * Завершение сессии «7 почему»: сохраняет ответы (обрезанные) и вывод,
 * эмитит [GameEvent.ReflectionDone] внутри транзакции (за него движок
 * начисляет XP) и возвращает [GainResult].
 *
 * Требования: все [SevenWhySession.REQUIRED_ANSWERS] ответов непустые,
 * иначе [IllegalArgumentException]; пустой вывод сохраняется как null.
 */
class CompleteSevenWhyUseCase(
    private val sessions: SevenWhyRepository,
    private val engine: GamificationEngine,
    private val tx: GameTransaction
) {

    operator fun invoke(session: SevenWhySession, conclusion: String?, now: Long): GainResult {
        require(session.answers.size == SevenWhySession.REQUIRED_ANSWERS) {
            "нужно ${SevenWhySession.REQUIRED_ANSWERS} ответов, а записано ${session.answers.size}"
        }
        require(session.answers.all { it.isNotBlank() }) {
            "нужно ${SevenWhySession.REQUIRED_ANSWERS} непустых ответов"
        }
        val finished = session.copy(
            answers = session.answers.map { it.trim() },
            conclusion = conclusion?.trim()?.takeIf { it.isNotEmpty() }
        )
        sessions.create(finished)
        return tx.run {
            engine.emit(GameEvent.ReflectionDone(moduleId = "7", depth = SevenWhySession.REQUIRED_ANSWERS, now = now))
        }
    }
}
