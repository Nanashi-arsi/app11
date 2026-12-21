package com.example.app11.shared.domain.model

import kotlinx.datetime.Instant

/**
 * Сессия рефлексии «7 почему» (модуль 7): вопрос, ровно [REQUIRED_ANSWERS]
 * ответов и итоговый вывод.
 */
data class SevenWhySession(
    val id: String,
    val question: String,
    /** Ровно [REQUIRED_ANSWERS] строк; пустая строка — ответ ещё не записан. */
    val answers: List<String>,
    /** Итоговый вывод; null — пока не заполнен. */
    val conclusion: String?,
    val createdAt: Instant
) {
    companion object {
        /** Глубина рефлексии: «7 почему». */
        const val REQUIRED_ANSWERS = 7
    }
}
