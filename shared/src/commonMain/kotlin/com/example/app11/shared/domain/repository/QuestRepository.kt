package com.example.app11.shared.domain.repository

import com.example.app11.shared.domain.model.Quest
import kotlinx.coroutines.flow.Flow

/** Хранилище ежедневных квестов / цепочек (3–7 дней). */
interface QuestRepository {
    fun observeQuests(): Flow<List<Quest>>
    fun getQuests(): List<Quest>
    fun getActiveQuests(): List<Quest>
    fun getQuestById(id: Long): Quest?
    fun insertQuest(q: Quest): Long
    fun updateQuest(q: Quest)
    fun deleteQuest(id: Long)
}
