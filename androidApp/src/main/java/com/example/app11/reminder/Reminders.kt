package com.example.app11.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.app11.MainActivity
import com.example.app11.i18n.language
import com.example.app11.shared.domain.repository.ChallengeRepository
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.repository.TaskRepository
import com.example.app11.shared.domain.rules.GameRules
import com.example.app11.shared.module.Module11
import com.example.app11.shared.module.ModuleRegistry
import kotlinx.coroutines.CancellationException
import org.koin.core.context.GlobalContext
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Настройки напоминания из ModuleRegistry (ключи daily_reminder, reminder_hour,
 * reminder_minute модуля 11). Старый формат "app11_settings" больше не читается и не пишется.
 */
object ReminderSettings {
    data class Value(val enabled: Boolean, val hour: Int, val minute: Int)

    fun load(registry: ModuleRegistry): Value = Value(
        enabled = registry.value(Module11.number, Module11.dailyReminder),
        hour = registry.value(Module11.number, Module11.reminderHour),
        minute = registry.value(Module11.number, Module11.reminderMinute)
    )

    fun save(registry: ModuleRegistry, v: Value) {
        registry.setValue(Module11.number, Module11.dailyReminder, v.enabled)
        registry.setValue(Module11.number, Module11.reminderHour, v.hour)
        registry.setValue(Module11.number, Module11.reminderMinute, v.minute)
    }
}

/**
 * Ежедневное напоминание через WorkManager (работает офлайн, интернет не нужен).
 *
 * Раньше использовался PeriodicWorkRequest на 24 часа: он «плыл» относительно выбранного
 * времени (следующий запуск считался от фактического старта предыдущего + задержки Doze).
 * Теперь каждый запуск — одноразовая задача; worker в конце сам ставит следующую на
 * конкретное время hour:minute. Время всё равно приблизительное: в режиме экономии
 * заряда система может сдвинуть запуск на несколько минут.
 */
object ReminderScheduler {
    private const val WORK_NAME = "daily_reminder"

    fun apply(ctx: Context, v: ReminderSettings.Value) {
        if (v.enabled) schedule(ctx, v.hour, v.minute) else cancel(ctx)
    }

    /** Ставит следующее напоминание по сохранённым настройкам (вызывает worker после срабатывания). */
    fun scheduleNextIfEnabled(ctx: Context) {
        val registry = GlobalContext.get().get<ModuleRegistry>()
        val v = ReminderSettings.load(registry)
        if (v.enabled) schedule(ctx, v.hour, v.minute)
    }

    private fun schedule(ctx: Context, hour: Int, minute: Int) {
        val delay = ReminderTime.delayUntilNext(hour, minute, java.time.LocalDateTime.now())
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(ctx)
            .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    private fun cancel(ctx: Context) {
        WorkManager.getInstance(ctx).cancelUniqueWork(WORK_NAME)
    }
}

/** Раз в сутки проверяет, остались ли невыполненные дейлики, и показывает уведомление. */
class ReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        try {
            // Koin стартует в App11App.onCreate, поэтому WorkManager-процесс видит тот же граф.
            val koin = GlobalContext.get()
            val today = LocalDate.now().toString()
            val tasks = koin.get<TaskRepository>().getVisibleTasks(today)
            val p = koin.get<ProfileRepository>().getProgress()

            // Если приложение сегодня ещё не открывали, галочки «выполнено» остались со вчера
            // (новый день сбрасывается при запуске), поэтому считаем все задачи невыполненными.
            val stale = p?.lastResetDate != today
            val left = if (stale) tasks.size else tasks.count { !it.isDone }

            if (left > 0) Notifier.show(applicationContext, left)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            // Не получилось открыть базу: тихо выходим, чтобы не зациклить повторные попытки
        } finally {
            // Планируем следующее срабатывание на завтрашнее hour:minute (без накопления дрейфа).
            // Если задачу отменили (выключили напоминание) — isStopped == true, не перепланируем.
            if (!isStopped) ReminderScheduler.scheduleNextIfEnabled(applicationContext)
        }
        return Result.success()
    }
}

/** Показ уведомления. */
object Notifier {
    private const val CHANNEL_ID = "app11_reminders"

    fun show(ctx: Context, left: Int) {
        val lang = GlobalContext.get().get<ModuleRegistry>().language()
        val channel = NotificationChannel(
            CHANNEL_ID,
            lang.t("Reminders", "Напоминания"),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val intent = Intent(ctx, MainActivity::class.java)
            .apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP }
        val pending = PendingIntent.getActivity(
            ctx, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(lang.t("Tasks are waiting", "Задачи ждут"))
            .setContentText(lang.t("Dailies left: $left", "Осталось дейликов: $left"))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()

        val manager = NotificationManagerCompat.from(ctx)
        if (manager.areNotificationsEnabled()) {
            try { manager.notify(1, notification) } catch (e: SecurityException) { /* нет разрешения */ }
        }
    }

    fun showSmart(ctx: Context, id: Int, title: String, body: String) {
        val lang = GlobalContext.get().get<ModuleRegistry>().language()
        val channel = NotificationChannel(
            CHANNEL_ID,
            lang.t("Reminders", "Напоминания"),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val intent = Intent(ctx, MainActivity::class.java)
            .apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP }
        val pending = PendingIntent.getActivity(
            ctx, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()

        val manager = NotificationManagerCompat.from(ctx)
        if (manager.areNotificationsEnabled()) {
            try { manager.notify(id, notification) } catch (e: SecurityException) { /* нет разрешения */ }
        }
    }
}

/**
 * Локальные настройки умных уведомлений (хранятся в SharedPreferences без миграции БД).
 * Все три типа по умолчанию выключены, чтобы не отправлять уведомления без явного согласия.
 */
object SmartNotificationSettings {
    private const val PREFS = "app11_smart_notifications"
    const val KEY_STREAK_AT_RISK = "streak_at_risk"
    const val KEY_PERFECT_DAY_CLOSE = "perfect_day_close"
    const val KEY_CHALLENGE_CHECK_IN = "challenge_check_in"
    private const val KEY_LAST_PREFIX = "last_sent_"

    data class Value(
        val streakAtRisk: Boolean = false,
        val perfectDayClose: Boolean = false,
        val challengeCheckIn: Boolean = false
    ) {
        val anyEnabled: Boolean get() = streakAtRisk || perfectDayClose || challengeCheckIn
    }

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(ctx: Context): Value {
        val p = prefs(ctx)
        return Value(
            streakAtRisk = p.getBoolean(KEY_STREAK_AT_RISK, false),
            perfectDayClose = p.getBoolean(KEY_PERFECT_DAY_CLOSE, false),
            challengeCheckIn = p.getBoolean(KEY_CHALLENGE_CHECK_IN, false)
        )
    }

    fun setFlag(ctx: Context, key: String, enabled: Boolean) {
        prefs(ctx).edit().putBoolean(key, enabled).apply()
    }

    fun wasSentToday(ctx: Context, key: String, today: String): Boolean =
        prefs(ctx).getString(KEY_LAST_PREFIX + key, null) == today

    fun markSentToday(ctx: Context, key: String, today: String) {
        prefs(ctx).edit().putString(KEY_LAST_PREFIX + key, today).apply()
    }
}

/** Планировщик умных офлайн-уведомлений в окне выбранного времени напоминания. */
object SmartNotificationScheduler {
    private const val WORK_NAME = "smart_reminders"

    fun sync(ctx: Context) {
        val settings = SmartNotificationSettings.load(ctx)
        if (!settings.anyEnabled) {
            WorkManager.getInstance(ctx).cancelUniqueWork(WORK_NAME)
            return
        }
        val registry = GlobalContext.get().get<ModuleRegistry>()
        val reminder = ReminderSettings.load(registry)
        val delay = ReminderTime.delayUntilNext(
            reminder.hour,
            reminder.minute,
            java.time.LocalDateTime.now()
        )
        val request = OneTimeWorkRequestBuilder<SmartNotificationWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(ctx)
            .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }
}

/**
 * Раз в сутки в выбранном окне времени проверяет три необязательных условия:
 * серия под угрозой, остался 1 дейлик до идеального дня, не отмечено активное испытание.
 * Не спамит: не более одного уведомления каждого типа в день.
 */
class SmartNotificationWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        try {
            val ctx = applicationContext
            val settings = SmartNotificationSettings.load(ctx)
            if (!settings.anyEnabled) return Result.success()

            val manager = NotificationManagerCompat.from(ctx)
            if (!manager.areNotificationsEnabled()) return Result.success()

            val koin = GlobalContext.get()
            val lang = koin.get<ModuleRegistry>().language()
            val today = LocalDate.now().toString()
            val tasks = koin.get<TaskRepository>().getVisibleTasks(today)
            val p = koin.get<ProfileRepository>().getProgress()
            val stale = p?.lastResetDate != today
            val totalToday = tasks.size
            val doneToday = if (stale) 0 else tasks.count { it.isDone }
            val leftToday = if (stale) totalToday else totalToday - doneToday

            // 1) Серия под угрозой: серия >= 3 и сегодня ещё ничего не выполнено
            if (settings.streakAtRisk && p != null &&
                !SmartNotificationSettings.wasSentToday(ctx, SmartNotificationSettings.KEY_STREAK_AT_RISK, today)
            ) {
                val activeStreak = GameRules.activeStreak(
                    p.streakDays,
                    GameRules.daysSince(p.lastCompletionDate, today)
                )
                if (activeStreak >= 3 && doneToday == 0) {
                    Notifier.showSmart(
                        ctx,
                        id = 2,
                        title = lang.t("Keep your streak going", "Сохраните серию"),
                        body = lang.t(
                            "Your $activeStreak-day streak is waiting for one task today.",
                            "Серия из $activeStreak дн. ждёт хотя бы одну задачу сегодня."
                        )
                    )
                    SmartNotificationSettings.markSentToday(ctx, SmartNotificationSettings.KEY_STREAK_AT_RISK, today)
                }
            }

            // 2) Почти идеальный день: остался ровно 1 дейлик из 2+
            if (settings.perfectDayClose &&
                !SmartNotificationSettings.wasSentToday(ctx, SmartNotificationSettings.KEY_PERFECT_DAY_CLOSE, today)
            ) {
                if (totalToday >= 2 && leftToday == 1) {
                    Notifier.showSmart(
                        ctx,
                        id = 3,
                        title = lang.t("One task left today", "Осталась одна задача"),
                        body = lang.t(
                            "Finish it to close a perfect day.",
                            "Завершите её, чтобы закрыть идеальный день."
                        )
                    )
                    SmartNotificationSettings.markSentToday(ctx, SmartNotificationSettings.KEY_PERFECT_DAY_CLOSE, today)
                }
            }

            // 3) Отметка активного испытания
            if (settings.challengeCheckIn &&
                !SmartNotificationSettings.wasSentToday(ctx, SmartNotificationSettings.KEY_CHALLENGE_CHECK_IN, today)
            ) {
                val active = koin.get<ChallengeRepository>().getActiveChallenge()
                if (active != null && !active.isCompleted && active.lastCheckDate != today) {
                    Notifier.showSmart(
                        ctx,
                        id = 4,
                        title = lang.t("Challenge check-in", "Отметка испытания"),
                        body = lang.t(
                            "Do not forget to check in for \"${active.title}\".",
                            "Не забудьте отметить день в «${active.title}»."
                        )
                    )
                    SmartNotificationSettings.markSentToday(ctx, SmartNotificationSettings.KEY_CHALLENGE_CHECK_IN, today)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            // Ошибка доступа к БД или системному сервису не должна приводить к падению.
        } finally {
            if (!isStopped) SmartNotificationScheduler.sync(applicationContext)
        }
        return Result.success()
    }
}
