package com.example.app11.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext
import kotlin.random.Random

/**
 * Виджет рабочего стола: общее число задач на сегодня (выполнено / всего),
 * одна случайная задача дня с быстрым выполнением и текущая серия побед.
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

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TOGGLE_TASK -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                if (taskId <= 0L) return
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        completeTaskSafely(context.applicationContext, taskId)
                        refreshNow(context.applicationContext)
                        CalendarWidgetProvider.refreshAll(context.applicationContext)
                    } finally {
                        pending.finish()
                    }
                }
            }
            ACTION_REFRESH -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        refreshNow(context.applicationContext)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    private fun completeTaskSafely(ctx: Context, taskId: Long) {
        try {
            val koin = GlobalContext.getOrNull() ?: return
            koin.get<SqlDriver>()
            koin.get<AndroidSqlDelightDriverFactory>().verifyOpen()
            val clock = koin.get<GameClock>()
            val snap = clock.snapshot()
            koin.get<CompleteTaskUseCase>()(taskId, snap.today, snap.trustedWallMs)
        } catch (e: Throwable) {
            Log.w(TAG, "Widget task toggle failed: ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "App11Widget"
        const val ACTION_TOGGLE_TASK = "com.example.app11.widget.ACTION_TOGGLE_TASK"
        const val ACTION_REFRESH = "com.example.app11.widget.ACTION_REFRESH"
        const val EXTRA_TASK_ID = "task_id"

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

        private fun refreshNow(ctx: Context) {
            val manager = AppWidgetManager.getInstance(ctx)
            val ids = manager.getAppWidgetIds(ComponentName(ctx, TodayWidgetProvider::class.java))
            if (ids.isEmpty()) return
            updateWidgets(ctx, manager, ids)
        }

        private data class WidgetSnapshot(
            val colors: AppColors,
            val lang: Lang,
            val summary: String,
            val doneCount: Int,
            val totalCount: Int,
            val streakDays: Int,
            val featuredTask: DailyTask?,
            val unavailable: Boolean
        )

        private fun loadSnapshot(): WidgetSnapshot {
            val koin = GlobalContext.getOrNull()
                ?: return WidgetSnapshot(AppColors.Default, Lang.EN, "", 0, 0, 0, null, unavailable = true)
            val lang = runCatching { koin.get<ModuleRegistry>().language() }.getOrDefault(Lang.EN)
            return try {
                koin.get<SqlDriver>()
                koin.get<AndroidSqlDelightDriverFactory>().verifyOpen()
                val progress = koin.get<ProfileRepository>().getProgress()
                    ?: return WidgetSnapshot(AppColors.Default, lang, "", 0, 0, 0, null, unavailable = true)
                val colors = appColorsFor(progress.activeTheme)
                val today = koin.get<GameClock>().snapshot().today.toString()
                val stale = progress.lastResetDate != today
                val rawTasks = koin.get<TaskRepository>().getVisibleTasks(today)
                val tasks = if (stale) rawTasks.map { it.copy(isDone = false) } else rawTasks
                val totalCount = tasks.size
                val doneCount = tasks.count { it.isDone }
                val candidates = tasks.filter { !it.isDone }.ifEmpty { tasks }
                val featured = if (candidates.isNotEmpty()) {
                    candidates[Random.nextInt(candidates.size)]
                } else {
                    null
                }
                val streak = GameRules.activeStreak(
                    progress.streakDays,
                    GameRules.daysSince(progress.lastCompletionDate, today)
                )
                val summary = lang.t(
                    "Lv ${progress.level} · ${progress.currentXp} XP",
                    "Ур. ${progress.level} · ${progress.currentXp} XP"
                )
                WidgetSnapshot(
                    colors = colors,
                    lang = lang,
                    summary = summary,
                    doneCount = doneCount,
                    totalCount = totalCount,
                    streakDays = streak,
                    featuredTask = featured,
                    unavailable = false
                )
            } catch (e: Throwable) {
                Log.w(TAG, "Widget snapshot unavailable: ${e.javaClass.simpleName}: ${e.message}")
                WidgetSnapshot(AppColors.Default, lang, "", 0, 0, 0, null, unavailable = true)
            }
        }

        private fun updateWidgets(
            ctx: Context,
            manager: AppWidgetManager,
            ids: IntArray
        ) {
            val snap = loadSnapshot()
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
                        views.setTextViewText(
                            R.id.widget_random_meta,
                            "${featured.type.localizedTitle(snap.lang)} · ${featured.branch.localizedTitle(snap.lang)}"
                        )
                        views.setTextColor(R.id.widget_random_meta, c.textSecondary.toArgb())
                        views.setTextViewText(R.id.widget_random_title, featured.title)

                        if (featured.isDone) {
                            views.setTextViewText(R.id.widget_random_check, "●")
                            views.setTextColor(R.id.widget_random_check, c.primary.toArgb())
                            views.setTextColor(R.id.widget_random_title, c.textSecondary.toArgb())
                            views.setOnClickPendingIntent(R.id.widget_random_row, openAppIntent)
                        } else {
                            views.setTextViewText(R.id.widget_random_check, "○")
                            views.setTextColor(R.id.widget_random_check, c.outline.toArgb())
                            views.setTextColor(R.id.widget_random_title, c.onSurface.toArgb())
                            val toggleIntent = Intent(ctx, TodayWidgetProvider::class.java).apply {
                                action = ACTION_TOGGLE_TASK
                                putExtra(EXTRA_TASK_ID, featured.id)
                            }
                            val togglePending = PendingIntent.getBroadcast(
                                ctx,
                                (featured.id and 0x7FFFFFFFL).toInt().coerceAtLeast(1),
                                toggleIntent,
                                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                            )
                            views.setOnClickPendingIntent(R.id.widget_random_row, togglePending)
                        }
                    }
                }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
