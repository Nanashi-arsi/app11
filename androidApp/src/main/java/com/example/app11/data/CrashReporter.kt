package com.example.app11.data

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.util.Log
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Сохраняет последний необработанный стектрейс локально, чтобы его можно было
 * показать прямо на экране при следующем запуске (без подключения adb/logcat).
 */
object CrashReporter {
    private const val PREFS = "app11_crash"
    private const val KEY_TRACE = "last_trace"
    private const val MAX_LEN = 12_000

    @Volatile
    private var installed = false

    @SuppressLint("ApplySharedPref")
    fun install(context: Context) {
        if (installed) return
        installed = true
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val sw = StringWriter()
                PrintWriter(sw).use { pw ->
                    pw.println("Thread: ${thread.name}")
                    pw.println("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                    pw.println("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                    pw.println("ABI: ${Build.SUPPORTED_ABIS.joinToString()}")
                    pw.println()
                    throwable.printStackTrace(pw)
                }
                val text = sw.toString().take(MAX_LEN)
                Log.e("App11Crash", text)
                app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_TRACE, text)
                    .commit()
            } catch (_: Throwable) {
                // Не мешаем стандартному обработчику завершиться
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun getLastTrace(context: Context): String? =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_TRACE, null)
            ?.takeIf { it.isNotBlank() }

    @SuppressLint("ApplySharedPref")
    fun clear(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_TRACE)
            .commit()
    }
}
