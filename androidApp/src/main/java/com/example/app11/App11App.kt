package com.example.app11

import android.app.Application
import com.example.app11.data.CrashReporter
import com.example.app11.di.appModule
import com.example.app11.shared.di.sharedModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin

/**
 * Application приложения: поднимает Koin (DI) до создания Activity/Worker.
 * Koin нужен и для ViewModel (Activity), и для ReminderWorker (WorkManager создаёт его без Activity),
 * поэтому граф стартует здесь, а не в MainActivity.
 */
class App11App : Application() {

    override fun onCreate() {
        super.onCreate()
        CrashReporter.install(this)
        startAppKoin()
    }

    /** Перезапуск DI-графа после сброса базы: все синглтоны (драйвер, репозитории) создаются заново. */
    fun restartKoin() {
        stopKoin()
        startAppKoin()
    }

    private fun startAppKoin() {
        startKoin {
            androidContext(this@App11App)
            modules(sharedModule(), appModule())
        }
    }
}
