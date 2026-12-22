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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import app.cash.sqldelight.db.SqlDriver
import com.example.app11.MainActivity
import com.example.app11.R
import com.example.app11.i18n.Lang
import com.example.app11.i18n.language
import com.example.app11.shared.db.AndroidSqlDelightDriverFactory
import com.example.app11.shared.domain.repository.DayRepository
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.rules.GameRules
import com.example.app11.shared.domain.rules.GameRules.DayStatus
import com.example.app11.shared.domain.time.GameClock
import com.example.app11.shared.module.ModuleRegistry
import com.example.app11.ui.theme.AppColors
import com.example.app11.ui.theme.appColorsFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * Виджет рабочего стола «Календарь»: сетка текущего месяца с цветными точками
 * статусов дня (выполнено / частично / пропущено) и выделением сегодняшней даты.
 * Работает полностью офлайн с учётом активной темы (включая светлую Super).
 */
class CalendarWidgetProvider : AppWidgetProvider() {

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
            ACTION_REFRESH,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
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

    companion object {
        private const val TAG = "App11CalendarWidget"
        const val ACTION_REFRESH = "com.example.app11.widget.ACTION_CALENDAR_REFRESH"
        const val EXTRA_OPEN_CALENDAR = "com.example.app11.widget.EXTRA_OPEN_CALENDAR"

        private val LightSuccessDot = Color(0xFF1F9D55)
        private val LightWarningDot = Color(0xFFB57600)

        private val WEEK_IDS = intArrayOf(
            R.id.cal_week_0,
            R.id.cal_week_1,
            R.id.cal_week_2,
            R.id.cal_week_3,
            R.id.cal_week_4,
            R.id.cal_week_5
        )

        private val WEEKDAY_IDS = intArrayOf(
            R.id.cal_wd_0,
            R.id.cal_wd_1,
            R.id.cal_wd_2,
            R.id.cal_wd_3,
            R.id.cal_wd_4,
            R.id.cal_wd_5,
            R.id.cal_wd_6
        )

        private val DAY_IDS = arrayOf(
            intArrayOf(R.id.cal_day_0_0, R.id.cal_day_0_1, R.id.cal_day_0_2, R.id.cal_day_0_3, R.id.cal_day_0_4, R.id.cal_day_0_5, R.id.cal_day_0_6),
            intArrayOf(R.id.cal_day_1_0, R.id.cal_day_1_1, R.id.cal_day_1_2, R.id.cal_day_1_3, R.id.cal_day_1_4, R.id.cal_day_1_5, R.id.cal_day_1_6),
            intArrayOf(R.id.cal_day_2_0, R.id.cal_day_2_1, R.id.cal_day_2_2, R.id.cal_day_2_3, R.id.cal_day_2_4, R.id.cal_day_2_5, R.id.cal_day_2_6),
            intArrayOf(R.id.cal_day_3_0, R.id.cal_day_3_1, R.id.cal_day_3_2, R.id.cal_day_3_3, R.id.cal_day_3_4, R.id.cal_day_3_5, R.id.cal_day_3_6),
            intArrayOf(R.id.cal_day_4_0, R.id.cal_day_4_1, R.id.cal_day_4_2, R.id.cal_day_4_3, R.id.cal_day_4_4, R.id.cal_day_4_5, R.id.cal_day_4_6),
            intArrayOf(R.id.cal_day_5_0, R.id.cal_day_5_1, R.id.cal_day_5_2, R.id.cal_day_5_3, R.id.cal_day_5_4, R.id.cal_day_5_5, R.id.cal_day_5_6)
        )

        private val DOT_IDS = arrayOf(
            intArrayOf(R.id.cal_dot_0_0, R.id.cal_dot_0_1, R.id.cal_dot_0_2, R.id.cal_dot_0_3, R.id.cal_dot_0_4, R.id.cal_dot_0_5, R.id.cal_dot_0_6),
            intArrayOf(R.id.cal_dot_1_0, R.id.cal_dot_1_1, R.id.cal_dot_1_2, R.id.cal_dot_1_3, R.id.cal_dot_1_4, R.id.cal_dot_1_5, R.id.cal_dot_1_6),
            intArrayOf(R.id.cal_dot_2_0, R.id.cal_dot_2_1, R.id.cal_dot_2_2, R.id.cal_dot_2_3, R.id.cal_dot_2_4, R.id.cal_dot_2_5, R.id.cal_dot_2_6),
            intArrayOf(R.id.cal_dot_3_0, R.id.cal_dot_3_1, R.id.cal_dot_3_2, R.id.cal_dot_3_3, R.id.cal_dot_3_4, R.id.cal_dot_3_5, R.id.cal_dot_3_6),
            intArrayOf(R.id.cal_dot_4_0, R.id.cal_dot_4_1, R.id.cal_dot_4_2, R.id.cal_dot_4_3, R.id.cal_dot_4_4, R.id.cal_dot_4_5, R.id.cal_dot_4_6),
            intArrayOf(R.id.cal_dot_5_0, R.id.cal_dot_5_1, R.id.cal_dot_5_2, R.id.cal_dot_5_3, R.id.cal_dot_5_4, R.id.cal_dot_5_5, R.id.cal_dot_5_6)
        )

        private val TODAY_IDS = arrayOf(
            intArrayOf(R.id.cal_today_0_0, R.id.cal_today_0_1, R.id.cal_today_0_2, R.id.cal_today_0_3, R.id.cal_today_0_4, R.id.cal_today_0_5, R.id.cal_today_0_6),
            intArrayOf(R.id.cal_today_1_0, R.id.cal_today_1_1, R.id.cal_today_1_2, R.id.cal_today_1_3, R.id.cal_today_1_4, R.id.cal_today_1_5, R.id.cal_today_1_6),
            intArrayOf(R.id.cal_today_2_0, R.id.cal_today_2_1, R.id.cal_today_2_2, R.id.cal_today_2_3, R.id.cal_today_2_4, R.id.cal_today_2_5, R.id.cal_today_2_6),
            intArrayOf(R.id.cal_today_3_0, R.id.cal_today_3_1, R.id.cal_today_3_2, R.id.cal_today_3_3, R.id.cal_today_3_4, R.id.cal_today_3_5, R.id.cal_today_3_6),
            intArrayOf(R.id.cal_today_4_0, R.id.cal_today_4_1, R.id.cal_today_4_2, R.id.cal_today_4_3, R.id.cal_today_4_4, R.id.cal_today_4_5, R.id.cal_today_4_6),
            intArrayOf(R.id.cal_today_5_0, R.id.cal_today_5_1, R.id.cal_today_5_2, R.id.cal_today_5_3, R.id.cal_today_5_4, R.id.cal_today_5_5, R.id.cal_today_5_6)
        )

        /** Запрашивает обновление всех экземпляров виджета календаря. */
        fun refreshAll(ctx: Context) {
            val appCtx = ctx.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val ids = manager.getAppWidgetIds(ComponentName(appCtx, CalendarWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val intent = Intent(appCtx, CalendarWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            runCatching { appCtx.sendBroadcast(intent) }
        }

        private fun refreshNow(ctx: Context) {
            val manager = AppWidgetManager.getInstance(ctx)
            val ids = manager.getAppWidgetIds(ComponentName(ctx, CalendarWidgetProvider::class.java))
            if (ids.isEmpty()) return
            updateWidgets(ctx, manager, ids)
        }

        private data class CalendarSnapshot(
            val colors: AppColors,
            val lang: Lang,
            val today: LocalDate,
            val statuses: Map<Int, DayStatus>,
            val fullDaysCount: Int,
            val unavailable: Boolean
        )

        private fun loadSnapshot(): CalendarSnapshot {
            val fallbackDate = LocalDate.now()
            val koin = GlobalContext.getOrNull()
                ?: return CalendarSnapshot(AppColors.Default, Lang.EN, fallbackDate, emptyMap(), 0, unavailable = true)
            val lang = runCatching { koin.get<ModuleRegistry>().language() }.getOrDefault(Lang.EN)
            return try {
                koin.get<SqlDriver>()
                koin.get<AndroidSqlDelightDriverFactory>().verifyOpen()
                val progress = koin.get<ProfileRepository>().getProgress()
                    ?: return CalendarSnapshot(AppColors.Default, lang, fallbackDate, emptyMap(), 0, unavailable = true)
                val colors = appColorsFor(progress.activeTheme)
                val today = LocalDate.parse(koin.get<GameClock>().snapshot().today.toString())
                val month = YearMonth.from(today)
                val dayRepo = koin.get<DayRepository>()
                val statuses = HashMap<Int, DayStatus>(month.lengthOfMonth())
                var fullCount = 0
                for (day in 1..month.lengthOfMonth()) {
                    val date = month.atDay(day)
                    val log = dayRepo.getDayLog(date.toString())
                    val status = GameRules.dayStatus(log?.total ?: 0, log?.done ?: 0, date == today)
                    statuses[day] = status
                    if (status == DayStatus.FULL) fullCount++
                }
                CalendarSnapshot(
                    colors = colors,
                    lang = lang,
                    today = today,
                    statuses = statuses,
                    fullDaysCount = fullCount,
                    unavailable = false
                )
            } catch (e: Throwable) {
                Log.w(TAG, "Calendar widget snapshot unavailable: ${e.javaClass.simpleName}: ${e.message}")
                CalendarSnapshot(AppColors.Default, lang, fallbackDate, emptyMap(), 0, unavailable = true)
            }
        }

        private fun dotColorFor(status: DayStatus, colors: AppColors): Color? = when (status) {
            DayStatus.FULL -> if (colors.isLight) LightSuccessDot else AppColors.Success
            DayStatus.PARTIAL -> if (colors.isLight) LightWarningDot else AppColors.Warning
            DayStatus.MISSED -> colors.error
            else -> null
        }

        private fun updateWidgets(
            ctx: Context,
            manager: AppWidgetManager,
            ids: IntArray
        ) {
            val snap = loadSnapshot()
            val c = snap.colors
            val openCalendarIntent = PendingIntent.getActivity(
                ctx,
                1001,
                Intent(ctx, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(EXTRA_OPEN_CALENDAR, true)
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val month = YearMonth.from(snap.today)
            val locale = if (snap.lang == Lang.RU) Locale.forLanguageTag("ru") else Locale.ENGLISH
            val monthName = month.month
                .getDisplayName(TextStyle.FULL_STANDALONE, locale)
                .replaceFirstChar { it.titlecase(locale) }
            val weekdays = if (snap.lang == Lang.RU) {
                listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
            } else {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
            }
            val shift = month.atDay(1).dayOfWeek.value - 1
            val length = month.lengthOfMonth()
            val rowsNeeded = (shift + length + 6) / 7

            ids.forEach { widgetId ->
                val views = RemoteViews(ctx.packageName, R.layout.widget_calendar)
                views.setInt(R.id.cal_bg, "setColorFilter", c.surface.toArgb())
                views.setOnClickPendingIntent(R.id.cal_root, openCalendarIntent)
                views.setOnClickPendingIntent(R.id.cal_content, openCalendarIntent)

                views.setTextViewText(R.id.cal_month_title, "$monthName ${month.year}")
                views.setTextColor(R.id.cal_month_title, c.onSurface.toArgb())

                if (snap.unavailable) {
                    views.setTextViewText(R.id.cal_summary, "")
                    views.setViewVisibility(R.id.cal_weekdays_row, View.GONE)
                    for (r in 0 until 6) {
                        views.setViewVisibility(WEEK_IDS[r], View.GONE)
                    }
                    views.setViewVisibility(R.id.cal_empty, View.VISIBLE)
                    views.setTextViewText(
                        R.id.cal_empty,
                        snap.lang.t("Open app to view calendar", "Откройте приложение для календаря")
                    )
                    views.setTextColor(R.id.cal_empty, c.textSecondary.toArgb())
                } else {
                    views.setViewVisibility(R.id.cal_empty, View.GONE)
                    views.setTextViewText(
                        R.id.cal_summary,
                        snap.lang.t("${snap.fullDaysCount} full", "${snap.fullDaysCount} вып.")
                    )
                    views.setTextColor(R.id.cal_summary, c.textSecondary.toArgb())

                    views.setViewVisibility(R.id.cal_weekdays_row, View.VISIBLE)
                    for (wd in 0 until 7) {
                        views.setTextViewText(WEEKDAY_IDS[wd], weekdays[wd])
                        views.setTextColor(WEEKDAY_IDS[wd], c.textTertiary.toArgb())
                    }

                    for (r in 0 until 6) {
                        if (r >= rowsNeeded) {
                            views.setViewVisibility(WEEK_IDS[r], View.GONE)
                            continue
                        }
                        views.setViewVisibility(WEEK_IDS[r], View.VISIBLE)
                        for (col in 0 until 7) {
                            val day = r * 7 + col - shift + 1
                            val dayId = DAY_IDS[r][col]
                            val dotId = DOT_IDS[r][col]
                            val todayId = TODAY_IDS[r][col]
                            if (day in 1..length) {
                                val isToday = day == snap.today.dayOfMonth
                                val status = snap.statuses[day] ?: DayStatus.NONE
                                val dotColor = dotColorFor(status, c)

                                views.setViewVisibility(dayId, View.VISIBLE)
                                views.setTextViewText(dayId, day.toString())
                                if (isToday) {
                                    views.setViewVisibility(todayId, View.VISIBLE)
                                    views.setInt(todayId, "setColorFilter", c.primary.toArgb())
                                    views.setTextColor(dayId, c.onPrimary.toArgb())
                                } else {
                                    views.setViewVisibility(todayId, View.INVISIBLE)
                                    views.setTextColor(
                                        dayId,
                                        if (day > snap.today.dayOfMonth) c.textTertiary.toArgb()
                                        else c.onSurface.toArgb()
                                    )
                                }

                                if (dotColor != null) {
                                    views.setViewVisibility(dotId, View.VISIBLE)
                                    views.setTextColor(dotId, dotColor.toArgb())
                                } else {
                                    views.setViewVisibility(dotId, View.INVISIBLE)
                                }
                            } else {
                                views.setViewVisibility(dayId, View.INVISIBLE)
                                views.setViewVisibility(todayId, View.INVISIBLE)
                                views.setViewVisibility(dotId, View.INVISIBLE)
                            }
                        }
                    }
                }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
