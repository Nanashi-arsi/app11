package com.example.app11.shared.domain.repository

import com.example.app11.shared.domain.model.DailyTask
import com.example.app11.shared.domain.model.UnfinishedTask
import kotlinx.coroutines.flow.Flow

/** Дейлики (daily_task) и архив невыполненных вовремя (unfinished_task). */
interface TaskRepository {

    fun observeTasks(): Flow<List<DailyTask>>

    /** Дейлики, которые уже «наступили» (ISO-даты можно сравнивать как строки). */
    fun getVisibleTasks(today: String): List<DailyTask>

    /** Сколько дейликов существовало к указанной дате (для «системной ошибки» и календаря). */
    fun countTasksStartedBy(date: String): Int

    fun getTask(id: Long): DailyTask?

    /** Сколько всего дейликов в базе (для проверки «чистого» профиля перед демо-режимом). */
    fun countTasks(): Int

    /** Возвращает id новой строки. */
    fun insertTask(t: DailyTask): Long

    fun updateTask(t: DailyTask)

    fun deleteTask(t: DailyTask)

    /** Новый день — снимаем галочки у всех дейликов. */
    fun resetAllDone()

    // ---------- Архив «Невыполненные» ----------
    fun observeUnfinished(): Flow<List<UnfinishedTask>>

    fun insertUnfinished(u: UnfinishedTask): Long

    fun deleteUnfinished(u: UnfinishedTask)

    fun clearUnfinished()
}
