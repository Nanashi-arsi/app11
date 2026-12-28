package com.example.app11.di

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import com.example.app11.AndroidGameClock
import com.example.app11.data.DbKeyProvider
import com.example.app11.data.StorageOptimizer
import com.example.app11.shared.db.APP11_DB_NAME
import com.example.app11.shared.db.AndroidSqlDelightDriverFactory
import com.example.app11.shared.db.createApp11Database
import com.example.app11.shared.domain.time.GameClock
import com.example.app11.shared.module.AndroidModuleStateStore
import com.example.app11.shared.module.ModuleStateStore
import com.example.app11.viewmodel.AlbumViewModel
import com.example.app11.viewmodel.GameViewModel
import com.example.app11.viewmodel.ObsidianImportViewModel
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Android-часть DI-графа: зашифрованная SQLCipher-база (SQLDelight), часы,
 * обслуживание хранилища и ViewModels. Домен (репозитории, use cases, движок)
 * объявлен в sharedModule() из :shared.
 */
fun appModule() = module {

    // Драйвер базы создаётся лениво при первом обращении (в фоне из MainActivity.checkDatabase),
    // чтобы открытие SQLCipher/Keystore не блокировало старт приложения.
    single {
        val ctx: Context = androidContext()
        System.loadLibrary("sqlcipher")
        val cipherFactory = SupportOpenHelperFactory(DbKeyProvider.getPassphrase(ctx))
        AndroidSqlDelightDriverFactory(ctx, APP11_DB_NAME, cipherFactory)
    }
    single<SqlDriver> { get<AndroidSqlDelightDriverFactory>().createDriver() }
    single { createApp11Database(get()) }

    single<GameClock> { AndroidGameClock(androidContext()) }
    single<ModuleStateStore> { AndroidModuleStateStore(androidContext()) }
    single { StorageOptimizer(androidContext(), get()) }

    viewModel {
        GameViewModel(
            context = androidContext(),
            clock = get(),
            profileRepo = get(),
            taskRepo = get(),
            challengeRepo = get(),
            achievementRepo = get(),
            treeRepo = get(),
            dayRepo = get(),
            questRepo = get(),
            initGameUseCase = get(),
            logDayUseCase = get(),
            completeTaskUseCase = get(),
            addTaskUseCase = get(),
            deleteTaskUseCase = get(),
            updateTaskUseCase = get(),
            fillDemoDataUseCase = get(),
            createChallengeUseCase = get(),
            abandonChallengeUseCase = get(),
            checkInChallengeUseCase = get(),
            createQuestUseCase = get(),
            progressQuestUseCase = get(),
            resetQuestUseCase = get(),
            deleteQuestUseCase = get(),
            rebirthUseCase = get(),
            moduleRegistry = get(),
            optimizer = get()
        )
    }
    viewModel { AlbumViewModel(repo = get()) }
    viewModel { ObsidianImportViewModel(androidContext()) }
}
