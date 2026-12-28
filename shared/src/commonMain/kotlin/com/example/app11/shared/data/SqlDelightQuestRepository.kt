package com.example.app11.shared.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.example.app11.shared.db.App11Database
import com.example.app11.shared.db.Quest as QuestRow
import com.example.app11.shared.domain.model.Quest
import com.example.app11.shared.domain.repository.QuestRepository
import com.example.app11.shared.domain.rules.GameRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Квесты / цепочки (quest) поверх SQLDelight. */
class SqlDelightQuestRepository(private val db: App11Database) : QuestRepository {

    private val queries = db.questQueries

    override fun observeQuests(): Flow<List<Quest>> =
        queries.selectAll().asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { it.toDomain() } }

    override fun getQuests(): List<Quest> =
        queries.selectAll().executeAsList().map { it.toDomain() }

    override fun getActiveQuests(): List<Quest> =
        queries.selectActive().executeAsList().map { it.toDomain() }

    override fun getQuestById(id: Long): Quest? =
        queries.selectById(id).executeAsOneOrNull()?.toDomain()

    override fun insertQuest(q: Quest): Long = db.transactionWithResult {
        queries.insert(
            title = q.title.trim(),
            description = q.description.trim(),
            lengthDays = GameRules.normalizeQuestLength(q.lengthDays).toLong(),
            targetPerDay = GameRules.normalizeQuestTarget(q.targetPerDay).toLong(),
            startDate = q.startDate,
            daysCompleted = q.daysCompleted.toLong(),
            lastProgressDate = q.lastProgressDate,
            completed = q.completed,
            failed = q.failed,
            rewardXp = q.rewardXp,
            createdAt = q.createdAt
        )
        queries.lastInsertId().executeAsOne()
    }

    override fun updateQuest(q: Quest) {
        queries.updateById(
            title = q.title.trim(),
            description = q.description.trim(),
            lengthDays = GameRules.normalizeQuestLength(q.lengthDays).toLong(),
            targetPerDay = GameRules.normalizeQuestTarget(q.targetPerDay).toLong(),
            startDate = q.startDate,
            daysCompleted = q.daysCompleted.toLong(),
            lastProgressDate = q.lastProgressDate,
            completed = q.completed,
            failed = q.failed,
            rewardXp = q.rewardXp,
            id = q.id
        )
    }

    override fun deleteQuest(id: Long) {
        queries.deleteById(id)
    }
}

private fun QuestRow.toDomain(): Quest = Quest(
    id = id,
    title = title,
    description = description,
    lengthDays = GameRules.normalizeQuestLength(lengthDays.toInt()),
    targetPerDay = GameRules.normalizeQuestTarget(targetPerDay.toInt()),
    startDate = startDate,
    daysCompleted = daysCompleted.toInt().coerceAtLeast(0),
    lastProgressDate = lastProgressDate,
    completed = completed,
    failed = failed,
    rewardXp = rewardXp.coerceAtLeast(0L),
    createdAt = createdAt
)
