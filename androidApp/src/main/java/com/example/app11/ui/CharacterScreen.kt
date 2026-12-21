package com.example.app11.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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
import com.example.app11.i18n.avatarFrameShapeLabel
import com.example.app11.i18n.avatarFrameStyleLabel
import com.example.app11.i18n.avatarGlowLabel
import com.example.app11.i18n.avatarTitleLabel
import com.example.app11.i18n.avatarTitleRequirement
import com.example.app11.i18n.localizedTitle
import com.example.app11.ui.theme.AppColors
import com.example.app11.ui.theme.AppShapes
import com.example.app11.ui.theme.AppSpacing
import com.example.app11.ui.theme.FabShape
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
fun CharacterScreen(state: GameUiState, vm: GameViewModel) {
    val lang = LocalLang.current
    val p = state.progress
    var showAvatarDialog by remember { mutableStateOf(false) }
    var showCalendar by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<DailyTask?>(null) }
    var detailOpen by rememberSaveable { mutableStateOf(false) }
    var showNewTask by remember { mutableStateOf(false) }
    val dayLogs by vm.dayLogs.collectAsState()

    // Окно внешности: само открывается при первом запуске, потом — из экрана прокачки
    if (state.loaded && (!p.avatarChosen || showAvatarDialog)) {
        AvatarEditDialog(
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
    }

    // Календарь (кнопка в верхней панели экрана)
    if (showCalendar && state.todayStr.isNotEmpty()) {
        CalendarDialog(dayLogs, LocalDate.parse(state.todayStr)) { showCalendar = false }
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
                            else AppColors.TextSecondary,
                            contentDescription = lang.t("Calendar", "Календарь")
                        )
                    }
                }
            }

            // --- Компактная карточка профиля: целиком открывает экран прокачки ---
            appearItem {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, AppShapes.large)
                        .border(1.dp, MaterialTheme.colorScheme.outline, AppShapes.large)
                        .clickable { detailOpen = true }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
                ) {
                    AvatarView(
                        gender = p.gender, skinColor = p.skinColor, hairColor = p.hairColor,
                        hairStyle = p.hairStyle, eyeStyle = p.eyeStyle,
                        mouthStyle = p.mouthStyle, accessory = p.accessory,
                        outfitColor = p.outfitColor,
                        frameShape = p.avatarFrameShape, frameStyle = p.avatarFrameStyle,
                        glowColor = p.avatarGlowColor, starColor = p.avatarStarColor,
                        modifier = Modifier.size(72.dp)
                    )
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            avatarTitleLabel(p.avatarTitleId, lang),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
            appearItem {
                val total = state.todayTasks.size
                val done = state.todayTasks.count { it.isDone }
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
            if (state.todayTasks.isEmpty()) {
                appearItem {
                    Text(
                        lang.t("No tasks for today. Create one below", "На сегодня задач нет. Создай ниже"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
            appearItems(state.todayTasks, key = { it.id }) { task ->
                DailyCard(
                    task = task,
                    xp = vm.displayXp(task),                    // с учётом всех баффов и серии
                    onComplete = { vm.completeDaily(task) },
                    onEdit = { editingTask = task },
                    onDelete = { vm.deleteDaily(task) }
                )
            }

            // --- «Невозможный дейлик»: живёт вместе с дейликами, но со своей настройкой ---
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
        NewTaskSheet(
            previewXp = { type, diff, min -> vm.previewXp(type, diff, min) },
            onCreate = { title, note, type, branch, diff, min ->
                vm.createDaily(title, note, type, branch, diff, min)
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
    // «Дыхание» строки серии: заметно с 3 дней подряд
    val pulse by rememberInfiniteTransition(label = "streak").animateFloat(
        initialValue = 0.55f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse"
    )
    Panel {
        Text(
            "${lang.t("Level", "Уровень")}: ${p.level}", style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text("${lang.t("Rebirths", "Перерождения")}: ${p.rebirths}", style = MaterialTheme.typography.titleMedium)
        Text(
            "XP: ${p.currentXp}/${state.requiredXp}", style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        GradientProgress(state.xpFraction, Modifier.fillMaxWidth())
        Text(
            "${lang.t("Streak", "Серия")}: ${state.streak} ${lang.t("days", "дней")}  (${lang.t("best", "рекорд")} ${state.bestStreak})",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.alpha(if (state.streak >= 3) pulse else 1f)
        )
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
        Text(
            "${lang.t("Multiplier", "Множитель")}: ${fmtMult(state.totalMultiplier)}  " +
                    "(${lang.t("passive", "постоянный")} ${fmtMult(state.passiveMultiplier)} * " +
                    "${lang.t("temp", "временный")} ${fmtMult(state.tempMultiplier)})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Блок ACTIVE_BOOSTS: список баффов с таймерами. */
@Composable
fun BoostsPanel(state: GameUiState) {
    val lang = LocalLang.current
    Panel {
        Text(lang.t("Active boosts", "Активные баффы"), style = MaterialTheme.typography.titleMedium)
        state.boosts.forEach { b ->
            Text("${lang.t("Boost active", "Бафф активен")}: ${b.name} ${b.bonusText}", style = MaterialTheme.typography.bodyMedium)
            if (b.timer != null) {
                Text("  ${lang.t("Timer", "Таймер")}: ${b.timer}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary)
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
    previewXp: (TaskType, Int, Int) -> Int,
    onCreate: (String, String, TaskType, Branch, Int, Int) -> Unit,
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
    val primary = MaterialTheme.colorScheme.primary
    val xp = previewXp(type, difficulty.roundToInt(), minutes.roundToInt())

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
                    onCreate(title.trim(), note.trim(), type, branch, difficulty.roundToInt(), minutes.roundToInt())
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

// ---------------------------------------------------------------------
// Выбор внешности (пол, кожа, волосы, мимика, аксессуары, одежда)
/** Цвет-образец свечения для выбранной кнопки в редакторе. */
private fun glowSwatch(id: String): Color = when (id) {
    "amber" -> Color(0xFFFFB000)
    "green" -> Color(0xFF4CAF50)
    "purple" -> Color(0xFFB46BFF)
    "none" -> Color(0xFF6B7280)
    else -> Color(0xFF7DD3FC)
}

private val SkinPalette = listOf(0xFFFFDBB4, 0xFFF1C27D, 0xFFE0AC69, 0xFFC68642, 0xFF8D5524, 0xFF5C3A21)
private val HairPalette = listOf(0xFF2B1B17, 0xFF6B4423, 0xFFE6C068, 0xFFC0392B, 0xFF9E9E9E, 0xFF5B5BD6)
private val OutfitPalette = listOf(0xFF3B6EA5, 0xFF2EAD5B, 0xFFB46BFF, 0xFFE5484D, 0xFFE8B100, 0xFF374151)

private val HairStylesEn = listOf("Short", "Long", "Bob", "Curly", "Buzz")
private val HairStylesRu = listOf("Короткие", "Длинные", "Каре", "Кудри", "Ёжик")
private val EyeStylesEn = listOf("Normal", "Happy", "Calm", "Wink", "Surprised")
private val EyeStylesRu = listOf("Обычные", "Весёлые", "Спокойные", "Подмиг", "Удивление")
private val MouthStylesEn = listOf("Smile", "Neutral", "Smirk", "Open")
private val MouthStylesRu = listOf("Улыбка", "Нейтральный", "Ухмылка", "Открыт")
private val AccessoriesEn = listOf("None", "Glasses", "Headphones", "Cap", "Earrings", "Mask")
private val AccessoriesRu = listOf("Нет", "Очки", "Наушники", "Кепка", "Серьги", "Маска")

@Composable
fun AvatarEditDialog(
    initial: Appearance,
    firstRun: Boolean,
    level: Int = 1,
    rebirths: Int = 0,
    onSave: (Appearance) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalLang.current
    var gender by remember(initial) { mutableStateOf(initial.gender) }
    var skin by remember(initial) { mutableStateOf(initial.skinColor) }
    var hair by remember(initial) { mutableStateOf(initial.hairColor) }
    var hairStyle by remember(initial) { mutableIntStateOf(initial.hairStyle) }
    var eyeStyle by remember(initial) { mutableIntStateOf(initial.eyeStyle) }
    var mouthStyle by remember(initial) { mutableIntStateOf(initial.mouthStyle) }
    var accessory by remember(initial) { mutableIntStateOf(initial.accessory) }
    var outfit by remember(initial) { mutableStateOf(initial.outfitColor) }
    var frameShape by remember(initial) { mutableStateOf(initial.avatarFrameShape) }
    var frameStyle by remember(initial) { mutableStateOf(initial.avatarFrameStyle) }
    var glowColor by remember(initial) { mutableStateOf(initial.avatarGlowColor) }
    var titleId by remember(initial) { mutableStateOf(initial.avatarTitleId) }
    var starColor by remember(initial) { mutableStateOf(initial.avatarStarColor) }

    val preview = Appearance(
        gender = gender, skinColor = skin, hairColor = hair, hairStyle = hairStyle,
        eyeStyle = eyeStyle, mouthStyle = mouthStyle, accessory = accessory, outfitColor = outfit,
        avatarFrameShape = frameShape, avatarFrameStyle = frameStyle,
        avatarGlowColor = glowColor, avatarTitleId = titleId,
        avatarStarColor = starColor
    )
    val accent = MaterialTheme.colorScheme.primary
    val hairNames = if (lang == com.example.app11.i18n.Lang.RU) HairStylesRu else HairStylesEn
    val eyeNames = if (lang == com.example.app11.i18n.Lang.RU) EyeStylesRu else EyeStylesEn
    val mouthNames = if (lang == com.example.app11.i18n.Lang.RU) MouthStylesRu else MouthStylesEn
    val accessoryNames = if (lang == com.example.app11.i18n.Lang.RU) AccessoriesRu else AccessoriesEn

    ConsoleDialog(
        title = if (firstRun) lang.t("Create character", "Создание персонажа")
        else lang.t("Edit character", "Редактировать персонажа"),
        onDismiss = onDismiss,
        // При первом запуске закрыть окно нельзя: нужно выбрать внешность
        dismissible = !firstRun,
        footer = {
            TextButton(onClick = { onSave(preview) }) { Text(lang.t("OK", "ОК")) }
        }
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AvatarView(
                    gender = preview.gender, skinColor = preview.skinColor,
                    hairColor = preview.hairColor, hairStyle = preview.hairStyle,
                    eyeStyle = preview.eyeStyle, mouthStyle = preview.mouthStyle,
                    accessory = preview.accessory, outfitColor = preview.outfitColor,
                    frameShape = preview.avatarFrameShape, frameStyle = preview.avatarFrameStyle,
                    glowColor = preview.avatarGlowColor,
                    starColor = preview.avatarStarColor,
                    modifier = Modifier.size(124.dp)                // предпросмотр
                )
                AvatarTitle(preview.avatarTitleId)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("male" to lang.t("Male", "Мужской"), "female" to lang.t("Female", "Женский")).forEach { (g, name) ->
                if (gender == g) Button(onClick = { gender = g }, shape = ConsoleShape) { Text(name) }
                else OutlinedButton(onClick = { gender = g }, shape = ConsoleShape) { Text(name) }
            }
        }

        Text(lang.t("Skin", "Кожа"), style = MaterialTheme.typography.labelLarge)
        ColorRow(SkinPalette, skin) { skin = it }

        Text(lang.t("Hair color", "Цвет волос"), style = MaterialTheme.typography.labelLarge)
        ColorRow(HairPalette, hair) { hair = it }

        Text(lang.t("Hair style", "Причёска"), style = MaterialTheme.typography.labelLarge)
        ChoiceGrid(
            (0..4).toList(), hairStyle, 3, { hairNames[it] }, { accent }
        ) { hairStyle = it }

        Text(lang.t("Eyes", "Глаза"), style = MaterialTheme.typography.labelLarge)
        ChoiceGrid(
            (0..4).toList(), eyeStyle, 3, { eyeNames[it] }, { accent }
        ) { eyeStyle = it }

        Text(lang.t("Mouth", "Рот"), style = MaterialTheme.typography.labelLarge)
        ChoiceGrid(
            (0..3).toList(), mouthStyle, 2, { mouthNames[it] }, { accent }
        ) { mouthStyle = it }

        Text(lang.t("Accessory", "Аксессуар"), style = MaterialTheme.typography.labelLarge)
        ChoiceGrid(
            (0..5).toList(), accessory, 3, { accessoryNames[it] }, { accent }
        ) { accessory = it }

        Text(lang.t("Outfit", "Одежда"), style = MaterialTheme.typography.labelLarge)
        ColorRow(OutfitPalette, outfit) { outfit = it }

        Text(lang.t("Frame shape", "Форма рамки"), style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
            GameRules.FRAME_SHAPES.forEach { s ->
                val sel = s == frameShape
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(ConsoleShape)
                        .background(
                            if (sel) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                            ConsoleShape
                        )
                        .border(
                            1.dp,
                            if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            ConsoleShape
                        )
                        .clickable { frameShape = s }
                        .padding(vertical = 6.dp)
                ) {
                    FrameShapePreview(s, selected = sel, modifier = Modifier.size(30.dp))
                    Text(
                        avatarFrameShapeLabel(s, lang),
                        style = MaterialTheme.typography.labelMedium, maxLines = 1,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Text(lang.t("Frame style", "Стиль рамки"), style = MaterialTheme.typography.labelLarge)
        ChoiceGrid(
            GameRules.FRAME_STYLES, frameStyle, 4,
            { avatarFrameStyleLabel(it, lang) }, { accent }
        ) { frameStyle = it }

        Text(lang.t("Glow color", "Цвет свечения"), style = MaterialTheme.typography.labelLarge)
        ChoiceGrid(
            GameRules.GLOW_COLORS, glowColor, 3,
            { avatarGlowLabel(it, lang) }, { glowSwatch(it) }
        ) { glowColor = it }

        Text(lang.t("Title", "Титул"), style = MaterialTheme.typography.labelLarge)
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
            GameRules.AVATAR_TITLES.forEach { id ->
                val unlocked = GameRules.avatarTitleUnlocked(id, level, rebirths)
                val sel = id == titleId
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ConsoleShape)
                        .background(
                            if (sel) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                            ConsoleShape
                        )
                        .border(
                            1.dp,
                            if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            ConsoleShape
                        )
                        .then(if (unlocked) Modifier.clickable { titleId = id } else Modifier)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    if (!unlocked) {
                        GlyphIcon(Glyph.LOCK, sizeDp = 16.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(8.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            avatarTitleLabel(id, lang),
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                            color = if (unlocked) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!unlocked) {
                            Text(
                                avatarTitleRequirement(id, lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorRow(colors: List<Long>, selected: Long, onPick: (Long) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
        colors.forEach { c ->
            val isSel = c == selected
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(c))
                    .border(
                        if (isSel) 3.dp else 1.dp,
                        if (isSel) MaterialTheme.colorScheme.primary else AppColors.TextTertiary,
                        CircleShape
                    )
                    .clickable { onPick(c) }
            )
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

/** Точка одного дня: сделано — акцент, текущая — обводка, будущее — нейтральная поверхность. */
@Composable
private fun ChallengeDayDot(index: Int, daysDone: Int) {
    val done = index < daysDone
    val current = index == daysDone
    Box(
        Modifier
            .size(8.dp)
            .background(
                when {
                    done -> ChallengeColor
                    current -> Color.Transparent
                    else -> MaterialTheme.colorScheme.surface
                },
                CircleShape
            )
            .then(
                if (current) Modifier.border(2.dp, ChallengeColor, CircleShape)
                else Modifier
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
        Text(
            lang.t(
                "No active challenge. Start one (min $minDays days)",
                "Активного испытания нет. Запусти одно (минимум $minDays дней)"
            ),
            style = MaterialTheme.typography.bodyMedium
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
