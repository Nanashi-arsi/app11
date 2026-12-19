package com.example.app11

import com.example.app11.reminder.ReminderTime
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

/** Проверяем расчёт времени следующего напоминания (чистая функция, без Android). */
class ReminderTimeTest {

    @Test fun laterToday_returnsSameDayDelay() {
        val from = LocalDateTime.of(2026, 12, 15, 19, 30, 0)
        assertEquals(30 * 60 * 1000L, ReminderTime.delayUntilNext(20, 0, from))
    }

    @Test fun exactlyNow_movesToTomorrow() {
        val from = LocalDateTime.of(2026, 12, 15, 20, 0, 0)
        assertEquals(24 * 60 * 60 * 1000L, ReminderTime.delayUntilNext(20, 0, from))
    }

    @Test fun earlierToday_movesToTomorrow() {
        val from = LocalDateTime.of(2026, 12, 15, 21, 0, 0)
        assertEquals(23 * 60 * 60 * 1000L, ReminderTime.delayUntilNext(20, 0, from))
    }

    @Test fun secondsAreRoundedDownToZero() {
        val from = LocalDateTime.of(2026, 12, 15, 19, 59, 30)
        assertEquals(30 * 1000L, ReminderTime.delayUntilNext(20, 0, from))
    }

    @Test fun crossesMonthBoundary() {
        val from = LocalDateTime.of(2026, 12, 31, 23, 0, 0)
        assertEquals(60 * 60 * 1000L, ReminderTime.delayUntilNext(0, 0, from))
    }
}
