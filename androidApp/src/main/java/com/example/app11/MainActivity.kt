package com.example.app11

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.util.Log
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import app.cash.sqldelight.db.SqlDriver
import com.example.app11.data.CrashReporter
import com.example.app11.data.Glyph
import com.example.app11.i18n.LocalLang
import com.example.app11.i18n.language
import com.example.app11.shared.db.APP11_DB_NAME
import com.example.app11.shared.db.AndroidSqlDelightDriverFactory
import com.example.app11.shared.module.Module11
import com.example.app11.shared.module.ModuleRegistry
import com.example.app11.ui.*
import com.example.app11.ui.theme.AppShapes
import com.example.app11.ui.theme.AppSpacing
import com.example.app11.ui.theme.LocalAppColors
import com.example.app11.ui.theme.LocalReduceMotion
import com.example.app11.ui.theme.AppTheme
import com.example.app11.ui.theme.appColorsFor
import com.example.app11.ui.theme.motionDuration
import com.example.app11.ui.theme.systemReduceMotion
import com.example.app11.viewmodel.AlbumViewModel
import com.example.app11.viewmodel.GameUiState
import com.example.app11.viewmodel.GameViewModel
import com.example.app11.viewmodel.ObsidianImportViewModel
import com.example.app11.widget.CalendarWidgetProvider
import kotlinx.coroutines.Dispatchers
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

    // CHECKING → OK / ERROR. ERROR = базу не удалось открыть; точная причина пишется в logcat и dbErrorDetail
    private var dbState by mutableStateOf(DbState.CHECKING)
    private var dbErrorDetail by mutableStateOf<String?>(null)
    private var openCalendarRequested by mutableStateOf(false)

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(CalendarWidgetProvider.EXTRA_OPEN_CALENDAR, false) == true) {
            openCalendarRequested = true
            intent.removeExtra(CalendarWidgetProvider.EXTRA_OPEN_CALENDAR)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Системный сплэш (Android 12+) и postSplashScreenTheme — строго до super.onCreate
        installSplashScreen()
        super.onCreate(savedInstanceState)
        handleLaunchIntent(intent)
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
            var crashTrace by remember { mutableStateOf(CrashReporter.getLastTrace(this@MainActivity)) }
            if (crashTrace != null) {
                CrashTraceScreen(
                    trace = crashTrace!!,
                    onCopy = {
                        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("app11_crash", crashTrace))
                        Toast.makeText(this@MainActivity, "Copied / Скопировано", Toast.LENGTH_SHORT).show()
                    },
                    onDismiss = {
                        CrashReporter.clear(this@MainActivity)
                        crashTrace = null
                    }
                )
                return@setContent
            }
            // Язык для экрана ошибки берём из ModuleRegistry; в рабочем режиме — из состояния ViewModel
            val fallbackLang = remember {
                GlobalContext.get().get<ModuleRegistry>().language()
            }
            // Пока идёт проверка базы или заполнение иконки сплэша, держим сплэш; затем мягкий fade.
            var splashFillDone by remember { mutableStateOf(false) }
            val onboardingDoneInit = remember { OnboardingPrefs.isCompleted(this@MainActivity) }
            var showLanguagePick by remember {
                mutableStateOf(!onboardingDoneInit && !OnboardingPrefs.isLanguageChosen(this@MainActivity))
            }
            var showOnboarding by remember { mutableStateOf(!onboardingDoneInit) }
            val showSplash = dbState == DbState.CHECKING || !splashFillDone
            val okState = if (dbState == DbState.OK) gameVm.uiState.collectAsState().value else null
            val splashTheme = okState?.progress?.activeTheme ?: GameRules.THEME_DEFAULT
            val isLightTheme = appColorsFor(splashTheme).isLight
            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = isLightTheme
                controller.isAppearanceLightNavigationBars = isLightTheme
            }
            Box(Modifier.fillMaxSize()) {
                when (dbState) {
                    DbState.CHECKING -> AppTheme(themeId = GameRules.THEME_DEFAULT) {
                        Box(Modifier.fillMaxSize().background(appBackgroundBrush()))
                    }
                    DbState.ERROR -> CompositionLocalProvider(LocalLang provides fallbackLang) {
                        AppTheme(themeId = GameRules.THEME_DEFAULT) {
                            DbErrorScreen(
                                errorDetail = dbErrorDetail,
                                onRetry = { retryDatabaseOpen() },
                                onReset = { resetData() }
                            )
                        }
                    }
                    DbState.OK -> {
                        val state = okState!!
                        val effectiveReduceMotion = state.reduceMotion || systemReduceMotion(this@MainActivity)
                        CompositionLocalProvider(LocalLang provides state.lang) {
                            AppTheme(
                                themeId = state.progress.activeTheme,
                                reduceMotion = effectiveReduceMotion
                            ) {
                                when {
                                    showLanguagePick -> LanguagePickScreen(
                                        onPick = { picked ->
                                            gameVm.setLanguage(picked)
                                            OnboardingPrefs.markLanguageChosen(this@MainActivity)
                                            showLanguagePick = false
                                        }
                                    )
                                    showOnboarding -> OnboardingScreen(
                                        onFinish = {
                                            OnboardingPrefs.markCompleted(this@MainActivity)
                                            showOnboarding = false
                                        }
                                    )
                                    else -> MainScaffold(
                                        state = state,
                                        gameVm = gameVm,
                                        albumVm = albumVm,
                                        obsidianVm = obsidianVm,
                                        openCalendar = openCalendarRequested,
                                        onCalendarOpened = { openCalendarRequested = false }
                                    )
                                }
                            }
                        }
                    }
                }
                AnimatedVisibility(
                    visible = showSplash,
                    enter = EnterTransition.None,
                    exit = fadeOut(tween(motionDuration(280, (okState?.reduceMotion == true) || systemReduceMotion(this@MainActivity)))),
                    modifier = Modifier.fillMaxSize()
                ) {
                    AppTheme(themeId = splashTheme) {
                        SplashScreen(
                            modifier = Modifier.fillMaxSize(),
                            onFillComplete = { splashFillDone = true }
                        )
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
        dbErrorDetail = null
        val koin = GlobalContext.get()
        koin.get<SqlDriver>()
        koin.get<AndroidSqlDelightDriverFactory>().verifyOpen()
        true
    } catch (e: Throwable) {
        val detail = "${e.javaClass.simpleName}: ${e.message ?: "unknown error"}"
        dbErrorDetail = detail
        Log.e("App11Db", "Database open failed: $detail", e)
        false
    }

    /** Безопасная повторная попытка открытия базы без удаления файла и ключа. */
    private fun retryDatabaseOpen() {
        dbState = DbState.CHECKING
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                GlobalContext.getOrNull()?.let { koin ->
                    runCatching { koin.getOrNull<SqlDriver>()?.close() }
                    runCatching { koin.getOrNull<AndroidSqlDelightDriverFactory>()?.close() }
                }
                runCatching { (application as App11App).restartKoin() }
                    .onFailure { Log.e("App11Db", "restartKoin during retry failed: ${it.message}", it) }
                checkDatabase()
            }
            dbState = if (ok) DbState.OK else DbState.ERROR
        }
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
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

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
    obsidianVm: ObsidianImportViewModel,
    openCalendar: Boolean = false,
    onCalendarOpened: () -> Unit = {}
) {
    val lang = LocalLang.current
    // Вкладка запоминается по имени; стартуем с «Сегодня» (как раньше индекс 1).
    var tabName by rememberSaveable { mutableStateOf(MainTab.CHARACTER.name) }
    val moduleState by gameVm.moduleState.collectAsState()
    val module11Enabled = moduleState.isEnabled(Module11.number)
    LaunchedEffect(openCalendar, module11Enabled) {
        if (openCalendar && module11Enabled) tabName = MainTab.CHARACTER.name
    }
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

    val openAlbumId by albumVm.openAlbumId.collectAsState()
    val hideBottomBar = activeTab == MainTab.PLANS && module11Enabled && openAlbumId != null

    Box(Modifier.fillMaxSize().background(appBackgroundBrush())) {
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbar,
                modifier = Modifier
                    .padding(horizontal = AppSpacing.lg)
                    .padding(bottom = AppSpacing.md)
            ) { data ->
                AppSnackbar(data)
            }
        },
        bottomBar = {
            if (!hideBottomBar) {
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
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            // Плавная смена вкладок
            val reduceMotion = LocalReduceMotion.current
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    fadeIn(tween(motionDuration(140, reduceMotion))) togetherWith
                        fadeOut(tween(motionDuration(120, reduceMotion)))
                },
                label = "tabs"
            ) { t ->
                when (t) {
                    MainTab.PLANS -> if (module11Enabled) {
                        PlansScreen(state, gameVm, albumVm)
                    } else {
                        ModuleDisabledScreen { gameVm.setModuleEnabled(Module11.number, true) }
                    }
                    MainTab.CHARACTER -> if (module11Enabled) {
                        CharacterScreen(
                            state = state,
                            vm = gameVm,
                            openCalendar = openCalendar,
                            onCalendarOpened = onCalendarOpened
                        )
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

/** Единый Snackbar в стиле Quiet progression (default #2B313B, радиус 14dp, мин. 52dp). */
@Composable
private fun AppSnackbar(data: SnackbarData) {
    val msg = data.visuals.message
    val lower = msg.lowercase()
    val colors = LocalAppColors.current
    val isError = lower.contains("fail") || lower.contains("error") ||
        lower.contains("ошиб") || lower.contains("не удал")
    val isStar = lower.contains("unlocked") || lower.contains("открыт") ||
        lower.contains("level") || lower.contains("уров") || lower.contains("achievement")
    val statusTint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

    Surface(
        shape = AppShapes.medium,
        color = colors.snackbarSurface,
        contentColor = colors.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            if (isStar) {
                BrandStar(sizeDp = 18.dp, color = statusTint)
            } else {
                GlyphIcon(
                    glyph = if (isError) Glyph.CLOSE else Glyph.CHECK,
                    sizeDp = 18.dp,
                    tint = statusTint
                )
            }
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = colors.onSurface,
                modifier = Modifier.weight(1f)
            )
            data.visuals.actionLabel?.let { label ->
                TextButton(onClick = { data.performAction() }) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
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

@Composable
private fun CrashTraceScreen(
    trace: String,
    onCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1116))
            .safeDrawingPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Previous crash report",
            color = Color(0xFFFF6B6B),
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFF161B22))
                .padding(12.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = trace,
                color = Color(0xFFE6EDF3),
                fontSize = 11.sp,
                lineHeight = 15.sp,
                fontFamily = FontFamily.Monospace
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(onClick = onCopy, modifier = Modifier.weight(1f)) {
                Text("Copy log")
            }
            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                Text("Dismiss", color = Color(0xFFE6EDF3))
            }
        }
    }
}
