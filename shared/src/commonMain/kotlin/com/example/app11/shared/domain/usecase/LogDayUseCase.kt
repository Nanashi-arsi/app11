package com.example.app11.shared.domain.usecase

import com.example.app11.shared.domain.gamification.GameEvent
import com.example.app11.shared.domain.gamification.GamificationEngine
import com.example.app11.shared.domain.model.DayLog
import com.example.app11.shared.domain.model.UnfinishedTask
import com.example.app11.shared.domain.repository.ChallengeRepository
import com.example.app11.shared.domain.repository.DayRepository
import com.example.app11.shared.domain.repository.GameTransaction
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.repository.TaskRepository
import com.example.app11.shared.domain.time.nowMillis
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Смена игрового дня (вызывается при запуске, при возвращении в приложение и в полночь).
 *
 * 1. Если сегодня СТРОГО позже даты последнего сброса, начался новый день.
 *    Если дату перевели назад, ничего не происходит (защита от накрутки).
 * 2. Достраиваем календарь за пропущенные дни (красные дни).
 * 3. Незакрытые вчерашние дейлики отправляем в архив «Невыполненные».
 * 4. Снимаем галочки у всех дейликов.
 * 5. «Системная ошибка»: если вчера были дейлики, но не выполнено ничего
 *    (ни дейлик, ни отметка в челлендже), ставим флаг errorPending.
 * 6. Эмитим [GameEvent.DayLogged] в [GamificationEngine].
 */
class LogDayUseCase(
    private val profile: ProfileRepository,
    private val tasks: TaskRepository,
    private val days: DayRepository,
    private val challenges: ChallengeRepository,
    private val engine: GamificationEngine,
    private val tx: GameTransaction
) {
    operator fun invoke(today: LocalDate, now: Long = nowMillis()) {
        tx.run<Unit> {
            val p = profile.getProgress() ?: return@run

            // Самый первый день: просто запоминаем дату, ошибки быть не может
            val lastReset = p.lastResetDate
            if (lastReset == null) {
                profile.saveProgress(p.copy(lastResetDate = today.toString()))
                engine.emit(GameEvent.DayLogged(today, now))
                return@run
            }
            val last: LocalDate = LocalDate.parse(lastReset)
            // Тот же день или дату перевели назад: ничего не делаем
            if (today <= last) return@run

            // Достраиваем календарь: каждый день с прошлого сброса по вчера, если для него нет записи.
            // Задачи были, а записи нет → в тот день ничего не выполнялось (красный день).
            var d = last
            var guard = 0                       // защита от бесконечного цикла
            while (d < today && guard < 400) {
                val ds = d.toString()
                if (days.getDayLog(ds) == null) {
                    val total = tasks.countTasksStartedBy(ds)
                    if (total > 0) days.saveDayLog(DayLog(ds, total, 0))
                }
                d = d.plus(1, DateTimeUnit.DAY)
                guard++
            }

            val yesterday = today.minus(1, DateTimeUnit.DAY).toString()

            // Незакрытые вчерашние дейлики отправляем в архив «Невыполненные».
            // Задачи, которые стартовали только сегодня, сюда не попадают.
            tasks.getVisibleTasks(yesterday).filter { !it.isDone }.forEach { t ->
                tasks.insertUnfinished(
                    UnfinishedTask(
                        title = t.title, note = t.note, type = t.type, branch = t.branch,
                        difficulty = t.difficulty, minutes = t.minutes, missedDate = yesterday
                    )
                )
            }

            tasks.resetAllDone()

            val hadTasksYesterday = tasks.countTasksStartedBy(yesterday) > 0
            // Активностью считаем и выполненный дейлик, и отметку в челлендже:
            // день, в который игрок отмечал только челлендж, — не «ничего не сделано».
            val didSomethingYesterday = p.lastCompletionDate == yesterday ||
                    challenges.lastChallengeCheckDate() == yesterday
            val systemError = hadTasksYesterday && !didSomethingYesterday

            profile.saveProgress(
                p.copy(
                    lastResetDate = today.toString(),
                    // если флаг уже стоял (игрок не закрыл диалог), не сбрасываем его
                    errorPending = p.errorPending || systemError
                )
            )
            engine.emit(GameEvent.DayLogged(today, now))
        }
    }
}
