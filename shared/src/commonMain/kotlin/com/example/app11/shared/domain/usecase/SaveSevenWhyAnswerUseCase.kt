package com.example.app11.shared.domain.usecase

import com.example.app11.shared.domain.model.SevenWhySession
import com.example.app11.shared.domain.repository.SevenWhyRepository

/**
 * Запись ответа в черновик: обновляет `answers[index]` (обрезая пробелы)
 * и сохраняет сессию. Индекс вне 0..6 — null, сессия не меняется.
 */
class SaveSevenWhyAnswerUseCase(private val sessions: SevenWhyRepository) {

    operator fun invoke(session: SevenWhySession, index: Int, answer: String): SevenWhySession? {
        if (index !in 0 until SevenWhySession.REQUIRED_ANSWERS) return null
        val updated = session.answers.toMutableList().also { it[index] = answer.trim() }
        val copy = session.copy(answers = updated)
        sessions.create(copy)
        return copy
    }
}
