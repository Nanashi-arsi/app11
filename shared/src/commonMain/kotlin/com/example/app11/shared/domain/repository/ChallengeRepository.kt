package com.example.app11.shared.domain.repository

import com.example.app11.shared.domain.model.Challenge
import kotlinx.coroutines.flow.Flow

/** «Невозможный дейлик» — испытание на 30+ дней (таблица challenge). */
interface ChallengeRepository {

    /** Активный (незавершённый) челлендж или null. */
    fun observeChallenge(): Flow<Challenge?>

    fun getActiveChallenge(): Challenge?

    /** Последняя дата отметки в любом челлендже (включая завершённые). */
    fun lastChallengeCheckDate(): String?

    fun countChallenges(): Int

    fun insertChallenge(c: Challenge): Long

    fun updateChallenge(c: Challenge)

    fun deleteChallenge(c: Challenge)
}
