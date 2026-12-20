package com.example.app11.shared.domain.repository

import com.example.app11.shared.domain.model.SevenWhySession
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Round-trip репозитория сессий «7 почему» на in-memory реализации
 * (SQLDelight-вариант проверяется в SqlDelightRepositoriesTest).
 */
class SevenWhyRepositoryTest {

    private val repo = InMemorySevenWhyRepository()

    private fun session(
        id: String,
        createdAt: Long,
        question: String = "Вопрос",
        answers: List<String> = List(SevenWhySession.REQUIRED_ANSWERS) { "" },
        conclusion: String? = null
    ) = SevenWhySession(
        id = id,
        question = question,
        answers = answers,
        conclusion = conclusion,
        createdAt = Instant.fromEpochMilliseconds(createdAt)
    )

    @Test
    fun createAndGet_roundTrip() {
        val s = session("a1", 1_000L, question = "Почему?", answers = List(7) { "ответ $it" }, conclusion = "вывод")
        repo.create(s)
        assertEquals(s, repo.get("a1"))
        assertEquals(listOf(s), repo.list())
    }

    @Test
    fun create_overwritesExistingSession() {
        val draft = session("a1", 1_000L)
        repo.create(draft)
        val withAnswer = draft.copy(answers = draft.answers.toMutableList().also { it[0] = "причина" }.toList())
        repo.create(withAnswer)
        assertEquals(withAnswer, repo.get("a1"))
        assertEquals(1, repo.list().size)
    }

    @Test
    fun list_isOrderedByCreatedAtDescending() {
        val old = session("old", 1_000L)
        val middle = session("middle", 2_000L)
        val fresh = session("fresh", 3_000L)
        repo.create(middle)
        repo.create(old)
        repo.create(fresh)
        assertEquals(listOf("fresh", "middle", "old"), repo.list().map { it.id })
    }

    @Test
    fun delete_removesSession() {
        val s = session("a1", 1_000L)
        repo.create(s)
        repo.delete("a1")
        assertNull(repo.get("a1"))
        assertTrue(repo.list().isEmpty())
        repo.delete("missing") // отсутствующий id — не ошибка
    }
}
