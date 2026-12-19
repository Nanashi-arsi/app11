package com.example.app11.shared.domain.repository

import com.example.app11.shared.domain.model.TreeBranch
import kotlinx.coroutines.flow.Flow

/** Ветви дерева «Духовное состояние» (таблица tree_branch). */
interface TreeRepository {

    fun observeBranches(): Flow<List<TreeBranch>>

    fun getBranch(id: String): TreeBranch?

    /** Вставить или обновить ветвь. */
    fun saveBranch(b: TreeBranch)

    /** Суммарный прогресс по всем ветвям (признак непустого профиля). */
    fun totalBranchTasks(): Int

    /** Создать ветвь при первом запуске; если уже есть — ничего не делать (INSERT OR IGNORE). */
    fun insertBranchIfAbsent(b: TreeBranch)
}
