package com.example.app11.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.app11.shared.domain.rules.GameRules
import com.example.app11.shared.domain.rules.GameRules.DayStatus
import com.example.app11.data.DayLog
import com.example.app11.data.Glyph
import com.example.app11.i18n.Lang
import com.example.app11.i18n.LocalLang
import com.example.app11.ui.theme.AppColors
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

private val GreenDay = AppColors.Success
private val YellowDay = AppColors.Warning
private val RedDay = Color(0xFFF28181)   // не выполнено

/** Цвет клетки по состоянию дня (null: клетка без заливки). */
private fun statusColor(s: DayStatus): Color? = when (s) {
    DayStatus.FULL -> GreenDay
    DayStatus.PARTIAL -> YellowDay
    DayStatus.MISSED -> RedDay
    else -> null
}

/** Календарь на месяц: зелёные дни, жёлтые и красные. Правило цвета берётся из GameRules. */
@Composable
fun CalendarDialog(logs: Map<String, DayLog>, today: LocalDate, onDismiss: () -> Unit) {
    val lang = LocalLang.current
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    var selected by remember { mutableStateOf<LocalDate?>(null) }

    val shift = month.atDay(1).dayOfWeek.value - 1      // пустые клетки до 1-го числа (неделя с понедельника)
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

    ConsoleDialog(
        title = lang.t("Calendar", "Календарь"),
        onDismiss = onDismiss,
        padding = 20.dp,
        footer = { TextButton(onClick = onDismiss) { Text(lang.t("Close", "Закрыть")) } }
    ) {
        // Переключение месяцев
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { month = month.minusMonths(1); selected = null }) {
                GlyphIcon(
                    Glyph.BACK, sizeDp = 18.dp,
                    contentDescription = lang.t("previous month", "предыдущий месяц")
                )
            }
            Text("$monthName ${month.year}", style = MaterialTheme.typography.titleSmall)
            TextButton(onClick = { month = month.plusMonths(1); selected = null }) {
                GlyphIcon(
                    Glyph.FORWARD, sizeDp = 18.dp,
                    contentDescription = lang.t("next month", "следующий месяц")
                )
            }
        }
        // Дни недели
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            weekdays.forEach {
                Text(it, Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        // Сетка дней
        repeat(rows) { r ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(7) { c ->
                    val day = r * 7 + c - shift + 1
                    if (day in 1..length) {
                        val date = month.atDay(day)
                        DayCell(
                            day = day,
                            dotColor = if ((logs[date.toString()]?.total ?: 0) > 0)
                                statusColor(statusOf(date)) else null,
                            isToday = date == today, isSelected = date == selected,
                            modifier = Modifier.weight(1f)
                        ) { selected = date }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }

        // Что выбрано
        val sel = selected
        if (sel != null) {
            val l = logs[sel.toString()]
            Text(
                if (l == null || l.total == 0)
                    lang.t("$sel: no tasks", "$sel: задач нет")
                else lang.t(
                    "$sel: ${l.done}/${l.total} tasks done",
                    "$sel: выполнено ${l.done}/${l.total} задач"
                ),
                style = MaterialTheme.typography.bodySmall
            )
        }

    }
}

@Composable
private fun DayCell(
    day: Int, dotColor: Color?, isToday: Boolean, isSelected: Boolean,
    modifier: Modifier, onClick: () -> Unit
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
                isSelected -> Modifier.background(MaterialTheme.colorScheme.primary, CircleShape)
                isToday -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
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
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface
                )
            }
            Box(Modifier.size(6.dp).background(dotColor ?: Color.Transparent, CircleShape))
        }
    }
}


