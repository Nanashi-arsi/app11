package com.example.app11.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.app11.GameRules
import com.example.app11.data.DataBackupManager
import com.example.app11.data.Glyph
import com.example.app11.i18n.Lang
import com.example.app11.i18n.LocalLang
import com.example.app11.reminder.SmartNotificationScheduler
import com.example.app11.reminder.SmartNotificationSettings
import com.example.app11.shared.db.APP11_DB_NAME
import com.example.app11.shared.module.Module11
import com.example.app11.shared.module.Module7
import com.example.app11.ui.theme.AppColors
import com.example.app11.ui.theme.AppShapes
import com.example.app11.ui.theme.AppSpacing
import com.example.app11.ui.theme.DialogShape
import com.example.app11.ui.theme.GroupShape
import com.example.app11.ui.theme.LocalAppColors
import com.example.app11.ui.theme.LocalReduceMotion
import com.example.app11.ui.theme.appColorsFor
import com.example.app11.ui.theme.motionDuration
import com.example.app11.ui.theme.systemReduceMotion
import com.example.app11.viewmodel.GameUiState
import com.example.app11.viewmodel.GameViewModel
import com.example.app11.viewmodel.ObsidianImportViewModel
import com.example.app11.viewmodel.ObsidianUiState
import com.example.app11.viewmodel.ThemeInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private fun prettyThemeId(id: String): String =
    id.lowercase().replaceFirstChar { c -> c.uppercaseChar() }

private fun formatReminderTime(hour: Int, minute: Int, is24Hour: Boolean): String {
    val minStr = minute.toString().padStart(2, '0')
    if (is24Hour) return "${hour.toString().padStart(2, '0')}:$minStr"
    val suffix = if (hour < 12) "AM" else "PM"
    val h12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return "$h12:$minStr $suffix"
}

private fun formatThemeUnlockCondition(theme: ThemeInfo, perfectDays: Int, lang: Lang): String =
    if (theme.id == GameRules.THEME_SUPER) {
        lang.t("Complete a 30-day challenge", "Заверши 30-дневный квест")
    } else {
        formatPerfectDayProgress(perfectDays, theme.needDays, lang)
    }

private fun formatPerfectDayProgress(done: Int, need: Int, lang: Lang): String {
    if (lang == Lang.EN) {
        val unit = if (need == 1) "perfect day" else "perfect days"
        return "$done / $need $unit"
    }
    val mod100 = need % 100
    val mod10 = need % 10
    val unit = when {
        mod100 in 11..14 -> "идеальных дней"
        mod10 == 1 -> "идеальный день"
        else -> "идеальных дня"
    }
    return "$done / $need $unit"
}

private fun formatBytes(bytes: Long, lang: Lang): String {
    val safe = bytes.coerceAtLeast(0L)
    if (safe < 1024L) return if (lang == Lang.RU) "$safe Б" else "$safe B"
    val kb = safe / 1024.0
    if (kb < 1024.0) {
        val unit = if (lang == Lang.RU) "КБ" else "KB"
        return "${String.format(Locale.US, "%.0f", kb)} $unit"
    }
    val mb = kb / 1024.0
    val unit = if (lang == Lang.RU) "МБ" else "MB"
    return "${String.format(Locale.US, "%.1f", mb)} $unit"
}

private fun directorySize(dir: File): Long =
    if (!dir.exists()) 0L
    else dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

private data class StorageSizes(
    val dbBytes: Long,
    val cacheBytes: Long
) {
    val totalBytes: Long get() = dbBytes + cacheBytes
}

private suspend fun measureStorage(context: Context): StorageSizes = withContext(Dispatchers.IO) {
    val dbMain = context.getDatabasePath(APP11_DB_NAME)
    val dbBytes = listOf("", "-wal", "-shm", "-journal").sumOf { suffix ->
        val file = if (suffix.isEmpty()) dbMain else context.getDatabasePath(APP11_DB_NAME + suffix)
        if (file.exists()) file.length() else 0L
    }
    val cacheBytes = directorySize(context.cacheDir)
    StorageSizes(dbBytes = dbBytes, cacheBytes = cacheBytes)
}

private fun readAppVersion(context: Context): String = runCatching {
    val pm = context.packageManager
    val info = if (Build.VERSION.SDK_INT >= 33) {
        pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(context.packageName, 0)
    }
    info.versionName
}.getOrNull()?.takeIf { it.isNotBlank() } ?: "1.0"

private fun hasNotificationPermission(context: Context): Boolean {
    val systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
    val runtimeGranted = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    return systemEnabled && runtimeGranted
}

private fun needsRuntimeNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }
    runCatching { context.startActivity(intent) }
}

/**
 * Экран настроек: Общие, Персонализация (галерея тем), Модули,
 * Данные и память, О приложении. Все цвета читаются из активной темы.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(state: GameUiState, vm: GameViewModel, obsidianVm: ObsidianImportViewModel) {
    val lang = LocalLang.current
    val ctx = LocalContext.current
    val themeColors = LocalAppColors.current
    val moduleState by vm.moduleState.collectAsState()
    val p = state.progress
    val obsidian by obsidianVm.state.collectAsState()

    var confirmDemo by remember { mutableStateOf(false) }
    var confirmDisableModule11 by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showPerfectDayInfo by remember { mutableStateOf(false) }
    var previewTheme by remember { mutableStateOf<ThemeInfo?>(null) }
    var showStorageDialog by remember { mutableStateOf(false) }
    var showObsidianDialog by remember { mutableStateOf(false) }
    var showTechDetails by remember { mutableStateOf(false) }
    var reminderWarning by remember { mutableStateOf<String?>(null) }
    var moduleWarning by remember { mutableStateOf<String?>(null) }
    var permissionTick by remember { mutableIntStateOf(0) }

    val activeLangCode = remember(moduleState.revision) {
        vm.moduleValue(Module11.number, Module11.language)
    }
    val activeLangLabel = remember(activeLangCode) {
        Module11.language.options.firstOrNull { it.value == activeLangCode }?.label?.resolve(lang)
            ?: Module11.language.options.first().label.resolve(lang)
    }
    val reminderEnabled = remember(moduleState.revision) {
        vm.moduleValue(Module11.number, Module11.dailyReminder)
    }
    val reminderHour = remember(moduleState.revision) {
        vm.moduleValue(Module11.number, Module11.reminderHour)
    }
    val reminderMinute = remember(moduleState.revision) {
        vm.moduleValue(Module11.number, Module11.reminderMinute)
    }
    val is24Hour = remember(ctx) { DateFormat.is24HourFormat(ctx) }
    val notifAllowed = remember(reminderEnabled, permissionTick, moduleState.revision) {
        hasNotificationPermission(ctx)
    }
    val systemNotifDisabled = remember(reminderEnabled, permissionTick, moduleState.revision) {
        !NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }
    val appVersion = remember(ctx) { readAppVersion(ctx) }
    val isEmptyProfile = p.totalDailiesDone == 0 &&
        p.totalXp == 0L &&
        state.todayTasks.isEmpty() &&
        state.upcomingTasks.isEmpty()

    val unlockedThemes = remember(state.themes) { state.themes.filter { it.unlocked } }
    val lockedThemes = remember(state.themes) { state.themes.filter { !it.unlocked } }

    val scope = rememberCoroutineScope()
    var confirmImport by remember { mutableStateOf(false) }
    var backupResultDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) { DataBackupManager.exportToUri(ctx, uri) }
                backupResultDialog = when (res) {
                    is DataBackupManager.BackupResult.Exported -> lang.t("Export complete", "Экспорт завершён") to lang.t(
                        "Saved backup (${formatBytes(res.bytes.toLong(), lang)}). Encryption keys are not included.",
                        "Копия сохранена (${formatBytes(res.bytes.toLong(), lang)}). Ключи шифрования не включены."
                    )
                    is DataBackupManager.BackupResult.Failed -> lang.t("Export failed", "Ошибка экспорта") to lang.t(res.errorEn, res.errorRu)
                    else -> null
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) { DataBackupManager.importFromUri(ctx, uri) }
                backupResultDialog = when (res) {
                    is DataBackupManager.BackupResult.Imported -> lang.t("Import complete", "Импорт завершён") to lang.t(res.summaryEn, res.summaryRu)
                    is DataBackupManager.BackupResult.Failed -> lang.t("Import failed", "Ошибка импорта") to lang.t(res.errorEn, res.errorRu)
                    else -> null
                }
            }
        }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) obsidianVm.onFolderPicked(uri, lang)
    }

    var smartSettings by remember(ctx) { mutableStateOf(SmartNotificationSettings.load(ctx)) }
    var pendingSmartKey by remember { mutableStateOf<String?>(null) }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionTick++
        val smartKey = pendingSmartKey
        pendingSmartKey = null
        if (granted) {
            if (smartKey != null) {
                SmartNotificationSettings.setFlag(ctx, smartKey, true)
                smartSettings = SmartNotificationSettings.load(ctx)
                SmartNotificationScheduler.sync(ctx)
            } else {
                reminderWarning = vm.setModuleValue(Module11.number, Module11.dailyReminder, true).warningText(lang)
            }
        } else {
            reminderWarning = lang.t(
                "Notification permission is required to enable reminders.",
                "Чтобы включить напоминание, нужно разрешение на уведомления."
            )
        }
    }

    fun requestSmartToggle(key: String, want: Boolean) {
        reminderWarning = null
        if (!want) {
            SmartNotificationSettings.setFlag(ctx, key, false)
            smartSettings = SmartNotificationSettings.load(ctx)
            SmartNotificationScheduler.sync(ctx)
            return
        }
        val sysOff = !NotificationManagerCompat.from(ctx).areNotificationsEnabled()
        val needRuntime = needsRuntimeNotificationPermission(ctx)
        when {
            sysOff -> {
                permissionTick++
                reminderWarning = lang.t(
                    "Notifications are turned off in system settings.",
                    "Уведомления выключены в системных настройках."
                )
            }
            needRuntime -> {
                pendingSmartKey = key
                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            else -> {
                SmartNotificationSettings.setFlag(ctx, key, true)
                smartSettings = SmartNotificationSettings.load(ctx)
                SmartNotificationScheduler.sync(ctx)
            }
        }
    }

    fun requestReminderToggle(want: Boolean) {
        reminderWarning = null
        if (!want) {
            reminderWarning = vm.setModuleValue(Module11.number, Module11.dailyReminder, false).warningText(lang)
            return
        }
        val sysOff = !NotificationManagerCompat.from(ctx).areNotificationsEnabled()
        val needRuntime = needsRuntimeNotificationPermission(ctx)
        when {
            sysOff -> {
                permissionTick++
                reminderWarning = lang.t(
                    "Notifications are turned off in system settings.",
                    "Уведомления выключены в системных настройках."
                )
            }
            needRuntime -> {
                pendingSmartKey = null
                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            else -> {
                reminderWarning = vm.setModuleValue(Module11.number, Module11.dailyReminder, true).warningText(lang)
            }
        }
    }

    if (confirmDemo) {
        ConfirmDialog(
            lang.t("Add demo data?", "Добавить демо-данные?"),
            lang.t(
                "Adds sample tasks, calendar history and progress to this empty profile.",
                "Добавляет примеры задач, историю календаря и прогресс в этот пустой профиль."
            ),
            onYes = { confirmDemo = false; vm.fillDemoData() },
            onNo = { confirmDemo = false }
        )
    }

    if (confirmDisableModule11) {
        ConsoleDialog(
            title = lang.t("Disable daily tracker?", "Выключить ежедневник?"),
            onDismiss = { confirmDisableModule11 = false },
            containerColor = themeColors.dialogSurface,
            padding = AppSpacing.xl,
            footer = {
                TextButton(onClick = { confirmDisableModule11 = false }) {
                    Text(lang.t("Cancel", "Отмена"), color = themeColors.textSecondary)
                }
                Spacer(Modifier.width(AppSpacing.sm))
                TextButton(onClick = {
                    confirmDisableModule11 = false
                    moduleWarning = vm.setModuleEnabled(Module11.number, false).warningText(lang)
                }) {
                    Text(lang.t("Disable", "Выключить"), color = MaterialTheme.colorScheme.error)
                }
            }
        ) {
            Text(
                text = lang.t(
                    "Its tabs will be hidden until you enable it again. Your data and settings stay safe.",
                    "Вкладки модуля скроются, пока вы не включите его снова. Данные и настройки сохранятся."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = themeColors.textSecondary
            )
        }
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            selectedCode = activeLangCode,
            lang = lang,
            onPick = { code ->
                vm.setModuleValue(Module11.number, Module11.language, code)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (confirmImport) {
        ConfirmDialog(
            title = lang.t("Import backup?", "Импортировать копию?"),
            text = lang.t(
                "Importing replaces your current data on this device. Export a backup first if you want to keep it. If the file is invalid, nothing changes.",
                "Импорт заменит текущие данные на устройстве. Сначала сделайте экспорт, если хотите сохранить их. При ошибке файла данные не изменятся."
            ),
            onYes = {
                confirmImport = false
                importLauncher.launch(arrayOf("application/json", "*/*"))
            },
            onNo = { confirmImport = false }
        )
    }

    backupResultDialog?.let { (title, body) ->
        SettingsHelpDialog(
            title = title,
            body = body,
            lang = lang,
            onDismiss = { backupResultDialog = null }
        )
    }

    var helpDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    val groupPrefs = remember(ctx) {
        ctx.getSharedPreferences("app11_settings_groups", Context.MODE_PRIVATE)
    }
    var collapsedGroups by remember {
        mutableStateOf(groupPrefs.getStringSet("collapsed", emptySet())?.toSet() ?: emptySet())
    }
    fun isExpanded(key: String): Boolean = key !in collapsedGroups
    fun toggleGroup(key: String) {
        val next = if (key in collapsedGroups) collapsedGroups - key else collapsedGroups + key
        collapsedGroups = next
        groupPrefs.edit().putStringSet("collapsed", next).apply()
    }

    helpDialog?.let { (title, body) ->
        SettingsHelpDialog(
            title = title,
            body = body,
            lang = lang,
            onDismiss = { helpDialog = null }
        )
    }

    if (showTimePicker) {
        ReminderTimePickerDialog(
            initialHour = reminderHour,
            initialMinute = reminderMinute,
            is24Hour = is24Hour,
            lang = lang,
            onSave = { h, m ->
                val hw = vm.setModuleValue(Module11.number, Module11.reminderHour, h).warningText(lang)
                val mw = vm.setModuleValue(Module11.number, Module11.reminderMinute, m).warningText(lang)
                SmartNotificationScheduler.sync(ctx)
                reminderWarning = hw ?: mw
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }

    if (showPerfectDayInfo) {
        PerfectDayInfoDialog(
            minTasks = GameRules.PERFECT_DAY_MIN_TASKS,
            lang = lang,
            onDismiss = { showPerfectDayInfo = false }
        )
    }

    previewTheme?.let { locked ->
        LockedThemePreviewDialog(
            theme = locked,
            perfectDays = p.perfectDays,
            lang = lang,
            onDismiss = { previewTheme = null }
        )
    }

    if (showStorageDialog) {
        StorageDialog(
            context = ctx,
            lang = lang,
            onOptimize = { vm.optimizeStorage() },
            onDismiss = { showStorageDialog = false }
        )
    }

    if (showObsidianDialog) {
        ObsidianImportDialog(
            state = obsidian,
            vm = obsidianVm,
            lang = lang,
            onPickFolder = { folderPicker.launch(null) },
            onDismiss = { showObsidianDialog = false }
        )
    }

    if (showTechDetails) {
        TechnicalDetailsDialog(
            lang = lang,
            onDismiss = { showTechDetails = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = AppSpacing.lg,
            vertical = AppSpacing.gap20
        ),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.gap28)
    ) {
        item {
            Text(
                text = lang.t("Settings", "Настройки"),
                modifier = Modifier.padding(horizontal = AppSpacing.xs),
                style = MaterialTheme.typography.headlineMedium,
                color = themeColors.onSurface
            )
        }

        // ---------- Daily ----------
        item {
            SettingsGroup(
                title = lang.t("Daily", "Ежедневные"),
                expanded = isExpanded("daily"),
                onToggle = { toggleGroup("daily") },
                helpDescription = lang.t("Reminders help", "Справка по напоминаниям"),
                onHelpClick = {
                    helpDialog = lang.t("Reminders and language", "Язык и напоминания") to lang.t(
                        "Daily reminder works offline at your chosen time. Smart notifications are optional and send at most once a day per type when permission is granted.",
                        "Ежедневное напоминание работает офлайн в выбранное время. Умные уведомления включаются отдельно и приходят не чаще раза в день на каждый тип."
                    )
                }
            ) {
                SettingsValueRow(
                    title = lang.t("Language", "Язык"),
                    value = activeLangLabel,
                    onClick = { showLanguageDialog = true }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = lang.t("Daily reminder", "Ежедневное напоминание"),
                    checked = reminderEnabled,
                    onCheckedChange = ::requestReminderToggle
                )
                AnimatedVisibility(
                    visible = reminderEnabled,
                    enter = fadeIn(animationSpec = tween(150)),
                    exit = fadeOut(animationSpec = tween(150))
                ) {
                    Column {
                        SettingsDivider()
                        SettingsValueRow(
                            title = lang.t("Reminder time", "Время напоминания"),
                            value = formatReminderTime(reminderHour, reminderMinute, is24Hour),
                            onClick = { showTimePicker = true }
                        )
                    }
                }
                SettingsDivider()
                SettingsSwitchRow(
                    title = lang.t("Streak at risk", "Серия под угрозой"),
                    checked = smartSettings.streakAtRisk,
                    onCheckedChange = { requestSmartToggle(SmartNotificationSettings.KEY_STREAK_AT_RISK, it) },
                    description = lang.t(
                        "Remind when a 3+ day streak has no tasks done",
                        "Напомнить, если при серии 3+ дн. ничего не сделано"
                    )
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = lang.t("Perfect day almost done", "Почти идеальный день"),
                    checked = smartSettings.perfectDayClose,
                    onCheckedChange = { requestSmartToggle(SmartNotificationSettings.KEY_PERFECT_DAY_CLOSE, it) },
                    description = lang.t(
                        "Remind when only one task is left today",
                        "Напомнить, когда на сегодня осталась одна задача"
                    )
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = lang.t("Challenge check-in", "Отметка испытания"),
                    checked = smartSettings.challengeCheckIn,
                    onCheckedChange = { requestSmartToggle(SmartNotificationSettings.KEY_CHALLENGE_CHECK_IN, it) },
                    description = lang.t(
                        "Remind about an active challenge once a day",
                        "Раз в день напоминать об активном испытании"
                    )
                )
                val showPermissionNotice = !notifAllowed && (reminderEnabled || smartSettings.anyEnabled || reminderWarning != null)
                AnimatedVisibility(
                    visible = showPermissionNotice,
                    enter = fadeIn(animationSpec = tween(150)),
                    exit = fadeOut(animationSpec = tween(150))
                ) {
                    Column {
                        SettingsDivider()
                        PermissionNoticeRow(
                            message = reminderWarning ?: if (systemNotifDisabled) {
                                lang.t(
                                    "Notifications are disabled in system settings.",
                                    "Уведомления выключены в системных настройках."
                                )
                            } else {
                                lang.t(
                                    "Notification permission is missing.",
                                    "Нет разрешения на уведомления."
                                )
                            },
                            actionLabel = if (systemNotifDisabled) {
                                lang.t("Open settings", "Открыть настройки")
                            } else {
                                lang.t("Allow", "Разрешить")
                            },
                            onAction = {
                                if (systemNotifDisabled) {
                                    openNotificationSettings(ctx)
                                    permissionTick++
                                } else {
                                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        )
                    }
                }
            }
        }

        // ---------- Display ----------
        item {
            val reduceMotion = LocalReduceMotion.current
            val systemReduced = systemReduceMotion(ctx)
            SettingsGroup(
                title = lang.t("Display", "Отображение"),
                expanded = isExpanded("display"),
                onToggle = { toggleGroup("display") }
            ) {
                SettingsSwitchRow(
                    title = lang.t("Simple mode", "Простой режим"),
                    checked = state.simpleMode,
                    onCheckedChange = { vm.setSimpleMode(it) },
                    description = lang.t(
                        "Keep daily tasks, calendar and XP bar; hide optional blocks",
                        "Оставить задачи, календарь и полосу опыта; скрыть лишние блоки"
                    )
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = lang.t("Reduce motion", "Уменьшить анимации"),
                    checked = state.reduceMotion || systemReduced,
                    onCheckedChange = { vm.setReduceMotion(it) },
                    description = if (systemReduced && !state.reduceMotion) {
                        lang.t(
                            "Reduced by system animation setting",
                            "Включено системной настройкой анимаций"
                        )
                    } else {
                        lang.t(
                            "Disable fade and transition animations in the app",
                            "Отключить плавные переходы и анимации в приложении"
                        )
                    }
                )
                AnimatedVisibility(
                    visible = !state.simpleMode,
                    enter = fadeIn(animationSpec = tween(motionDuration(150, reduceMotion))),
                    exit = fadeOut(animationSpec = tween(motionDuration(150, reduceMotion)))
                ) {
                    Column {
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = lang.t("Show character", "Показывать персонажа"),
                            checked = state.showCharacter,
                            onCheckedChange = { vm.setShowCharacter(it) },
                            description = lang.t(
                                "Hide avatar, frame and title; keep XP bar",
                                "Скрыть аватар, рамку и титул; оставить полосу опыта"
                            )
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = lang.t("Show rebirth", "Показывать перерождение"),
                            checked = state.showRebirth,
                            onCheckedChange = { vm.setShowRebirth(it) }
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = lang.t("Show tree", "Показывать дерево"),
                            checked = state.showTree,
                            onCheckedChange = { vm.setShowTree(it) }
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = lang.t("Show albums", "Показывать доски"),
                            checked = state.showAlbums,
                            onCheckedChange = { vm.setShowAlbums(it) }
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = lang.t("Show challenges", "Показывать испытания"),
                            checked = state.showChallenges,
                            onCheckedChange = { vm.setShowChallenges(it) }
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = lang.t("Show themes", "Показывать темы"),
                            checked = state.showThemes,
                            onCheckedChange = { vm.setShowThemes(it) }
                        )
                    }
                }
            }
        }

        // ---------- Character ----------
        if (state.themesVisible) item {
            SettingsGroup(
                title = lang.t("Character", "Персонаж"),
                expanded = isExpanded("character"),
                onToggle = { toggleGroup("character") },
                helpDescription = lang.t("Character help", "Справка по персонажу"),
                onHelpClick = {
                    helpDialog = lang.t("Character & personalization", "Персонаж и оформление") to lang.t(
                        "Choose themes, avatar star color, and optional progression mechanics (Combo bonus and Prestige tree). Existing XP formulas do not change while optional mechanics are off.",
                        "Выбирайте темы, цвет звезды аватара и дополнительные механики (Комбо дня и Дерево престижа). Пока они выключены, привычные формулы опыта не меняются."
                    )
                }
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(AppSpacing.lg)
                ) {
                    val columns = if (maxWidth < 300.dp) 2 else 3
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lang.t("Themes", "Темы"),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = themeColors.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (lockedThemes.isEmpty()) {
                                InfoIconButton(
                                    contentDescription = lang.t("What is a perfect day?", "Что такое идеальный день?"),
                                    onClick = { showPerfectDayInfo = true }
                                )
                            }
                        }

                        ThemePreviewGrid(
                            themes = unlockedThemes,
                            activeThemeId = p.activeTheme,
                            perfectDays = p.perfectDays,
                            columns = columns,
                            lang = lang,
                            onThemeClick = { vm.setTheme(it.id) }
                        )

                        if (lockedThemes.isNotEmpty()) {
                            HorizontalDivider(color = themeColors.onSurface.copy(alpha = 0.06f))
                            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = lang.t("Unlockable themes", "Открываемые темы"),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = themeColors.textSecondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    InfoIconButton(
                                        contentDescription = lang.t("What is a perfect day?", "Что такое идеальный день?"),
                                        onClick = { showPerfectDayInfo = true }
                                    )
                                }
                                ThemePreviewGrid(
                                    themes = lockedThemes,
                                    activeThemeId = p.activeTheme,
                                    perfectDays = p.perfectDays,
                                    columns = columns,
                                    lang = lang,
                                    onThemeClick = { previewTheme = it }
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---------- Modules ----------
        if (state.modulesVisible) item {
            SettingsGroup(
                title = lang.t("Modules", "Модули"),
                expanded = isExpanded("modules"),
                onToggle = { toggleGroup("modules") },
                helpDescription = lang.t("Modules help", "Справка по модулям"),
                onHelpClick = {
                    helpDialog = lang.t("Modules", "Модули") to lang.t(
                        "Modules group optional app capabilities and preferences. Changes apply safely without resetting your progress.",
                        "Модули объединяют дополнительные возможности и настройки приложения. Изменения применяются безопасно без сброса прогресса."
                    )
                }
            ) {
                val module11Enabled = moduleState.isEnabled(Module11.number)
                val module7Enabled = moduleState.isEnabled(Module7.number)

                SettingsSwitchRow(
                    title = lang.t("Daily tracker", "Ежедневник"),
                    description = lang.t(
                        "Tasks, challenges and progress",
                        "Задачи, челленджи и прогресс"
                    ),
                    checked = module11Enabled,
                    onCheckedChange = { want ->
                        moduleWarning = null
                        if (!want && module11Enabled) {
                            confirmDisableModule11 = true
                        } else {
                            moduleWarning = vm.setModuleEnabled(Module11.number, want).warningText(lang)
                        }
                    }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = Module7.title.resolve(lang),
                    description = lang.t(
                        "Reflection module · interface coming later",
                        "Модуль рефлексии · интерфейс появится позже"
                    ),
                    checked = module7Enabled,
                    onCheckedChange = { want ->
                        moduleWarning = vm.setModuleEnabled(Module7.number, want).warningText(lang)
                    }
                )
                SettingsDivider()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = lang.t(
                            "Planned modules cannot be enabled yet.",
                            "Запланированные модули пока нельзя включить."
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = themeColors.textTertiary
                    )
                }
                AnimatedVisibility(visible = moduleWarning != null) {
                    Column {
                        SettingsDivider()
                        Text(
                            text = moduleWarning.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md)
                        )
                    }
                }
            }
        }

        // ---------- Data ----------
        item {
            SettingsGroup(
                title = lang.t("Data", "Данные"),
                expanded = isExpanded("data"),
                onToggle = { toggleGroup("data") },
                helpDescription = lang.t("Data and storage help", "Справка по данным и памяти"),
                onHelpClick = {
                    helpDialog = lang.t("Data and storage", "Данные и память") to lang.t(
                        "Storage lets you compact local database space. Import from Obsidian reads notes from a folder you choose on device. Demo data fills an empty profile for preview.",
                        "Память позволяет очистить и сжать локальную базу. Импорт из Obsidian читает заметки из выбранной папки на устройстве. Демо-данные заполняют пустой профиль для ознакомления."
                    )
                }
            ) {
                SettingsValueRow(
                    title = lang.t("Storage", "Память"),
                    value = "",
                    onClick = { showStorageDialog = true }
                )
                SettingsDivider()
                SettingsValueRow(
                    title = lang.t("Export data", "Экспорт данных"),
                    value = "",
                    onClick = {
                        val stamp = java.time.LocalDate.now().toString()
                        exportLauncher.launch("app11-backup-$stamp.json")
                    }
                )
                SettingsDivider()
                SettingsValueRow(
                    title = lang.t("Import data", "Импорт данных"),
                    value = "",
                    onClick = { confirmImport = true }
                )
                SettingsDivider()
                SettingsValueRow(
                    title = lang.t("Import from Obsidian", "Импорт из Obsidian"),
                    value = obsidian.folderLabel.orEmpty(),
                    onClick = { showObsidianDialog = true }
                )
                if (isEmptyProfile) {
                    SettingsDivider()
                    SettingsValueRow(
                        title = lang.t("Demo data", "Демо-данные"),
                        value = "",
                        onClick = { confirmDemo = true }
                    )
                }
            }
        }

        // ---------- Optional features ----------
        if (state.modulesVisible) item {
            SettingsGroup(
                title = lang.t("Optional features", "Дополнительные механики"),
                expanded = isExpanded("optional"),
                onToggle = { toggleGroup("optional") },
                helpDescription = lang.t("Optional features help", "Справка по дополнительным механикам"),
                onHelpClick = {
                    helpDialog = lang.t("Optional features", "Дополнительные механики") to lang.t(
                        "Combo bonus and Prestige tree are turned off by default. While off, existing XP, level, and rebirth formulas do not change.",
                        "Комбо дня и дерево престижа по умолчанию выключены. Пока они отключены, привычные формулы опыта, уровней и перерождений не меняются."
                    )
                }
            ) {
                SettingsSwitchRow(
                    title = lang.t("Combo bonus", "Комбо дня"),
                    checked = state.comboEnabled,
                    onCheckedChange = { vm.setComboEnabled(it) },
                    description = lang.t(
                        "+5 / +10 / +15% XP for 3 / 5 / 8 tasks in a day",
                        "+5 / +10 / +15% опыта за 3 / 5 / 8 задач за день"
                    )
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = lang.t("Prestige tree", "Дерево престижа"),
                    checked = state.prestigeEnabled,
                    onCheckedChange = { vm.setPrestigeEnabled(it) },
                    description = lang.t(
                        "Passive post-rebirth bonuses",
                        "Пассивные бонусы после перерождения"
                    )
                )
            }
        }

        // ---------- About ----------
        item {
            SettingsGroup(
                title = lang.t("About", "О приложении"),
                expanded = isExpanded("about"),
                onToggle = { toggleGroup("about") }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    BrandStar(sizeDp = BrandStarSizes.About, color = themeColors.primary)
                    Text(
                        text = "11",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 40.sp
                        ),
                        color = themeColors.onSurface
                    )
                    Text(
                        text = lang.t("Your tasks. Your progress.", "Ваши задачи. Ваш прогресс."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = themeColors.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = lang.t("Offline by design.", "Офлайн по умолчанию."),
                            style = MaterialTheme.typography.bodySmall,
                            color = themeColors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = lang.t("Stored on your device.", "Данные хранятся на устройстве."),
                            style = MaterialTheme.typography.bodySmall,
                            color = themeColors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = lang.t("No account required.", "Аккаунт не нужен."),
                            style = MaterialTheme.typography.bodySmall,
                            color = themeColors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(AppSpacing.xs))
                    Text(
                        text = lang.t("Version $appVersion", "Версия $appVersion"),
                        style = MaterialTheme.typography.labelMedium,
                        color = themeColors.textTertiary
                    )
                }
                SettingsDivider()
                SettingsValueRow(
                    title = lang.t("Technical details", "Технические детали"),
                    value = "",
                    onClick = { showTechDetails = true }
                )
            }
        }
    }
}

@Composable
private fun ThemePreviewGrid(
    themes: List<ThemeInfo>,
    activeThemeId: String,
    perfectDays: Int,
    columns: Int,
    lang: Lang,
    onThemeClick: (ThemeInfo) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)) {
        themes.chunked(columns).forEach { rowThemes ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
                rowThemes.forEach { theme ->
                    ThemePreviewTile(
                        theme = theme,
                        isSelected = theme.unlocked && theme.id == activeThemeId,
                        perfectDays = perfectDays,
                        lang = lang,
                        onClick = { onThemeClick(theme) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(columns - rowThemes.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewTile(
    theme: ThemeInfo,
    isSelected: Boolean,
    perfectDays: Int,
    lang: Lang,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColors = LocalAppColors.current
    val previewPalette = remember(theme.id) { appColorsFor(theme.id) }
    val name = prettyThemeId(theme.id)

    Column(
        modifier = modifier
            .clip(AppShapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = name },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isSelected) {
                        Modifier
                            .border(2.dp, previewPalette.primary, RoundedCornerShape(17.dp))
                            .padding(3.dp)
                    } else {
                        Modifier
                    }
                )
        ) {
            ThemePreviewMockup(
                palette = previewPalette,
                dimmed = !theme.unlocked,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(16.dp)
                        .background(previewPalette.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    GlyphIcon(
                        Glyph.CHECK,
                        sizeDp = 10.dp,
                        tint = previewPalette.onPrimary
                    )
                }
            }
            if (!theme.unlocked) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(AppShapes.medium)
                        .background(Color.Black.copy(alpha = 0.28f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .background(Color.Black.copy(alpha = 0.50f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        GlyphIcon(
                            Glyph.LOCK,
                            sizeDp = 16.dp,
                            tint = Color(0xFFD1D5DB)
                        )
                    }
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = if (theme.unlocked) activeColors.onSurface else activeColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (!theme.unlocked) {
                Text(
                    text = formatThemeUnlockCondition(theme, perfectDays, lang),
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                    color = activeColors.textTertiary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ThemePreviewMockup(
    palette: AppColors,
    dimmed: Boolean,
    modifier: Modifier = Modifier
) {
    val neutral = Color(0xFF4B505A)
    fun tone(c: Color): Color = if (dimmed) lerp(c, neutral, 0.42f) else c

    val bg = tone(palette.background)
    val card = tone(palette.surfaceVariant)
    val primaryText = tone(palette.onSurface)
    val secondaryText = tone(palette.textSecondary)
    val track = tone(palette.progressTrack)
    val accent = tone(palette.primary)
    val subtleBorder = tone(palette.outlineSubtle)

    Box(
        modifier = modifier
            .clip(AppShapes.medium)
            .background(bg)
            .border(1.dp, subtleBorder, AppShapes.medium)
            .padding(10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar line + miniature brand star
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.85f))
                )
                BrandStar(sizeDp = 11.dp, color = accent)
            }

            // Miniature card with text lines + progress bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(card)
                    .padding(horizontal = 7.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .height(3.5.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.80f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.50f)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(secondaryText.copy(alpha = 0.55f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(track)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.62f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                }
            }

            // Miniature accent button
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.56f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent)
            )
        }
    }
}

@Composable
private fun InfoIconButton(
    contentDescription: String,
    onClick: () -> Unit
) {
    val tint = LocalAppColors.current.textTertiary
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(32.dp)
            .semantics { this.contentDescription = contentDescription }
    ) {
        Canvas(Modifier.size(18.dp)) {
            val u = size.minDimension / 24f
            val sw = 1.7f * u
            drawCircle(
                color = tint,
                radius = 9f * u,
                center = Offset(12f * u, 12f * u),
                style = Stroke(width = sw)
            )
            drawCircle(
                color = tint,
                radius = 1.1f * u,
                center = Offset(12f * u, 8f * u)
            )
            drawLine(
                color = tint,
                start = Offset(12f * u, 11.5f * u),
                end = Offset(12f * u, 16.5f * u),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun PerfectDayInfoDialog(
    minTasks: Int,
    lang: Lang,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .widthIn(max = 360.dp),
            shape = DialogShape,
            color = colors.dialogSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
                Text(
                    text = lang.t("Perfect day", "Идеальный день"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface
                )
                Text(
                    text = lang.t(
                        "Complete every task scheduled for the day, with at least $minTasks tasks on that day.",
                        "Выполните все задачи на день — их должно быть не меньше $minTasks."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(lang.t("Close", "Закрыть"), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun LockedThemePreviewDialog(
    theme: ThemeInfo,
    perfectDays: Int,
    lang: Lang,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    val previewPalette = remember(theme.id) { appColorsFor(theme.id) }
    val name = prettyThemeId(theme.id)
    val fraction = if (theme.needDays > 0) (perfectDays.toFloat() / theme.needDays).coerceIn(0f, 1f) else 1f

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .widthIn(max = 360.dp),
            shape = DialogShape,
            color = colors.dialogSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    GlyphIcon(Glyph.LOCK, sizeDp = 18.dp, tint = colors.textSecondary)
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onSurface
                    )
                }
                ThemePreviewMockup(
                    palette = previewPalette,
                    dimmed = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    Text(
                        text = if (theme.id == GameRules.THEME_SUPER) {
                            lang.t(
                                "Unlocks after completing a 30-day challenge.",
                                "Откроется после завершения 30-дневного квеста."
                            )
                        } else {
                            lang.t(
                                "Unlocks after ${formatPerfectDayProgress(perfectDays, theme.needDays, lang)}.",
                                "Откроется после ${formatPerfectDayProgress(perfectDays, theme.needDays, lang)}."
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    GradientProgress(
                        fraction = fraction,
                        modifier = Modifier.fillMaxWidth(),
                        height = 6.dp,
                        colors = listOf(previewPalette.primary, previewPalette.primary),
                        trackColor = colors.progressTrack
                    )
                }
                AppButton(
                    onClick = onDismiss,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = colors.onSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(lang.t("Close", "Закрыть"), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun StorageDialog(
    context: Context,
    lang: Lang,
    onOptimize: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    val scope = rememberCoroutineScope()
    var sizes by remember { mutableStateOf<StorageSizes?>(null) }
    var optimizing by remember { mutableStateOf(false) }
    var resultNote by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        sizes = measureStorage(context)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 360.dp),
            shape = DialogShape,
            color = colors.dialogSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                    Text(
                        text = lang.t("Storage", "Память"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onSurface
                    )
                    Text(
                        text = lang.t(
                            "Free up storage and clear cached files.",
                            "Освободите память и очистите временные файлы."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                Surface(
                    shape = AppShapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.sm)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 38.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lang.t("Database", "База данных"),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = sizes?.let { formatBytes(it.dbBytes, lang) } ?: "—",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = colors.onSurface
                            )
                        }
                        HorizontalDivider(color = colors.onSurface.copy(alpha = 0.06f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 38.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lang.t("Cache", "Кэш"),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = sizes?.let { formatBytes(it.cacheBytes, lang) } ?: "—",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = colors.onSurface
                            )
                        }
                    }
                }

                resultNote?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    AppButton(
                        onClick = {
                            if (optimizing) return@AppButton
                            optimizing = true
                            resultNote = null
                            val before = sizes?.totalBytes ?: 0L
                            onOptimize()
                            scope.launch {
                                delay(700)
                                val updated = measureStorage(context)
                                sizes = updated
                                val freed = before - updated.totalBytes
                                resultNote = if (freed > 0L) {
                                    lang.t(
                                        "Freed ${formatBytes(freed, lang)}.",
                                        "Освобождено ${formatBytes(freed, lang)}."
                                    )
                                } else {
                                    lang.t(
                                        "Storage is already compact.",
                                        "Память уже оптимизирована."
                                    )
                                }
                                optimizing = false
                            }
                        },
                        enabled = !optimizing,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (optimizing) {
                                lang.t("Optimizing...", "Оптимизация...")
                            } else {
                                lang.t("Optimize storage", "Оптимизировать память")
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(lang.t("Close", "Закрыть"), color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ObsidianImportDialog(
    state: ObsidianUiState,
    vm: ObsidianImportViewModel,
    lang: Lang,
    onPickFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 360.dp),
            shape = DialogShape,
            color = colors.dialogSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                    Text(
                        text = lang.t("Import from Obsidian", "Импорт из Obsidian"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onSurface
                    )
                    Text(
                        text = lang.t(
                            "Import Markdown notes from your vault.",
                            "Импортируйте заметки Markdown из вашего хранилища."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                state.folderLabel?.let { label ->
                    Surface(
                        shape = AppShapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = lang.t("Selected folder", "Выбранная папка"),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textTertiary
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurface
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = state.importing || state.error != null || state.importedCount != null
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                        when {
                            state.importing -> Text(
                                text = lang.t("Importing notes...", "Импорт заметок..."),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            state.error != null -> Text(
                                text = state.error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            state.importedCount != null -> {
                                Text(
                                    text = lang.t(
                                        "Imported notes: ${state.importedCount}",
                                        "Импортировано заметок: ${state.importedCount}"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurface
                                )
                                state.titles.forEach { title ->
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    AppButton(
                        onClick = onPickFolder,
                        enabled = !state.importing,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = lang.t("Choose folder", "Выбрать папку"),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    if (state.folderLabel != null) {
                        AppOutlinedButton(
                            onClick = { vm.importSaved(lang) },
                            enabled = !state.importing,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = lang.t("Import notes", "Импорт заметок"),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(lang.t("Close", "Закрыть"), color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun TechnicalDetailsDialog(
    lang: Lang,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .widthIn(max = 360.dp),
            shape = DialogShape,
            color = colors.dialogSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
                Text(
                    text = lang.t("Technical details", "Технические детали"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface
                )
                Text(
                    text = lang.t(
                        "Data is stored locally in an encrypted SQLCipher database on this device.",
                        "Данные хранятся локально в зашифрованной базе SQLCipher на этом устройстве."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Text(
                    text = lang.t(
                        "No cloud sync, no network permissions, no external accounts.",
                        "Без облачной синхронизации, без сетевых разрешений, без внешних аккаунтов."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(lang.t("Close", "Закрыть"), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    expanded: Boolean = true,
    onToggle: (() -> Unit)? = null,
    helpDescription: String? = null,
    onHelpClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .then(if (onToggle != null) Modifier.clickable(onClick = onToggle) else Modifier)
                .padding(horizontal = AppSpacing.xs, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = colors.textSecondary,
                modifier = Modifier.weight(1f)
            )
            if (onHelpClick != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onHelpClick)
                        .semantics {
                            if (helpDescription != null) contentDescription = helpDescription
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .border(1.dp, colors.textSecondary.copy(alpha = 0.72f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "?",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 11.sp
                            ),
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            if (onToggle != null) {
                Canvas(
                    modifier = Modifier
                        .padding(start = 2.dp, end = 4.dp)
                        .size(16.dp)
                ) {
                    val path = Path().apply {
                        if (expanded) {
                            moveTo(size.width * 0.2f, size.height * 0.62f)
                            lineTo(size.width * 0.5f, size.height * 0.34f)
                            lineTo(size.width * 0.8f, size.height * 0.62f)
                        } else {
                            moveTo(size.width * 0.2f, size.height * 0.38f)
                            lineTo(size.width * 0.5f, size.height * 0.66f)
                            lineTo(size.width * 0.8f, size.height * 0.38f)
                        }
                    }
                    drawPath(
                        path = path,
                        color = colors.textSecondary,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
        val reduceMotion = LocalReduceMotion.current
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(animationSpec = tween(motionDuration(140, reduceMotion))),
            exit = fadeOut(animationSpec = tween(motionDuration(100, reduceMotion)))
        ) {
            Surface(
                shape = GroupShape,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    content = content
                )
            }
        }
    }
}

@Composable
private fun SettingsHelpDialog(
    title: String,
    body: String,
    lang: Lang,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .widthIn(max = 360.dp),
            shape = DialogShape,
            color = colors.dialogSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(lang.t("Close", "Закрыть"), color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = AppSpacing.lg),
        color = LocalAppColors.current.onSurface.copy(alpha = 0.06f)
    )
}

@Composable
private fun SettingsValueRow(
    title: String,
    value: String,
    onClick: () -> Unit
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (value.isNotEmpty()) {
            Spacer(Modifier.width(AppSpacing.md))
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Normal),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(AppSpacing.sm))
        GlyphIcon(
            Glyph.FORWARD,
            sizeDp = 18.dp,
            tint = colors.textTertiary
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    description: String? = null
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (description != null) 68.dp else 56.dp)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedThumbColor = colors.onPrimary,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedBorderColor = colors.textTertiary.copy(alpha = 0.35f)
            )
        )
    }
}

@Composable
private fun PermissionNoticeRow(
    message: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onAction) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun LanguagePickerDialog(
    selectedCode: String,
    lang: Lang,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .widthIn(max = 360.dp),
            shape = DialogShape,
            color = colors.dialogSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
                Text(
                    text = lang.t("Language", "Язык"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface
                )
                Column {
                    Module11.language.options.forEach { option ->
                        val isSelected = option.value == selectedCode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(AppShapes.small)
                                .clickable(role = Role.RadioButton) { onPick(option.value) }
                                .padding(horizontal = AppSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = MaterialTheme.colorScheme.primary,
                                    unselectedColor = colors.textTertiary
                                )
                            )
                            Text(
                                text = option.label.resolve(lang),
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isSelected) colors.onSurface else colors.textSecondary
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(lang.t("Cancel", "Отмена"), color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    is24Hour: Boolean,
    lang: Lang,
    onSave: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    val pickerState = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
        is24Hour = is24Hour
    )
    var useInput by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 380.dp),
            shape = DialogShape,
            color = colors.dialogSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
            ) {
                Text(
                    text = lang.t("Reminder time", "Время напоминания"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
                if (useInput) {
                    TimeInput(state = pickerState)
                } else {
                    TimePicker(state = pickerState)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { useInput = !useInput }) {
                        Text(
                            text = if (useInput) {
                                lang.t("Dial", "Циферблат")
                            } else {
                                lang.t("Input", "Ввод")
                            },
                            color = colors.textSecondary
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) {
                        Text(lang.t("Cancel", "Отмена"), color = colors.textSecondary)
                    }
                    TextButton(onClick = { onSave(pickerState.hour, pickerState.minute) }) {
                        Text(
                            text = lang.t("Save", "Сохранить"),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
