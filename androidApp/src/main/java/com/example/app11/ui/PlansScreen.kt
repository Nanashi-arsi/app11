package com.example.app11.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.app11.data.Branch
import com.example.app11.data.DailyTask
import com.example.app11.data.Glyph
import com.example.app11.data.UnfinishedTask
import com.example.app11.i18n.LocalLang
import com.example.app11.i18n.localizedTitle
import com.example.app11.viewmodel.AlbumViewModel
import com.example.app11.viewmodel.GameUiState
import com.example.app11.viewmodel.GameViewModel

private val Sq = RoundedCornerShape(4.dp)

/**
 * Первая вкладка: «Планы».
 *
 * Сверху — Obsidian-хранилище дейликов: каждая активная задача автоматически
 * становится заметкой (название, описание, ветвь, тип, время), а выполненная
 * сразу исчезает из хранилища. Рядом кнопка «Невыполненные»: туда при смене дня
 * попадают задачи, которые так и остались без галочки.
 *
 * Ниже — доски-альбомы со связанными карточками на бесконечном поле.
 */
@Composable
fun PlansScreen(state: GameUiState, gameVm: GameViewModel, albumVm: AlbumViewModel) {
    AlbumsScreen(albumVm, header = { PlanHeader(state, gameVm) })
}

@Composable
private fun PlanHeader(state: GameUiState, vm: GameViewModel) {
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

    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        // ---------- Obsidian-хранилище дейликов ----------
        SectionTitle(lang.t("DAILY_VAULT", "ХРАНИЛИЩЕ_ДЕЙЛИКОВ"))
        Text(
            lang.t(
                "> Obsidian-style notes auto-synced from dailies: new tasks appear here, completed ones leave",
                "> заметки в духе Obsidian сами синхронизируются с дейликами: новые появляются здесь, выполненные исчезают"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        DailyVault(state)

        // ---------- Кнопка невыполненных задач ----------
        val missed = state.unfinishedTasks.size
        OutlinedButton(
            onClick = { showUnfinished = true },
            shape = Sq,
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = if (missed > 0) ErrorRed else MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            GlyphIcon(
                Glyph.CALENDAR, sizeDp = 18.dp,
                tint = if (missed > 0) ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (missed > 0) lang.t("[ UNFINISHED TASKS: $missed ]", "[ НЕВЫПОЛНЕННЫЕ ЗАДАЧИ: $missed ]")
                else lang.t("[ UNFINISHED TASKS ]", "[ НЕВЫПОЛНЕННЫЕ ЗАДАЧИ ]")
            )
        }

        Spacer(Modifier.height(4.dp))
        SectionTitle(lang.t("BOARDS", "ДОСКИ"))
        Text(
            lang.t(
                "> cards, notes and links on an infinite field. tap a board to open it",
                "> карточки, заметки и связи на бесконечном поле. нажми на доску, чтобы открыть её"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
    var openNote by remember { mutableStateOf<DailyTask?>(null) }

    openNote?.let { task ->
        DailyNoteDialog(
            task = task,
            queued = task.startDate > state.todayStr,
            onDismiss = { openNote = null }
        )
    }

    Panel(borderColor = MaterialTheme.colorScheme.primary) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlyphIcon(Glyph.NOTE, sizeDp = 18.dp, tint = MaterialTheme.colorScheme.primary)
            Text(
                lang.t(
                    "SYNCED_NOTES: ${notes.size}  |  DONE_AND_REMOVED: ${state.todayTasks.count { it.isDone }}",
                    "ЗАМЕТОК_СИНХРОНИЗИРОВАНО: ${notes.size}  |  ВЫПОЛНЕНО_И_УДАЛЕНО: ${state.todayTasks.count { it.isDone }}"
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        if (notes.isEmpty()) {
            Text(
                lang.t(
                    "> vault is empty: no active dailies. create a task on the Character tab",
                    "> хранилище пусто: активных дейликов нет. создай задачу во вкладке «Персонаж»"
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
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, Sq)
            .border(1.dp, if (queued) MaterialTheme.colorScheme.outline else color.copy(alpha = 0.7f), Sq)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlyphIcon(Glyph.NOTE, sizeDp = 16.dp, tint = if (queued) MaterialTheme.colorScheme.outline else color)
            Text(
                task.title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (queued) lang.t("QUEUED", "В ОЧЕРЕДИ")
                else "#${task.branch.localizedTitle(lang)}",
                style = MaterialTheme.typography.labelSmall,
                color = if (queued) MaterialTheme.colorScheme.onSurfaceVariant else branchColor(task.branch),
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        Text(
            lang.t(
                "> ${task.type.localizedTitle(lang)} | ${task.minutes} MIN | starts ${task.startDate}",
                "> ${task.type.localizedTitle(lang)} | ${task.minutes} МИН | старт ${task.startDate}"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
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

/** Полная заметка дейлика: открывается нажатием на строку в хранилище. */
@Composable
private fun DailyNoteDialog(task: DailyTask, queued: Boolean, onDismiss: () -> Unit) {
    val lang = LocalLang.current
    val color = taskColor(task.type)
    ConsoleDialog(
        title = "> ${task.title}",
        onDismiss = onDismiss,
        footer = {
            TextButton(onClick = onDismiss) { Text(lang.t("[ CLOSE ]", "[ ЗАКРЫТЬ ]")) }
        }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlyphIcon(task.branch.glyph, sizeDp = 18.dp, tint = branchColor(task.branch))
            Text(
                lang.t("BRANCH", "ВЕТВЬ") + ": " + task.branch.localizedTitle(lang),
                color = branchColor(task.branch), fontWeight = FontWeight.Bold
            )
        }
        Text(
            lang.t(
                "${task.type.localizedTitle(lang)} | difficulty ${task.difficulty}/10 | ${task.minutes} MIN",
                "${task.type.localizedTitle(lang)} | сложность ${task.difficulty}/10 | ${task.minutes} МИН"
            ),
            color = color,
            fontWeight = FontWeight.Bold
        )
        Text(
            if (queued) lang.t(
                "> queued daily: becomes active on ${task.startDate}",
                "> дейлик в очереди: станет активным ${task.startDate}"
            ) else lang.t(
                "> auto-synced with dailies. Complete it on the Character tab and it leaves the vault.",
                "> синхронизировано с дейликами. Выполни его во вкладке «Персонаж» — и заметка исчезнет из хранилища."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            lang.t("NOTE", "ЗАМЕТКА"),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            if (task.note.isBlank()) lang.t("> no description", "> описания нет") else task.note,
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
            lang.t("> DELETE_UNFINISHED?", "> УДАЛИТЬ_НЕВЫПОЛНЕННУЮ?"),
            u.title,
            onYes = { onDelete(u); pendingDelete = null },
            onNo = { pendingDelete = null }
        )
    }
    if (confirmClear) {
        ConfirmDialog(
            lang.t("> CLEAR_UNFINISHED?", "> ОЧИСТИТЬ_НЕВЫПОЛНЕННЫЕ?"),
            lang.t(
                "All ${tasks.size} archived tasks will be deleted. This cannot be undone.",
                "Все архивные задачи (${tasks.size}) будут удалены. Это действие нельзя отменить."
            ),
            onYes = { onClear(); confirmClear = false },
            onNo = { confirmClear = false }
        )
    }

    ConsoleDialog(
        title = lang.t("> UNFINISHED_TASKS", "> НЕВЫПОЛНЕННЫЕ_ЗАДАЧИ"),
        onDismiss = onDismiss,
        footer = {
            if (tasks.isNotEmpty()) {
                TextButton(onClick = { confirmClear = true }) {
                    Text(lang.t("[ CLEAR ALL ]", "[ ОЧИСТИТЬ ВСЁ ]"), color = ErrorRed)
                }
            }
            TextButton(onClick = onDismiss) { Text(lang.t("[ CLOSE ]", "[ ЗАКРЫТЬ ]")) }
        }
    ) {
        Text(
            lang.t(
                "> tasks that stayed unchecked when the day changed. Dailies themselves keep running.",
                "> задачи, которые остались без галочки при смене дня. Сами дейлики продолжают идти."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (tasks.isEmpty()) {
            Text(
                lang.t(
                    "> archive is empty. nothing was missed",
                    "> архив пуст. пропущенных задач нет"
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
    val color = taskColor(u.type)
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, Sq)
            .border(1.dp, color.copy(alpha = 0.6f), Sq)
            .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                lang.t("MISSED: ${u.missedDate}", "ПРОПУЩЕНО: ${u.missedDate}"),
                style = MaterialTheme.typography.labelSmall,
                color = ErrorRed,
                fontWeight = FontWeight.Bold
            )
            Text(u.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GlyphIcon(u.branch.glyph, sizeDp = 14.dp, tint = branchColor(u.branch))
                Text(
                    lang.t(
                        "${u.branch.localizedTitle(lang)} | ${u.type.localizedTitle(lang)} | " +
                                "difficulty ${u.difficulty}/10 | ${u.minutes} MIN",
                        "${u.branch.localizedTitle(lang)} | ${u.type.localizedTitle(lang)} | " +
                                "сложность ${u.difficulty}/10 | ${u.minutes} МИН"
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
                Glyph.TRASH, sizeDp = 18.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                contentDescription = lang.t("delete archived task", "удалить архивную задачу")
            )
        }
    }
}
