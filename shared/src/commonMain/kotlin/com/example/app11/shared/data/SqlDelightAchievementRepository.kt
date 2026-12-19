package com.example.app11.shared.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.example.app11.shared.db.App11Database
import com.example.app11.shared.db.Achievement as AchievementRow
import com.example.app11.shared.domain.model.Achievement
import com.example.app11.shared.domain.repository.AchievementRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Факты получения ачивок (таблица achievement) поверх SQLDelight. */
class SqlDelightAchievementRepository(private val db: App11Database) : AchievementRepository {

    private val queries = db.achievementQueries

    override fun observeAchievements(): Flow<List<Achievement>> =
        queries.selectAll().asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { it.toDomain() } }

    override fun getAchievementIds(): List<String> =
        queries.selectIds().executeAsList()

    override fun countAchievements(): Int =
        queries.countAll().executeAsOne().toInt()

    override fun insertAchievement(a: Achievement) {
        queries.insertIgnore(id = a.id, unlockedAt = a.unlockedAt)
    }
}

private fun AchievementRow.toDomain(): Achievement = Achievement(
    id = id,
    unlockedAt = unlockedAt
)
