package com.example.app11.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.app11.data.DayLog
import com.example.app11.data.Glyph
import com.example.app11.i18n.Lang
import com.example.app11.i18n.LocalLang
import com.example.app11.shared.domain.model.DayEvent
import com.example.app11.shared.domain.model.DayEventCategory
import com.example.app11.shared.domain.rules.GameRules
import com.example.app11.shared.domain.rules.GameRules.DayStatus
import com.example.app11.ui.theme.AppColors
import com.example.app11.ui.theme.AppShapes
import com.example.app11.ui.theme.AppSpacing
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

private val GreenDay = AppColors.Success
private val YellowDay = AppColors.Warning
private val RedDay = Color(0xFFF28181)

private val EventGlyphChoices = listOf(
    Glyph.CALENDAR, Glyph.STAR, Glyph.CHECK, Glyph.NOTE,
    Glyph.SPORT, Glyph.STUDY, Glyph.HOBBY, Glyph.BOOKS,
    Glyph.BOLT, Glyph.SUN
)

/** Цвет клетки по состоянию дня (null: клетка без заливки). */
private fun statusColor(s: DayStatus): Color? = when (s) {
    DayStatus.FULL -> GreenDay
    DayStatus.PARTIAL -> YellowDay
    DayStatus.MISSED -> RedDay
    else -> null
}

/** Календарь на месяц: нажатие на дату открывает карточку дня с событиями и замком. */
@Composable
fun CalendarDialog(
    logs: Map<String, DayLog>,
    today: LocalDate,
    observeEvents: (String) -> Flow<List<DayEvent>> = { emptyFlow() },
    onToggleClosed: (String) -> Unit = {},
    onAddEvent: (String, String, String, String?, Glyph, DayEventCategory) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateEvent: (DayEvent, String, String, String?, Glyph, DayEventCategory) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteEvent: (DayEvent) -> Unit = {},
    onDismiss: () -> Unit
) {
    val lang = LocalLang.current
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    var detailDate by remember { mutableStateOf<LocalDate?>(null) }

    val shift = month.atDay(1).dayOfWeek.value - 1
    val length = month.lengthOfMonth()
    val rows = (shift + length + 6) / 7

    fun statusOf(date: LocalDate): DayStatus {
        val l = logs[date.toString()]
        return GameRules.dayStatus(l?.total ?: 0, l?.done ?: 0, date == today)
    }

    val monthLocale = if (lang == Lang.RU) Locale.forLanguageTag("ru") else Locale.ENGLISH
    val monthName = month.month
        .getDisplayName(java.time.format.TextStyle.FULL_STANDALONE, monthLocale)
    val weekdays = if (lang == Lang.RU)
        listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    else listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    val openDate = detailDate
    if (openDate != null) {
        val iso = openDate.toString()
        val eventsFlow = remember(iso) { observeEvents(iso) }
        val events by eventsFlow.collectAsState(initial = emptyList())
        val dayLog = logs[iso]
        DayDetailDialog(
            date = openDate,
            log = dayLog,
            events = events,
            onToggleClosed = { onToggleClosed(iso) },
            onAddEvent = { title, desc, time, icon, category ->
                onAddEvent(iso, title, desc, time, icon, category)
            },
            onUpdateEvent = onUpdateEvent,
            onDeleteEvent = onDeleteEvent,
            onBack = { detailDate = null }
        )
        return
    }

    ConsoleDialog(
        title = lang.t("Calendar", "Календарь"),
        onDismiss = onDismiss,
        padding = 20.dp,
        footer = { TextButton(onClick = onDismiss) { Text(lang.t("Close", "Закрыть")) } }
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { month = month.minusMonths(1) }) {
                GlyphIcon(
                    Glyph.BACK, sizeDp = 18.dp,
                    contentDescription = lang.t("Previous month", "Предыдущий месяц")
                )
            }
            Text("$monthName ${month.year}", style = MaterialTheme.typography.titleSmall)
            TextButton(onClick = { month = month.plusMonths(1) }) {
                GlyphIcon(
                    Glyph.FORWARD, sizeDp = 18.dp,
                    contentDescription = lang.t("Next month", "Следующий месяц")
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            weekdays.forEach {
                Text(
                    it, Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        repeat(rows) { r ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(7) { c ->
                    val day = r * 7 + c - shift + 1
                    if (day in 1..length) {
                        val date = month.atDay(day)
                        val log = logs[date.toString()]
                        DayCell(
                            day = day,
                            dotColor = if ((log?.total ?: 0) > 0)
                                statusColor(statusOf(date)) else null,
                            isToday = date == today,
                            isClosed = log?.isClosed == true,
                            modifier = Modifier.weight(1f)
                        ) { detailDate = date }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }
        Text(
            lang.t("Tap a date to view events and day lock.", "Нажмите на дату для событий и блокировки дня."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DayCell(
    day: Int,
    dotColor: Color?,
    isToday: Boolean,
    isClosed: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    BoxWithConstraints(
        modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val ringSize = minOf(maxWidth, 34.dp)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
        ) {
            val ringMod = when {
                isToday -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                isClosed -> Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                else -> Modifier
            }
            Box(
                Modifier
                    .size(ringSize)
                    .then(ringMod),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "$day",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(dotColor ?: Color.Transparent, CircleShape))
                if (isClosed) {
                    Box(Modifier.size(4.dp).background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape))
                }
            }
        }
    }
}

@Composable
private fun DayDetailDialog(
    date: LocalDate,
    log: DayLog?,
    events: List<DayEvent>,
    onToggleClosed: () -> Unit,
    onAddEvent: (String, String, String?, Glyph, DayEventCategory) -> Unit,
    onUpdateEvent: (DayEvent, String, String, String?, Glyph, DayEventCategory) -> Unit,
    onDeleteEvent: (DayEvent) -> Unit,
    onBack: () -> Unit
) {
    val lang = LocalLang.current
    val isClosed = log?.isClosed == true
    var showForm by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<DayEvent?>(null) }

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf(Glyph.CALENDAR) }
    var category by remember { mutableStateOf(DayEventCategory.GENERAL) }

    fun openCreateForm() {
        editingEvent = null
        title = ""
        description = ""
        time = ""
        icon = Glyph.CALENDAR
        category = DayEventCategory.GENERAL
        showForm = true
    }

    fun openEditForm(e: DayEvent) {
        editingEvent = e
        title = e.title
        description = e.description
        time = e.time.orEmpty()
        icon = e.icon
        category = e.category
        showForm = true
    }

    ConsoleDialog(
        title = date.toString(),
        onDismiss = onBack,
        padding = 20.dp,
        footer = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { if (showForm) showForm = false else openCreateForm() },
                    enabled = !isClosed
                ) {
                    Text(
                        if (showForm) lang.t("Cancel edit", "Отменить")
                        else lang.t("Add event", "Добавить событие")
                    )
                }
                TextButton(onClick = onBack) { Text(lang.t("Back", "Назад")) }
            }
        }
    ) {
        // Top-left lock toggle + summary
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isClosed) MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleClosed)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    DayLockIcon(
                        isClosed = isClosed,
                        tint = if (isClosed) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                        size = 18.dp
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    if (isClosed) lang.t("Day closed (locked)", "День закрыт (защищён)")
                    else lang.t("Day open (editable)", "День открыт (редактирование)"),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isClosed) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    if (log == null || log.total == 0)
                        lang.t("No daily tasks logged", "Задачи не отмечены")
                    else lang.t(
                        "${log.done}/${log.total} daily tasks done",
                        "Выполнено дейликов: ${log.done}/${log.total}"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (isClosed) {
            Text(
                lang.t(
                    "Editing and deleting events are disabled while this day is locked. Tap the lock icon to reopen.",
                    "Добавление, правка и удаление отключены, пока день закрыт. Нажмите замок, чтобы открыть."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (showForm && !isClosed) {
            Surface(
                shape = AppShapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        if (editingEvent == null) lang.t("New event", "Новое событие")
                        else lang.t("Edit event", "Изменить событие"),
                        style = MaterialTheme.typography.titleSmall
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        label = { Text(lang.t("Title", "Название")) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = AppShapes.medium
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(lang.t("Description (optional)", "Описание (необязательно)")) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 1,
                        maxLines = 3,
                        shape = AppShapes.medium
                    )
                    OutlinedTextField(
                        value = time,
                        onValueChange = { time = it },
                        singleLine = true,
                        label = { Text(lang.t("Time HH:mm (optional)", "Время ЧЧ:мм (необязательно)")) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = AppShapes.medium
                    )
                    Text(lang.t("Icon", "Иконка"), style = MaterialTheme.typography.labelMedium)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EventGlyphChoices.forEach { g ->
                            val selected = g == icon
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { icon = g },
                                contentAlignment = Alignment.Center
                            ) {
                                GlyphIcon(
                                    g,
                                    sizeDp = 16.dp,
                                    tint = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Text(lang.t("Category", "Категория"), style = MaterialTheme.typography.labelMedium)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DayEventCategory.entries.forEach { cat ->
                            val selected = cat == category
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { category = cat }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    cat.localizedTitle(lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                val trimmedTime = time.trim().takeIf { it.isNotEmpty() }
                                val existing = editingEvent
                                if (existing == null) {
                                    onAddEvent(title, description, trimmedTime, icon, category)
                                } else {
                                    onUpdateEvent(existing, title, description, trimmedTime, icon, category)
                                }
                                showForm = false
                                editingEvent = null
                            },
                            enabled = title.isNotBlank()
                        ) {
                            Text(lang.t("Save", "Сохранить"))
                        }
                    }
                }
            }
        }

        // Events list
        if (events.isEmpty()) {
            Text(
                lang.t("No events for this day.", "Событий на этот день нет."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                events.forEach { event ->
                    Surface(
                        shape = AppShapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlyphIcon(
                                event.icon,
                                sizeDp = 18.dp,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    event.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val meta = listOfNotNull(
                                    event.time?.takeIf { it.isNotBlank() },
                                    event.category.localizedTitle(lang)
                                ).joinToString(" · ")
                                Text(
                                    meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (event.description.isNotBlank()) {
                                    Text(
                                        event.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = { openEditForm(event) },
                                enabled = !isClosed,
                                modifier = Modifier.size(32.dp)
                            ) {
                                GlyphIcon(
                                    Glyph.PENCIL,
                                    sizeDp = 15.dp,
                                    tint = if (isClosed) MaterialTheme.colorScheme.outline
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onDeleteEvent(event) },
                                enabled = !isClosed,
                                modifier = Modifier.size(32.dp)
                            ) {
                                GlyphIcon(
                                    Glyph.TRASH,
                                    sizeDp = 15.dp,
                                    tint = if (isClosed) MaterialTheme.colorScheme.outline
                                    else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Minimal drawn padlock: closed = editing blocked, open = editing allowed. */
@Composable
private fun DayLockIcon(isClosed: Boolean, tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
        // Body
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.2f, h * 0.45f),
            size = Size(w * 0.6f, h * 0.43f),
            cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
            style = stroke
        )
        // Shackle (shifted right/up slightly when open)
        val shackleShiftX = if (isClosed) 0f else w * 0.18f
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.3f + shackleShiftX, h * 0.12f),
            size = Size(w * 0.4f, h * 0.42f),
            style = stroke
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.3f + shackleShiftX, h * 0.33f),
            end = Offset(w * 0.3f + shackleShiftX, h * 0.45f),
            strokeWidth = w * 0.11f,
            cap = StrokeCap.Round
        )
        if (isClosed) {
            drawLine(
                color = tint,
                start = Offset(w * 0.7f, h * 0.33f),
                end = Offset(w * 0.7f, h * 0.45f),
                strokeWidth = w * 0.11f,
                cap = StrokeCap.Round
            )
        }
    }
}
