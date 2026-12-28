package com.example.app11.shared.domain.usecase

import com.example.app11.shared.domain.model.Achievement
import com.example.app11.shared.domain.model.Appearance
import com.example.app11.shared.domain.model.Challenge
import com.example.app11.shared.domain.model.DailyTask
import com.example.app11.shared.domain.model.DayEvent
import com.example.app11.shared.domain.model.DayLog
import com.example.app11.shared.domain.model.Mbti
import com.example.app11.shared.domain.model.Quest
import com.example.app11.shared.domain.model.TreeBranch
import com.example.app11.shared.domain.model.UnfinishedTask
import com.example.app11.shared.domain.model.UserProgress
import com.example.app11.shared.domain.repository.AchievementRepository
import com.example.app11.shared.domain.repository.ChallengeRepository
import com.example.app11.shared.domain.repository.DayRepository
import com.example.app11.shared.domain.repository.GameTransaction
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.repository.QuestRepository
import com.example.app11.shared.domain.repository.TaskRepository
import com.example.app11.shared.domain.repository.TreeRepository
import com.example.app11.shared.domain.rules.GameRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory реализация всех репозиториев для commonTest.
 * Транзакция здесь «псевдо»: блок просто выполняется, но считается счётчик.
 */
class InMemoryGameStore :
    ProfileRepository, TaskRepository, DayRepository, AchievementRepository,
    ChallengeRepository, TreeRepository, QuestRepository, GameTransaction {

    private val progressFlow = MutableStateFlow<UserProgress?>(null)
    private val tasksFlow = MutableStateFlow<List<DailyTask>>(emptyList())
    private val unfinishedFlow = MutableStateFlow<List<UnfinishedTask>>(emptyList())
    private val dayLogsFlow = MutableStateFlow<List<DayLog>>(emptyList())
    private val dayEventsFlow = MutableStateFlow<List<DayEvent>>(emptyList())
    private val achievementsFlow = MutableStateFlow<List<Achievement>>(emptyList())
    private val challengeFlow = MutableStateFlow<Challenge?>(null)
    private val branchesFlow = MutableStateFlow<List<TreeBranch>>(emptyList())

    private var nextTaskId = 1L
    private var nextUnfinishedId = 1L
    private var nextChallengeId = 1L
    private var nextDayEventId = 1L

    var transactions: Int = 0
        private set

    // Удобные снимки состояния для проверок в тестах
    val tasks: List<DailyTask> get() = tasksFlow.value
    val unfinished: List<UnfinishedTask> get() = unfinishedFlow.value
    val dayLogs: List<DayLog> get() = dayLogsFlow.value
    val branches: List<TreeBranch> get() = branchesFlow.value

    override fun <T> run(block: () -> T): T {
        transactions++
        return block()
    }

    // ===================== ProfileRepository =====================
    override fun observeProgress(): Flow<UserProgress?> = progressFlow
    override fun getProgress(): UserProgress? = progressFlow.value
    override fun saveProgress(p: UserProgress) { progressFlow.value = p }

    override fun setAppearance(a: Appearance) {
        val p = progressFlow.value ?: return
        progressFlow.value = p.copy(
            gender = a.gender, skinColor = a.skinColor,
            hairColor = GameRules.normalizeAvatarColor(a.hairColor, GameRules.HAIR_COLOR_DEFAULT),
            hairStyle = a.hairStyle, eyeStyle = a.eyeStyle, mouthStyle = a.mouthStyle,
            accessory = a.accessory,
            outfitColor = GameRules.normalizeAvatarColor(a.outfitColor, GameRules.OUTFIT_COLOR_DEFAULT),
            outfitType = GameRules.normalizeOutfitType(a.outfitType),
            nickname = GameRules.normalizeNickname(a.nickname),
            avatarChosen = true
        )
    }

    override fun setTheme(themeId: String): Boolean {
        val p = progressFlow.value ?: return false
        if (!GameRules.isThemeUnlocked(themeId, p.perfectDays)) return false
        progressFlow.value = p.copy(activeTheme = themeId)
        return true
    }

    override fun setMbti(type: String) {
        val p = progressFlow.value ?: return
        if (type in Mbti.ALL) progressFlow.value = p.copy(mbtiType = type)
    }

    override fun setAvatarStarColor(id: String) {
        val p = progressFlow.value ?: return
        progressFlow.value = p.copy(avatarStarColor = GameRules.normalizeStarColor(id))
    }

    override fun dismissError() {
        val p = progressFlow.value ?: return
        if (p.errorPending) progressFlow.value = p.copy(errorPending = false)
    }

    override fun clearExpiredBuff(now: Long) {
        val p = progressFlow.value ?: return
        if (p.buffExpiryTime != 0L && !GameRules.isBuffActive(p.buffExpiryTime, now)) {
            progressFlow.value = p.copy(buffExpiryTime = 0L)
        }
    }

    // ===================== TaskRepository =====================
    override fun observeTasks(): Flow<List<DailyTask>> = tasksFlow
    override fun getVisibleTasks(today: String): List<DailyTask> =
        tasksFlow.value.filter { it.startDate <= today }
    override fun countTasksStartedBy(date: String): Int =
        tasksFlow.value.count { it.startDate <= date }
    override fun getTask(id: Long): DailyTask? = tasksFlow.value.find { it.id == id }
    override fun countTasks(): Int = tasksFlow.value.size

    override fun insertTask(t: DailyTask): Long {
        val id = if (t.id != 0L) t.id else nextTaskId++
        if (id >= nextTaskId) nextTaskId = id + 1
        tasksFlow.value = tasksFlow.value + t.copy(id = id)
        return id
    }

    override fun updateTask(t: DailyTask) {
        tasksFlow.value = tasksFlow.value.map { if (it.id == t.id) t else it }
    }

    override fun deleteTask(t: DailyTask) {
        tasksFlow.value = tasksFlow.value.filterNot { it.id == t.id }
    }

    override fun resetAllDone() {
        tasksFlow.value = tasksFlow.value.map { it.copy(isDone = false) }
    }

    override fun observeUnfinished(): Flow<List<UnfinishedTask>> = unfinishedFlow

    override fun insertUnfinished(u: UnfinishedTask): Long {
        val id = nextUnfinishedId++
        unfinishedFlow.value = unfinishedFlow.value + u.copy(id = id)
        return id
    }

    override fun deleteUnfinished(u: UnfinishedTask) {
        unfinishedFlow.value = unfinishedFlow.value.filterNot { it.id == u.id }
    }

    override fun clearUnfinished() { unfinishedFlow.value = emptyList() }

    // ===================== DayRepository =====================
    override fun observeDayLogs(): Flow<List<DayLog>> = dayLogsFlow
    override fun getDayLog(date: String): DayLog? = dayLogsFlow.value.find { it.date == date }
    override fun countDayLogs(): Int = dayLogsFlow.value.size

    override fun saveDayLog(l: DayLog) {
        dayLogsFlow.value = dayLogsFlow.value.filterNot { it.date == l.date } + l
    }

    override fun setDayClosed(date: String, isClosed: Boolean) {
        val current = getDayLog(date)
        saveDayLog(DayLog(date = date, total = current?.total ?: 0, done = current?.done ?: 0, isClosed = isClosed))
    }

    override fun observeDayEvents(date: String): Flow<List<DayEvent>> =
        dayEventsFlow.map { list -> list.filter { it.date == date } }

    override fun getDayEvents(date: String): List<DayEvent> =
        dayEventsFlow.value.filter { it.date == date }

    override fun insertDayEvent(e: DayEvent): Long {
        val id = nextDayEventId++
        dayEventsFlow.value = dayEventsFlow.value + e.copy(id = id)
        return id
    }

    override fun updateDayEvent(e: DayEvent) {
        dayEventsFlow.value = dayEventsFlow.value.map { if (it.id == e.id) e else it }
    }

    override fun deleteDayEvent(id: Long) {
        dayEventsFlow.value = dayEventsFlow.value.filterNot { it.id == id }
    }

    // ===================== AchievementRepository =====================
    override fun observeAchievements(): Flow<List<Achievement>> = achievementsFlow
    override fun getAchievementIds(): List<String> = achievementsFlow.value.map { it.id }
    override fun countAchievements(): Int = achievementsFlow.value.size

    override fun insertAchievement(a: Achievement) {
        if (achievementsFlow.value.none { it.id == a.id }) {
            achievementsFlow.value = achievementsFlow.value + a
        }
    }

    // ===================== ChallengeRepository =====================
    // Как и в Room-DAO: активный — только незавершённый, но счётчик и последняя отметка
    // помнят и завершённые/удалённые челленджи.
    private var challengeRows = 0
    private var lastCheckDateAny: String? = null

    override fun observeChallenge(): Flow<Challenge?> = challengeFlow
    override fun getActiveChallenge(): Challenge? = challengeFlow.value
    override fun lastChallengeCheckDate(): String? = lastCheckDateAny
    override fun countChallenges(): Int = challengeRows

    override fun insertChallenge(c: Challenge): Long {
        val id = nextChallengeId++
        challengeRows++
        if (c.lastCheckDate != null) lastCheckDateAny = c.lastCheckDate
        challengeFlow.value = c.copy(id = id)
        return id
    }

    override fun updateChallenge(c: Challenge) {
        if (c.lastCheckDate != null) lastCheckDateAny = c.lastCheckDate
        if (c.isCompleted) challengeFlow.value = null else challengeFlow.value = c
    }

    override fun deleteChallenge(c: Challenge) {
        if (challengeFlow.value?.id == c.id) challengeFlow.value = null
    }

    // ===================== TreeRepository =====================
    override fun observeBranches(): Flow<List<TreeBranch>> = branchesFlow
    override fun getBranch(id: String): TreeBranch? = branchesFlow.value.find { it.branchId == id }

    override fun saveBranch(b: TreeBranch) {
        branchesFlow.value = branchesFlow.value.filterNot { it.branchId == b.branchId } + b
    }

    override fun totalBranchTasks(): Int = branchesFlow.value.sumOf { it.tasksDone }

    override fun insertBranchIfAbsent(b: TreeBranch) {
        if (branchesFlow.value.none { it.branchId == b.branchId }) {
            branchesFlow.value = branchesFlow.value + b
        }
    }

    // ===================== QuestRepository =====================
    private val questsFlow = MutableStateFlow<List<Quest>>(emptyList())
    private var nextQuestId = 1L

    override fun observeQuests(): Flow<List<Quest>> = questsFlow
    override fun getQuests(): List<Quest> = questsFlow.value
    override fun getActiveQuests(): List<Quest> = questsFlow.value.filter { !it.completed && !it.failed }
    override fun getQuestById(id: Long): Quest? = questsFlow.value.find { it.id == id }

    override fun insertQuest(q: Quest): Long {
        val id = nextQuestId++
        questsFlow.value = questsFlow.value + q.copy(id = id)
        return id
    }

    override fun updateQuest(q: Quest) {
        questsFlow.value = questsFlow.value.map { if (it.id == q.id) q else it }
    }

    override fun deleteQuest(id: Long) {
        questsFlow.value = questsFlow.value.filterNot { it.id == id }
    }
}
