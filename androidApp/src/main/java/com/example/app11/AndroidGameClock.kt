package com.example.app11

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.provider.Settings
import com.example.app11.shared.domain.rules.ClockGuard
import com.example.app11.shared.domain.time.GameClock
import kotlinx.datetime.TimeZone

/**
 * Android-реализация общих игровых часов [GameClock] из :shared.
 * Даты и время для игры берутся отсюда, а не напрямую из LocalDate.now()/System.currentTimeMillis():
 * так работает защита от перевода системных часов (логика — в shared ClockGuard).
 *
 * Точка отсчёта хранится в SharedPreferences (не в базе, чтобы не менять схему ради
 * служебных данных). Ключи те же, что были раньше, — сохранённый anchor не теряется.
 * Пишем редко — не чаще раза в [ANCHOR_REFRESH_MS].
 */
class AndroidGameClock(
    context: Context,
    private val zone: TimeZone = TimeZone.currentSystemDefault()
) : GameClock {

    private val app = context.applicationContext
    private val prefs: SharedPreferences = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @Volatile private var current: GameClock.Snapshot? = null

    /**
     * Сверить системные часы с реально прошедшим временем и вернуть актуальный снимок.
     * Дешёвая операция: чтение из памяти + пара системных вызовов; запись на диск — редко.
     */
    @Synchronized
    override fun sync(): GameClock.Snapshot {
        val saved = loadAnchor()
        val boot = bootCount()
        val reading = ClockGuard.sync(saved, System.currentTimeMillis(), SystemClock.elapsedRealtime(), boot)
        persistIfNeeded(saved, reading.anchor)
        val snap = GameClock.Snapshot(
            trustedWallMs = reading.trustedWallMs,
            today = ClockGuard.dateOf(reading.trustedWallMs, zone),
            tampered = reading.tampered
        )
        current = snap
        return snap
    }

    /** Последний известный снимок (без сверки; если ещё не сверяли — сверяет). */
    override fun snapshot(): GameClock.Snapshot = current ?: sync()

    private fun bootCount(): Int = try {
        // BOOT_COUNT доступен для чтения без разрешений с API 24 (minSdk 26)
        Settings.Global.getInt(app.contentResolver, Settings.Global.BOOT_COUNT, 0)
    } catch (e: Exception) {
        0
    }

    private fun loadAnchor(): ClockGuard.Anchor? {
        if (!prefs.contains(KEY_ELAPSED)) return null
        return ClockGuard.Anchor(
            bootCount = prefs.getInt(KEY_BOOT, 0),
            elapsedMs = prefs.getLong(KEY_ELAPSED, 0L),
            trustedWallMs = prefs.getLong(KEY_TRUSTED_WALL, 0L)
        )
    }

    private fun persistIfNeeded(old: ClockGuard.Anchor?, new: ClockGuard.Anchor) {
        // Сохраняем при первой сверке, после перезагрузки и раз в 5 минут обычной работы.
        // Даже если запись потеряется, старая точка + монотонные часы дают то же время.
        val need = old == null || old.bootCount != new.bootCount ||
                new.elapsedMs - old.elapsedMs >= ANCHOR_REFRESH_MS
        if (!need) return
        prefs.edit()
            .putInt(KEY_BOOT, new.bootCount)
            .putLong(KEY_ELAPSED, new.elapsedMs)
            .putLong(KEY_TRUSTED_WALL, new.trustedWallMs)
            .apply()
    }

    companion object {
        private const val PREFS = "app11_clock"
        private const val KEY_BOOT = "boot_count"
        private const val KEY_ELAPSED = "anchor_elapsed_ms"
        private const val KEY_TRUSTED_WALL = "anchor_trusted_wall_ms"
        private const val ANCHOR_REFRESH_MS = 5 * 60 * 1000L     // раз в 5 минут
    }
}
