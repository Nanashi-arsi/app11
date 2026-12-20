package com.example.app11.shared.domain.repository

import com.example.app11.shared.domain.model.SevenWhySession

/**
 * Хранилище сессий рефлексии «7 почему» (модуль 7).
 */
interface SevenWhyRepository {
    /** Создать сессию или перезаписать существующую (так черновик сохраняет ответы). */
    fun create(session: SevenWhySession)

    fun get(id: String): SevenWhySession?

    /** Все сессии, новые сверху (по [SevenWhySession.createdAt]). */
    fun list(): List<SevenWhySession>

    fun delete(id: String)
}
