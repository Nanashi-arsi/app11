package com.example.app11.shared.domain.gamification

import com.example.app11.shared.domain.model.Achievement
import com.example.app11.shared.domain.model.AchievementCatalog
import com.example.app11.shared.domain.model.AchievementDef
import com.example.app11.shared.domain.model.Branch
import com.example.app11.shared.domain.model.GainResult
import com.example.app11.shared.domain.model.TreeBranch
import com.example.app11.shared.domain.model.UserProgress
import com.example.app11.shared.domain.repository.AchievementRepository
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.repository.TaskRepository
import com.example.app11.shared.domain.repository.TreeRepository
import com.example.app11.shared.domain.rules.GameRules

/**
 * Движок геймификации — единственное место, где начисляются XP, уровни и ачивки.
 *
 * Сценарии только меняют своё состояние и эмитят [GameEvent]; движок по событию
 * считает награду по правилам [GameRules], обновляет профиль, ветви дерева
 * и выдаёт заслуженные ачивки.
 *
 * Должен вызываться внутри транзакции [com.example.app11.shared.domain.repository.GameTransaction].
 */
class GamificationEngine(
    private val profile: ProfileRepository,
    private val achievements: AchievementRepository,
    private val tree: TreeRepository,
    private val tasks: TaskRepository
) {
    /** Обработать событие и вернуть награду для UI. */
    fun emit(event: GameEvent): GainResult = when (event) {
        is GameEvent.DayLogged -> onDayLogged()
        is GameEvent.TaskCompleted -> onTaskCompleted(event)
        is GameEvent.TaskDeleted -> onTaskDeleted(event)
        is GameEvent.ChallengeCheckedIn -> onChallengeCheckedIn(event)
        is GameEvent.ReflectionDone -> onReflectionDone(event)
        is GameEvent.RebirthPerformed -> onRebirth(event)
        is GameEvent.DemoDataFilled -> onDemoData(event)
        is GameEvent.QuestProgressed -> onQuestProgressed(event)
        is GameEvent.QuestCompleted -> onQuestCompleted(event)
    }

    // ======================= Обработчики событий =======================

    /** Смена дня сама по себе опыта и ачивок не даёт. */
    private fun onDayLogged(): GainResult = GainResult()

    private fun onTaskCompleted(event: GameEvent.TaskCompleted): GainResult {
        val p = profile.getProgress() ?: return GainResult()
        val todayStr = event.today.toString()

        addToBranch(event.task.branch, 1)

        // Идеальный день: задач достаточно, все выполнены, награду за сегодня ещё не выдавали
        val visible = tasks.getVisibleTasks(todayStr)
        val perfect = GameRules.isPerfectDay(visible.size, visible.all { it.isDone }) &&
                p.lastPerfectDate != todayStr

        // Серия дней: считаем по формуле из GameRules
        val newStreak = GameRules.nextStreak(
            p.streakDays, GameRules.daysSince(p.lastCompletionDate, todayStr)
        )

        // Опыт с баффами и серией (формула целиком в GameRules.finalXp)
        val achCount = achievements.getAchievementIds().size
        val taskXp = GameRules.finalXp(
            event.task.xpBase, p.rebirths, achCount, p.buffExpiryTime, event.now, newStreak
        )
        val bonusXp = if (perfect)
            GameRules.finalXp(
                GameRules.PERFECT_DAY_BONUS_XP, p.rebirths, achCount, p.buffExpiryTime, event.now, newStreak
            )
        else 0L

        var updated = p.copy(
            totalDailiesDone = p.totalDailiesDone + 1,
            lastCompletionDate = todayStr,       // нужно для серии и «системной ошибки»
            streakDays = newStreak,
            bestStreak = maxOf(p.bestStreak, newStreak)
        )
        var newThemes = emptyList<String>()
        if (perfect) {
            val newDays = p.perfectDays + 1
            updated = updated.copy(perfectDays = newDays, lastPerfectDate = todayStr)
            newThemes = newlyUnlockedThemes(p.perfectDays, newDays)
        }

        return applyXp(updated, taskXp + bonusXp, event.now).copy(
            perfectDay = perfect,
            perfectBonusXp = bonusXp,
            newThemes = newThemes,
            streak = if (newStreak > p.streakDays) newStreak else 0   // сообщение только при росте
        )
    }

    private fun onTaskDeleted(event: GameEvent.TaskDeleted): GainResult {
        val p = profile.getProgress() ?: return GainResult()
        val ds = event.today.toString()
        val visible = tasks.getVisibleTasks(ds)

        // После удаления невыполненного дейлика оставшиеся задачи могут сделать день идеальным
        val perfect = GameRules.isPerfectDay(visible.size, visible.all { it.isDone }) &&
                p.lastPerfectDate != ds
        if (!perfect) return GainResult()

        val newStreak = GameRules.nextStreak(
            p.streakDays, GameRules.daysSince(p.lastCompletionDate, ds)
        )
        val achCount = achievements.getAchievementIds().size
        val bonusXp = GameRules.finalXp(
            GameRules.PERFECT_DAY_BONUS_XP, p.rebirths, achCount, p.buffExpiryTime, event.now, newStreak
        )
        val newDays = p.perfectDays + 1
        val newThemes = newlyUnlockedThemes(p.perfectDays, newDays)

        return applyXp(p.copy(perfectDays = newDays, lastPerfectDate = ds), bonusXp, event.now).copy(
            perfectDay = true,
            perfectBonusXp = bonusXp,
            newThemes = newThemes
        )
    }

    private fun onChallengeCheckedIn(event: GameEvent.ChallengeCheckedIn): GainResult {
        val c = event.challenge
        addToBranch(c.branch, 1)             // каждый отмеченный день тоже «толстит» ветку

        // День засчитан, но испытание ещё идёт: только прогресс ветви, без опыта
        if (!c.isCompleted) return GainResult()

        val p = profile.getProgress() ?: return GainResult()
        val todayStr = event.today.toString()
        val achCount = achievements.getAchievementIds().size
        val streak = GameRules.activeStreak(
            p.streakDays, GameRules.daysSince(p.lastCompletionDate, todayStr)
        )
        // Челлендж пройден: большая награда (тоже с баффами и серией)
        val gained = GameRules.finalXp(
            c.rewardXp, p.rebirths, achCount, p.buffExpiryTime, event.now, streak
        )
        return applyXp(p.copy(challengesDone = p.challengesDone + 1), gained, event.now)
    }

    /** Награда за завершённую рефлексию «7 почему» (см. [GameRules.REFLECTION_XP]). */
    private fun onReflectionDone(event: GameEvent.ReflectionDone): GainResult {
        val p = profile.getProgress() ?: return GainResult()
        val gained = GameRules.finalXp(
            GameRules.REFLECTION_XP, p.rebirths, achievements.getAchievementIds().size, p.buffExpiryTime, event.now
        )
        return applyXp(p, gained, event.now)
    }

    /** После перерождения уровень уже сброшен сценарием — движок только выдаёт заслуженные ачивки. */
    private fun onRebirth(event: GameEvent.RebirthPerformed): GainResult {
        val p = profile.getProgress() ?: return GainResult()
        return GainResult(
            newLevel = p.level,
            newAchievements = unlockAchievements(p, event.now)
        )
    }

    /** Демо-профиль уже сохранён — выдаём все заслуженные ачивки. */
    private fun onDemoData(event: GameEvent.DemoDataFilled): GainResult {
        val p = profile.getProgress() ?: return GainResult()
        return GainResult(
            newLevel = p.level,
            newAchievements = unlockAchievements(p, event.now)
        )
    }

    /** Аддитивный XP за дневной шаг квеста (существующие формулы не меняются). */
    private fun onQuestProgressed(event: GameEvent.QuestProgressed): GainResult {
        val p = profile.getProgress() ?: return GainResult()
        return applyXp(p, GameRules.QUEST_STEP_XP, event.now)
    }

    /** Аддитивный XP за завершение квеста (существующие формулы не меняются). */
    private fun onQuestCompleted(event: GameEvent.QuestCompleted): GainResult {
        val p = profile.getProgress() ?: return GainResult()
        return applyXp(p, event.quest.rewardXp.coerceAtLeast(0L), event.now)
    }

    // ======================= Внутренние начисления =======================

    /** Начисляет итоговый XP, повышает уровни, сохраняет профиль и проверяет ачивки. */
    private fun applyXp(p: UserProgress, gained: Long, now: Long): GainResult {
        val r = GameRules.addXp(p.level, p.currentXp, gained)
        val updated = p.copy(
            level = r.level,
            currentXp = r.currentXp,
            totalXp = p.totalXp + gained,
            maxLevelEver = maxOf(p.maxLevelEver, r.level)
        )
        profile.saveProgress(updated)
        return GainResult(
            xp = gained,
            levelsGained = r.levelsGained,
            newLevel = r.level,
            newAchievements = unlockAchievements(updated, now)
        )
    }

    /** +n выполненных задач в ветви дерева. */
    private fun addToBranch(branch: Branch, n: Int) {
        val b = tree.getBranch(branch.name) ?: TreeBranch(branch.name)
        tree.saveBranch(b.copy(tasksDone = b.tasksDone + n))
    }

    /**
     * Проходим по каталогу: новые заслуженные ачивки записываем в БД.
     * Удалять ачивки код не умеет, поэтому потерять их нельзя.
     */
    private fun unlockAchievements(p: UserProgress, now: Long): List<AchievementDef> {
        val have = achievements.getAchievementIds().toSet()
        val fresh = AchievementCatalog.all.filter { it.id !in have && it.check(p) }
        fresh.forEach { achievements.insertAchievement(Achievement(it.id, now)) }
        return fresh
    }

    /** Какие темы открылись именно сейчас (открывались за идеальные дни). */
    private fun newlyUnlockedThemes(oldPerfectDays: Int, newPerfectDays: Int): List<String> =
        listOf(GameRules.THEME_MATRIX, GameRules.THEME_AMBER).filter {
            !GameRules.isThemeUnlocked(it, oldPerfectDays) &&
                    GameRules.isThemeUnlocked(it, newPerfectDays)
        }
}
