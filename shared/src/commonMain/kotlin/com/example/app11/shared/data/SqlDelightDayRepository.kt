package com.example.app11.shared.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.example.app11.shared.db.App11Database
import com.example.app11.shared.db.Day_log as DayLogRow
import com.example.app11.shared.domain.model.DayLog
import com.example.app11.shared.domain.repository.DayRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** История дней для календаря (таблица day_log) поверх SQLDelight. */
class SqlDelightDayRepository(private val db: App11Database) : DayRepository {

    private val queries = db.day_logQueries

    override fun observeDayLogs(): Flow<List<DayLog>> =
        queries.selectAll().asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { it.toDomain() } }

    override fun getDayLog(date: String): DayLog? =
        queries.selectByDate(date).executeAsOneOrNull()?.toDomain()

    override fun countDayLogs(): Int =
        queries.countAll().executeAsOne().toInt()

    override fun saveDayLog(l: DayLog) {
        queries.upsert(date = l.date, total = l.total.toLong(), done = l.done.toLong())
    }
}

private fun DayLogRow.toDomain(): DayLog = DayLog(
    date = date,
    total = total.toInt(),
    done = done.toInt()
)
