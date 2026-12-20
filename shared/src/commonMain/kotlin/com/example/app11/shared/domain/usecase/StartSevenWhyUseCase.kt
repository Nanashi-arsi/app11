package com.example.app11.shared.domain.usecase

import com.example.app11.shared.domain.model.SevenWhySession
import com.example.app11.shared.domain.repository.SevenWhyRepository
import kotlinx.datetime.Instant
import kotlin.random.Random

/**
 * Начало сессии «7 почему»: создаёт черновик с пустыми ответами
 * и сохраняет его в [sessions]. Пустой вопрос — не начинаем (null).
 */
class StartSevenWhyUseCase(private val sessions: SevenWhyRepository) {

    operator fun invoke(question: String, now: Long): SevenWhySession? {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return null
        val session = SevenWhySession(
            id = Random.nextLong().toULong().toString(16),
            question = trimmed,
            answers = List(SevenWhySession.REQUIRED_ANSWERS) { "" },
            conclusion = null,
            createdAt = Instant.fromEpochMilliseconds(now)
        )
        sessions.create(session)
        return session
    }
}
