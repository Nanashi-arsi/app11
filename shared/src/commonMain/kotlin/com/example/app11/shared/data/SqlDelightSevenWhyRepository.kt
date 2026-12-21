package com.example.app11.shared.data

import com.example.app11.shared.db.App11Database
import com.example.app11.shared.db.Seven_why_session as SevenWhyRow
import com.example.app11.shared.domain.model.SevenWhySession
import com.example.app11.shared.domain.repository.SevenWhyRepository
import kotlinx.datetime.Instant
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * SQLDelight-реализация [SevenWhyRepository]: answers хранится как JSON-массив
 * строк, created_at — ISO-8601 (Instant.toString / Instant.parse).
 */
class SqlDelightSevenWhyRepository(private val db: App11Database) : SevenWhyRepository {

    private val queries = db.seven_why_sessionQueries

    override fun create(session: SevenWhySession) = db.transaction {
        queries.insert(
            id = session.id,
            question = session.question,
            answers = Json.encodeToString(session.answers),
            conclusion = session.conclusion,
            created_at = session.createdAt.toString()
        )
    }

    override fun get(id: String): SevenWhySession? = queries.selectById(id).executeAsOneOrNull()?.toDomain()

    override fun list(): List<SevenWhySession> = queries.selectAll().executeAsList().map { it.toDomain() }

    override fun delete(id: String) = db.transaction {
        queries.deleteById(id)
    }
}

private fun SevenWhyRow.toDomain(): SevenWhySession = SevenWhySession(
    id = id,
    question = question,
    answers = Json.decodeFromString(answers),
    conclusion = conclusion,
    createdAt = Instant.parse(created_at)
)
