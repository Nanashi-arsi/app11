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
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.repository.TaskRepository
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
            .setContentTitle(lang.t("[SYSTEM]: tasks are waiting", "[SYSTEM]: задачи ждут"))
            .setContentText(lang.t("Dailies left: $left", "Осталось дейликов: $left"))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()

        val manager = NotificationManagerCompat.from(ctx)
        if (manager.areNotificationsEnabled()) {
            try { manager.notify(1, notification) } catch (e: SecurityException) { /* нет разрешения */ }
        }
    }
}
