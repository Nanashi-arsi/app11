package com.example.app11.ui

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.app11.GameRules
import com.example.app11.data.*
import com.example.app11.i18n.LocalLang
import com.example.app11.i18n.avatarTitleLabel
import com.example.app11.i18n.localizedTitle
import com.example.app11.ui.theme.AppColors
import com.example.app11.ui.theme.AppShapes
import com.example.app11.ui.theme.AppSpacing
import com.example.app11.ui.theme.FabShape
import com.example.app11.ui.theme.LocalAppColors
import com.example.app11.ui.theme.SpecialShape
import com.example.app11.ui.theme.blend
import com.example.app11.viewmodel.GameUiState
import com.example.app11.viewmodel.GameViewModel
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

private val ConsoleShape = AppShapes.small   // скруглённые углы компактного выбора

/** Красивая запись множителя: 1.23 → "x1.23" (только оформление, не математика). */
fun fmtMult(x: Double): String = "x" + String.format(Locale.US, "%.2f", x)

/** Рамка-панель в стиле консоли. Её же используем на других экранах. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    shape: Shape = AppShapes.large,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    padding: Dp = AppSpacing.md,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .fillMaxWidth()
            .animateContentSize()
            .background(containerColor, shape)
            .then(if (borderColor != null) Modifier.border(1.dp, borderColor, shape) else Modifier)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        content = content
    )
}

/** Заголовок секции экрана. */
@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium)
}

/** Общее окно подтверждения («точно удалить?»). */
@Composable
fun ConfirmDialog(title: String, text: String, onYes: () -> Unit, onNo: () -> Unit) {
    val lang = LocalLang.current
    ConsoleDialog(
        title = title,
        onDismiss = onNo,
        footer = {
            TextButton(onClick = onNo) { Text(lang.t("No", "Нет")) }
            TextButton(onClick = onYes) { Text(lang.t("Yes", "Да"), color = ErrorRed) }
        }
    ) {
        Text(text)
    }
}

// =====================================================================
//                         ЭКРАН «ПЕРСОНАЖ»
// =====================================================================
/**
 * Экран только рисует. Все числа готовы в state (их посчитал GameRules
 * через ViewModel), а нажатия передаются в vm.
 */
@Composable
fun CharacterScreen(
    state: GameUiState,
    vm: GameViewModel,
    openCalendar: Boolean = false,
    onCalendarOpened: () -> Unit = {}
) {
    val lang = LocalLang.current
    val ctx = LocalContext.current
    val p = state.progress
    var collapsedTypes by remember(ctx) { mutableStateOf(TaskGroupPrefs.loadCollapsed(ctx)) }
    var showAvatarDialog by remember { mutableStateOf(false) }
    var showCalendar by remember { mutableStateOf(false) }
    LaunchedEffect(openCalendar, state.todayStr) {
        if (openCalendar && state.todayStr.isNotEmpty()) {
            showCalendar = true
            onCalendarOpened()
        }
    }
    var editingTask by remember { mutableStateOf<DailyTask?>(null) }
    var detailOpen by rememberSaveable { mutableStateOf(false) }
    var showNewTask by remember { mutableStateOf(false) }
    val dayLogs by vm.dayLogs.collectAsState()

    // Полноэкранный редактор внешности: сам открывается при первом запуске
    if (state.loaded && ((!p.avatarChosen && state.characterVisible) || showAvatarDialog)) {
        AvatarEditScreen(
            initial = p.toAppearance(),
            firstRun = !p.avatarChosen,
            level = p.level,
            rebirths = p.rebirths,
            onSave = {
                vm.setAppearance(it)
                showAvatarDialog = false
            },
            onDismiss = { showAvatarDialog = false }
        )
        return
    }

    // Календарь (кнопка в верхней панели экрана)
    if (showCalendar && state.todayStr.isNotEmpty()) {
        CalendarDialog(
            logs = dayLogs,
            today = LocalDate.parse(state.todayStr),
            observeEvents = { vm.observeDayEvents(it) },
            onToggleClosed = { vm.toggleDayClosed(it) },
            onAddEvent = { date, title, desc, time, icon, category ->
                vm.addDayEvent(date, title, desc, time, icon, category)
            },
            onUpdateEvent = { event, title, desc, time, icon, category ->
                vm.updateDayEvent(event, title, desc, time, icon, category)
            },
            onDeleteEvent = { vm.deleteDayEvent(it) },
            onDismiss = { showCalendar = false }
        )
    }

    // Окно правки дейлика
    editingTask?.let { t ->
        EditDailyDialog(
            task = t,
            previewXp = { type, diff, min -> vm.previewXp(type, diff, min) },
            onSave = { title, note, type, branch, diff, min ->
                vm.editDaily(t, title, note, type, branch, diff, min)
                editingTask = null
            },
            onDismiss = { editingTask = null }
        )
    }

    // Нажатие на персонажа открывает отдельный экран прокачки (Back закрывает его)
    if (detailOpen) {
        CharacterDetailScreen(state, vm, onBack = { detailOpen = false })
        return
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // --- Верхняя панель: заголовок «Сегодня» и календарь ---
            appearItem {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        lang.t("Today", "Сегодня"),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { showCalendar = true },
                        enabled = state.todayStr.isNotEmpty()
                    ) {
                        GlyphIcon(
                            Glyph.CALENDAR, sizeDp = 24.dp,
                            tint = if (state.todayStr.isNotEmpty()) MaterialTheme.colorScheme.primary
                            else LocalAppColors.current.textSecondary,
                            contentDescription = lang.t("Calendar", "Календарь")
                        )
                    }
                }
            }

            // --- Компактная карточка профиля: целиком открывает экран прокачки ---
            appearItem {
                val canOpenDetail = state.characterVisible || state.treeVisible || state.rebirthVisible
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, AppShapes.large)
                        .border(1.dp, MaterialTheme.colorScheme.outline, AppShapes.large)
                        .then(if (canOpenDetail) Modifier.clickable { detailOpen = true } else Modifier)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
                ) {
                    if (state.characterVisible) {
                        AvatarView(
                            gender = p.gender, skinColor = p.skinColor, hairColor = p.hairColor,
                            hairStyle = p.hairStyle, eyeStyle = p.eyeStyle,
                            mouthStyle = p.mouthStyle, accessory = p.accessory,
                            outfitColor = p.outfitColor,
                            outfitType = p.outfitType,
                            frameShape = p.avatarFrameShape, frameStyle = p.avatarFrameStyle,
                            glowColor = p.avatarGlowColor, starColor = p.avatarStarColor,
                            modifier = Modifier.size(72.dp)
                        )
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                            ) {
                                Text(
                                    p.nickname,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Text(
                                    avatarTitleLabel(p.avatarTitleId, lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                "${lang.t("Level", "Уровень")} ${p.level}",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            GradientProgress(state.xpFraction, Modifier.fillMaxWidth(), height = 6.dp)
                        }
                        GlyphIcon(
                            Glyph.FORWARD, sizeDp = 20.dp,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${lang.t("Level", "Уровень")} ${p.level}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "${p.currentXp} / ${state.requiredXp} XP",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            GradientProgress(state.xpFraction, Modifier.fillMaxWidth(), height = 8.dp)
                        }
                        if (canOpenDetail) {
                            GlyphIcon(
                                Glyph.FORWARD, sizeDp = 20.dp,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            if (state.streakAtRisk) {
                appearItem {
                    Text(
                        lang.t(
                            "Complete a task today or the streak resets",
                            "Выполни задачу сегодня, иначе серия сбросится"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed
                    )
                }
            }
            if (state.clockTampered) {
                appearItem {
                    Text(
                        lang.t(
                            "System time changed — the game runs on real time",
                            "Системное время изменено — игра идёт по реальному времени"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed
                    )
                }
            }

            // --- Дейлики на сегодня ---
            val total = state.todayTasks.size
            val done = state.todayTasks.count { it.isDone }
            appearItem {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f)) {
                        SectionTitle(lang.t("Daily tasks", "Дейлики на сегодня"))
                    }
                    Text(
                        "$done / $total",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (state.comboEnabled) {
                appearItem {
                    ComboStatusCard(doneToday = done)
                }
            }
            if (state.todayTasks.isEmpty()) {
                appearItem {
                    EmptyStateBlock(
                        kind = EmptyStateKind.NO_TASKS,
                        title = lang.t("No tasks for today", "На сегодня задач нет"),
                        subtitle = lang.t("Create one below.", "Создайте задачу ниже.")
                    )
                }
            } else if (done == total) {
                appearItem {
                    val todayXp = state.todayTasks.sumOf { vm.displayXp(it) }
                    val taskWord = if (done == 1) lang.t("task", "задача") else lang.t("tasks", "задач")
                    Panel {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
                        ) {
                            BrandStar(sizeDp = BrandStarSizes.EmptyState, color = MaterialTheme.colorScheme.primary)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = lang.t("All done", "Всё выполнено"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = lang.t(
                                        "$done $taskWord completed today",
                                        "Выполнено сегодня: $done $taskWord"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "+$todayXp XP",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            } else {
                appearItem {
                    Text(
                        lang.t(
                            "Edit with the pencil, delete with the trash. New tasks start tomorrow.",
                            "Правка — карандаш, удаление — корзина. Новые задачи стартуют завтра."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            // Группировка по сложности (пустые группы скрыты; состояние свёрнутости хранится локально).
            TaskType.entries.forEach { type ->
                val groupTasks = state.todayTasks.filter { it.type == type }
                if (groupTasks.isNotEmpty()) {
                    val isCollapsed = type in collapsedTypes
                    item(key = "group_${type.name}") {
                        DifficultyGroupHeader(
                            type = type,
                            count = groupTasks.size,
                            collapsed = isCollapsed,
                            onToggle = {
                                val next = if (isCollapsed) collapsedTypes - type else collapsedTypes + type
                                collapsedTypes = next
                                TaskGroupPrefs.setCollapsed(ctx, type, !isCollapsed)
                            }
                        )
                    }
                    if (!isCollapsed) {
                        appearItems(groupTasks, key = { it.id }) { task ->
                            DailyCard(
                                task = task,
                                xp = vm.displayXp(task),                    // с учётом всех баффов и серии
                                onComplete = { vm.completeDaily(task) },
                                onEdit = { editingTask = task },
                                onDelete = { vm.deleteDaily(task) }
                            )
                        }
                    }
                }
            }

            // --- «Невозможный дейлик»: живёт вместе с дейликами, но со своей настройкой ---
            if (state.challengesVisible) {
                appearItem {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                        SectionTitle(lang.t("Challenge", "Испытание"))
                        Text(
                            lang.t(
                                "One long-term action: check in once a day, keep the chain alive",
                                "Одно долгосрочное действие: отмечайся раз в день и не рви цепочку"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                appearItem {
                    val c = state.challenge
                    if (c != null) {
                        ChallengeCard(
                            c, state.todayStr,
                            onCheckIn = { vm.checkInChallenge() },
                            onAbandon = { vm.abandonChallenge() }
                        )
                    } else {
                        ChallengeForm(state.challengeMinDays, onCreate = { t, b, d -> vm.createChallenge(t, b, d) })
                    }
                }
                appearItem {
                    QuestsSection(
                        quests = state.quests,
                        doneToday = done,
                        todayStr = state.todayStr,
                        onCreate = { t, d, len, target -> vm.createQuest(t, d, len, target) },
                        onProgress = { vm.progressQuest(it) },
                        onReset = { vm.resetQuest(it) },
                        onFail = { vm.failQuest(it) },
                        onDelete = { vm.deleteQuest(it) }
                    )
                }
            }

            // Задачи, которые появятся в следующие дни: их тоже видно, можно править и удалять
            if (state.upcomingTasks.isNotEmpty()) {
                appearItem {
                    Text(
                        lang.t("Queued tasks (start later)", "Задачи в очереди (стартуют позже)"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                appearItems(state.upcomingTasks, key = { it.id }) { task ->
                    UpcomingCard(
                        task = task,
                        onEdit = { editingTask = task },
                        onDelete = { vm.deleteDaily(task) }
                    )
                }
            }

        }

        // --- Новый дейлик: шторка по кнопке ---
        FloatingActionButton(
            onClick = { showNewTask = true },
            shape = FabShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 3.dp, pressedElevation = 4.dp
            ),
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 20.dp)
        ) { GlyphIcon(Glyph.PLUS, sizeDp = 24.dp, tint = MaterialTheme.colorScheme.onPrimary) }
    }

    if (showNewTask) {
        val todayLocal = if (state.todayStr.isNotEmpty()) LocalDate.parse(state.todayStr) else LocalDate.now()
        NewTaskSheet(
            today = todayLocal,
            previewXp = { type, diff, min -> vm.previewXp(type, diff, min) },
            onCreate = { title, note, type, branch, diff, min, startDateIso ->
                vm.createDaily(title, note, type, branch, diff, min, startDateIso)
            },
            onDismiss = { showNewTask = false }
        )
    }
}

// ---------------------------------------------------------------------
@Composable
fun StatusPanel(state: GameUiState) {
    val lang = LocalLang.current
    val p = state.progress
    Panel {
        Text(
            "XP: ${p.currentXp}/${state.requiredXp}", style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        GradientProgress(state.xpFraction, Modifier.fillMaxWidth())

        // Три равные колонки: серия, перерождения, множитель опыта
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            StatColumn(
                label = lang.t("Streak", "Серия"), value = "${state.streak}",
                modifier = Modifier.weight(1f)
            )
            StatColumn(
                label = lang.t("Rebirths", "Перерождения"), value = "${p.rebirths}",
                modifier = Modifier.weight(1f)
            )
            StatColumn(
                label = lang.t("XP multiplier", "Множитель опыта"),
                value = fmtMult(state.totalMultiplier),
                modifier = Modifier.weight(1f)
            )
        }

        if (state.streakAtRisk) {
            Text(
                lang.t(
                    "Complete a task today or the streak resets",
                    "Выполни задачу сегодня, иначе серия сбросится"
                ),
                style = MaterialTheme.typography.bodySmall, color = ErrorRed
            )
        }
        if (state.clockTampered) {
            // Сработала защита от перевода системного времени (см. ClockGuard)
            Text(
                lang.t(
                    "System time changed — the game runs on real time",
                    "Системное время изменено — игра идёт по реальному времени"
                ),
                style = MaterialTheme.typography.bodySmall, color = ErrorRed
            )
        }
    }
}

/** Колонка статистики: число 24sp полу-жирное, подпись 12sp вторичная. */
@Composable
private fun StatColumn(
    label: String, value: String, modifier: Modifier = Modifier, valueAlpha: Float = 1f
) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 24.sp, fontWeight = FontWeight.SemiBold
            ),
            modifier = Modifier.alpha(valueAlpha)
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Блок ACTIVE_BOOSTS: множитель и временные баффы, без сырых формул. */
@Composable
fun BoostsPanel(state: GameUiState) {
    val lang = LocalLang.current
    Panel {
        Text(lang.t("Active boosts", "Активные баффы"), style = MaterialTheme.typography.titleMedium)
        Text(
            "${lang.t("XP multiplier", "Множитель опыта")} — ${fmtMult(state.totalMultiplier)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
        fun nameOf(id: String) = when (id) {
            "REBIRTH_BUFF" -> lang.t("Rebirth buff", "Бафф перерождения")
            "STREAK_BONUS" -> lang.t("Streak bonus", "Бонус серии")
            "COMBO_BONUS" -> lang.t("Combo bonus", "Комбо дня")
            "PRESTIGE_BONUS" -> lang.t("Prestige tree", "Дерево престижа")
            else -> lang.t("Boost", "Бафф")
        }
        // Постоянный множитель и так виден строкой выше — сырой ключ в интерфейс не показываем
        val temporary = state.boosts.filter { it.name != "PASSIVE_MULTIPLIER" }
        if (temporary.isEmpty()) {
            EmptyStateBlock(
                kind = EmptyStateKind.NO_BOOSTS,
                title = lang.t("No active boosts", "Активных баффов нет"),
                illustrationSize = 56.dp
            )
        }
        temporary.forEach { b ->
            Text("${nameOf(b.name)} ${b.bonusText}", style = MaterialTheme.typography.bodyMedium)
            if (b.timer != null) {
                Text(
                    "  ${lang.t("Timer", "Таймер")}: ${b.timer}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        if (state.boosts.none { it.name == "REBIRTH_BUFF" }) {
            Text(
                lang.t(
                    "Temporary buff: none. Do a rebirth to get +20% XP for 7 days",
                    "Временного баффа нет. Сделай перерождение, чтобы получить +20% XP на 7 дней"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ---------------------------------------------------------------------
@Composable
fun DailyCard(task: DailyTask, xp: Long, onComplete: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val lang = LocalLang.current
    val color = taskColor(task.type)
    var ask by remember { mutableStateOf(false) }

    if (ask) {
        ConfirmDialog(
            lang.t("Delete task?", "Удалить задачу?"), task.title,
            onYes = { ask = false; onDelete() }, onNo = { ask = false }
        )
    }

    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, AppShapes.large)
            .border(1.dp, MaterialTheme.colorScheme.outline, AppShapes.large)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clickable { if (!task.isDone) onComplete() },
            contentAlignment = Alignment.Center
        ) {
            Checkbox(
                checked = task.isDone,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                    checkedColor = AppColors.Success,
                    uncheckedColor = MaterialTheme.colorScheme.outline,
                    checkmarkColor = AppColors.OnPrimary
                ),
                modifier = Modifier.size(24.dp)
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                task.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = if (task.isDone) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(Modifier.size(6.dp).background(color, CircleShape))
                Text(
                    "${task.type.localizedTitle(lang)} | ${task.branch.localizedTitle(lang)} | ${task.minutes} ${lang.t("min", "мин")}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            "+$xp XP",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.primary
        )
        if (!task.isDone) {
            IconButton(onClick = onEdit) {
                GlyphIcon(
                    Glyph.PENCIL, sizeDp = 20.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    contentDescription = lang.t("edit task", "редактировать задачу")
                )
            }
        }
        IconButton(onClick = { ask = true }) {
            GlyphIcon(
                Glyph.TRASH, sizeDp = 20.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                contentDescription = lang.t("delete task", "удалить задачу")
            )
        }
    }
}

/**
 * Карточка дейлика, который ещё не «наступил» (startDate в будущем).
 * Отметить его нельзя, но он виден, и его можно поправить или удалить,
 * чтобы ошибочно созданная задача не висела невидимой до своей даты.
 */
@Composable
fun UpcomingCard(task: DailyTask, onEdit: () -> Unit, onDelete: () -> Unit) {
    val lang = LocalLang.current
    var ask by remember { mutableStateOf(false) }
    if (ask) {
        ConfirmDialog(
            lang.t("Delete task?", "Удалить задачу?"), task.title,
            onYes = { ask = false; onDelete() }, onNo = { ask = false }
        )
    }
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, AppShapes.large)
            .border(1.dp, MaterialTheme.colorScheme.outline, AppShapes.large)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(start = 8.dp)) {
            Text(task.title, style = MaterialTheme.typography.titleSmall)
            Text(
                "${task.type.localizedTitle(lang)} | ${task.branch.localizedTitle(lang)} | ${task.minutes} ${lang.t("min", "мин")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (task.note.isNotBlank()) {
                Text(task.note, style = MaterialTheme.typography.bodySmall, maxLines = 2,
                    overflow = TextOverflow.Ellipsis)
            }
            Text(
                "${lang.t("starts", "старт")}: ${task.startDate}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        IconButton(onClick = onEdit) {
            GlyphIcon(
                Glyph.PENCIL, sizeDp = 20.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                contentDescription = lang.t("edit task", "редактировать задачу")
            )
        }
        IconButton(onClick = { ask = true }) {
            GlyphIcon(
                Glyph.TRASH, sizeDp = 20.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                contentDescription = lang.t("delete task", "удалить задачу")
            )
        }
    }
}

/** Окно правки дейлика: те же поля, что в анкете. Награда пересчитывается «вживую». */
@Composable
fun EditDailyDialog(
    task: DailyTask,
    previewXp: (TaskType, Int, Int) -> Int,
    onSave: (String, String, TaskType, Branch, Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalLang.current
    var title by remember(task.id) { mutableStateOf(task.title) }
    var note by remember(task.id) { mutableStateOf(task.note) }
    var type by remember(task.id) { mutableStateOf(task.type) }
    var branch by remember(task.id) { mutableStateOf(task.branch) }
    var difficulty by remember(task.id) { mutableFloatStateOf(task.difficulty.toFloat()) }
    var minutes by remember(task.id) { mutableFloatStateOf(task.minutes.toFloat()) }
    val xp = previewXp(type, difficulty.roundToInt(), minutes.roundToInt())

    ConsoleDialog(
        title = lang.t("Edit task", "Редактировать задачу"),
        onDismiss = onDismiss,
        footer = {
            TextButton(onClick = onDismiss) { Text(lang.t("Cancel", "Отмена")) }
            TextButton(
                onClick = {
                    onSave(title.trim(), note.trim(), type, branch, difficulty.roundToInt(), minutes.roundToInt())
                },
                enabled = title.isNotBlank()
            ) { Text(lang.t("Save", "Сохранить")) }
        }
    ) {
        OutlinedTextField(
            shape = AppShapes.medium,
            value = title, onValueChange = { title = it }, singleLine = true,
            label = { Text(lang.t("task name", "название задачи")) },
            isError = title.isNotEmpty() && title.isBlank(),
            supportingText = if (title.isNotEmpty() && title.isBlank()) {
                { Text(lang.t("name is required", "нужно название")) }
            } else null,
            colors = OutlinedTextFieldDefaults.colors(
                errorTextColor = MaterialTheme.colorScheme.onSurface,
                errorLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        OutlinedTextField(
            shape = AppShapes.medium,
            value = note, onValueChange = { note = it },
            label = { Text(lang.t("description (optional)", "описание (необязательно)")) },
            modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 4
        )
        ChoiceGrid(TaskType.entries, type, 3, { it.localizedTitle(lang) }, ::taskColor) { type = it }
        ChoiceGrid(Branch.entries, branch, 2, { it.localizedTitle(lang) }, ::branchColor, { it.glyph }) { branch = it }
        Text("${lang.t("Difficulty", "Сложность")}: ${difficulty.roundToInt()}/10", style = MaterialTheme.typography.labelLarge)
        Slider(value = difficulty, onValueChange = { difficulty = it }, valueRange = 1f..10f, steps = 8)
        Text("${lang.t("Time", "Время")}: ${minutes.roundToInt()} ${lang.t("min", "мин")}", style = MaterialTheme.typography.labelLarge)
        Slider(value = minutes, onValueChange = { minutes = it }, valueRange = 5f..120f, steps = 22)
        Text(
            "${lang.t("Base reward", "Базовая награда")}: ~$xp XP",
            color = taskColor(type), fontWeight = FontWeight.Bold
        )
    }
}

/** Новый дейлик в нижней шторке: для создания хватает названия, остальное задано стандартом. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewTaskSheet(
    today: LocalDate,
    previewXp: (TaskType, Int, Int) -> Int,
    onCreate: (String, String, TaskType, Branch, Int, Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalLang.current
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TaskType.EASY) }
    var branch by remember { mutableStateOf(Branch.STUDY) }
    var difficulty by remember { mutableFloatStateOf(3f) }
    var minutes by remember { mutableFloatStateOf(30f) }
    var customDuration by remember { mutableStateOf(false) }
    var startMode by remember {
        mutableStateOf(if (GameRules.DAILY_APPEARS_NEXT_DAY) 1 else 0) // 0=today, 1=tomorrow, 2=custom
    }
    var customStartDate by remember { mutableStateOf(today.plusDays(1)) }
    var showDatePicker by remember { mutableStateOf(false) }
    val selectedStartDate = when (startMode) {
        0 -> today
        1 -> today.plusDays(1)
        else -> customStartDate
    }
    val primary = MaterialTheme.colorScheme.primary
    val xp = previewXp(type, difficulty.roundToInt(), minutes.roundToInt())

    if (showDatePicker) {
        val initialMillis = customStartDate
            .atStartOfDay(java.time.ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        customStartDate = java.time.Instant.ofEpochMilli(ms)
                            .atZone(java.time.ZoneOffset.UTC)
                            .toLocalDate()
                        startMode = 2
                    }
                    showDatePicker = false
                }) {
                    Text(lang.t("OK", "ОК"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(lang.t("Cancel", "Отмена"))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(),
        shape = AppShapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Название — единственное обязательное поле
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                label = { Text(lang.t("task name", "название задачи")) },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium
                ),
                shape = AppShapes.medium,
                modifier = Modifier.fillMaxWidth(),
                isError = title.isNotEmpty() && title.isBlank(),
                supportingText = if (title.isNotEmpty() && title.isBlank()) {
                    { Text(lang.t("name is required", "нужно название")) }
                } else null,
                colors = OutlinedTextFieldDefaults.colors(
                    errorTextColor = MaterialTheme.colorScheme.onSurface,
                    errorLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            // Описание: одна строка, раскрывается при вводе
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(lang.t("description (optional)", "описание (необязательно)")) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 1,
                maxLines = 5,
                shape = AppShapes.medium
            )
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                Text(lang.t("Category", "Категория"), style = MaterialTheme.typography.labelLarge)
                ChoiceGrid(
                    Branch.entries, branch, 2,
                    { it.localizedTitle(lang) }, ::branchColor, { it.glyph }
                ) { branch = it }
            }
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                Text(lang.t("Difficulty", "Сложность"), style = MaterialTheme.typography.labelLarge)
                ChoiceGrid(TaskType.entries, type, 3, { it.localizedTitle(lang) }, ::taskColor) { type = it }
            }
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        lang.t("Intensity", "Интенсивность"),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${difficulty.roundToInt()}/10",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Slider(
                    value = difficulty,
                    onValueChange = { difficulty = it },
                    valueRange = 1f..10f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = primary,
                        activeTrackColor = primary,
                        inactiveTrackColor = AppColors.ProgressTrack,
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent
                    )
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        lang.t("Time", "Время"),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${minutes.roundToInt()} ${lang.t("min", "мин")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val durationOptions = listOf(15, 30, 45, 60, -1)
                val durationSelected = if (customDuration) -1
                else minutes.roundToInt().let { if (it in durationOptions) it else -1 }
                ChoiceGrid(
                    durationOptions, durationSelected, 5,
                    { if (it == -1) lang.t("Custom", "Своё") else "$it" },
                    { primary }
                ) { pick ->
                    if (pick == -1) customDuration = true
                    else {
                        customDuration = false
                        minutes = pick.toFloat()
                    }
                }
                if (customDuration) {
                    Slider(
                        value = minutes,
                        onValueChange = { minutes = it },
                        valueRange = 5f..120f,
                        steps = 22,
                        colors = SliderDefaults.colors(
                            thumbColor = primary,
                            activeTrackColor = primary,
                            inactiveTrackColor = AppColors.ProgressTrack,
                            activeTickColor = Color.Transparent,
                            inactiveTickColor = Color.Transparent
                        )
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        lang.t("Start date", "Дата начала"),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        selectedStartDate.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ChoiceGrid(
                    listOf(0, 1, 2), startMode, 3,
                    { opt ->
                        when (opt) {
                            0 -> lang.t("Today", "Сегодня")
                            1 -> lang.t("Tomorrow", "Завтра")
                            else -> lang.t("Custom", "Дата")
                        }
                    },
                    { primary }
                ) { pick ->
                    if (pick == 2) {
                        showDatePicker = true
                    } else {
                        startMode = pick
                    }
                }
                if (selectedStartDate.isAfter(today)) {
                    Text(
                        lang.t(
                            "Hidden from Today until ${selectedStartDate}.",
                            "Не появится в «Сегодня» до ${selectedStartDate}."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                GlyphIcon(Glyph.STAR, sizeDp = 16.dp, tint = primary)
                Text(
                    lang.t("Base reward — $xp XP", "Базовая награда — $xp XP"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AppButton(
                onClick = {
                    onCreate(
                        title.trim(), note.trim(), type, branch,
                        difficulty.roundToInt(), minutes.roundToInt(),
                        selectedStartDate.toString()
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank(),
                color = CtaOrange,
                modifier = Modifier.fillMaxWidth()
            ) { Text(lang.t("Create task", "Создать задачу")) }
        }
    }
}

/** Универсальный выбор одного варианта кнопками (тип дейлика, ветвь дерева, тема, MBTI). */
@Composable
fun <T> ChoiceGrid(
    options: List<T>, selected: T, columns: Int,
    label: (T) -> String, color: (T) -> Color,
    glyph: (T) -> Glyph? = { null },
    onPick: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
        options.chunked(columns).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                rowItems.forEach { o ->
                    val sel = o == selected
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clickable { onPick(o) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .background(
                                    if (sel) blend(color(o), MaterialTheme.colorScheme.surfaceVariant, 0.14f)
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    ConsoleShape
                                )
                                .border(
                                    1.dp,
                                    if (sel) color(o) else MaterialTheme.colorScheme.outline,
                                    ConsoleShape
                                )
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                glyph(o)?.let {
                                    GlyphIcon(it, sizeDp = 16.dp, tint = MaterialTheme.colorScheme.onSurface)
                                }
                                Text(
                                    label(o), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                // Если в строке меньше кнопок, чем колонок, добавляем пустое место
                repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

// =====================================================================
//            «НЕВОЗМОЖНАЯ ЗАДАЧА» (живёт рядом с дейликами)
// =====================================================================
/**
 * Карточка активного испытания: день, индикатор прогресса, отметка и меню завершения.
 * check-in не чаще одного раза в день, отметка назад по дате заблокирована.
 */
@Composable
fun ChallengeCard(c: Challenge, todayStr: String, onCheckIn: () -> Unit, onAbandon: () -> Unit) {
    val lang = LocalLang.current
    var confirm by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    if (confirm) {
        ConfirmDialog(
            lang.t("Abort challenge?", "Отменить испытание?"),
            lang.t(
                "Progress ${c.daysDone}/${c.durationDays} will be lost.",
                "Прогресс ${c.daysDone}/${c.durationDays} будет потерян."
            ),
            onYes = { confirm = false; onAbandon() }, onNo = { confirm = false }
        )
    }
    val lastCheck = c.lastCheckDate
    val alreadyChecked = lastCheck != null && todayStr <= lastCheck

    Column(
        Modifier
            .fillMaxWidth()
            .background(ChallengeBg, SpecialShape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
    ) {
        // Название, ветвь и номер дня
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    c.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${lang.t("Branch", "Ветвь")}: ${c.branch.localizedTitle(lang)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "${c.daysDone}/${c.durationDays}",
                style = MaterialTheme.typography.headlineSmall,
                color = ChallengeColor
            )
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    MenuDotsIcon(
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        contentDescription = lang.t("Challenge menu", "Меню испытания")
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(lang.t("End challenge", "Завершить испытание")) },
                        onClick = { menuOpen = false; confirm = true }
                    )
                }
            }
        }

        // Индикатор: для 30 дней — две строки точек, для остальных длительностей — полоса
        if (c.durationDays == 30) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally)
                ) {
                    repeat(15) { i -> ChallengeDayDot(i, c.daysDone) }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally)
                ) {
                    repeat(15) { i -> ChallengeDayDot(i + 15, c.daysDone) }
                }
            }
        } else {
            GradientProgress(
                fraction = c.daysDone.toFloat() / c.durationDays,
                modifier = Modifier.fillMaxWidth(),
                height = 6.dp
            )
        }

        Text(
            "${lang.t("Reward", "Награда")}: ${c.rewardXp} XP",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (alreadyChecked) {
            // Уже отмечено сегодня — только информация, без кнопки
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                GlyphIcon(Glyph.CHECK, sizeDp = 16.dp, tint = AppColors.Success)
                Text(
                    lang.t("Checked in today", "Отмечено сегодня"),
                    style = MaterialTheme.typography.labelLarge,
                    color = AppColors.Success
                )
            }
        } else {
            AppButton(
                onClick = onCheckIn,
                color = ChallengeColor,
                modifier = Modifier.fillMaxWidth()
            ) { Text(lang.t("Check in", "Отметить день")) }
        }
    }
}

/** Точка одного дня: сделано — акцент, текущая — обводка, будущее — контрастная нейтральная точка. */
@Composable
private fun ChallengeDayDot(index: Int, daysDone: Int) {
    val colors = LocalAppColors.current
    val done = index < daysDone
    val current = index == daysDone
    Box(
        Modifier
            .size(9.dp)
            .background(
                when {
                    done -> ChallengeColor
                    current -> Color.Transparent
                    else -> colors.textTertiary.copy(alpha = 0.42f)
                },
                CircleShape
            )
            .then(
                when {
                    current -> Modifier.border(2.dp, ChallengeColor, CircleShape)
                    !done -> Modifier.border(1.dp, colors.textTertiary.copy(alpha = 0.65f), CircleShape)
                    else -> Modifier
                }
            )
    )
}

/** Форма запуска нового испытания. Минимум дней задаёт GameRules через state. */
@Composable
fun ChallengeForm(minDays: Int, onCreate: (String, Branch, String) -> Unit) {
    val lang = LocalLang.current
    var title by remember { mutableStateOf("") }
    var days by remember { mutableStateOf(minDays.toString()) }
    var branch by remember { mutableStateOf(Branch.SPORT) }
    Panel {
        EmptyStateBlock(
            kind = EmptyStateKind.FIRST_CHALLENGE,
            title = lang.t("No active challenge", "Активного испытания нет"),
            subtitle = lang.t(
                "Start one with at least $minDays days.",
                "Запустите испытание от $minDays дней."
            ),
            illustrationSize = 56.dp
        )
        OutlinedTextField(
            shape = AppShapes.medium,
            value = title, onValueChange = { title = it }, singleLine = true,
            label = { Text(lang.t("30 days without social media", "30 дней без соцсетей")) },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            shape = AppShapes.medium,
            value = days, onValueChange = { days = it.filter(Char::isDigit) }, singleLine = true,
            label = { Text(lang.t("days (min $minDays)", "дней (минимум $minDays)")) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        ChoiceGrid(
            Branch.entries, branch, 2,
            { it.localizedTitle(lang) }, ::branchColor, { it.glyph }
        ) { branch = it }
        AppButton(
            onClick = { onCreate(title, branch, days); title = "" },
            color = ChallengeColor,
            modifier = Modifier.fillMaxWidth()
        ) { Text(lang.t("Start challenge", "Запустить испытание")) }
    }
}

/** Локальное хранение свёрнутых групп сложности без миграции БД (по умолчанию все раскрыты). */
private object TaskGroupPrefs {
    private const val PREFS = "app11_task_groups"
    private const val PREFIX = "collapsed_"

    fun loadCollapsed(ctx: Context): Set<TaskType> {
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return TaskType.entries.filter { prefs.getBoolean(PREFIX + it.name, false) }.toSet()
    }

    fun setCollapsed(ctx: Context, type: TaskType, collapsed: Boolean) {
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(PREFIX + type.name, collapsed)
            .apply()
    }
}

/** Заголовок сворачиваемой группы сложности с названием, счётчиком и анимированным шевроном. */
@Composable
private fun DifficultyGroupHeader(
    type: TaskType,
    count: Int,
    collapsed: Boolean,
    onToggle: () -> Unit
) {
    val lang = LocalLang.current
    val colors = LocalAppColors.current
    val accent = taskColor(type)
    val rotation by animateFloatAsState(
        targetValue = if (collapsed) -90f else 0f,
        label = "chevron_${type.name}"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(AppShapes.small)
            .background(colors.surface)
            .clickable(onClick = onToggle)
            .padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(accent, CircleShape)
        )
        Text(
            text = type.localizedTitle(lang),
            style = MaterialTheme.typography.titleSmall,
            color = colors.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary
        )
        Canvas(modifier = Modifier.size(16.dp)) {
            val w = size.width
            val h = size.height
            rotate(degrees = rotation, pivot = Offset(w / 2f, h / 2f)) {
                val chevron = Path().apply {
                    moveTo(w * 0.22f, h * 0.36f)
                    lineTo(w * 0.50f, h * 0.66f)
                    lineTo(w * 0.78f, h * 0.36f)
                }
                drawPath(
                    path = chevron,
                    color = colors.textSecondary,
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

/** Статус комбо дня: прогресс к порогам 3 / 5 / 8 выполненных задач (+5 / +10 / +15% XP). */
@Composable
private fun ComboStatusCard(doneToday: Int) {
    val lang = LocalLang.current
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    val pct = GameRules.comboBonusPercent(doneToday, enabled = true)
    val tiers = listOf(3 to 5, 5 to 10, 8 to 15)
    val nextTarget = tiers.firstOrNull { doneToday < it.first }?.first
    val progress = when {
        doneToday >= 8 -> 1f
        doneToday <= 0 -> 0f
        else -> (doneToday / 8f).coerceIn(0f, 1f)
    }

    Panel(shape = AppShapes.large, padding = AppSpacing.md) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = lang.t("Combo bonus", "Комбо дня"),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface
                )
                Text(
                    text = if (pct > 0) "+$pct% XP" else lang.t("Inactive", "Неактивно"),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (pct > 0) primary else colors.textSecondary
                )
            }
            Text(
                text = if (nextTarget != null) {
                    val left = nextTarget - doneToday
                    lang.t(
                        "$doneToday done today · $left more for next tier",
                        "Выполнено сегодня: $doneToday · ещё $left до след. уровня"
                    )
                } else {
                    lang.t(
                        "$doneToday done today · max tier active",
                        "Выполнено сегодня: $doneToday · максимум активен"
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            GradientProgress(progress, Modifier.fillMaxWidth(), height = 6.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                tiers.forEach { (req, bonus) ->
                    val active = doneToday >= req
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                if (active) primary.copy(alpha = 0.14f) else colors.onSurface.copy(alpha = 0.04f),
                                AppShapes.small
                            )
                            .border(
                                1.dp,
                                if (active) primary else colors.onSurface.copy(alpha = 0.10f),
                                AppShapes.small
                            )
                            .padding(vertical = 6.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$req · +$bonus%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = if (active) primary else colors.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/** Секция ежедневных квестов / цепочек (3–7 дней). */
@Composable
private fun QuestsSection(
    quests: List<Quest>,
    doneToday: Int,
    todayStr: String,
    onCreate: (title: String, description: String, lengthDays: Int, targetPerDay: Int) -> Unit,
    onProgress: (Long) -> Unit,
    onReset: (Long) -> Unit,
    onFail: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    val lang = LocalLang.current
    val colors = LocalAppColors.current
    var showForm by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionTitle(lang.t("Quests", "Квесты"))
                Text(
                    lang.t(
                        "Short 3–7 day chains for extra XP",
                        "Короткие цепочки на 3–7 дней за дополнительный опыт"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = { showForm = !showForm }) {
                Text(
                    if (showForm) lang.t("Close", "Закрыть")
                    else lang.t("New quest", "Новый квест")
                )
            }
        }

        if (showForm) {
            QuestCreateForm(
                onCreate = { t, d, len, target ->
                    onCreate(t, d, len, target)
                    showForm = false
                }
            )
        }

        if (quests.isEmpty() && !showForm) {
            Panel(shape = AppShapes.large, padding = AppSpacing.md) {
                Text(
                    text = lang.t(
                        "No quests yet. Start a 3–7 day chain to earn bonus XP.",
                        "Пока нет квестов. Запусти цепочку на 3–7 дней за бонусный опыт."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        } else {
            quests.forEach { quest ->
                QuestCard(
                    quest = quest,
                    doneToday = doneToday,
                    todayStr = todayStr,
                    onProgress = { onProgress(quest.id) },
                    onReset = { onReset(quest.id) },
                    onFail = { onFail(quest.id) },
                    onDelete = { onDelete(quest.id) }
                )
            }
        }
    }
}

@Composable
private fun QuestCreateForm(
    onCreate: (title: String, description: String, lengthDays: Int, targetPerDay: Int) -> Unit
) {
    val lang = LocalLang.current
    val colors = LocalAppColors.current
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var lengthDays by remember { mutableIntStateOf(3) }
    var targetPerDay by remember { mutableIntStateOf(1) }
    val previewXp = GameRules.questRewardXp(lengthDays, targetPerDay)

    Panel(shape = AppShapes.large, padding = AppSpacing.md) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(lang.t("Quest title", "Название квеста")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(lang.t("Description (optional)", "Описание (необязательно)")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = lang.t("Length: $lengthDays days", "Длительность: $lengthDays дн."),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
            ) {
                (GameRules.QUEST_MIN_DAYS..GameRules.QUEST_MAX_DAYS).forEach { d ->
                    val selected = lengthDays == d
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary else colors.onSurface.copy(alpha = 0.05f),
                                AppShapes.small
                            )
                            .clickable { lengthDays = d }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$d",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else colors.onSurface
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = lang.t("Tasks per day: $targetPerDay", "Задач в день: $targetPerDay"),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                    OutlinedButton(
                        onClick = { if (targetPerDay > GameRules.QUEST_MIN_TARGET) targetPerDay-- },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) { Text("-") }
                    OutlinedButton(
                        onClick = { if (targetPerDay < GameRules.QUEST_MAX_TARGET) targetPerDay++ },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) { Text("+") }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = lang.t("Reward: +$previewXp XP", "Награда: +$previewXp опыта"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Button(
                    onClick = { onCreate(title, description, lengthDays, targetPerDay) },
                    enabled = title.isNotBlank()
                ) {
                    Text(lang.t("Start quest", "Запустить"))
                }
            }
        }
    }
}

@Composable
private fun QuestCard(
    quest: Quest,
    doneToday: Int,
    todayStr: String,
    onProgress: () -> Unit,
    onReset: () -> Unit,
    onFail: () -> Unit,
    onDelete: () -> Unit
) {
    val lang = LocalLang.current
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    val checkedToday = quest.lastProgressDate == todayStr
    val canCheckIn = !quest.completed && !quest.failed && !checkedToday && doneToday >= quest.targetPerDay
    val frac = (quest.daysCompleted.toFloat() / quest.lengthDays.coerceAtLeast(1)).coerceIn(0f, 1f)
    val statusText = when {
        quest.completed -> lang.t("Completed", "Выполнен")
        quest.failed -> lang.t("Failed", "Провален")
        checkedToday -> lang.t("Today counted", "Сегодня засчитано")
        else -> lang.t("Day ${quest.daysCompleted + 1} / ${quest.lengthDays}", "День ${quest.daysCompleted + 1} / ${quest.lengthDays}")
    }

    Panel(shape = AppShapes.large, padding = AppSpacing.md) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = quest.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "+${quest.rewardXp} XP",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (quest.completed) primary else colors.textSecondary
                )
            }
            if (quest.description.isNotBlank()) {
                Text(
                    text = quest.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (quest.completed || checkedToday) primary else colors.textSecondary
                )
                Text(
                    text = lang.t(
                        "${quest.daysCompleted}/${quest.lengthDays} days · target $doneToday/${quest.targetPerDay}",
                        "${quest.daysCompleted}/${quest.lengthDays} дн. · цель $doneToday/${quest.targetPerDay}"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary
                )
            }
            GradientProgress(frac, Modifier.fillMaxWidth(), height = 6.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
            ) {
                if (!quest.completed && !quest.failed) {
                    Button(
                        onClick = onProgress,
                        enabled = canCheckIn,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            if (checkedToday) lang.t("Done today", "Засчитано")
                            else lang.t("Count day", "Засчитать день"),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    TextButton(
                        onClick = onFail,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(lang.t("Fail", "Провалить"), style = MaterialTheme.typography.labelSmall)
                    }
                } else {
                    TextButton(
                        onClick = onReset,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(lang.t("Restart", "Начать снова"), style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = onDelete,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        lang.t("Delete", "Удалить"),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                }
            }
        }
    }
}
