package com.example.app11.shared.domain.time

import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Игровые часы: даты и время для игры берутся только отсюда, а не из LocalDate.now()/
 * System.currentTimeMillis() — так работает защита от перевода системных часов (ClockGuard).
 *
 * Реализация на Android (SharedPreferences + SystemClock.elapsedRealtime + BOOT_COUNT)
 * живёт в androidApp (AndroidGameClock); на iOS — IosGameClock в iosMain.
 */
interface GameClock {

    /** Снимок часов: доверенное время, игровая дата и признак «системные часы переведены». */
    data class Snapshot(val trustedWallMs: Long, val today: LocalDate, val tampered: Boolean)

    /** Сверить системные часы с реально прошедшим временем и вернуть актуальный снимок. */
    fun sync(): Snapshot

    /** Последний известный снимок (без сверки; если ещё не сверяли — сверяет). */
    fun snapshot(): Snapshot
}

/** Текущее время в миллисекундах эпохи (платформенно-независимая замена System.currentTimeMillis()). */
@OptIn(ExperimentalTime::class)
fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()
