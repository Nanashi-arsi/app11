package com.example.app11.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.cash.sqldelight.db.SqlDriver
import com.example.app11.MainActivity
import com.example.app11.R
import com.example.app11.i18n.Lang
import com.example.app11.i18n.language
import com.example.app11.i18n.localizedTitle
import com.example.app11.shared.db.AndroidSqlDelightDriverFactory
import com.example.app11.shared.domain.model.DailyTask
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.repository.TaskRepository
import com.example.app11.shared.domain.rules.GameRules
import com.example.app11.shared.domain.time.GameClock
import com.example.app11.shared.domain.usecase.CompleteTaskUseCase
import com.example.app11.shared.module.ModuleRegistry
import com.example.app11.ui.theme.AppColors
import com.example.app11.ui.theme.appColorsFor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/**
 * Хранилище состояния виджета «Сегодня» в SharedPreferences (без изменений схемы БД).
 * Запоминает текущую показанную задачу, время последнего обновления и активный таймер принятия.
 */
private object TodayWidgetPrefs {
    private const val PREFS = "app11_today_widget"
    private const val KEY_CURRENT_TASK_ID = "current_task_id"
    private const val KEY_CURRENT_DATE = "current_date"
    private const val KEY_SHOWN_AT_MS = "shown_at_ms"
    private const val KEY_ACCEPTED_TASK_ID = "accepted_task_id"
    private const val KEY_ACCEPTED_START_MS = "accepted_start_ms"
    private const val KEY_ACCEPTED_DURATION_MS = "accepted_duration_ms"
    private const val KEY_ACCEPTED_END_MS = "accepted_end_ms"

    data class State(
        val currentTaskId: Long,
        val currentDate: String,
        val shownAtMs: Long,
        val acceptedTaskId: Long,
        val acceptedStartMs: Long,
        val acceptedDurationMs: Long,
        val acceptedEndMs: Long
    ) {
        val hasAccepted: Boolean get() = acceptedTaskId > 0L && acceptedEndMs > 0L
    }

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(ctx: Context): State {
        val p = prefs(ctx)
        return State(
            currentTaskId = p.getLong(KEY_CURRENT_TASK_ID, -1L),
            currentDate = p.getString(KEY_CURRENT_DATE, "") ?: "",
            shownAtMs = p.getLong(KEY_SHOWN_AT_MS, 0L),
            acceptedTaskId = p.getLong(KEY_ACCEPTED_TASK_ID, -1L),
            acceptedStartMs = p.getLong(KEY_ACCEPTED_START_MS, 0L),
            acceptedDurationMs = p.getLong(KEY_ACCEPTED_DURATION_MS, 0L),
            acceptedEndMs = p.getLong(KEY_ACCEPTED_END_MS, 0L)
        )
    }

    fun saveCurrent(ctx: Context, taskId: Long, date: String, shownAtMs: Long) {
        prefs(ctx).edit()
            .putLong(KEY_CURRENT_TASK_ID, taskId)
            .putString(KEY_CURRENT_DATE, date)
            .putLong(KEY_SHOWN_AT_MS, shownAtMs)
            .apply()
    }

    fun saveAccepted(
        ctx: Context,
        taskId: Long,
        date: String,
        startMs: Long,
        durationMs: Long,
        endMs: Long
    ) {
        prefs(ctx).edit()
            .putLong(KEY_CURRENT_TASK_ID, taskId)
            .putString(KEY_CURRENT_DATE, date)
            .putLong(KEY_SHOWN_AT_MS, startMs)
            .putLong(KEY_ACCEPTED_TASK_ID, taskId)
            .putLong(KEY_ACCEPTED_START_MS, startMs)
            .putLong(KEY_ACCEPTED_DURATION_MS, durationMs)
            .putLong(KEY_ACCEPTED_END_MS, endMs)
            .apply()
    }

    fun clearAccepted(ctx: Context) {
        prefs(ctx).edit()
            .remove(KEY_ACCEPTED_TASK_ID)
            .remove(KEY_ACCEPTED_START_MS)
            .remove(KEY_ACCEPTED_DURATION_MS)
            .remove(KEY_ACCEPTED_END_MS)
            .apply()
    }
}

/**
 * Планировщик таймеров виджета: сочетает WorkManager (переживает перезагрузку и Doze)
 * и неточный AlarmManager.setAndAllowWhileIdle (не требует SCHEDULE_EXACT_ALARM).
 */
private object TodayWidgetScheduler {
    private const val WORK_TIMER = "app11_today_widget_timer"
    private const val WORK_ROTATE = "app11_today_widget_rotate"
    private const val ALARM_REQ_TIMER = 2001
    private const val ALARM_REQ_ROTATE = 2002

    fun scheduleCompletion(ctx: Context, endMs: Long) {
        val appCtx = ctx.applicationContext
        val delayMs = (endMs - System.currentTimeMillis()).coerceAtLeast(1_000L)
        cancelRotation(appCtx)

        val request = OneTimeWorkRequestBuilder<TodayWidgetTimerWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()
        runCatching {
            WorkManager.getInstance(appCtx)
                .enqueueUniqueWork(WORK_TIMER, ExistingWorkPolicy.REPLACE, request)
        }
        setAlarm(appCtx, ALARM_REQ_TIMER, TodayWidgetProvider.ACTION_TIMER_TICK, System.currentTimeMillis() + delayMs)
    }

    fun cancelCompletion(ctx: Context) {
        val appCtx = ctx.applicationContext
        runCatching { WorkManager.getInstance(appCtx).cancelUniqueWork(WORK_TIMER) }
        cancelAlarm(appCtx, ALARM_REQ_TIMER, TodayWidgetProvider.ACTION_TIMER_TICK)
    }

    fun scheduleRotation(ctx: Context, delayMs: Long) {
        val appCtx = ctx.applicationContext
        val safeDelay = delayMs.coerceAtLeast(1_000L)
        val request = OneTimeWorkRequestBuilder<TodayWidgetRotateWorker>()
            .setInitialDelay(safeDelay, TimeUnit.MILLISECONDS)
            .build()
        runCatching {
            WorkManager.getInstance(appCtx)
                .enqueueUniqueWork(WORK_ROTATE, ExistingWorkPolicy.REPLACE, request)
        }
        setAlarm(appCtx, ALARM_REQ_ROTATE, TodayWidgetProvider.ACTION_ROTATE_IDLE, System.currentTimeMillis() + safeDelay)
    }

    fun cancelRotation(ctx: Context) {
        val appCtx = ctx.applicationContext
        runCatching { WorkManager.getInstance(appCtx).cancelUniqueWork(WORK_ROTATE) }
        cancelAlarm(appCtx, ALARM_REQ_ROTATE, TodayWidgetProvider.ACTION_ROTATE_IDLE)
    }

    private fun alarmIntent(ctx: Context, reqCode: Int, action: String): PendingIntent {
        val intent = Intent(ctx, TodayWidgetProvider::class.java).apply { this.action = action }
        return PendingIntent.getBroadcast(
            ctx,
            reqCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun setAlarm(ctx: Context, reqCode: Int, action: String, triggerAtMs: Long) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching {
            am.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMs,
                alarmIntent(ctx, reqCode, action)
            )
        }
    }

    private fun cancelAlarm(ctx: Context, reqCode: Int, action: String) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching {
            am.cancel(alarmIntent(ctx, reqCode, action))
        }
    }
}

/** Фоновый воркер завершения принятой задачи (устойчив к перезагрузке устройства). */
class TodayWidgetTimerWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        return try {
            TodayWidgetProvider.handleTimerTick(applicationContext)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w("App11Widget", "Timer worker failed: ${e.javaClass.simpleName}: ${e.message}")
            Result.success()
        }
    }
}

/** Фоновый воркер ротации задачи спустя 1 час без касаний виджета. */
class TodayWidgetRotateWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        return try {
            TodayWidgetProvider.handleIdleRotation(applicationContext)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w("App11Widget", "Rotate worker failed: ${e.javaClass.simpleName}: ${e.message}")
            Result.success()
        }
    }
}

/**
 * Виджет рабочего стола «Сегодня»: показывает прогресс дня, серию побед и одну задачу с длительностью.
 * Нажатие на задачу запускает таймер принятия; по истечении времени задача отмечается выполненной
 * через CompleteTaskUseCase и подменяется следующей. Без касаний 1 час — задача меняется без отметки.
 * Работает полностью офлайн с учётом активной темы (включая светлую Super).
 */
class TodayWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context.applicationContext, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        TodayWidgetScheduler.cancelCompletion(context)
        TodayWidgetScheduler.cancelRotation(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val appCtx = context.applicationContext
        when (intent.action) {
            ACTION_ACCEPT_TASK -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                if (taskId <= 0L) return
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        acceptTaskSafely(appCtx, taskId)
                        refreshNow(appCtx)
                    } finally {
                        pending.finish()
                    }
                }
            }
            ACTION_TIMER_TICK -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        handleTimerTick(appCtx)
                    } finally {
                        pending.finish()
                    }
                }
            }
            ACTION_ROTATE_IDLE -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        handleIdleRotation(appCtx)
                    } finally {
                        pending.finish()
                    }
                }
            }
            ACTION_REFRESH,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        refreshNow(appCtx)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    companion object {
        private const val TAG = "App11Widget"
        const val ACTION_ACCEPT_TASK = "com.example.app11.widget.ACTION_ACCEPT_TASK"
        const val ACTION_TIMER_TICK = "com.example.app11.widget.ACTION_TIMER_TICK"
        const val ACTION_ROTATE_IDLE = "com.example.app11.widget.ACTION_ROTATE_IDLE"
        const val ACTION_REFRESH = "com.example.app11.widget.ACTION_REFRESH"
        const val EXTRA_TASK_ID = "task_id"

        private const val ONE_HOUR_MS = 60L * 60L * 1000L
        private const val RETRY_DELAY_MS = 5L * 60L * 1000L
        private const val ACCEPT_REQ_CODE = 2100

        /** Запрашивает обновление всех экземпляров виджета (безопасно вызывать с любого потока). */
        fun refreshAll(ctx: Context) {
            val appCtx = ctx.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val ids = manager.getAppWidgetIds(ComponentName(appCtx, TodayWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val intent = Intent(appCtx, TodayWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            runCatching { appCtx.sendBroadcast(intent) }
        }

        internal fun handleTimerTick(ctx: Context) {
            val manager = AppWidgetManager.getInstance(ctx)
            val ids = manager.getAppWidgetIds(ComponentName(ctx, TodayWidgetProvider::class.java))
            if (ids.isEmpty()) return
            updateWidgets(ctx, manager, ids)
        }

        internal fun handleIdleRotation(ctx: Context) {
            val manager = AppWidgetManager.getInstance(ctx)
            val ids = manager.getAppWidgetIds(ComponentName(ctx, TodayWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val prefs = TodayWidgetPrefs.load(ctx)
            val nowMs = System.currentTimeMillis()
            if (prefs.hasAccepted) {
                updateWidgets(ctx, manager, ids)
                return
            }
            val shouldRotate = prefs.shownAtMs <= 0L || (nowMs - prefs.shownAtMs) >= ONE_HOUR_MS
            updateWidgets(ctx, manager, ids, forceRotate = shouldRotate)
        }

        private fun acceptTaskSafely(ctx: Context, taskId: Long) {
            val existing = TodayWidgetPrefs.load(ctx)
            if (existing.hasAccepted) return
            try {
                val koin = GlobalContext.getOrNull() ?: return
                koin.get<SqlDriver>()
                koin.get<AndroidSqlDelightDriverFactory>().verifyOpen()
                val progress = koin.get<ProfileRepository>().getProgress() ?: return
                val today = koin.get<GameClock>().snapshot().today.toString()
                val stale = progress.lastResetDate != today
                val rawTasks = koin.get<TaskRepository>().getVisibleTasks(today)
                val tasks = if (stale) rawTasks.map { it.copy(isDone = false) } else rawTasks
                val task = tasks.firstOrNull { it.id == taskId && !it.isDone } ?: return

                val nowMs = System.currentTimeMillis()
                val durationMs = task.minutes.coerceAtLeast(1) * 60_000L
                val endMs = nowMs + durationMs
                TodayWidgetPrefs.saveAccepted(ctx, task.id, today, nowMs, durationMs, endMs)
                TodayWidgetScheduler.scheduleCompletion(ctx, endMs)
            } catch (e: Throwable) {
                Log.w(TAG, "Widget accept failed: ${e.javaClass.simpleName}: ${e.message}")
            }
        }

        private fun refreshNow(ctx: Context) {
            val manager = AppWidgetManager.getInstance(ctx)
            val ids = manager.getAppWidgetIds(ComponentName(ctx, TodayWidgetProvider::class.java))
            if (ids.isEmpty()) return
            updateWidgets(ctx, manager, ids)
        }

        private fun pickRandomTask(tasks: List<DailyTask>, excludeId: Long): DailyTask? {
            val undone = tasks.filter { !it.isDone }
            val pool = if (undone.isNotEmpty()) undone else tasks
            if (pool.isEmpty()) return null
            val filtered = if (pool.size > 1 && excludeId > 0L) {
                pool.filter { it.id != excludeId }.ifEmpty { pool }
            } else {
                pool
            }
            return filtered[Random.nextInt(filtered.size)]
        }

        private data class WidgetSnapshot(
            val colors: AppColors,
            val lang: Lang,
            val summary: String,
            val doneCount: Int,
            val totalCount: Int,
            val streakDays: Int,
            val featuredTask: DailyTask?,
            val acceptedEndMs: Long,
            val unavailable: Boolean
        )

        private fun loadSnapshot(ctx: Context, forceRotate: Boolean): WidgetSnapshot {
            val koin = GlobalContext.getOrNull()
                ?: return WidgetSnapshot(AppColors.Default, Lang.EN, "", 0, 0, 0, null, 0L, unavailable = true)
            val lang = runCatching { koin.get<ModuleRegistry>().language() }.getOrDefault(Lang.EN)
            val prefs = TodayWidgetPrefs.load(ctx)
            val nowMs = System.currentTimeMillis()
            return try {
                koin.get<SqlDriver>()
                koin.get<AndroidSqlDelightDriverFactory>().verifyOpen()
                val progress = koin.get<ProfileRepository>().getProgress()
                    ?: return WidgetSnapshot(AppColors.Default, lang, "", 0, 0, 0, null, 0L, unavailable = true)
                val colors = appColorsFor(progress.activeTheme)
                val clockSnap = koin.get<GameClock>().snapshot()
                val today = clockSnap.today.toString()
                val stale = progress.lastResetDate != today
                val taskRepo = koin.get<TaskRepository>()
                var rawTasks = taskRepo.getVisibleTasks(today)
                var tasks = if (stale) rawTasks.map { it.copy(isDone = false) } else rawTasks

                var activeEndMs = 0L
                var featured: DailyTask? = null
                var excludeId = -1L

                if (prefs.hasAccepted) {
                    val accepted = tasks.firstOrNull { it.id == prefs.acceptedTaskId }
                    when {
                        accepted == null || accepted.isDone || prefs.currentDate != today -> {
                            TodayWidgetPrefs.clearAccepted(ctx)
                            TodayWidgetScheduler.cancelCompletion(ctx)
                        }
                        nowMs >= prefs.acceptedEndMs -> {
                            koin.get<CompleteTaskUseCase>()(accepted.id, clockSnap.today, clockSnap.trustedWallMs)
                            excludeId = accepted.id
                            TodayWidgetPrefs.clearAccepted(ctx)
                            TodayWidgetScheduler.cancelCompletion(ctx)
                            CalendarWidgetProvider.refreshAll(ctx)
                            rawTasks = taskRepo.getVisibleTasks(today)
                            tasks = if (stale) {
                                rawTasks.map { if (it.id == accepted.id) it else it.copy(isDone = false) }
                            } else {
                                rawTasks
                            }
                        }
                        else -> {
                            featured = accepted
                            activeEndMs = prefs.acceptedEndMs
                            TodayWidgetScheduler.scheduleCompletion(ctx, prefs.acceptedEndMs)
                        }
                    }
                }

                if (featured == null) {
                    val existing = if (prefs.currentDate == today && prefs.currentTaskId > 0L) {
                        tasks.firstOrNull { it.id == prefs.currentTaskId }
                    } else {
                        null
                    }
                    val hasUndone = tasks.any { !it.isDone }
                    val existingInvalid = existing == null || (existing.isDone && hasUndone)
                    val idleExpired = prefs.shownAtMs <= 0L || (nowMs - prefs.shownAtMs) >= ONE_HOUR_MS

                    if (forceRotate || existingInvalid || idleExpired || excludeId > 0L) {
                        val prevId = if (excludeId > 0L) excludeId else prefs.currentTaskId
                        featured = pickRandomTask(tasks, prevId)
                        if (featured != null) {
                            TodayWidgetPrefs.saveCurrent(ctx, featured.id, today, nowMs)
                            TodayWidgetScheduler.scheduleRotation(ctx, ONE_HOUR_MS)
                        } else {
                            TodayWidgetPrefs.saveCurrent(ctx, -1L, today, nowMs)
                            TodayWidgetScheduler.cancelRotation(ctx)
                        }
                    } else {
                        featured = existing
                        val remainingRotate = (prefs.shownAtMs + ONE_HOUR_MS - nowMs).coerceAtLeast(1_000L)
                        TodayWidgetScheduler.scheduleRotation(ctx, remainingRotate)
                    }
                }

                val freshProgress = if (excludeId > 0L) {
                    koin.get<ProfileRepository>().getProgress() ?: progress
                } else {
                    progress
                }
                val totalCount = tasks.size
                val doneCount = tasks.count { it.isDone }
                val streak = GameRules.activeStreak(
                    freshProgress.streakDays,
                    GameRules.daysSince(freshProgress.lastCompletionDate, today)
                )
                val summary = lang.t(
                    "Lv ${freshProgress.level} · ${freshProgress.currentXp} XP",
                    "Ур. ${freshProgress.level} · ${freshProgress.currentXp} XP"
                )
                WidgetSnapshot(
                    colors = colors,
                    lang = lang,
                    summary = summary,
                    doneCount = doneCount,
                    totalCount = totalCount,
                    streakDays = streak,
                    featuredTask = featured,
                    acceptedEndMs = activeEndMs,
                    unavailable = false
                )
            } catch (e: Throwable) {
                Log.w(TAG, "Widget snapshot unavailable: ${e.javaClass.simpleName}: ${e.message}")
                if (prefs.hasAccepted) {
                    val retryAt = if (prefs.acceptedEndMs > nowMs) prefs.acceptedEndMs else nowMs + RETRY_DELAY_MS
                    TodayWidgetScheduler.scheduleCompletion(ctx, retryAt)
                }
                WidgetSnapshot(AppColors.Default, lang, "", 0, 0, 0, null, 0L, unavailable = true)
            }
        }

        private fun updateWidgets(
            ctx: Context,
            manager: AppWidgetManager,
            ids: IntArray,
            forceRotate: Boolean = false
        ) {
            val snap = loadSnapshot(ctx, forceRotate)
            val c = snap.colors
            val openAppIntent = PendingIntent.getActivity(
                ctx,
                0,
                Intent(ctx, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            ids.forEach { widgetId ->
                val views = RemoteViews(ctx.packageName, R.layout.widget_today)
                views.setInt(R.id.widget_bg, "setColorFilter", c.surface.toArgb())
                views.setTextViewText(R.id.widget_title, snap.lang.t("Today", "Сегодня"))
                views.setTextColor(R.id.widget_title, c.onSurface.toArgb())
                views.setTextViewText(R.id.widget_summary, snap.summary)
                views.setTextColor(R.id.widget_summary, c.textSecondary.toArgb())
                views.setOnClickPendingIntent(R.id.widget_header, openAppIntent)
                views.setOnClickPendingIntent(R.id.widget_stats_row, openAppIntent)
                views.setOnClickPendingIntent(R.id.widget_empty, openAppIntent)
                views.setOnClickPendingIntent(R.id.widget_random_block, openAppIntent)
                views.setChronometer(R.id.widget_countdown, 0L, null, false)
                views.setViewVisibility(R.id.widget_countdown, View.GONE)

                if (snap.unavailable) {
                    views.setViewVisibility(R.id.widget_stats_row, View.GONE)
                    views.setViewVisibility(R.id.widget_random_block, View.GONE)
                    views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                    views.setTextViewText(
                        R.id.widget_empty,
                        snap.lang.t("Open app to view today's tasks", "Откройте приложение для задач на сегодня")
                    )
                    views.setTextColor(R.id.widget_empty, c.textSecondary.toArgb())
                } else {
                    views.setViewVisibility(R.id.widget_stats_row, View.VISIBLE)
                    views.setTextViewText(
                        R.id.widget_tasks_count,
                        snap.lang.t(
                            "Tasks: ${snap.doneCount} / ${snap.totalCount}",
                            "Задачи: ${snap.doneCount} / ${snap.totalCount}"
                        )
                    )
                    views.setTextColor(R.id.widget_tasks_count, c.primary.toArgb())
                    views.setTextViewText(
                        R.id.widget_streak,
                        snap.lang.t(
                            "Streak: ${snap.streakDays}d",
                            "Серия: ${snap.streakDays}д"
                        )
                    )
                    views.setTextColor(R.id.widget_streak, c.textSecondary.toArgb())

                    val featured = snap.featuredTask
                    if (featured == null) {
                        views.setViewVisibility(R.id.widget_random_block, View.GONE)
                        views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                        views.setTextViewText(
                            R.id.widget_empty,
                            snap.lang.t("No tasks for today", "На сегодня задач нет")
                        )
                        views.setTextColor(R.id.widget_empty, c.textSecondary.toArgb())
                    } else {
                        views.setViewVisibility(R.id.widget_empty, View.GONE)
                        views.setViewVisibility(R.id.widget_random_block, View.VISIBLE)
                        val mins = featured.minutes.coerceAtLeast(1)
                        val titleWithDuration = "${featured.title} · $mins ${snap.lang.t("min", "мин")}"
                        val baseMeta = "${featured.type.localizedTitle(snap.lang)} · ${featured.branch.localizedTitle(snap.lang)}"
                        views.setTextViewText(R.id.widget_random_title, titleWithDuration)

                        when {
                            snap.acceptedEndMs > 0L -> {
                                val remainingMs = (snap.acceptedEndMs - System.currentTimeMillis()).coerceAtLeast(0L)
                                val chronoBase = SystemClock.elapsedRealtime() + remainingMs
                                views.setTextViewText(
                                    R.id.widget_random_meta,
                                    snap.lang.t("In progress", "В процессе")
                                )
                                views.setTextColor(R.id.widget_random_meta, c.primary.toArgb())
                                views.setViewVisibility(R.id.widget_countdown, View.VISIBLE)
                                views.setTextColor(R.id.widget_countdown, c.primary.toArgb())
                                views.setChronometer(R.id.widget_countdown, chronoBase, null, true)
                                views.setChronometerCountDown(R.id.widget_countdown, true)
                                views.setTextViewText(R.id.widget_random_check, "◉")
                                views.setTextColor(R.id.widget_random_check, c.primary.toArgb())
                                views.setTextColor(R.id.widget_random_title, c.onSurface.toArgb())
                                views.setOnClickPendingIntent(R.id.widget_random_row, openAppIntent)
                            }
                            featured.isDone -> {
                                views.setTextViewText(
                                    R.id.widget_random_meta,
                                    "$baseMeta · ${snap.lang.t("Done", "Готово")}"
                                )
                                views.setTextColor(R.id.widget_random_meta, c.textSecondary.toArgb())
                                views.setTextViewText(R.id.widget_random_check, "●")
                                views.setTextColor(R.id.widget_random_check, c.primary.toArgb())
                                views.setTextColor(R.id.widget_random_title, c.textSecondary.toArgb())
                                views.setOnClickPendingIntent(R.id.widget_random_row, openAppIntent)
                            }
                            else -> {
                                views.setTextViewText(
                                    R.id.widget_random_meta,
                                    "$baseMeta · ${snap.lang.t("Tap to start", "Нажмите для старта")}"
                                )
                                views.setTextColor(R.id.widget_random_meta, c.textSecondary.toArgb())
                                views.setTextViewText(R.id.widget_random_check, "○")
                                views.setTextColor(R.id.widget_random_check, c.outline.toArgb())
                                views.setTextColor(R.id.widget_random_title, c.onSurface.toArgb())
                                val acceptIntent = Intent(ctx, TodayWidgetProvider::class.java).apply {
                                    action = ACTION_ACCEPT_TASK
                                    putExtra(EXTRA_TASK_ID, featured.id)
                                }
                                val acceptPending = PendingIntent.getBroadcast(
                                    ctx,
                                    ACCEPT_REQ_CODE,
                                    acceptIntent,
                                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                                )
                                views.setOnClickPendingIntent(R.id.widget_random_row, acceptPending)
                            }
                        }
                    }
                }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
