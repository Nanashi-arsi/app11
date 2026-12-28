package com.example.app11.shared.domain.usecase

import com.example.app11.shared.domain.model.Branch
import com.example.app11.shared.domain.model.DailyTask
import com.example.app11.shared.domain.model.TaskType
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.repository.TaskRepository
import com.example.app11.shared.domain.rules.GameRules
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** Создание дейлика из анкеты. Опыт считает GameRules, а не UI. */
class AddTaskUseCase(
    private val profile: ProfileRepository,
    private val tasks: TaskRepository
) {
    operator fun invoke(
        title: String, note: String, type: TaskType, branch: Branch,
        difficulty: Int, minutes: Int, today: LocalDate,
        startDate: LocalDate? = null
    ) {
        val p = profile.getProgress() ?: return
        val xp = GameRules.dailyXp(type, difficulty, minutes, p.level)
        // Если дата старта не задана вручную — используем правило по умолчанию из GameRules
        val start = startDate ?: if (GameRules.DAILY_APPEARS_NEXT_DAY)
            today.plus(1, DateTimeUnit.DAY) else today
        tasks.insertTask(
            DailyTask(
                title = title.trim(), note = note.trim(), type = type, branch = branch,
                difficulty = difficulty, minutes = minutes, xpBase = xp,
                startDate = start.toString()
            )
        )
    }
}
