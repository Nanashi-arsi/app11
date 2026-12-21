package com.example.app11.shared.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.example.app11.shared.db.App11Database
import com.example.app11.shared.db.Daily_task as DailyTaskRow
import com.example.app11.shared.db.Unfinished_task as UnfinishedTaskRow
import com.example.app11.shared.domain.model.Branch
import com.example.app11.shared.domain.model.DailyTask
import com.example.app11.shared.domain.model.TaskType
import com.example.app11.shared.domain.model.UnfinishedTask
import com.example.app11.shared.domain.repository.TaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Дейлики (daily_task) и архив невыполненных (unfinished_task) поверх SQLDelight. */
class SqlDelightTaskRepository(private val db: App11Database) : TaskRepository {

    private val queries = db.daily_taskQueries
    private val unfinished = db.unfinished_taskQueries

    // ===================== Дейлики =====================

    override fun observeTasks(): Flow<List<DailyTask>> =
        queries.selectAll().asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { it.toDomain() } }

    override fun getVisibleTasks(today: String): List<DailyTask> =
        queries.selectVisible(today).executeAsList().map { it.toDomain() }

    override fun countTasksStartedBy(date: String): Int =
        queries.countStartedBy(date).executeAsOne().toInt()

    override fun getTask(id: Long): DailyTask? =
        queries.selectById(id).executeAsOneOrNull()?.toDomain()

    override fun countTasks(): Int =
        queries.countAll().executeAsOne().toInt()

    override fun insertTask(t: DailyTask): Long = db.transactionWithResult {
        queries.insert(
            title = t.title,
            note = t.note,
            type = t.type.name,
            branch = t.branch.name,
            difficulty = t.difficulty.toLong(),
            minutes = t.minutes.toLong(),
            xpBase = t.xpBase.toLong(),
            startDate = t.startDate,
            isDone = t.isDone
        )
        queries.lastInsertId().executeAsOne()
    }

    override fun updateTask(t: DailyTask) = db.transaction {
        queries.updateById(
            title = t.title,
            note = t.note,
            type = t.type.name,
            branch = t.branch.name,
            difficulty = t.difficulty.toLong(),
            minutes = t.minutes.toLong(),
            xpBase = t.xpBase.toLong(),
            startDate = t.startDate,
            isDone = t.isDone,
            id = t.id
        )
    }

    override fun deleteTask(t: DailyTask) = db.transaction {
        queries.deleteById(t.id)
    }

    override fun resetAllDone() = db.transaction {
        queries.resetAllDone()
    }

    // ===================== Архив «Невыполненные» =====================

    override fun observeUnfinished(): Flow<List<UnfinishedTask>> =
        unfinished.selectAllOrdered().asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { it.toDomain() } }

    override fun insertUnfinished(u: UnfinishedTask): Long = db.transactionWithResult {
        unfinished.insert(
            title = u.title,
            note = u.note,
            type = u.type.name,
            branch = u.branch.name,
            difficulty = u.difficulty.toLong(),
            minutes = u.minutes.toLong(),
            missedDate = u.missedDate
        )
        unfinished.lastInsertId().executeAsOne()
    }

    override fun deleteUnfinished(u: UnfinishedTask) {
        unfinished.deleteById(u.id)
    }

    override fun clearUnfinished() {
        unfinished.clearAll()
    }
}

private fun DailyTaskRow.toDomain(): DailyTask = DailyTask(
    id = id,
    title = title,
    note = note,
    type = TaskType.valueOf(type),
    branch = Branch.valueOf(branch),
    difficulty = difficulty.toInt(),
    minutes = minutes.toInt(),
    xpBase = xpBase.toInt(),
    startDate = startDate,
    isDone = isDone
)

private fun UnfinishedTaskRow.toDomain(): UnfinishedTask = UnfinishedTask(
    id = id,
    title = title,
    note = note,
    type = TaskType.valueOf(type),
    branch = Branch.valueOf(branch),
    difficulty = difficulty.toInt(),
    minutes = minutes.toInt(),
    missedDate = missedDate
)
