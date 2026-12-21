package com.example.app11.shared.domain.usecase

import com.example.app11.shared.domain.gamification.GamificationEngine
import com.example.app11.shared.domain.model.SevenWhySession
import com.example.app11.shared.domain.model.UserProgress
import com.example.app11.shared.domain.repository.InMemorySevenWhyRepository
import com.example.app11.shared.domain.rules.GameRules
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Кейсы модуля 7 («7 почему») на in-memory репозитории (commonTest).
 */
class SevenWhyUseCasesTest {

    private val sessions = InMemorySevenWhyRepository()
    private val store = InMemoryGameStore()
    private val engine = GamificationEngine(profile = store, achievements = store, tree = store, tasks = store)
    private val start = StartSevenWhyUseCase(sessions)
    private val answer = SaveSevenWhyAnswerUseCase(sessions)
    private val complete = CompleteSevenWhyUseCase(sessions, engine, store)

    private val now = 1_800_000_000_000L

    private fun answeredSession(): SevenWhySession {
        var s = start("Почему я опаздываю?", now)!!
        for (i in 0 until SevenWhySession.REQUIRED_ANSWERS) {
            s = answer(s, i, "причина $i")!!
        }
        return s
    }

    @Test
    fun start_createsDraftWithSevenEmptyAnswers() {
        assertNull(start("   ", now), "пустой вопрос — не начинаем")

        val s = start("  Почему опаздываю?  ", now)!!
        assertEquals("Почему опаздываю?", s.question)
        assertEquals(SevenWhySession.REQUIRED_ANSWERS, s.answers.size)
        assertTrue(s.answers.all { it.isEmpty() })
        assertNull(s.conclusion)
        assertEquals(Instant.fromEpochMilliseconds(now), s.createdAt)
        assertEquals(s, sessions.get(s.id), "черновик сохранён в репозиторий")
    }

    @Test
    fun saveAnswer_updatesAndPersists() {
        val s = start("Вопрос", now)!!

        val updated = answer(s, 2, "  настоящая причина  ")!!
        assertEquals("настоящая причина", updated.answers[2])
        assertEquals("", updated.answers[0])
        assertEquals(updated, sessions.get(s.id), "ответ сохранён")

        assertNull(answer(s, -1, "x"), "индекс вне диапазона — не пишем")
        assertNull(answer(s, SevenWhySession.REQUIRED_ANSWERS, "x"), "индекс вне диапазона — не пишем")
        assertEquals(updated, sessions.get(s.id), "сессия не изменилась")
    }

    @Test
    fun complete_requiresSevenNonBlankAnswers() {
        val s = start("Вопрос", now)!!

        var partial = s
        for (i in 0 until 6) partial = answer(partial, i, "ответ $i")!!
        assertFailsWith<IllegalArgumentException> { complete(partial, "вывод", now) }

        var almost = answer(partial, 6, "")!! // седьмой ответ пустой
        assertFailsWith<IllegalArgumentException> { complete(almost, null, now) }

        assertEquals(almost, sessions.get(s.id), "незавершённая сессия не тронута")
    }

    @Test
    fun complete_persistsConclusionAndAwardsXp() {
        store.saveProgress(UserProgress(level = 1))

        val s = answeredSession()
        val gain = complete(s, "  Вывод: не сплю ночью  ", now)

        // ReflectionDone обработан: XP начислен, транзакция выполнена
        assertEquals(GameRules.REFLECTION_XP.toLong(), gain.xp)
        assertEquals(1, gain.newLevel)      // 70 < requiredXp(1) = 100 — уровень не растёт
        assertEquals(0, gain.levelsGained)
        assertEquals(1, store.transactions)

        val saved = sessions.get(s.id)!!
        assertEquals("Вывод: не сплю ночью", saved.conclusion)
        assertTrue(saved.answers.all { it.isNotBlank() })

        val p = store.getProgress()!!
        assertEquals(GameRules.REFLECTION_XP.toLong(), p.currentXp)
        assertEquals(GameRules.REFLECTION_XP.toLong(), p.totalXp)
        assertEquals(1, p.level)
    }

    @Test
    fun complete_blankConclusionStoredAsNull() {
        store.saveProgress(UserProgress(level = 1))
        val s = answeredSession()
        complete(s, "   ", now)
        assertNull(sessions.get(s.id)!!.conclusion)
    }

    @Test
    fun complete_withoutProfileReturnsNoGain() {
        val s = answeredSession()
        val gain = complete(s, "вывод", now)
        assertEquals(0, gain.xp, "профиля нет — XP некуда начислить")
        assertEquals("вывод", sessions.get(s.id)!!.conclusion, "сессия всё равно сохранена")
    }
}
