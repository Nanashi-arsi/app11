package com.example.app11.shared.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.example.app11.shared.db.App11Database
import com.example.app11.shared.db.Challenge as ChallengeRow
import com.example.app11.shared.domain.model.Branch
import com.example.app11.shared.domain.model.Challenge
import com.example.app11.shared.domain.repository.ChallengeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** «Невозможный дейлик» (таблица challenge) поверх SQLDelight. */
class SqlDelightChallengeRepository(private val db: App11Database) : ChallengeRepository {

    private val queries = db.challengeQueries

    override fun observeChallenge(): Flow<Challenge?> =
        queries.selectActive().asFlow()
            .mapToOneOrNull(Dispatchers.Default)
            .map { it?.toDomain() }

    override fun getActiveChallenge(): Challenge? =
        queries.selectActive().executeAsOneOrNull()?.toDomain()

    override fun lastChallengeCheckDate(): String? =
        queries.lastCheckDate().executeAsOne().lastCheckDate

    override fun countChallenges(): Int =
        queries.countAll().executeAsOne().toInt()

    override fun insertChallenge(c: Challenge): Long = db.transactionWithResult {
        queries.insert(
            title = c.title,
            branch = c.branch.name,
            durationDays = c.durationDays.toLong(),
            daysDone = c.daysDone.toLong(),
            startDate = c.startDate,
            lastCheckDate = c.lastCheckDate,
            rewardXp = c.rewardXp.toLong(),
            isCompleted = c.isCompleted
        )
        queries.lastInsertId().executeAsOne()
    }

    override fun updateChallenge(c: Challenge) = db.transaction {
        queries.updateById(
            title = c.title,
            branch = c.branch.name,
            durationDays = c.durationDays.toLong(),
            daysDone = c.daysDone.toLong(),
            startDate = c.startDate,
            lastCheckDate = c.lastCheckDate,
            rewardXp = c.rewardXp.toLong(),
            isCompleted = c.isCompleted,
            id = c.id
        )
    }

    override fun deleteChallenge(c: Challenge) = db.transaction {
        queries.deleteById(c.id)
    }
}

private fun ChallengeRow.toDomain(): Challenge = Challenge(
    id = id,
    title = title,
    branch = Branch.valueOf(branch),
    durationDays = durationDays.toInt(),
    daysDone = daysDone.toInt(),
    startDate = startDate,
    lastCheckDate = lastCheckDate,
    rewardXp = rewardXp.toInt(),
    isCompleted = isCompleted
)
