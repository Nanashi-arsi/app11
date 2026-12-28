package com.example.app11.shared.di

import com.example.app11.shared.data.SqlDelightAchievementRepository
import com.example.app11.shared.data.SqlDelightAlbumRepository
import com.example.app11.shared.data.SqlDelightChallengeRepository
import com.example.app11.shared.data.SqlDelightDayRepository
import com.example.app11.shared.data.SqlDelightGameTransaction
import com.example.app11.shared.data.SqlDelightProfileRepository
import com.example.app11.shared.data.SqlDelightQuestRepository
import com.example.app11.shared.data.SqlDelightSevenWhyRepository
import com.example.app11.shared.data.SqlDelightTaskRepository
import com.example.app11.shared.data.SqlDelightTreeRepository
import com.example.app11.shared.domain.gamification.GamificationEngine
import com.example.app11.shared.domain.repository.AchievementRepository
import com.example.app11.shared.domain.repository.AlbumRepository
import com.example.app11.shared.domain.repository.ChallengeRepository
import com.example.app11.shared.domain.repository.DayRepository
import com.example.app11.shared.domain.repository.GameTransaction
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.repository.QuestRepository
import com.example.app11.shared.domain.repository.SevenWhyRepository
import com.example.app11.shared.domain.repository.TaskRepository
import com.example.app11.shared.domain.repository.TreeRepository
import com.example.app11.shared.domain.usecase.AbandonChallengeUseCase
import com.example.app11.shared.domain.usecase.AddTaskUseCase
import com.example.app11.shared.domain.usecase.CalculateStreakUseCase
import com.example.app11.shared.domain.usecase.CheckInChallengeUseCase
import com.example.app11.shared.domain.usecase.CompleteSevenWhyUseCase
import com.example.app11.shared.domain.usecase.CompleteTaskUseCase
import com.example.app11.shared.domain.usecase.CreateChallengeUseCase
import com.example.app11.shared.domain.usecase.CreateQuestUseCase
import com.example.app11.shared.domain.usecase.DeleteQuestUseCase
import com.example.app11.shared.domain.usecase.DeleteTaskUseCase
import com.example.app11.shared.domain.usecase.FillDemoDataUseCase
import com.example.app11.shared.domain.usecase.InitializeGameUseCase
import com.example.app11.shared.domain.usecase.LogDayUseCase
import com.example.app11.shared.domain.usecase.ProgressQuestUseCase
import com.example.app11.shared.domain.usecase.RebirthUseCase
import com.example.app11.shared.domain.usecase.ResetQuestUseCase
import com.example.app11.shared.domain.usecase.SaveSevenWhyAnswerUseCase
import com.example.app11.shared.domain.usecase.StartSevenWhyUseCase
import com.example.app11.shared.domain.usecase.UpdateTaskUseCase
import com.example.app11.shared.module.ModuleCatalog
import com.example.app11.shared.module.ModuleRegistry
import org.koin.dsl.module

/**
 * DI-граф общего домена (commonMain): репозитории SQLDelight, транзакция,
 * движок геймификации и все use cases.
 *
 * Платформенные зависимости (SqlDriver, App11Database, GameClock) объявляются
 * в модулях приложения (androidApp / будущий iosApp). Модуль создаётся заново
 * функцией [sharedModule], чтобы DI можно было перезапустить (например, после сброса базы).
 */
fun sharedModule() = module {

    // ---------- Транзакции и репозитории ----------
    single<GameTransaction> { SqlDelightGameTransaction(get()) }
    single<ProfileRepository> { SqlDelightProfileRepository(get()) }
    single<TaskRepository> { SqlDelightTaskRepository(get()) }
    single<DayRepository> { SqlDelightDayRepository(get()) }
    single<ChallengeRepository> { SqlDelightChallengeRepository(get()) }
    single<AchievementRepository> { SqlDelightAchievementRepository(get()) }
    single<TreeRepository> { SqlDelightTreeRepository(get()) }
    single<AlbumRepository> { SqlDelightAlbumRepository(get()) }
    single<SevenWhyRepository> { SqlDelightSevenWhyRepository(get()) }
    single<QuestRepository> { SqlDelightQuestRepository(get()) }

    // ---------- Движок геймификации ----------
    single {
        GamificationEngine(
            profile = get(),
            achievements = get(),
            tree = get(),
            tasks = get()
        )
    }

    // ---------- Use cases ----------
    single { InitializeGameUseCase(profile = get(), tree = get(), tx = get()) }
    single { LogDayUseCase(profile = get(), tasks = get(), days = get(), challenges = get(), engine = get(), tx = get()) }
    single { CompleteTaskUseCase(profile = get(), tasks = get(), days = get(), engine = get(), tx = get()) }
    single { AddTaskUseCase(profile = get(), tasks = get()) }
    single { UpdateTaskUseCase(profile = get(), tasks = get()) }
    single { DeleteTaskUseCase(profile = get(), tasks = get(), days = get(), engine = get(), tx = get()) }
    single { FillDemoDataUseCase(profile = get(), tasks = get(), days = get(), challenges = get(), achievements = get(), tree = get(), engine = get(), tx = get()) }
    single { CreateChallengeUseCase(challenges = get(), tx = get()) }
    single { AbandonChallengeUseCase(challenges = get(), tx = get()) }
    single { CheckInChallengeUseCase(profile = get(), challenges = get(), engine = get(), tx = get()) }
    single { RebirthUseCase(profile = get(), engine = get(), tx = get()) }
    single { CalculateStreakUseCase() }
    single { StartSevenWhyUseCase(sessions = get()) }
    single { SaveSevenWhyAnswerUseCase(sessions = get()) }
    single { CompleteSevenWhyUseCase(sessions = get(), engine = get(), tx = get()) }
    single { CreateQuestUseCase(quests = get(), tx = get()) }
    single { ProgressQuestUseCase(quests = get(), tasks = get(), engine = get(), tx = get()) }
    single { ResetQuestUseCase(quests = get(), tx = get()) }
    single { DeleteQuestUseCase(quests = get(), tx = get()) }

    // ---------- Модульная платформа (NumberModule / SettingDescriptor) ----------
    // ModuleStateStore — платформенный (AppModule: SharedPreferences; будущий iosApp: NSUserDefaults)
    single { ModuleCatalog.default() }
    single { ModuleRegistry(catalog = get(), store = get()) }
}
