package com.example.app11.reminder

import java.time.Duration
import java.time.LocalDateTime

/**
 * Чистая арифметика времени для напоминаний (без Android — легко проверять тестами).
 */
object ReminderTime {
    /**
     * Через сколько миллисекунд наступит ближайшее время hour:minute строго после from.
     * Пример: from = 2026-12-15 20:00:00, target = 20:00 → ровно сутки (сегодня 20:00 уже наступило).
     * Пример: from = 2026-12-15 19:30:00, target = 20:00 → 30 минут.
     */
    fun delayUntilNext(hour: Int, minute: Int, from: LocalDateTime): Long {
        var next = from.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        if (!next.isAfter(from)) next = next.plusDays(1)
        return Duration.between(from, next).toMillis()
    }
}
