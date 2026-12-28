package com.example.app11.shared.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.example.app11.shared.db.App11Database
import com.example.app11.shared.db.Day_event as DayEventRow
import com.example.app11.shared.db.Day_log as DayLogRow
import com.example.app11.shared.domain.model.DayEvent
import com.example.app11.shared.domain.model.DayEventCategory
import com.example.app11.shared.domain.model.DayLog
import com.example.app11.shared.domain.model.Glyph
import com.example.app11.shared.domain.repository.DayRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** История дней и события календаря (day_log, day_event) поверх SQLDelight. */
class SqlDelightDayRepository(private val db: App11Database) : DayRepository {

    private val queries = db.day_logQueries
    private val eventQueries = db.day_eventQueries

    override fun observeDayLogs(): Flow<List<DayLog>> =
        queries.selectAll().asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { it.toDomain() } }

    override fun getDayLog(date: String): DayLog? =
        queries.selectByDate(date).executeAsOneOrNull()?.toDomain()

    override fun countDayLogs(): Int =
        queries.countAll().executeAsOne().toInt()

    override fun saveDayLog(l: DayLog) {
        queries.upsert(
            date = l.date,
            total = l.total.toLong(),
            done = l.done.toLong(),
            isClosed = l.isClosed
        )
    }

    override fun setDayClosed(date: String, isClosed: Boolean) {
        db.transaction {
            val current = getDayLog(date)
            queries.upsert(
                date = date,
                total = (current?.total ?: 0).toLong(),
                done = (current?.done ?: 0).toLong(),
                isClosed = isClosed
            )
        }
    }

    override fun observeDayEvents(date: String): Flow<List<DayEvent>> =
        eventQueries.selectByDate(date).asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { it.toDomain() } }

    override fun getDayEvents(date: String): List<DayEvent> =
        eventQueries.selectByDate(date).executeAsList().map { it.toDomain() }

    override fun insertDayEvent(e: DayEvent): Long = db.transactionWithResult {
        eventQueries.insert(
            date = e.date,
            title = e.title.trim(),
            description = e.description.trim(),
            time = e.time?.trim()?.takeIf { it.isNotEmpty() },
            icon = e.icon.name,
            category = e.category.name,
            createdAt = e.createdAt
        )
        eventQueries.lastInsertId().executeAsOne()
    }

    override fun updateDayEvent(e: DayEvent) {
        eventQueries.updateById(
            title = e.title.trim(),
            description = e.description.trim(),
            time = e.time?.trim()?.takeIf { it.isNotEmpty() },
            icon = e.icon.name,
            category = e.category.name,
            id = e.id
        )
    }

    override fun deleteDayEvent(id: Long) {
        eventQueries.deleteById(id)
    }
}

private fun DayLogRow.toDomain(): DayLog = DayLog(
    date = date,
    total = total.toInt(),
    done = done.toInt(),
    isClosed = isClosed
)

private fun DayEventRow.toDomain(): DayEvent = DayEvent(
    id = id,
    date = date,
    title = title,
    description = description,
    time = time,
    icon = Glyph.entries.firstOrNull { it.name == icon } ?: Glyph.CALENDAR,
    category = DayEventCategory.entries.firstOrNull { it.name == category } ?: DayEventCategory.GENERAL,
    createdAt = createdAt
)
