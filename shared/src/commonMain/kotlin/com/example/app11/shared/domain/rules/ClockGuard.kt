package com.example.app11.shared.domain.rules

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Чистая логика защиты от перевода системного времени (commonMain, проверяется юнит-тестами).
 *
 * Идея: сравниваем два независимых источника времени.
 *  - системные часы (System.currentTimeMillis) — их пользователь может перевести вручную;
 *  - монотонные часы с момента загрузки (SystemClock.elapsedRealtime) — их перевести нельзя,
 *    они всегда идут с реальной скоростью.
 *
 * В Anchor храним последнее «доверенное» время (trustedWallMs) и показание монотонных часов
 * (elapsedMs) в этот момент. При следующей сверке ожидаемое время =
 *     trustedWallMs + (прошло по монотонным часам).
 * Если системные часы расходятся с ожидаемым больше чем на [TOLERANCE_MS] — это скачок:
 * игнорируем переведённое время и продолжаем идти по реально прошедшему.
 *
 * Перезагрузка телефона обнуляет монотонные часы, поэтому после неё (другой bootCount)
 * приходится снова доверять системным часам — но не разрешаем времени уйти назад
 * относительно последнего доверенного значения.
 */
object ClockGuard {

    /** Насколько системные часы могут разойтись с реальным временем без подозрений. */
    const val TOLERANCE_MS = 2 * 60 * 1000L          // 2 минуты

    data class Anchor(
        val bootCount: Int,         // номер загрузки устройства
        val elapsedMs: Long,        // SystemClock.elapsedRealtime() в момент сверки
        val trustedWallMs: Long     // доверенное время (epoch ms) в этот момент
    )

    data class Reading(
        val trustedWallMs: Long,    // время, по которому живёт игра
        val tampered: Boolean,      // системные часы расходятся с реальным временем
        val anchor: Anchor          // новое состояние для сохранения
    )

    /**
     * Сверяет системные часы с сохранённой точкой отсчёта.
     *
     * @param anchor сохранённая точка или null при первом запуске
     * @param wallNowMs System.currentTimeMillis()
     * @param elapsedNowMs SystemClock.elapsedRealtime()
     * @param bootCount номер текущей загрузки (Settings.Global.BOOT_COUNT)
     */
    fun sync(anchor: Anchor?, wallNowMs: Long, elapsedNowMs: Long, bootCount: Int): Reading {
        // Первый запуск, перезагрузка или монотонные часы «откатились»: измерить реально
        // прошедшее время нельзя. Доверяем системным часам, но не назад от trustedWallMs.
        if (anchor == null || anchor.bootCount != bootCount || elapsedNowMs < anchor.elapsedMs) {
            val trusted = if (anchor == null) wallNowMs else maxOf(wallNowMs, anchor.trustedWallMs)
            return Reading(trusted, tampered = false, anchor = Anchor(bootCount, elapsedNowMs, trusted))
        }

        // Та же загрузка: реально прошло столько, сколько показывают монотонные часы.
        val candidate = anchor.trustedWallMs + (elapsedNowMs - anchor.elapsedMs)
        val drift = wallNowMs - candidate

        return if (abs(drift) <= TOLERANCE_MS) {
            // Часы идут верно (или их только что поправили на пару минут) — принимаем системное время
            Reading(wallNowMs, tampered = false, anchor = Anchor(bootCount, elapsedNowMs, wallNowMs))
        } else {
            // Скачок: игнорируем переведённое время, идём по реально прошедшему
            Reading(candidate, tampered = true, anchor = Anchor(bootCount, elapsedNowMs, candidate))
        }
    }

    /** Дата в заданной зоне по доверенному времени (часовой пояс не влияет на сам момент времени). */
    @OptIn(ExperimentalTime::class)
    fun dateOf(trustedWallMs: Long, zone: TimeZone): LocalDate =
        Instant.fromEpochMilliseconds(trustedWallMs).toLocalDateTime(zone).date
}
