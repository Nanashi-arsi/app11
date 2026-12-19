package com.example.app11.shared.domain.rules

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Проверяем защиту от перевода системного времени (чистая логика, commonTest). */
class ClockGuardTest {

    private val w = 1_800_000_000_000L           // доверенное время в точке отсчёта
    private val e = 1_000_000L                   // elapsedRealtime в точке отсчёта
    private val anchor = ClockGuard.Anchor(bootCount = 1, elapsedMs = e, trustedWallMs = w)
    private val day = 24 * 60 * 60 * 1000L

    @Test fun firstRun_adoptsSystemClock() {
        val r = ClockGuard.sync(null, wallNowMs = 1_700_000_000_000L, elapsedNowMs = 5_000L, bootCount = 7)
        assertEquals(1_700_000_000_000L, r.trustedWallMs)
        assertFalse(r.tampered)
        assertEquals(ClockGuard.Anchor(7, 5_000L, 1_700_000_000_000L), r.anchor)
    }

    @Test fun normalProgress_acceptsSystemClock() {
        val r = ClockGuard.sync(anchor, wallNowMs = w + 10_000L, elapsedNowMs = e + 9_000L, bootCount = 1)
        assertEquals(w + 10_000L, r.trustedWallMs)   // расхождение 1 с — норма
        assertFalse(r.tampered)
    }

    @Test fun driftWithinTolerance_isAccepted() {
        val ok = ClockGuard.sync(anchor, wallNowMs = w + 60_000L + ClockGuard.TOLERANCE_MS,
            elapsedNowMs = e + 60_000L, bootCount = 1)
        assertFalse(ok.tampered)
        assertEquals(w + 60_000L + ClockGuard.TOLERANCE_MS, ok.trustedWallMs)

        val bad = ClockGuard.sync(anchor, wallNowMs = w + 60_000L + ClockGuard.TOLERANCE_MS + 1,
            elapsedNowMs = e + 60_000L, bootCount = 1)
        assertTrue(bad.tampered)
        assertEquals(w + 60_000L, bad.trustedWallMs)
    }

    @Test fun forwardJumpOneDay_isIgnored() {
        val s = ClockGuard.sync(anchor, wallNowMs = w + day + 60_000L, elapsedNowMs = e + 60_000L, bootCount = 1)
        assertTrue(s.tampered)
        assertEquals(w + 60_000L, s.trustedWallMs)   // прошла реально только минута
    }

    @Test fun backwardJumpOneDay_isIgnored() {
        val s = ClockGuard.sync(anchor, wallNowMs = w - day + 60_000L, elapsedNowMs = e + 60_000L, bootCount = 1)
        assertTrue(s.tampered)
        assertEquals(w + 60_000L, s.trustedWallMs)   // время не откатилось
    }

    @Test fun afterClockReturnsToNormal_tamperClears() {
        val jumped = ClockGuard.sync(anchor, wallNowMs = w + day + 60_000L, elapsedNowMs = e + 60_000L, bootCount = 1)
        // Пользователь вернул часы; с момента прошлой сверки реально прошла ещё минута
        val fixed = ClockGuard.sync(jumped.anchor, wallNowMs = w + 120_000L, elapsedNowMs = e + 120_000L, bootCount = 1)
        assertFalse(fixed.tampered)
        assertEquals(w + 120_000L, fixed.trustedWallMs)
    }

    @Test fun reboot_adoptsSystemClock() {
        val s = ClockGuard.sync(anchor, wallNowMs = w + 3 * day, elapsedNowMs = 5_000L, bootCount = 2)
        assertFalse(s.tampered)
        assertEquals(w + 3 * day, s.trustedWallMs)
        assertEquals(ClockGuard.Anchor(2, 5_000L, w + 3 * day), s.anchor)
    }

    @Test fun rebootWithBackwardClock_doesNotGoBack() {
        // Телефон перезагрузили с часами на сутки назад: время не откатывается
        val afterBoot = ClockGuard.sync(anchor, wallNowMs = w - day, elapsedNowMs = 5_000L, bootCount = 2)
        assertFalse(afterBoot.tampered)              // после перезагрузки сверить не с чем
        assertEquals(w, afterBoot.trustedWallMs)

        // Дальше часы всё ещё сбиты — идут по реально прошедшему времени
        val later = ClockGuard.sync(afterBoot.anchor, wallNowMs = w - day + 60_000L,
            elapsedNowMs = 65_000L, bootCount = 2)
        assertTrue(later.tampered)
        assertEquals(w + 60_000L, later.trustedWallMs)
    }

    @Test fun elapsedGoingBackward_isTreatedAsReboot() {
        val s = ClockGuard.sync(anchor, wallNowMs = w + 60_000L, elapsedNowMs = 100L, bootCount = 1)
        assertFalse(s.tampered)
        assertEquals(w + 60_000L, s.trustedWallMs)
    }

    @Test fun dateOf_usesTimeZone() {
        val instant = 1_797_377_400_000L   // 2026-12-15T23:30:00Z
        assertEquals(LocalDate.parse("2026-12-15"), ClockGuard.dateOf(instant, TimeZone.of("UTC")))
        assertEquals(LocalDate.parse("2026-12-16"), ClockGuard.dateOf(instant, TimeZone.of("Asia/Vladivostok")))
    }
}
