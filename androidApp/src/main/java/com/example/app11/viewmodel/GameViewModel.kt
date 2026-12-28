package com.example.app11.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app11.data.StorageOptimizer
import com.example.app11.i18n.language
import com.example.app11.i18n.localizedTitle
import com.example.app11.reminder.ReminderScheduler
import com.example.app11.reminder.ReminderSettings
import com.example.app11.shared.domain.model.Achievement
import com.example.app11.shared.domain.model.Appearance
import com.example.app11.shared.domain.model.Branch
import com.example.app11.shared.domain.model.Challenge
import com.example.app11.shared.domain.model.DailyTask
import com.example.app11.shared.domain.model.DayEvent
import com.example.app11.shared.domain.model.DayEventCategory
import com.example.app11.shared.domain.model.DayLog
import com.example.app11.shared.domain.model.GainResult
import com.example.app11.shared.domain.model.Glyph
import com.example.app11.shared.domain.model.Lang
import com.example.app11.shared.domain.model.Quest
import com.example.app11.shared.domain.model.TaskType
import com.example.app11.shared.domain.model.UnfinishedTask
import com.example.app11.shared.domain.model.UserProgress
import com.example.app11.shared.domain.repository.AchievementRepository
import com.example.app11.shared.domain.repository.ChallengeRepository
import com.example.app11.shared.domain.repository.DayRepository
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.repository.QuestRepository
import com.example.app11.shared.domain.repository.TaskRepository
import com.example.app11.shared.domain.repository.TreeRepository
import com.example.app11.shared.domain.rules.GameRules
import com.example.app11.shared.domain.time.GameClock
import com.example.app11.shared.domain.usecase.AbandonChallengeUseCase
import com.example.app11.shared.domain.usecase.AddTaskUseCase
import com.example.app11.shared.domain.usecase.CheckInChallengeUseCase
import com.example.app11.shared.domain.usecase.CompleteTaskUseCase
import com.example.app11.shared.domain.usecase.CreateChallengeUseCase
import com.example.app11.shared.domain.usecase.CreateQuestUseCase
import com.example.app11.shared.domain.usecase.DeleteQuestUseCase
import com.example.app11.shared.domain.usecase.DeleteTaskUseCase
import com.example.app11.shared.domain.usecase.FillDemoDataUseCase
import com.example.app11.shared.domain.usecase.InitializeGameUseCase
import com.example.app11.shared.domain.usecase.LogDayUseCase
import com.example.app11.shared.domain.usecase.ProgressQuestUseCase
import com.example.app11.shared.domain.usecase.RebirthUseCase
import com.example.app11.shared.domain.usecase.ResetQuestUseCase
import com.example.app11.shared.domain.usecase.UpdateTaskUseCase
import com.example.app11.shared.module.Module11
import com.example.app11.shared.module.ModuleRegistry
import com.example.app11.widget.CalendarWidgetProvider
import com.example.app11.widget.TodayWidgetProvider
import com.example.app11.shared.module.ModuleUpdateResult
import com.example.app11.shared.module.SettingDescriptor
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** Разовые события для анимаций (показал и забыл). */
sealed interface UiEvent {
    data class XpGained(val amount: Long) : UiEvent
    data class LevelUp(val level: Int) : UiEvent
    data class AchievementUnlocked(val glyph: Glyph, val title: String) : UiEvent
}

/** Строка в блоке ACTIVE_BOOSTS. */
data class BoostInfo(
    val name: String,          // например "REBIRTH_BUFF"
    val bonusText: String,     // например "+20% XP"
    val timer: String?         // оставшееся время или null, если бафф вечный
)

/** Информация о теме для переключателя. */
data class ThemeInfo(val id: String, val unlocked: Boolean, val needDays: Int)

/**
 * Всё, что нужно экранам, в одном объекте.
 * Формулы тут не считаются, а берутся из GameRules (shared).
 */
data class GameUiState(
    val loaded: Boolean = false,                       // игрок прочитан из БД?
    val progress: UserProgress = UserProgress(),
    val todayStr: String = "",
    val todayTasks: List<DailyTask> = emptyList(),     // видимые сегодня, от лёгких к сложным
    val upcomingTasks: List<DailyTask> = emptyList(),  // ждут своей даты (их видно и можно удалить)
    val unfinishedTasks: List<UnfinishedTask> = emptyList(), // не выполненные вовремя (архив на «Планах»)
    val challenge: Challenge? = null,
    val quests: List<Quest> = emptyList(),
    val lang: Lang = Lang.EN,
    val unlocked: Map<String, Long> = emptyMap(),      // id ачивки → время получения
    val branches: Map<Branch, Int> = Branch.entries.associateWith { 0 },
    val requiredXp: Long = GameRules.requiredXp(1),
    val xpFraction: Float = 0f,
    val passiveMultiplier: Double = 1.0,
    val tempMultiplier: Double = 1.0,
    val totalMultiplier: Double = 1.0,
    val boosts: List<BoostInfo> = emptyList(),         // для блока ACTIVE_BOOSTS
    val themes: List<ThemeInfo> = emptyList(),
    val rebirthLevel: Int = GameRules.FIRST_REBIRTH_LEVEL,
    val canRebirth: Boolean = false,
    val nextPassiveMultiplier: Double = 1.1,
    val challengeMinDays: Int = GameRules.CHALLENGE_MIN_DAYS,
    val streak: Int = 0,                               // серия, которую показываем
    val bestStreak: Int = 0,
    val streakAtRisk: Boolean = false,                 // вчера выполняли, сегодня ещё нет
    val clockTampered: Boolean = false,                // системные часы переведены (игра идёт по реальному времени)
    val comboEnabled: Boolean = false,                 // опциональное комбо дня (выключено по умолчанию)
    val prestigeEnabled: Boolean = false,              // опциональное дерево престижа (выключено по умолчанию)
    val simpleMode: Boolean = false,                   // простой режим (оставляет только дейлики, календарь и XP-полосу)
    val showCharacter: Boolean = true,
    val showRebirth: Boolean = true,
    val showTree: Boolean = true,
    val showAlbums: Boolean = true,
    val showChallenges: Boolean = true,
    val showThemes: Boolean = true,
    val reduceMotion: Boolean = false
) {
    val characterVisible: Boolean get() = !simpleMode && showCharacter
    val rebirthVisible: Boolean get() = !simpleMode && showRebirth
    val treeVisible: Boolean get() = !simpleMode && showTree
    val albumsVisible: Boolean get() = !simpleMode && showAlbums
    val challengesVisible: Boolean get() = !simpleMode && showChallenges
    val themesVisible: Boolean get() = !simpleMode && showThemes
    val modulesVisible: Boolean get() = !simpleMode
}

/**
 * Единственная ViewModel игровых экранов. Все зависимости приходят из Koin:
 * репозитории и use cases — из :shared, часы/оптимизатор — Android-реализации.
 */
class GameViewModel(
    private val context: Context,
    private val clock: GameClock,
    private val profileRepo: ProfileRepository,
    private val taskRepo: TaskRepository,
    private val challengeRepo: ChallengeRepository,
    private val achievementRepo: AchievementRepository,
    private val treeRepo: TreeRepository,
    private val dayRepo: DayRepository,
    private val questRepo: QuestRepository,
    private val initGameUseCase: InitializeGameUseCase,
    private val logDayUseCase: LogDayUseCase,
    private val completeTaskUseCase: CompleteTaskUseCase,
    private val addTaskUseCase: AddTaskUseCase,
    private val deleteTaskUseCase: DeleteTaskUseCase,
    private val updateTaskUseCase: UpdateTaskUseCase,
    private val fillDemoDataUseCase: FillDemoDataUseCase,
    private val createChallengeUseCase: CreateChallengeUseCase,
    private val abandonChallengeUseCase: AbandonChallengeUseCase,
    private val checkInChallengeUseCase: CheckInChallengeUseCase,
    private val createQuestUseCase: CreateQuestUseCase,
    private val progressQuestUseCase: ProgressQuestUseCase,
    private val resetQuestUseCase: ResetQuestUseCase,
    private val deleteQuestUseCase: DeleteQuestUseCase,
    private val rebirthUseCase: RebirthUseCase,
    private val moduleRegistry: ModuleRegistry,
    private val optimizer: StorageOptimizer
) : ViewModel() {

    private val appContext: Context = context.applicationContext

    // Сегодняшняя игровая дата (меняется, когда наступает новый день)
    private val today = MutableStateFlow(clock.snapshot().today)

    // «Часы»: доверенное время, обновляется каждую секунду, пока есть временный бафф.
    // Благодаря этому таймер тикает, а сгоревший бафф пропадает с экрана сам.
    private val now = MutableStateFlow(clock.snapshot().trustedWallMs)

    // Признак, что системные часы переведены (показываем предупреждение на экране)
    private val tampered = MutableStateFlow(clock.snapshot().tampered)
    private var wasTampered = clock.snapshot().tampered

    // Выбранный язык интерфейса (EN/RU). Хранится в ModuleRegistry (ключ "language" модуля 11),
    // а не в "app11_settings": схема-driven настройки модульной платформы.
    private val lang = MutableStateFlow(moduleRegistry.language())

    // Опциональные механики и флаги видимости блоков (хранятся локально без смены схемы БД).
    private data class DisplayFlags(
        val comboEnabled: Boolean = GameRules.FEATURE_COMBO_DEFAULT,
        val prestigeEnabled: Boolean = GameRules.FEATURE_PRESTIGE_DEFAULT,
        val simpleMode: Boolean = false,
        val showCharacter: Boolean = true,
        val showRebirth: Boolean = true,
        val showTree: Boolean = true,
        val showAlbums: Boolean = true,
        val showChallenges: Boolean = true,
        val showThemes: Boolean = true,
        val reduceMotion: Boolean = false
    )

    private val featurePrefs = appContext.getSharedPreferences(FEATURE_PREFS, Context.MODE_PRIVATE)
    private val _displayFlags = MutableStateFlow(
        DisplayFlags(
            comboEnabled = featurePrefs.getBoolean(KEY_COMBO_ENABLED, GameRules.FEATURE_COMBO_DEFAULT),
            prestigeEnabled = featurePrefs.getBoolean(KEY_PRESTIGE_ENABLED, GameRules.FEATURE_PRESTIGE_DEFAULT),
            simpleMode = featurePrefs.getBoolean(KEY_SIMPLE_MODE, false),
            showCharacter = featurePrefs.getBoolean(KEY_SHOW_CHARACTER, true),
            showRebirth = featurePrefs.getBoolean(KEY_SHOW_REBIRTH, true),
            showTree = featurePrefs.getBoolean(KEY_SHOW_TREE, true),
            showAlbums = featurePrefs.getBoolean(KEY_SHOW_ALBUMS, true),
            showChallenges = featurePrefs.getBoolean(KEY_SHOW_CHALLENGES, true),
            showThemes = featurePrefs.getBoolean(KEY_SHOW_THEMES, true),
            reduceMotion = featurePrefs.getBoolean(KEY_REDUCE_MOTION, false)
        )
    )

    /** Сырые данные из БД: «живые» потоки, склеенные в один. */
    private data class Raw(
        val progress: UserProgress?, val tasks: List<DailyTask>, val challenge: Challenge?,
        val achievements: List<Achievement>, val branches: List<com.example.app11.shared.domain.model.TreeBranch>,
        val unfinished: List<UnfinishedTask>,
        val quests: List<Quest> = emptyList()
    )

    private val coreRaw: Flow<Raw> = combine(
        profileRepo.observeProgress(), taskRepo.observeTasks(), challengeRepo.observeChallenge(),
        achievementRepo.observeAchievements(), treeRepo.observeBranches()
    ) { p, t, c, a, b -> Raw(p, t, c, a, b, emptyList(), emptyList()) }

    private val raw: Flow<Raw> = combine(
        coreRaw, taskRepo.observeUnfinished(), questRepo.observeQuests()
    ) { r, u, q -> r.copy(unfinished = u, quests = q) }

    /** ГЛАВНОЕ СОСТОЯНИЕ. Экраны подписываются на него и просто рисуют. */
    val uiState: StateFlow<GameUiState> = combine(
        combine(raw, today, now, tampered, lang) { r, date, nowMs, isTampered, currentLang ->
            Tuple5(r, date, nowMs, isTampered, currentLang)
        },
        _displayFlags
    ) { (r, date, nowMs, isTampered, currentLang), flags ->
        val comboOn = flags.comboEnabled
        val prestigeOn = flags.prestigeEnabled
        val p = r.progress ?: UserProgress()
        val todayStr = date.toString()
        val achCount = r.achievements.size

        val passive = GameRules.passiveMultiplier(p.rebirths, achCount)
        val temp = GameRules.tempMultiplier(p.buffExpiryTime, nowMs)
        val buffOn = GameRules.isBuffActive(p.buffExpiryTime, nowMs)

        val daysSince = GameRules.daysSince(p.lastCompletionDate, todayStr)
        val streak = GameRules.activeStreak(p.streakDays, daysSince)
        val streakMult = GameRules.streakMultiplier(streak)
        val todayList = r.tasks.filter { it.startDate <= todayStr }.sortedBy { it.type.ordinal }
        val doneToday = todayList.count { it.isDone }
        val comboMult = GameRules.comboBonusMultiplier(doneToday, comboOn)
        val prestigeMult = GameRules.prestigePassiveMultiplier(p.rebirths, prestigeOn)

        // Блок ACTIVE_BOOSTS: вечный бонус всегда, временный и серия — пока действуют
        val boosts = buildList {
            add(BoostInfo("PASSIVE_MULTIPLIER", "+${GameRules.bonusPercent(passive)}% XP", null))
            if (buffOn) {
                add(BoostInfo(
                    "REBIRTH_BUFF", "+${GameRules.bonusPercent(temp)}% XP",
                    formatDuration(GameRules.buffRemainingMillis(p.buffExpiryTime, nowMs), currentLang)
                ))
            }
            if (streak > 0) {
                add(BoostInfo(
                    "STREAK_BONUS", "+${GameRules.bonusPercent(streakMult)}% XP",
                    currentLang.t("$streak days", "$streak дн.")
                ))
            }
            if (comboOn && comboMult > 1.0) {
                add(BoostInfo(
                    "COMBO_BONUS", "+${GameRules.comboBonusPercent(doneToday, true)}% XP",
                    currentLang.t("$doneToday today", "$doneToday за день")
                ))
            }
            if (prestigeOn && prestigeMult > 1.0) {
                add(BoostInfo(
                    "PRESTIGE_BONUS", "+${GameRules.prestigeBonusPercent(p.rebirths, true)}% XP",
                    null
                ))
            }
        }

        GameUiState(
            loaded = r.progress != null,
            progress = p,
            todayStr = todayStr,
            // ISO-даты ("2026-10-23") можно сравнивать как обычные строки
            todayTasks = todayList,
            upcomingTasks = r.tasks.filter { it.startDate > todayStr }
                .sortedWith(compareBy({ it.startDate }, { it.type.ordinal })),
            unfinishedTasks = r.unfinished,
            challenge = r.challenge,
            lang = currentLang,
            unlocked = r.achievements.associate { it.id to it.unlockedAt },
            branches = Branch.entries.associateWith { b ->
                r.branches.find { it.branchId == b.name }?.tasksDone ?: 0
            },
            requiredXp = GameRules.requiredXp(p.level),
            xpFraction = GameRules.xpFraction(p.currentXp, p.level),
            passiveMultiplier = passive,
            tempMultiplier = temp,
            totalMultiplier = passive * temp * streakMult * comboMult * prestigeMult,
            boosts = boosts,
            themes = listOf(
                GameRules.THEME_DEFAULT, GameRules.THEME_MATRIX, GameRules.THEME_AMBER,
                GameRules.THEME_OCEAN, GameRules.THEME_SUNSET, GameRules.THEME_MONO,
                GameRules.THEME_FOREST, GameRules.THEME_SUPER
            ).map {
                ThemeInfo(it, GameRules.isThemeUnlocked(it, p.perfectDays, p.challengesDone), GameRules.themeUnlockDays(it))
            },
            rebirthLevel = GameRules.rebirthLevel(p.rebirths),
            canRebirth = p.level >= GameRules.rebirthLevel(p.rebirths),
            nextPassiveMultiplier = GameRules.passiveMultiplier(p.rebirths + 1, achCount),
            challengeMinDays = GameRules.CHALLENGE_MIN_DAYS,
            quests = r.quests,
            streak = streak,
            bestStreak = p.bestStreak,
            streakAtRisk = GameRules.streakAtRisk(streak, daysSince),
            clockTampered = isTampered,
            comboEnabled = comboOn,
            prestigeEnabled = prestigeOn,
            simpleMode = flags.simpleMode,
            showCharacter = flags.showCharacter,
            showRebirth = flags.showRebirth,
            showTree = flags.showTree,
            showAlbums = flags.showAlbums,
            showChallenges = flags.showChallenges,
            showThemes = flags.showThemes,
            reduceMotion = flags.reduceMotion
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, GameUiState())

    private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)

    private fun updateFlag(key: String, value: Boolean, transform: DisplayFlags.() -> DisplayFlags) {
        featurePrefs.edit().putBoolean(key, value).apply()
        _displayFlags.value = _displayFlags.value.transform()
    }

    fun setComboEnabled(enabled: Boolean) = updateFlag(KEY_COMBO_ENABLED, enabled) { copy(comboEnabled = enabled) }
    fun setPrestigeEnabled(enabled: Boolean) = updateFlag(KEY_PRESTIGE_ENABLED, enabled) { copy(prestigeEnabled = enabled) }
    fun setSimpleMode(enabled: Boolean) = updateFlag(KEY_SIMPLE_MODE, enabled) { copy(simpleMode = enabled) }
    fun setShowCharacter(enabled: Boolean) = updateFlag(KEY_SHOW_CHARACTER, enabled) { copy(showCharacter = enabled) }
    fun setShowRebirth(enabled: Boolean) = updateFlag(KEY_SHOW_REBIRTH, enabled) { copy(showRebirth = enabled) }
    fun setShowTree(enabled: Boolean) = updateFlag(KEY_SHOW_TREE, enabled) { copy(showTree = enabled) }
    fun setShowAlbums(enabled: Boolean) = updateFlag(KEY_SHOW_ALBUMS, enabled) { copy(showAlbums = enabled) }
    fun setShowChallenges(enabled: Boolean) = updateFlag(KEY_SHOW_CHALLENGES, enabled) { copy(showChallenges = enabled) }
    fun setShowThemes(enabled: Boolean) = updateFlag(KEY_SHOW_THEMES, enabled) { copy(showThemes = enabled) }
    fun setReduceMotion(enabled: Boolean) = updateFlag(KEY_REDUCE_MOTION, enabled) { copy(reduceMotion = enabled) }

    /** История дней для календаря: дата → запись. */
    val dayLogs: StateFlow<Map<String, DayLog>> =
        dayRepo.observeDayLogs().map { list -> list.associateBy { it.date } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    fun observeDayEvents(dateIso: String): Flow<List<DayEvent>> =
        dayRepo.observeDayEvents(dateIso)

    fun toggleDayClosed(dateIso: String) {
        viewModelScope.launch {
            val closed = dayRepo.getDayLog(dateIso)?.isClosed ?: false
            dayRepo.setDayClosed(dateIso, !closed)
        }
    }

    fun addDayEvent(
        dateIso: String,
        title: String,
        description: String,
        time: String?,
        icon: Glyph,
        category: DayEventCategory
    ) {
        viewModelScope.launch {
            val l = lang.value
            if (dayRepo.getDayLog(dateIso)?.isClosed == true) {
                _messages.send(l.t("Day is locked. Reopen it to edit.", "День закрыт. Откройте его для правки."))
                return@launch
            }
            if (title.isBlank()) {
                _messages.send(l.t("Enter an event title", "Введите название события"))
                return@launch
            }
            dayRepo.insertDayEvent(
                DayEvent(
                    date = dateIso,
                    title = title.trim(),
                    description = description.trim(),
                    time = time?.trim()?.takeIf { it.isNotEmpty() },
                    icon = icon,
                    category = category,
                    createdAt = synced().trustedWallMs
                )
            )
        }
    }

    fun updateDayEvent(
        event: DayEvent,
        title: String,
        description: String,
        time: String?,
        icon: Glyph,
        category: DayEventCategory
    ) {
        viewModelScope.launch {
            val l = lang.value
            if (dayRepo.getDayLog(event.date)?.isClosed == true) {
                _messages.send(l.t("Day is locked. Reopen it to edit.", "День закрыт. Откройте его для правки."))
                return@launch
            }
            if (title.isBlank()) return@launch
            dayRepo.updateDayEvent(
                event.copy(
                    title = title.trim(),
                    description = description.trim(),
                    time = time?.trim()?.takeIf { it.isNotEmpty() },
                    icon = icon,
                    category = category
                )
            )
        }
    }

    fun deleteDayEvent(event: DayEvent) {
        viewModelScope.launch {
            val l = lang.value
            if (dayRepo.getDayLog(event.date)?.isClosed == true) {
                _messages.send(l.t("Day is locked. Reopen it to edit.", "День закрыт. Откройте его для правки."))
                return@launch
            }
            dayRepo.deleteDayEvent(event.id)
        }
    }

    // Текстовые сообщения («[PERFECT DAY]...»). MainActivity покажет их в Snackbar.
    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    // События для анимаций (+XP, LEVEL UP, ачивка)
    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            initGameUseCase()             // создаём игрока и ветви
            refreshDay()                  // проверяем новый день / системную ошибку
            while (true) {                // тикаем каждую секунду
                delay(1000)
                tick()
            }
        }
    }

    /**
     * Сверяет игровые часы с реально прошедшим временем.
     * Если системные часы перевели — сообщаем об этом и переключаем предупреждение.
     * Если наступил новый день — сначала запускаем смену дня.
     */
    private suspend fun synced(): GameClock.Snapshot {
        val snap = clock.sync()
        noteClockChange(snap)
        if (snap.today != today.value) refreshDay()
        return snap
    }

    private suspend fun noteClockChange(snap: GameClock.Snapshot) {
        tampered.value = snap.tampered
        if (snap.tampered == wasTampered) return
        wasTampered = snap.tampered
        if (snap.tampered) {
            _messages.send(lang.value.t(
                "System time was changed — the game runs on real elapsed time",
                "Системное время изменено — игра идёт по реальному времени"
            ))
        }
    }

    /** Один «тик» часов: обновляем время, ловим полночь, сжигаем бафф. */
    private suspend fun tick() {
        val snap = synced()
        val nowMs = snap.trustedWallMs
        val p = uiState.value.progress

        // Часы обновляем только пока есть временный бафф (чтобы не перерисовывать экран зря)
        if (p.buffExpiryTime != 0L) now.value = nowMs

        // Время баффа вышло: убираем его из БД
        if (p.buffExpiryTime != 0L && !GameRules.isBuffActive(p.buffExpiryTime, nowMs)) {
            profileRepo.clearExpiredBuff(nowMs)
        }
    }

    private fun refreshDay() {
        // Игровая дата — из часов с защитой от перевода времени (см. ClockGuard в :shared)
        val snap = clock.sync()
        tampered.value = snap.tampered
        if (snap.tampered != wasTampered) {
            wasTampered = snap.tampered
            if (snap.tampered) {
                viewModelScope.launch {
                    _messages.send(lang.value.t(
                        "System time was changed — the game runs on real elapsed time",
                        "Системное время изменено — игра идёт по реальному времени"
                    ))
                }
            }
        }
        val dayChanged = today.value != snap.today
        logDayUseCase(snap.today, snap.trustedWallMs)
        today.value = snap.today
        now.value = snap.trustedWallMs
        if (dayChanged) {
            TodayWidgetProvider.refreshAll(appContext)
            CalendarWidgetProvider.refreshAll(appContext)
        }
    }

    /** MainActivity вызывает при каждом возвращении в приложение. */
    fun onAppResumed() {
        viewModelScope.launch {
            refreshDay()
            TodayWidgetProvider.refreshAll(appContext)
            CalendarWidgetProvider.refreshAll(appContext)
        }
    }

    // ===================== Действия пользователя =====================

    fun completeDaily(task: DailyTask) {
        viewModelScope.launch {
            val snap = synced()
            val comboOn = _displayFlags.value.comboEnabled
            val prestigeOn = _displayFlags.value.prestigeEnabled
            val res = completeTaskUseCase(task.id, snap.today, snap.trustedWallMs)
            // При выключенных флагах никакие формулы и записи не затрагиваются.
            if ((comboOn || prestigeOn) && res.xp > 0L) {
                val p = profileRepo.getProgress()
                if (p != null) {
                    val doneToday = taskRepo.getVisibleTasks(snap.today.toString()).count { it.isDone }
                    val boosted = GameRules.applyOptionalBonuses(
                        res.xp, doneToday, p.rebirths, comboOn, prestigeOn
                    )
                    val extra = (boosted - res.xp).coerceAtLeast(0L)
                    if (extra > 0L) {
                        var newXp = p.currentXp + extra
                        var newLevel = p.level
                        while (newXp >= GameRules.requiredXp(newLevel)) {
                            newXp -= GameRules.requiredXp(newLevel)
                            newLevel += 1
                        }
                        profileRepo.saveProgress(
                            p.copy(
                                level = newLevel,
                                currentXp = newXp,
                                totalXp = p.totalXp + extra
                            )
                        )
                    }
                }
            }
            report(res)
            TodayWidgetProvider.refreshAll(appContext)
            CalendarWidgetProvider.refreshAll(appContext)
        }
    }

    fun createDaily(
        title: String, note: String, type: TaskType, branch: Branch,
        difficulty: Int, minutes: Int, startDateIso: String? = null
    ) {
        viewModelScope.launch {
            val l = lang.value
            if (title.isBlank()) {
                _messages.send(l.t("Enter a task name", "Введи название дейлика"))
                return@launch
            }
            val today = synced().today
            val explicitStart = startDateIso?.let {
                runCatching { LocalDate.parse(it) }.getOrNull()
            }
            addTaskUseCase(title, note, type, branch, difficulty, minutes, today, explicitStart)
            val msg = when {
                explicitStart == today -> l.t("Daily created for today", "Дейлик создан на сегодня")
                explicitStart != null && explicitStart > today -> l.t(
                    "Daily scheduled for ${explicitStart}",
                    "Дейлик запланирован на ${explicitStart}"
                )
                GameRules.DAILY_APPEARS_NEXT_DAY ->
                    l.t("Daily created, it will appear tomorrow", "Дейлик создан, появится завтра")
                else -> l.t("Daily created", "Дейлик создан")
            }
            _messages.send(msg)
        }
    }

    fun deleteDaily(task: DailyTask) {
        viewModelScope.launch {
            val snap = synced()
            report(deleteTaskUseCase(task, snap.today, snap.trustedWallMs))
        }
    }

    /** Правка дейлика из окна редактирования. */
    fun editDaily(
        task: DailyTask, title: String, note: String, type: TaskType, branch: Branch,
        difficulty: Int, minutes: Int
    ) {
        viewModelScope.launch {
            if (title.isBlank()) {
                _messages.send(lang.value.t("Enter a task name", "Введи название дейлика"))
                return@launch
            }
            updateTaskUseCase(task, title, note, type, branch, difficulty, minutes)
        }
    }

    /** Демо-данные для защиты (только на чистом профиле). */
    fun fillDemoData() {
        viewModelScope.launch {
            val l = lang.value
            val snap = synced()
            val ok = fillDemoDataUseCase(snap.today, snap.trustedWallMs)
            _messages.send(
                if (ok) l.t("Demo data added", "Демо-данные добавлены")
                else l.t("Available only on a clean profile", "Доступно только на чистом профиле")
            )
        }
    }

    /** Предпросмотр награды в анкете (до баффов). Формула в GameRules. */
    fun previewXp(type: TaskType, difficulty: Int, minutes: Int): Int =
        GameRules.dailyXp(type, difficulty, minutes, uiState.value.progress.level)

    /**
     * Сколько XP игрок реально получит за дейлик (с баффами и серией после выполнения).
     * Базовый опыт считается по ТЕКУЩЕМУ уровню: так же его пересчитает и use case
     * при выполнении, иначе после повышения уровня карточка показывала бы старое число.
     */
    fun displayXp(task: DailyTask): Long {
        val s = uiState.value
        val p = s.progress
        val snap = clock.snapshot()               // последний сверенный снимок (без записи на диск)
        val baseXp = GameRules.dailyXp(task.type, task.difficulty, task.minutes, p.level)
        val streakAfter = GameRules.nextStreak(
            p.streakDays, GameRules.daysSince(p.lastCompletionDate, snap.today.toString())
        )
        val base = GameRules.finalXp(
            baseXp, p.rebirths, s.unlocked.size, p.buffExpiryTime,
            snap.trustedWallMs, streakAfter
        )
        val doneTodayAfter = s.todayTasks.count { it.isDone } + if (task.isDone) 0 else 1
        return GameRules.applyOptionalBonuses(
            base, doneTodayAfter, p.rebirths, s.comboEnabled, s.prestigeEnabled
        )
    }

    fun createChallenge(title: String, branch: Branch, daysText: String) {
        viewModelScope.launch {
            val l = lang.value
            val days = daysText.toIntOrNull()
            when {
                title.isBlank() -> _messages.send(
                    l.t("Enter a challenge name", "Введи название испытания")
                )
                days == null || days < GameRules.CHALLENGE_MIN_DAYS ->
                    _messages.send(l.t(
                        "Minimum ${GameRules.CHALLENGE_MIN_DAYS} days",
                        "Минимум ${GameRules.CHALLENGE_MIN_DAYS} дней"
                    ))
                else -> {
                    val ok = createChallengeUseCase(title, branch, days, synced().today)
                    _messages.send(
                        if (ok) l.t("Challenge started", "Испытание запущено")
                        else l.t("A challenge is already active", "Одно испытание уже идёт")
                    )
                }
            }
        }
    }

    fun checkInChallenge() {
        viewModelScope.launch {
            val snap = synced()
            report(checkInChallengeUseCase(snap.today, snap.trustedWallMs, lang.value))
        }
    }

    fun abandonChallenge() {
        viewModelScope.launch {
            abandonChallengeUseCase()
            _messages.send(lang.value.t("Challenge aborted", "Испытание отменено"))
        }
    }

    fun createQuest(title: String, description: String, lengthDays: Int, targetPerDay: Int) {
        viewModelScope.launch {
            val l = lang.value
            val snap = synced()
            val created = createQuestUseCase(
                title = title,
                description = description,
                lengthDays = lengthDays,
                targetPerDay = targetPerDay,
                today = snap.today,
                now = snap.trustedWallMs
            )
            _messages.send(
                if (created != null) l.t("Quest started", "Квест запущен")
                else l.t("Enter a quest name", "Введи название квеста")
            )
        }
    }

    fun progressQuest(questId: Long) {
        viewModelScope.launch {
            val l = lang.value
            val snap = synced()
            val res = progressQuestUseCase(questId, snap.today, snap.trustedWallMs, requireTaskTarget = true)
            if (res.xp > 0L) {
                report(res)
            } else {
                _messages.send(l.t("Complete today's task target first", "Сначала выполни цель по задачам за сегодня"))
            }
        }
    }

    fun resetQuest(questId: Long) {
        viewModelScope.launch {
            val snap = synced()
            resetQuestUseCase.reset(questId, snap.today)
            _messages.send(lang.value.t("Quest reset", "Квест сброшен"))
        }
    }

    fun failQuest(questId: Long) {
        viewModelScope.launch {
            resetQuestUseCase.fail(questId)
        }
    }

    fun deleteQuest(questId: Long) {
        viewModelScope.launch {
            deleteQuestUseCase(questId)
        }
    }

    fun rebirth() {
        viewModelScope.launch { report(rebirthUseCase(synced().trustedWallMs, lang.value)) }
    }

    /** Сменить язык интерфейса (EN ↔ RU) через ModuleRegistry (ключ "language" модуля 11). */
    fun setLanguage(newLang: Lang) {
        setModuleValue(Module11.number, Module11.language, newLang.code)
    }

    // ===================== Модульная платформа =====================

    /** Снимок включённости модулей + номер ревизии для перерисовки schema-driven UI. */
    data class ModuleUiState(
        val revision: Long = 0L,
        val enabled: Map<Int, Boolean> = emptyMap()
    ) {
        fun isEnabled(number: Int): Boolean = enabled[number] == true
    }

    private fun snapshotModules(revision: Long): ModuleUiState = ModuleUiState(
        revision = revision,
        enabled = moduleRegistry.modules.associate { it.number to moduleRegistry.isEnabled(it.number) }
    )

    private val _moduleState = MutableStateFlow(snapshotModules(0L))
    val moduleState: StateFlow<ModuleUiState> = _moduleState.asStateFlow()

    /** Схема настроек модуля (для schema-driven UI). */
    fun moduleSchema(number: Int): List<SettingDescriptor<*>> = moduleRegistry.schema(number)

    /** Текущее значение настройки по дескриптору из схемы модуля. */
    fun <T : Any> moduleValue(number: Int, descriptor: SettingDescriptor<T>): T =
        moduleRegistry.value(number, descriptor)

    /** Включить/выключить модуль. Заглушки включать нельзя (NotImplemented). */
    fun setModuleEnabled(number: Int, enabled: Boolean): ModuleUpdateResult {
        val result = moduleRegistry.setEnabled(number, enabled)
        if (result == ModuleUpdateResult.Ok) publishModules()
        return result
    }

    /** Проверить и сохранить настройку через ModuleRegistry + применить платформенные эффекты. */
    fun <T : Any> setModuleValue(
        number: Int,
        descriptor: SettingDescriptor<T>,
        value: T
    ): ModuleUpdateResult {
        val result = moduleRegistry.setValue(number, descriptor, value)
        if (result == ModuleUpdateResult.Ok) {
            if (number == Module11.number && descriptor === Module11.language) {
                lang.value = moduleRegistry.language()
            }
            if (number == Module11.number && isReminderSetting(descriptor)) {
                ReminderScheduler.apply(appContext, ReminderSettings.load(moduleRegistry))
            }
            publishModules()
        }
        return result
    }

    private fun isReminderSetting(descriptor: SettingDescriptor<*>): Boolean =
        descriptor === Module11.dailyReminder ||
            descriptor === Module11.reminderHour ||
            descriptor === Module11.reminderMinute

    private fun publishModules() {
        _moduleState.value = snapshotModules(_moduleState.value.revision + 1)
    }

    fun deleteUnfinished(u: UnfinishedTask) {
        viewModelScope.launch { taskRepo.deleteUnfinished(u) }
    }

    fun clearUnfinished() {
        viewModelScope.launch { taskRepo.clearUnfinished() }
    }

    fun setAppearance(a: Appearance) {
        viewModelScope.launch { profileRepo.setAppearance(a) }
    }

    fun setTheme(themeId: String) {
        viewModelScope.launch {
            if (!profileRepo.setTheme(themeId)) _messages.send(lang.value.t(
                "Theme is not unlocked yet", "Тема ещё не разблокирована"
            ))
        }
    }

    fun setMbti(type: String) {
        viewModelScope.launch { profileRepo.setMbti(type) }
    }

    fun setStarColor(id: String) {
        viewModelScope.launch { profileRepo.setAvatarStarColor(id) }
    }

    /** Игрок закрыл красный диалог. */
    fun dismissError() {
        viewModelScope.launch { profileRepo.dismissError() }
    }

    /** Кнопка «освободить место». */
    fun optimizeStorage() {
        viewModelScope.launch {
            val l = lang.value
            // VACUUM/архив работают с файлами: диск может быть занят или полон.
            // Ошибка не должна ронять приложение — показываем её текстом.
            val message = try {
                optimizer.run(l)
            } catch (e: Exception) {
                l.t(
                    "Cleanup failed: ${e.message ?: e.javaClass.simpleName}",
                    "Очистка не удалась: ${e.message ?: e.javaClass.simpleName}"
                )
            }
            _messages.send(message)
        }
    }

    // ===================== Служебное =====================

    /** Результат действия → текстовые сообщения и события для анимаций. */
    private suspend fun report(r: GainResult) {
        val l = lang.value
        // 1) Текстовые сообщения (Snackbar снизу)
        val lines = mutableListOf<String>()
        r.note?.let { lines += it }
        if (r.perfectDay) lines += l.t(
            "Bonus +${r.perfectBonusXp} XP",
            "Бонус +${r.perfectBonusXp} XP"
        )
        r.newThemes.forEach {
            lines += l.t("Theme unlocked: $it", "Тема открыта: $it")
        }
        if (r.streak > 1) lines += l.t("${r.streak} days in a row", "${r.streak} дн. подряд")
        if (lines.isNotEmpty()) _messages.send(lines.joinToString("\n"))

        // 2) События для анимаций
        if (r.xp > 0) _events.send(UiEvent.XpGained(r.xp))
        if (r.levelsGained > 0) _events.send(UiEvent.LevelUp(r.newLevel))
        r.newAchievements.forEach { _events.send(UiEvent.AchievementUnlocked(it.glyph, it.localizedTitle(l))) }
    }

    /** Миллисекунды → "6d 23h 59m 59s" / "6д 23ч 59м 59с" (только оформление, без игровой математики). */
    private fun formatDuration(ms: Long, lang: Lang): String {
        val totalSec = ms / 1000
        val d = totalSec / 86400
        val h = (totalSec % 86400) / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (lang == Lang.RU) "%dд %02dч %02dм %02dс".format(d, h, m, s)
        else "%dd %02dh %02dm %02ds".format(d, h, m, s)
    }

    companion object {
        private const val FEATURE_PREFS = "app11_features"
        private const val KEY_COMBO_ENABLED = "feature_combo_enabled"
        private const val KEY_PRESTIGE_ENABLED = "feature_prestige_enabled"
        private const val KEY_SIMPLE_MODE = "display_simple_mode"
        private const val KEY_SHOW_CHARACTER = "display_show_character"
        private const val KEY_SHOW_REBIRTH = "display_show_rebirth"
        private const val KEY_SHOW_TREE = "display_show_tree"
        private const val KEY_SHOW_ALBUMS = "display_show_albums"
        private const val KEY_SHOW_CHALLENGES = "display_show_challenges"
        private const val KEY_SHOW_THEMES = "display_show_themes"
        private const val KEY_REDUCE_MOTION = "display_reduce_motion"
    }
}
