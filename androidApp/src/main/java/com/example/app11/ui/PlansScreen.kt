package com.example.app11.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.app11.data.Branch
import com.example.app11.data.DailyTask
import com.example.app11.data.Glyph
import com.example.app11.data.UnfinishedTask
import com.example.app11.i18n.LocalLang
import com.example.app11.i18n.localizedTitle
import com.example.app11.ui.theme.AppShapes
import com.example.app11.ui.theme.AppSpacing
import com.example.app11.viewmodel.AlbumViewModel
import com.example.app11.viewmodel.GameUiState
import com.example.app11.viewmodel.GameViewModel

private val Sq = AppShapes.large

/**
 * Первая вкладка: «Планы».
 *
 * Сверху — хранилище дейликов: активные задачи дня и очередь показаны как
 * заметки, выполненные исчезают из списка. Ниже — доски-альбомы со
 * связанными карточками на бесконечном поле.
 */
@Composable
fun PlansScreen(state: GameUiState, gameVm: GameViewModel, albumVm: AlbumViewModel) {
    if (state.albumsVisible) {
        AlbumsScreen(albumVm, header = { PlanHeader(state, gameVm, showBoardsHeader = true) })
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppSpacing.lg)
        ) {
            item { PlanHeader(state, gameVm, showBoardsHeader = false) }
        }
    }
}

@Composable
private fun PlanHeader(state: GameUiState, vm: GameViewModel, showBoardsHeader: Boolean) {
    val lang = LocalLang.current
    var showUnfinished by remember { mutableStateOf(false) }

    if (showUnfinished) {
        UnfinishedDialog(
            tasks = state.unfinishedTasks,
            onDelete = { vm.deleteUnfinished(it) },
            onClear = { vm.clearUnfinished() },
            onDismiss = { showUnfinished = false }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
        // ---------- Хранилище дейликов ----------
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) {
                SectionTitle(lang.t("Daily vault", "Хранилище дейликов"))
            }
            if (state.unfinishedTasks.isNotEmpty()) {
                IconButton(onClick = { showUnfinished = true }) {
                    GlyphIcon(
                        Glyph.CALENDAR, sizeDp = 20.dp, tint = ErrorRed,
                        contentDescription = lang.t("Unfinished tasks", "Невыполненные задачи")
                    )
                }
            }
        }
        DailyVault(state)

        if (showBoardsHeader) {
            Spacer(Modifier.height(4.dp))
            SectionTitle(lang.t("Boards", "Доски"))
            Text(
                lang.t(
                    "Cards, notes and links on an infinite field",
                    "Карточки, заметки и связи на бесконечном поле"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Автосинхронизируемое хранилище: показывает все дейлики, которые ещё не выполнены
 * сегодня (и задачи, ждущие своей даты). Источник — state из Room, поэтому
 * создание/правка/выполнение задачи сразу отражаются здесь без ручного обновления.
 */
@Composable
private fun DailyVault(state: GameUiState) {
    val lang = LocalLang.current
    val active = state.todayTasks.filter { !it.isDone }
    val upcoming = state.upcomingTasks
    val notes = active + upcoming
    val done = state.todayTasks.count { it.isDone }
    var openNote by remember { mutableStateOf<DailyTask?>(null) }

    openNote?.let { task ->
        DailyNoteDialog(
            task = task,
            queued = task.startDate > state.todayStr,
            onDismiss = { openNote = null }
        )
    }

    Panel(padding = 16.dp) {
        if (notes.isNotEmpty() || done > 0) {
            Text(
                lang.t(
                    "${notes.size} active · $done completed",
                    "${notes.size} активных · $done выполнено"
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (notes.isEmpty() && done == 0) {
            Text(
                lang.t(
                    "Vault is empty: no active dailies. Create a task in Today",
                    "Хранилище пусто: активных дейликов нет. Создай задачу во вкладке «Сегодня»"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        notes.forEach { task ->
            DailyNoteRow(
                task = task,
                queued = task.startDate > state.todayStr,
                onClick = { openNote = task }
            )
        }
    }
}

/** Одна заметка-карточка в хранилище дейликов. */
@Composable
private fun DailyNoteRow(task: DailyTask, queued: Boolean, onClick: () -> Unit) {
    val lang = LocalLang.current
    val color = taskColor(task.type)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        GlyphIcon(Glyph.NOTE, sizeDp = 20.dp, tint = if (queued) MaterialTheme.colorScheme.outline else color)
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                task.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (queued) lang.t(
                    "${task.type.localizedTitle(lang)} | ${task.minutes} min | starts ${task.startDate}",
                    "${task.type.localizedTitle(lang)} | ${task.minutes} мин | старт ${task.startDate}"
                ) else lang.t(
                    "${task.type.localizedTitle(lang)} | ${task.minutes} min",
                    "${task.type.localizedTitle(lang)} | ${task.minutes} мин"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (task.note.isNotBlank()) {
                Text(
                    task.note,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Полная заметка дейлика: открывается нажатием на строку в хранилище. */
@Composable
private fun DailyNoteDialog(task: DailyTask, queued: Boolean, onDismiss: () -> Unit) {
    val lang = LocalLang.current
    val color = taskColor(task.type)
    ConsoleDialog(
        title = task.title,
        onDismiss = onDismiss,
        footer = {
            TextButton(onClick = onDismiss) { Text(lang.t("Close", "Закрыть")) }
        }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlyphIcon(task.branch.glyph, sizeDp = 18.dp, tint = branchColor(task.branch))
            Text(
                lang.t("Branch", "Ветвь") + ": " + task.branch.localizedTitle(lang),
                color = branchColor(task.branch), fontWeight = FontWeight.Bold
            )
        }
        Text(
            lang.t(
                "${task.type.localizedTitle(lang)} | difficulty ${task.difficulty}/10 | ${task.minutes} min",
                "${task.type.localizedTitle(lang)} | сложность ${task.difficulty}/10 | ${task.minutes} мин"
            ),
            color = color
        )
        Text(
            if (queued) lang.t(
                "Queued daily: becomes active on ${task.startDate}",
                "Дейлик в очереди: станет активным ${task.startDate}"
            ) else lang.t(
                "Complete it in Today and it leaves the vault.",
                "Выполни его во вкладке «Сегодня» — и заметка исчезнет из хранилища."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            lang.t("Note", "Заметка"),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            if (task.note.isBlank()) lang.t("No description", "Описания нет") else task.note,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

/** Окно архива невыполненных задач: список, удаление одной записи и очистка всех. */
@Composable
private fun UnfinishedDialog(
    tasks: List<UnfinishedTask>,
    onDelete: (UnfinishedTask) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalLang.current
    var pendingDelete by remember { mutableStateOf<UnfinishedTask?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    pendingDelete?.let { u ->
        ConfirmDialog(
            lang.t("Delete unfinished?", "Удалить невыполненную?"),
            u.title,
            onYes = { onDelete(u); pendingDelete = null },
            onNo = { pendingDelete = null }
        )
    }
    if (confirmClear) {
        ConfirmDialog(
            lang.t("Clear unfinished?", "Очистить невыполненные?"),
            lang.t(
                "All ${tasks.size} archived tasks will be deleted. This cannot be undone.",
                "Все архивные задачи (${tasks.size}) будут удалены. Это действие нельзя отменить."
            ),
            onYes = { onClear(); confirmClear = false },
            onNo = { confirmClear = false }
        )
    }

    ConsoleDialog(
        title = lang.t("Unfinished tasks", "Невыполненные задачи"),
        onDismiss = onDismiss,
        footer = {
            if (tasks.isNotEmpty()) {
                TextButton(onClick = { confirmClear = true }) {
                    Text(lang.t("Clear all", "Очистить всё"), color = ErrorRed)
                }
            }
            TextButton(onClick = onDismiss) { Text(lang.t("Close", "Закрыть")) }
        }
    ) {
        Text(
            lang.t(
                "Tasks that stayed unchecked when the day changed. Dailies themselves keep running.",
                "Задачи, которые остались без галочки при смене дня. Сами дейлики продолжают идти."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (tasks.isEmpty()) {
            Text(
                lang.t(
                    "Archive is empty. Nothing was missed",
                    "Архив пуст. Пропущенных задач нет"
                ),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        tasks.forEach { u ->
            UnfinishedRow(u = u, onDelete = { pendingDelete = u })
        }
    }
}

/** Одна архивная запись: дата пропуска, снимок задачи и удаление. */
@Composable
private fun UnfinishedRow(u: UnfinishedTask, onDelete: () -> Unit) {
    val lang = LocalLang.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, Sq)
            .border(1.dp, MaterialTheme.colorScheme.outline, Sq)
            .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
            Text(
                lang.t("Missed: ${u.missedDate}", "Пропущено: ${u.missedDate}"),
                style = MaterialTheme.typography.labelSmall,
                color = ErrorRed
            )
            Text(u.title, style = MaterialTheme.typography.titleSmall)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GlyphIcon(u.branch.glyph, sizeDp = 16.dp, tint = branchColor(u.branch))
                Text(
                    lang.t(
                        "${u.branch.localizedTitle(lang)} | ${u.type.localizedTitle(lang)} | " +
                                "difficulty ${u.difficulty}/10 | ${u.minutes} min",
                        "${u.branch.localizedTitle(lang)} | ${u.type.localizedTitle(lang)} | " +
                                "сложность ${u.difficulty}/10 | ${u.minutes} мин"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (u.note.isNotBlank()) {
                Text(u.note, style = MaterialTheme.typography.bodySmall, maxLines = 3,
                    overflow = TextOverflow.Ellipsis)
            }
        }
        IconButton(onClick = onDelete) {
            GlyphIcon(
                Glyph.TRASH, sizeDp = 20.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                contentDescription = lang.t("delete archived task", "удалить архивную задачу")
            )
        }
    }
}
