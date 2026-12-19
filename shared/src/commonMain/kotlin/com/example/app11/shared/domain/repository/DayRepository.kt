package com.example.app11.shared.domain.repository

import com.example.app11.shared.domain.model.DayLog
import kotlinx.coroutines.flow.Flow

/** Дневник по дням для календаря (таблица day_log: дата → сколько задач было/выполнено). */
interface DayRepository {

    fun observeDayLogs(): Flow<List<DayLog>>

    fun getDayLog(date: String): DayLog?

    fun countDayLogs(): Int

    /** Вставить или обновить итог дня. */
    fun saveDayLog(l: DayLog)
}
