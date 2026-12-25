package com.example.app11.shared.di

import app.cash.sqldelight.db.SqlDriver
import com.example.app11.shared.db.App11Database
import com.example.app11.shared.db.EncryptionConfig
import com.example.app11.shared.db.IosSqlDelightDriverFactory
import com.example.app11.shared.domain.model.Branch
import com.example.app11.shared.domain.model.DailyTask
import com.example.app11.shared.domain.model.GainResult
import com.example.app11.shared.domain.model.Lang
import com.example.app11.shared.domain.model.SevenWhySession
import com.example.app11.shared.domain.model.TaskType
import com.example.app11.shared.domain.model.UserProgress
import com.example.app11.shared.domain.repository.AchievementRepository
import com.example.app11.shared.domain.repository.AlbumRepository
import com.example.app11.shared.domain.repository.ChallengeRepository
import com.example.app11.shared.domain.repository.DayRepository
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.repository.SevenWhyRepository
import com.example.app11.shared.domain.repository.TaskRepository
import com.example.app11.shared.domain.repository.TreeRepository
import com.example.app11.shared.domain.time.GameClock
import com.example.app11.shared.domain.time.IosGameClock
import com.example.app11.shared.domain.usecase.AbandonChallengeUseCase
import com.example.app11.shared.domain.usecase.AddTaskUseCase
import com.example.app11.shared.domain.usecase.CheckInChallengeUseCase
import com.example.app11.shared.domain.usecase.CompleteSevenWhyUseCase
import com.example.app11.shared.domain.usecase.CompleteTaskUseCase
import com.example.app11.shared.domain.usecase.CreateChallengeUseCase
import com.example.app11.shared.domain.usecase.DeleteTaskUseCase
import com.example.app11.shared.domain.usecase.InitializeGameUseCase
import com.example.app11.shared.domain.usecase.LogDayUseCase
import com.example.app11.shared.domain.usecase.RebirthUseCase
import com.example.app11.shared.domain.usecase.SaveSevenWhyAnswerUseCase
import com.example.app11.shared.domain.usecase.StartSevenWhyUseCase
import com.example.app11.shared.domain.usecase.UpdateTaskUseCase
import com.example.app11.shared.module.IosModuleStateStore
import com.example.app11.shared.module.Module11
import com.example.app11.shared.module.Module7
import com.example.app11.shared.module.ModuleRegistry
import com.example.app11.shared.module.ModuleStateStore
import com.example.app11.shared.storage.FileStorage
import com.example.app11.shared.storage.IosFileStorage
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

/**
 * Точка входа в общий DI-граф (:shared) для SwiftUI-приложения на iOS.
 * Предоставляет безопасный старт Koin, проверку открытия БД и удобные вызовы
 * доменных репозиториев, модульного реестра и use cases.
 */
object IosKoinHelper {

    private var koinInstance: Koin? = null
    private var lastError: String? = null

    fun start(encryptionKey: String? = null, storageRootPath: String? = null): String? {
        if (koinInstance != null) return lastError
        return try {
            val driverFactory = IosSqlDelightDriverFactory(
                encryptionConfig = EncryptionConfig(key = encryptionKey)
            )
            val platformModule = module {
                single { driverFactory }
                single<SqlDriver> { driverFactory.createDriver() }
                single { App11Database(get()) }
                single<GameClock> { IosGameClock() }
                single<ModuleStateStore> { IosModuleStateStore() }
                single<FileStorage> { IosFileStorage(rootPath = storageRootPath) }
            }
            val app = startKoin {
                modules(platformModule, sharedModule())
            }
            koinInstance = app.koin
            val driver = app.koin.get<SqlDriver>()
            driverFactory.verifyOpen(driver)
            app.koin.get<InitializeGameUseCase>()()
            lastError = null
            null
        } catch (t: Throwable) {
            lastError = "${t::class.simpleName ?: "Error"}: ${t.message ?: "database unavailable"}"
            lastError
        }
    }

    fun restart(encryptionKey: String? = null, storageRootPath: String? = null): String? {
        runCatching { koinInstance?.getOrNull<SqlDriver>()?.close() }
        runCatching { stopKoin() }
        koinInstance = null
        lastError = null
        return start(encryptionKey = encryptionKey, storageRootPath = storageRootPath)
    }

    fun verifyDatabase(): String? {
        val koin = koinInstance ?: return start()
        return try {
            val factory = koin.get<IosSqlDelightDriverFactory>()
            factory.verifyOpen(koin.get<SqlDriver>())
            lastError = null
            null
        } catch (t: Throwable) {
            lastError = "${t::class.simpleName ?: "Error"}: ${t.message ?: "database unavailable"}"
            lastError
        }
    }

    private fun koin(): Koin = checkNotNull(koinInstance) {
        "IosKoinHelper.start() must be called before accessing Shared dependencies"
    }

    // ---------- Репозитории и сервисы ----------
    val profileRepository: ProfileRepository get() = koin().get()
    val taskRepository: TaskRepository get() = koin().get()
    val dayRepository: DayRepository get() = koin().get()
    val challengeRepository: ChallengeRepository get() = koin().get()
    val achievementRepository: AchievementRepository get() = koin().get()
    val treeRepository: TreeRepository get() = koin().get()
    val albumRepository: AlbumRepository get() = koin().get()
    val sevenWhyRepository: SevenWhyRepository get() = koin().get()
    val moduleRegistry: ModuleRegistry get() = koin().get()
    val gameClock: GameClock get() = koin().get()
    val fileStorage: FileStorage get() = koin().get()

    // ---------- Use cases ----------
    val initializeGameUseCase: InitializeGameUseCase get() = koin().get()
    val logDayUseCase: LogDayUseCase get() = koin().get()
    val completeTaskUseCase: CompleteTaskUseCase get() = koin().get()
    val addTaskUseCase: AddTaskUseCase get() = koin().get()
    val updateTaskUseCase: UpdateTaskUseCase get() = koin().get()
    val deleteTaskUseCase: DeleteTaskUseCase get() = koin().get()
    val createChallengeUseCase: CreateChallengeUseCase get() = koin().get()
    val checkInChallengeUseCase: CheckInChallengeUseCase get() = koin().get()
    val abandonChallengeUseCase: AbandonChallengeUseCase get() = koin().get()
    val rebirthUseCase: RebirthUseCase get() = koin().get()
    val startSevenWhyUseCase: StartSevenWhyUseCase get() = koin().get()
    val saveSevenWhyAnswerUseCase: SaveSevenWhyAnswerUseCase get() = koin().get()
    val completeSevenWhyUseCase: CompleteSevenWhyUseCase get() = koin().get()

    // ---------- Удобные синхронные обёртки для SwiftUI ----------
    fun syncDay(): String {
        val snap = gameClock.sync()
        logDayUseCase(snap.today, snap.trustedWallMs)
        return snap.today.toString()
    }

    fun getProgress(): UserProgress? = profileRepository.getProgress()

    fun getTodayTasks(): List<DailyTask> {
        val today = gameClock.snapshot().today.toString()
        return taskRepository.getVisibleTasks(today)
    }

    fun getAllTasks(): List<DailyTask> = getTodayTasks()

    fun getSevenWhySessions(): List<SevenWhySession> = sevenWhyRepository.list()

    fun completeTask(taskId: Long): GainResult {
        val snap = gameClock.snapshot()
        return completeTaskUseCase(taskId, snap.today, snap.trustedWallMs)
    }

    fun addTask(
        title: String,
        note: String,
        typeName: String,
        branchName: String,
        difficulty: Int,
        minutes: Int
    ) {
        val type = TaskType.entries.firstOrNull { it.name == typeName } ?: TaskType.EASY
        val branch = Branch.entries.firstOrNull { it.name == branchName } ?: Branch.SPORT
        val today = gameClock.snapshot().today
        addTaskUseCase(title, note, type, branch, difficulty, minutes, today)
    }

    fun deleteTask(task: DailyTask) {
        val snap = gameClock.snapshot()
        deleteTaskUseCase(task, snap.today, snap.trustedWallMs)
    }

    fun setTheme(themeId: String): Boolean = profileRepository.setTheme(themeId)

    fun currentLanguageCode(): String =
        moduleRegistry.value(Module11.number, Module11.language)

    fun setLanguageCode(code: String) {
        val valid = if (code == Lang.RU.code) Lang.RU.code else Lang.EN.code
        moduleRegistry.setValue(Module11.number, Module11.language, valid)
    }

    fun isModule11Enabled(): Boolean = moduleRegistry.isEnabled(Module11.number)
    fun isModule7Enabled(): Boolean = moduleRegistry.isEnabled(Module7.number)
    fun setModuleEnabled(number: Int, enabled: Boolean) {
        moduleRegistry.setEnabled(number, enabled)
    }
}
