package com.example.app11.shared.domain.repository

import com.example.app11.shared.domain.model.DayEvent
import com.example.app11.shared.domain.model.DayLog
import kotlinx.coroutines.flow.Flow

/** Дневник по дням и события календаря (таблицы day_log и day_event). */
interface DayRepository {

    fun observeDayLogs(): Flow<List<DayLog>>

    fun getDayLog(date: String): DayLog?

    fun countDayLogs(): Int

    /** Вставить или обновить итог дня. */
    fun saveDayLog(l: DayLog)

    /** Переключить блокировку дня, сохранив существующие счётчики задач. */
    fun setDayClosed(date: String, isClosed: Boolean)

    fun observeDayEvents(date: String): Flow<List<DayEvent>>

    fun getDayEvents(date: String): List<DayEvent>

    fun insertDayEvent(e: DayEvent): Long

    fun updateDayEvent(e: DayEvent)

    fun deleteDayEvent(id: Long)
}
