@file:OptIn(ExperimentalForeignApi::class)

package com.example.app11.shared.domain.time

import com.example.app11.shared.domain.rules.ClockGuard
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.value
import kotlinx.datetime.TimeZone
import platform.Foundation.NSLock
import platform.Foundation.NSUserDefaults
import platform.darwin.sysctlbyname
import platform.posix.CLOCK_MONOTONIC_RAW_APPROX
import platform.posix.clock_gettime_nsec_np
import platform.posix.timeval

/**
 * iOS-реализация общих игровых часов [GameClock] из :shared.
 *
 * Логика та же, что у AndroidGameClock: [ClockGuard] сравнивает системные часы
 * (nowMillis()) с монотонными часами с момента загрузки и не даёт перевести время назад
 * или прыгнуть вперёд больше чем на [ClockGuard.TOLERANCE_MS].
 *
 * Отличия платформы:
 *  - монотонные часы: `clock_gettime_nsec_np(CLOCK_MONOTONIC_RAW_APPROX)` —
 *    аналог `mach_continuous_time()`, тикает и во сне (в отличие от systemUptime);
 *  - «номер загрузки»: время загрузки из `sysctl kern.boottime` (на iOS нет BOOT_COUNT);
 *    после перезагрузки значение меняется, и ClockGuard начинает новую точку отсчёта;
 *  - хранилище: NSUserDefaults (стандартные, ключи те же, что на Android: app11_clock).
 *
 * Пишем редко — не чаще раза в [ANCHOR_REFRESH_MS]; доступ синхронизирован NSLock.
 */
class IosGameClock(
    private val zone: TimeZone = TimeZone.currentSystemDefault(),
    private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults
) : GameClock {

    private val lock = NSLock()
    private var current: GameClock.Snapshot? = null

    override fun sync(): GameClock.Snapshot {
        lock.lock()
        return try {
            syncLocked()
        } finally {
            lock.unlock()
        }
    }

    override fun snapshot(): GameClock.Snapshot {
        lock.lock()
        return try {
            current ?: syncLocked()
        } finally {
            lock.unlock()
        }
    }

    private fun syncLocked(): GameClock.Snapshot {
        val saved = loadAnchor()
        val reading = ClockGuard.sync(
            anchor = saved,
            wallNowMs = nowMillis(),
            elapsedNowMs = elapsedRealtimeMs(),
            bootCount = bootSessionId()
        )
        persistIfNeeded(saved, reading.anchor)
        val snap = GameClock.Snapshot(
            trustedWallMs = reading.trustedWallMs,
            today = ClockGuard.dateOf(reading.trustedWallMs, zone),
            tampered = reading.tampered
        )
        current = snap
        return snap
    }

    /** Монотонные миллисекунды с загрузки, включая сон устройства (continuous time). */
    private fun elapsedRealtimeMs(): Long =
        (clock_gettime_nsec_np(CLOCK_MONOTONIC_RAW_APPROX.toUInt()) / 1_000_000uL).toLong()

    /** Идентификатор текущей загрузки: секунды epoch момента старта системы. */
    private fun bootSessionId(): Int = memScoped {
        val bootTime = alloc<timeval>()
        val size = alloc<kotlinx.cinterop.ULongVar>()
        size.value = sizeOf<timeval>().toULong()
        val rc = sysctlbyname("kern.boottime", bootTime.ptr, size.ptr, null, 0uL)
        if (rc == 0) bootTime.tv_sec.toInt() else 0
    }

    private fun loadAnchor(): ClockGuard.Anchor? {
        if (defaults.objectForKey(KEY_ELAPSED) == null) return null
        return ClockGuard.Anchor(
            bootCount = defaults.integerForKey(KEY_BOOT).toInt(),
            elapsedMs = defaults.integerForKey(KEY_ELAPSED),
            trustedWallMs = defaults.integerForKey(KEY_TRUSTED_WALL)
        )
    }

    private fun persistIfNeeded(old: ClockGuard.Anchor?, new: ClockGuard.Anchor) {
        val need = old == null || old.bootCount != new.bootCount ||
            new.elapsedMs - old.elapsedMs >= ANCHOR_REFRESH_MS
        if (!need) return
        defaults.setInteger(new.bootCount.toLong(), forKey = KEY_BOOT)
        defaults.setInteger(new.elapsedMs, forKey = KEY_ELAPSED)
        defaults.setInteger(new.trustedWallMs, forKey = KEY_TRUSTED_WALL)
    }

    companion object {
        private const val KEY_BOOT = "boot_count"
        private const val KEY_ELAPSED = "anchor_elapsed_ms"
        private const val KEY_TRUSTED_WALL = "anchor_trusted_wall_ms"
        private const val ANCHOR_REFRESH_MS = 5 * 60 * 1000L     // раз в 5 минут
    }
}
