package com.example.app11.shared.domain.usecase

import com.example.app11.shared.domain.model.Branch
import com.example.app11.shared.domain.model.DailyTask
import com.example.app11.shared.domain.model.TaskType
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.repository.TaskRepository
import com.example.app11.shared.domain.rules.GameRules

/** Правка дейлика: опыт пересчитывается по формуле. Выполненный сегодня дейлик не правим. */
class UpdateTaskUseCase(
    private val profile: ProfileRepository,
    private val tasks: TaskRepository
) {
    operator fun invoke(
        task: DailyTask, title: String, note: String, type: TaskType, branch: Branch,
        difficulty: Int, minutes: Int
    ) {
        if (task.isDone) return
        val p = profile.getProgress() ?: return
        val xp = GameRules.dailyXp(type, difficulty, minutes, p.level)
        tasks.updateTask(
            task.copy(
                title = title.trim(), note = note.trim(), type = type, branch = branch,
                difficulty = difficulty, minutes = minutes, xpBase = xp
            )
        )
    }
}
