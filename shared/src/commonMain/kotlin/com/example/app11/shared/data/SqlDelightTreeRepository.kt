package com.example.app11.shared.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.example.app11.shared.db.App11Database
import com.example.app11.shared.db.Tree_branch as TreeBranchRow
import com.example.app11.shared.domain.model.TreeBranch
import com.example.app11.shared.domain.repository.TreeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Ветви дерева «Духовное состояние» (таблица tree_branch) поверх SQLDelight. */
class SqlDelightTreeRepository(private val db: App11Database) : TreeRepository {

    private val queries = db.tree_branchQueries

    override fun observeBranches(): Flow<List<TreeBranch>> =
        queries.selectAll().asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { it.toDomain() } }

    override fun getBranch(id: String): TreeBranch? =
        queries.selectById(id).executeAsOneOrNull()?.toDomain()

    override fun saveBranch(b: TreeBranch) {
        queries.upsert(branchId = b.branchId, tasksDone = b.tasksDone.toLong())
    }

    override fun totalBranchTasks(): Int =
        queries.totalTasks().executeAsOne().toInt()

    override fun insertBranchIfAbsent(b: TreeBranch) {
        queries.insertIfAbsent(branchId = b.branchId, tasksDone = b.tasksDone.toLong())
    }
}

private fun TreeBranchRow.toDomain(): TreeBranch = TreeBranch(
    branchId = branchId,
    tasksDone = tasksDone.toInt()
)
