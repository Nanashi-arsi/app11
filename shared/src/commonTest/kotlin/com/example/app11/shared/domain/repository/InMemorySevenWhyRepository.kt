package com.example.app11.shared.domain.repository

import com.example.app11.shared.domain.model.SevenWhySession

/** In-memory реализация [SevenWhyRepository] для commonTest (upsert по id). */
class InMemorySevenWhyRepository : SevenWhyRepository {

    private val sessions = LinkedHashMap<String, SevenWhySession>()

    override fun create(session: SevenWhySession) {
        sessions[session.id] = session
    }

    override fun get(id: String): SevenWhySession? = sessions[id]

    override fun list(): List<SevenWhySession> =
        sessions.values.sortedWith(compareByDescending<SevenWhySession> { it.createdAt }.thenBy { it.id })

    override fun delete(id: String) {
        sessions.remove(id)
    }
}
