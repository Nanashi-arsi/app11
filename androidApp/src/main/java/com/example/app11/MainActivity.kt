package com.example.app11

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import app.cash.sqldelight.db.SqlDriver
import com.example.app11.data.Glyph
import com.example.app11.i18n.LocalLang
import com.example.app11.i18n.language
import com.example.app11.shared.db.APP11_DB_NAME
import com.example.app11.shared.db.AndroidSqlDelightDriverFactory
import com.example.app11.shared.module.Module11
import com.example.app11.shared.module.ModuleRegistry
import com.example.app11.ui.*
import com.example.app11.ui.theme.LocalAppColors
import com.example.app11.ui.theme.AppTheme
import com.example.app11.viewmodel.AlbumViewModel
import com.example.app11.viewmodel.GameUiState
import com.example.app11.viewmodel.GameViewModel
import com.example.app11.viewmodel.ObsidianImportViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.context.GlobalContext

/** Состояние проверки базы при старте приложения. */
private enum class DbState { CHECKING, OK, ERROR }

/** Точка входа. Создаёт ViewModel и запускает интерфейс. */
class MainActivity : ComponentActivity() {

    // ViewModel создаёт Koin; они переживают поворот экрана.
    // Делегаты ленивые: к графу обращаемся только после успешной проверки базы
    // (иначе конструктор упадёт на открытии драйвера).
    private val gameVm: GameViewModel by viewModel()
    private val albumVm: AlbumViewModel by viewModel()
    private val obsidianVm: ObsidianImportViewModel by viewModel()

    // CHECKING → OK / ERROR. ERROR = базу не удалось открыть (например, потерян ключ шифрования)
    private var dbState by mutableStateOf(DbState.CHECKING)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Системный сплэш (Android 12+) и postSplashScreenTheme — строго до super.onCreate
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Тёмные системные панели под наш чёрный фон
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        // Открытие зашифрованной базы (Keystore + SQLCipher) — небыстрая операция,
        // поэтому делаем её в фоне, а не на главном потоке в onCreate.
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) { checkDatabase() }
            dbState = if (ok) DbState.OK else DbState.ERROR
        }
        setContent {
            // Язык для экрана ошибки берём из ModuleRegistry; в рабочем режиме — из состояния ViewModel
            val fallbackLang = remember {
                GlobalContext.get().get<ModuleRegistry>().language()
            }
            // Сплэш показывается один раз (~1 с) и плавно уходит, открывая основной экран
            var showSplash by rememberSaveable { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                delay(1000)
                showSplash = false
            }
            Box(Modifier.fillMaxSize()) {
                when (dbState) {
                    // Пока идёт проверка — пустой тёмный экран (без белой вспышки)
                    DbState.CHECKING -> AppTheme(themeId = GameRules.THEME_DEFAULT) {
                        Box(Modifier.fillMaxSize().background(appBackgroundBrush()))
                    }
                    // Вместо вылета показываем понятный экран с кнопкой сброса данных
                    DbState.ERROR -> CompositionLocalProvider(LocalLang provides fallbackLang) {
                        AppTheme(themeId = GameRules.THEME_DEFAULT) {
                            DbErrorScreen(onReset = { resetData() })
                        }
                    }
                    DbState.OK -> {
                        val state by gameVm.uiState.collectAsState()
                        // Тема и язык берутся из состояния: переключил — всё перекрасилось/перевелось
                        CompositionLocalProvider(LocalLang provides state.lang) {
                            AppTheme(themeId = state.progress.activeTheme) {
                                MainScaffold(state, gameVm, albumVm, obsidianVm)
                            }
                        }
                    }
                }
                // Поверх всех состояний: тёмный фон, знак «11» и слоган; уходит fade-out'ом
                AnimatedVisibility(
                    visible = showSplash,
                    enter = EnterTransition.None,
                    exit = fadeOut(tween(350)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    CompositionLocalProvider(LocalLang provides fallbackLang) {
                        SplashScreen(Modifier.fillMaxSize())
                    }
                }
            }
        }
    }

    /**
     * Пробуем открыть базу. Вызывается в фоне; ошибка не должна ронять приложение.
     * get<SqlDriver>() создаёт SQLCipher-драйвер (без открытия файла), verifyOpen()
     * реально открывает app11.db — здесь и проявится неверный ключ/повреждение.
     */
    private fun checkDatabase(): Boolean = try {
        val koin = GlobalContext.get()
        koin.get<SqlDriver>()
        koin.get<AndroidSqlDelightDriverFactory>().verifyOpen()
        true
    } catch (e: Throwable) {
        false
    }

    /**
     * Полный сброс: удаляем базу и сохранённый (зашифрованный) пароль, создаём всё заново.
     * commit() здесь намеренный: сброс должен завершиться до recreate(), а не в фоне.
     */
    @SuppressLint("ApplySharedPref")
    private fun resetData() {
        dbState = DbState.CHECKING
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                // 1) Закрываем SQLCipher-драйвер: файл нельзя удалять открытым.
                //    getOrNull не падает, если граф ещё не успел создать синглтон.
                GlobalContext.getOrNull()?.let { koin ->
                    runCatching { koin.getOrNull<SqlDriver>()?.close() }
                    runCatching { koin.getOrNull<AndroidSqlDelightDriverFactory>()?.close() }
                }
                // 2) Удаляем базу и её журналы (WAL/SHM/rollback-journal).
                deleteDatabase(APP11_DB_NAME)
                listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
                    getDatabasePath(APP11_DB_NAME + suffix).delete()
                }
                // 3) Стираем сохранённый пароль: новая база получит новый ключ.
                getSharedPreferences("app11_secure", MODE_PRIVATE).edit().clear().commit()
                // 4) Пересоздаём DI-граф, чтобы драйвер и база открылись с новым ключом.
                (application as App11App).restartKoin()
            }
            recreate()
        }
    }

    // При каждом возвращении в приложение проверяем, не наступил ли новый день
    override fun onResume() {
        super.onResume()
        if (dbState == DbState.OK) gameVm.onAppResumed()
    }
}

/** Вкладки приложения. Экраны модуля 11 заменяются заглушкой, когда модуль выключен в ModuleRegistry. */
private enum class MainTab(val glyph: Glyph, val labelEn: String, val labelRu: String) {
    PLANS(Glyph.PLANS, "Plans", "Планы"),
    CHARACTER(Glyph.CHARACTER, "Today", "Сегодня"),
    SETTINGS(Glyph.SETTINGS, "Settings", "Настройки")
}

@Composable
fun MainScaffold(
    state: GameUiState,
    gameVm: GameViewModel,
    albumVm: AlbumViewModel,
    obsidianVm: ObsidianImportViewModel
) {
    val lang = LocalLang.current
    // Вкладка запоминается по имени; стартуем с «Сегодня» (как раньше индекс 1).
    var tabName by rememberSaveable { mutableStateOf(MainTab.CHARACTER.name) }
    val moduleState by gameVm.moduleState.collectAsState()
    val module11Enabled = moduleState.isEnabled(Module11.number)
    // Все три вкладки видны всегда: пока модуль 11 выключен, его экраны заменяются
    // заглушкой с кнопкой включения; «Настройки» остаются рабочими.
    val tabs = MainTab.entries
    val activeTab = tabs.firstOrNull { it.name == tabName } ?: MainTab.SETTINGS
    LaunchedEffect(module11Enabled) {
        if (!module11Enabled) tabName = MainTab.SETTINGS.name
    }
    val snackbar = remember { SnackbarHostState() }

    // Слушаем текстовые сообщения из ViewModel и показываем снизу
    LaunchedEffect(Unit) {
        gameVm.messages.collect { msg ->
            launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(msg, duration = SnackbarDuration.Short)
            }
        }
    }

    // ---- Красный диалог «Системная ошибка» ----
    // Показывается, пока в базе стоит флаг errorPending (вчера не выполнено ни одного дейлика)
    if (state.loaded && state.progress.errorPending) {
        SystemErrorDialog(
            canReboot = state.canRebirth,                     // кнопка REBOOT только если перерождение возможно
            onReboot = { gameVm.rebirth(); tabName = MainTab.CHARACTER.name }, // REBOOT действительно перерождает игрока
            onIgnore = { gameVm.dismissError() }
        )
    }

    Box(Modifier.fillMaxSize().background(appBackgroundBrush())) {
    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = {
            SnackbarHost(snackbar) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    actionColor = MaterialTheme.colorScheme.inversePrimary
                )
            }
        },
        bottomBar = {
            // Кнопки слева направо; выключенный модуль 11 показывает заглушку вместо своих экранов
            NavigationBar(
                containerColor = LocalAppColors.current.navigationSurface
            ) {
                tabs.forEach { t ->
                    NavigationBarItem(
                        selected = activeTab == t,
                        onClick = { tabName = t.name },
                        icon = {
                            GlyphIcon(
                                t.glyph, sizeDp = 24.dp,
                                tint = if (activeTab == t) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        label = { Text(lang.t(t.labelEn, t.labelRu), maxLines = 1, style = MaterialTheme.typography.labelMedium) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            // Плавная смена вкладок
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
                label = "tabs"
            ) { t ->
                when (t) {
                    MainTab.PLANS -> if (module11Enabled) {
                        PlansScreen(state, gameVm, albumVm)
                    } else {
                        ModuleDisabledScreen { gameVm.setModuleEnabled(Module11.number, true) }
                    }
                    MainTab.CHARACTER -> if (module11Enabled) {
                        CharacterScreen(state, gameVm)
                    } else {
                        ModuleDisabledScreen { gameVm.setModuleEnabled(Module11.number, true) }
                    }
                    MainTab.SETTINGS -> SettingsScreen(state, gameVm, obsidianVm)
                }
            }
            // Слой анимаций поверх всех экранов
            EffectsOverlay(gameVm.events)
        }
    }
    }
}

/** Красный диалог критической ошибки системы. */
@Composable
private fun SystemErrorDialog(canReboot: Boolean, onReboot: () -> Unit, onIgnore: () -> Unit) {
    val lang = LocalLang.current
    val red = ErrorRed
    ConsoleDialog(
        title = lang.t("Critical error", "Критическая ошибка"),
        onDismiss = onIgnore,
        borderColor = red,
        titleColor = red,
        containerColor = Color(0xFF2A0000),
        footer = {
            if (canReboot) {
                TextButton(onClick = onIgnore) { Text(lang.t("Ignore", "Игнорировать"), color = red) }
            }
            TextButton(onClick = if (canReboot) onReboot else onIgnore) {
                Text(if (canReboot) lang.t("Reboot", "Перезагрузка") else lang.t("OK", "ОК"), color = red)
            }
        }
    ) {
        Text(
            lang.t(
                "Procrastination detected.\nSystem reboot recommended",
                "Обнаружена прокрастинация.\nРекомендуется перезагрузка системы"
            ),
            color = red
        )
    }
}
