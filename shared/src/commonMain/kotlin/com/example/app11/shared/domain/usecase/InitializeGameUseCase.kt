package com.example.app11.shared.domain.usecase

import com.example.app11.shared.domain.model.Branch
import com.example.app11.shared.domain.model.TreeBranch
import com.example.app11.shared.domain.model.UserProgress
import com.example.app11.shared.domain.repository.GameTransaction
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.repository.TreeRepository

/** Первый запуск: создаём игрока и ветви дерева, если их ещё нет. */
class InitializeGameUseCase(
    private val profile: ProfileRepository,
    private val tree: TreeRepository,
    private val tx: GameTransaction
) {
    operator fun invoke() = tx.run {
        if (profile.getProgress() == null) profile.saveProgress(UserProgress())
        Branch.entries.forEach { tree.insertBranchIfAbsent(TreeBranch(it.name)) }
    }
}
