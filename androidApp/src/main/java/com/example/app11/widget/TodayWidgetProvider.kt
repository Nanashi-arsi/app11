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

/**
 * Виджет рабочего стола: до 4 задач на сегодня, быстрая отметка выполнения
 * и краткая сводка уровня/XP/серии. Работает полностью офлайн с уважением к теме.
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

        private val ROW_IDS = intArrayOf(
            R.id.widget_task_row_0,
            R.id.widget_task_row_1,
            R.id.widget_task_row_2,
            R.id.widget_task_row_3
        )
        private val CHECK_IDS = intArrayOf(
            R.id.widget_task_check_0,
            R.id.widget_task_check_1,
            R.id.widget_task_check_2,
            R.id.widget_task_check_3
        )
        private val TITLE_IDS = intArrayOf(
            R.id.widget_task_title_0,
            R.id.widget_task_title_1,
            R.id.widget_task_title_2,
            R.id.widget_task_title_3
        )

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
            val tasks: List<DailyTask>,
            val unavailable: Boolean
        )

        private fun loadSnapshot(): WidgetSnapshot {
            val koin = GlobalContext.getOrNull()
                ?: return WidgetSnapshot(AppColors.Default, Lang.EN, "", emptyList(), unavailable = true)
            val lang = runCatching { koin.get<ModuleRegistry>().language() }.getOrDefault(Lang.EN)
            return try {
                koin.get<SqlDriver>()
                koin.get<AndroidSqlDelightDriverFactory>().verifyOpen()
                val progress = koin.get<ProfileRepository>().getProgress()
                if (progress == null) {
                    return WidgetSnapshot(AppColors.Default, lang, "", emptyList(), unavailable = true)
                }
                val colors = appColorsFor(progress.activeTheme)
                val today = koin.get<GameClock>().snapshot().today.toString()
                val stale = progress.lastResetDate != today
                val rawTasks = koin.get<TaskRepository>().getVisibleTasks(today)
                val tasks = if (stale) rawTasks.map { it.copy(isDone = false) } else rawTasks
                val sorted = tasks.sortedWith(compareBy({ it.isDone }, { it.type.ordinal })).take(4)
                val streak = GameRules.activeStreak(
                    progress.streakDays,
                    GameRules.daysSince(progress.lastCompletionDate, today)
                )
                val summary = if (streak > 0) {
                    lang.t(
                        "Lv ${progress.level} · ${progress.currentXp} XP · ${streak}d",
                        "Ур. ${progress.level} · ${progress.currentXp} XP · ${streak}д"
                    )
                } else {
                    lang.t(
                        "Lv ${progress.level} · ${progress.currentXp} XP",
                        "Ур. ${progress.level} · ${progress.currentXp} XP"
                    )
                }
                WidgetSnapshot(colors, lang, summary, sorted, unavailable = false)
            } catch (e: Throwable) {
                Log.w(TAG, "Widget snapshot unavailable: ${e.javaClass.simpleName}: ${e.message}")
                WidgetSnapshot(AppColors.Default, lang, "", emptyList(), unavailable = true)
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
                views.setOnClickPendingIntent(R.id.widget_empty, openAppIntent)

                if (snap.unavailable || snap.tasks.isEmpty()) {
                    views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                    views.setTextViewText(
                        R.id.widget_empty,
                        if (snap.unavailable) {
                            snap.lang.t("Open app to view today's tasks", "Откройте приложение для задач на сегодня")
                        } else {
                            snap.lang.t("No tasks for today", "На сегодня задач нет")
                        }
                    )
                    views.setTextColor(R.id.widget_empty, c.textSecondary.toArgb())
                    ROW_IDS.forEach { views.setViewVisibility(it, View.GONE) }
                } else {
                    views.setViewVisibility(R.id.widget_empty, View.GONE)
                    for (i in ROW_IDS.indices) {
                        val task = snap.tasks.getOrNull(i)
                        if (task == null) {
                            views.setViewVisibility(ROW_IDS[i], View.GONE)
                        } else {
                            views.setViewVisibility(ROW_IDS[i], View.VISIBLE)
                            views.setTextViewText(TITLE_IDS[i], task.title)
                            if (task.isDone) {
                                views.setTextViewText(CHECK_IDS[i], "●")
                                views.setTextColor(CHECK_IDS[i], c.primary.toArgb())
                                views.setTextColor(TITLE_IDS[i], c.textSecondary.toArgb())
                                views.setOnClickPendingIntent(ROW_IDS[i], openAppIntent)
                            } else {
                                views.setTextViewText(CHECK_IDS[i], "○")
                                views.setTextColor(CHECK_IDS[i], c.outline.toArgb())
                                views.setTextColor(TITLE_IDS[i], c.onSurface.toArgb())
                                val toggleIntent = Intent(ctx, TodayWidgetProvider::class.java).apply {
                                    action = ACTION_TOGGLE_TASK
                                    putExtra(EXTRA_TASK_ID, task.id)
                                }
                                val togglePending = PendingIntent.getBroadcast(
                                    ctx,
                                    (task.id and 0x7FFFFFFFL).toInt().coerceAtLeast(1) + i * 1000,
                                    toggleIntent,
                                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                                )
                                views.setOnClickPendingIntent(ROW_IDS[i], togglePending)
                            }
                        }
                    }
                }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
