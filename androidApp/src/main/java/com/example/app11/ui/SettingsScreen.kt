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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.app11.GameRules
import com.example.app11.data.Glyph
import com.example.app11.i18n.Lang
import com.example.app11.i18n.LocalLang
import com.example.app11.shared.module.Module11
import com.example.app11.shared.module.Module7
import com.example.app11.ui.theme.AppColors
import com.example.app11.ui.theme.AppShapes
import com.example.app11.ui.theme.AppSpacing
import com.example.app11.ui.theme.DialogShape
import com.example.app11.ui.theme.GroupShape
import com.example.app11.ui.theme.appColorsFor
import com.example.app11.ui.theme.blend
import com.example.app11.viewmodel.GameUiState
import com.example.app11.viewmodel.GameViewModel
import com.example.app11.viewmodel.ObsidianImportViewModel
import com.example.app11.viewmodel.ObsidianUiState

private fun themeColor(id: String): Color = appColorsFor(id).primary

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
 * Экран настроек в спокойной групповой компоновке:
 * Общие, Персонализация, Модули, Данные и память, О приложении.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(state: GameUiState, vm: GameViewModel, obsidianVm: ObsidianImportViewModel) {
    val lang = LocalLang.current
    val ctx = LocalContext.current
    val moduleState by vm.moduleState.collectAsState()
    val p = state.progress
    val obsidian by obsidianVm.state.collectAsState()

    var confirmDemo by remember { mutableStateOf(false) }
    var confirmDisableModule11 by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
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

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) obsidianVm.onFolderPicked(uri)
    }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionTick++
        if (granted) {
            reminderWarning = vm.setModuleValue(Module11.number, Module11.dailyReminder, true).warningText(lang)
        } else {
            reminderWarning = lang.t(
                "Notification permission is required to enable reminders.",
                "Чтобы включить напоминание, нужно разрешение на уведомления."
            )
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
            needRuntime -> notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            else -> {
                reminderWarning = vm.setModuleValue(Module11.number, Module11.dailyReminder, true).warningText(lang)
            }
        }
    }

    if (confirmDemo) {
        ConfirmDialog(
            lang.t("Add demo data?", "Добавить демо-данные?"),
            lang.t(
                "Adds demo tasks, calendar history and progress. Works only on a fresh profile.",
                "Добавляет демо-задачи, историю календаря и прогресс. Работает только на чистом профиле."
            ),
            onYes = { confirmDemo = false; vm.fillDemoData() },
            onNo = { confirmDemo = false }
        )
    }

    if (confirmDisableModule11) {
        ConsoleDialog(
            title = lang.t("Disable daily tracker?", "Выключить ежедневник?"),
            onDismiss = { confirmDisableModule11 = false },
            containerColor = AppColors.DialogSurface,
            padding = AppSpacing.xl,
            footer = {
                TextButton(onClick = { confirmDisableModule11 = false }) {
                    Text(lang.t("Cancel", "Отмена"), color = AppColors.TextSecondary)
                }
                Spacer(Modifier.width(AppSpacing.sm))
                TextButton(onClick = {
                    confirmDisableModule11 = false
                    moduleWarning = vm.setModuleEnabled(Module11.number, false).warningText(lang)
                }) {
                    Text(lang.t("Disable", "Выключить"), color = ErrorRed)
                }
            }
        ) {
            Text(
                text = lang.t(
                    "Its tabs will be hidden until you enable it again. Your data and settings stay safe.",
                    "Вкладки модуля скроются, пока вы не включите его снова. Данные и настройки сохранятся."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextSecondary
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

    if (showTimePicker) {
        ReminderTimePickerDialog(
            initialHour = reminderHour,
            initialMinute = reminderMinute,
            is24Hour = is24Hour,
            lang = lang,
            onSave = { h, m ->
                val hw = vm.setModuleValue(Module11.number, Module11.reminderHour, h).warningText(lang)
                val mw = vm.setModuleValue(Module11.number, Module11.reminderMinute, m).warningText(lang)
                reminderWarning = hw ?: mw
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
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
                color = AppColors.TextPrimary
            )
        }

        // ---------- General ----------
        item {
            SettingsGroup(title = lang.t("General", "Общие")) {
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
                val showPermissionNotice = !notifAllowed && (reminderEnabled || reminderWarning != null)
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

        // ---------- Personalization ----------
        item {
            SettingsGroup(title = lang.t("Personalization", "Персонализация")) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(AppSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = lang.t("Theme", "Тема оформления"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = lang.t(
                                "${p.perfectDays} perfect ${if (p.perfectDays == 1) "day" else "days"}",
                                "${p.perfectDays} ${if (p.perfectDays == 1) "идеальный день" else "идеальных дней"}"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.TextSecondary
                        )
                    }
                    state.themes.chunked(3).forEach { rowThemes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                        ) {
                            rowThemes.forEach { theme ->
                                val isSelected = theme.id == p.activeTheme
                                val swatch = themeColor(theme.id)
                                Surface(
                                    onClick = { vm.setTheme(theme.id) },
                                    shape = AppShapes.small,
                                    color = if (isSelected) {
                                        blend(MaterialTheme.colorScheme.surface, swatch, 0.16f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    border = if (isSelected) {
                                        BorderStroke(1.dp, swatch.copy(alpha = 0.55f))
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = AppSpacing.sm, vertical = AppSpacing.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        if (theme.unlocked) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .background(swatch, CircleShape)
                                            )
                                        } else {
                                            GlyphIcon(
                                                Glyph.LOCK,
                                                sizeDp = 12.dp,
                                                tint = AppColors.TextTertiary
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = prettyThemeId(theme.id),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (theme.unlocked) AppColors.TextPrimary else AppColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowThemes.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                    val lockedThemes = state.themes.filter { !it.unlocked }
                    if (lockedThemes.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            lockedThemes.forEach { t ->
                                val days = t.needDays
                                Text(
                                    text = lang.t(
                                        "${prettyThemeId(t.id)} unlocks after $days perfect ${if (days == 1) "day" else "days"}.",
                                        "${prettyThemeId(t.id)} откроется после $days ${if (days == 1) "идеального дня" else "идеальных дней"}."
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AppColors.TextTertiary
                                )
                            }
                        }
                    }
                    Text(
                        text = lang.t(
                            "Perfect day: all tasks done, at least ${GameRules.PERFECT_DAY_MIN_TASKS} tasks.",
                            "Идеальный день: все задачи выполнены, минимум ${GameRules.PERFECT_DAY_MIN_TASKS} задач."
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = AppColors.TextTertiary
                    )
                }
            }
        }

        // ---------- Modules ----------
        item {
            SettingsGroup(title = lang.t("Modules", "Модули")) {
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
                        color = AppColors.TextTertiary
                    )
                }
                AnimatedVisibility(visible = moduleWarning != null) {
                    Column {
                        SettingsDivider()
                        Text(
                            text = moduleWarning.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRed,
                            modifier = Modifier.padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md)
                        )
                    }
                }
            }
        }

        // ---------- Data & storage ----------
        item {
            SettingsGroup(title = lang.t("Data & storage", "Данные и память")) {
                SettingsActionRow(
                    title = lang.t("Optimize storage", "Оптимизировать память"),
                    description = lang.t(
                        "Vacuum the database and clear cache",
                        "Сжать базу данных и очистить кэш"
                    ),
                    onClick = { vm.optimizeStorage() }
                )
                SettingsDivider()
                SettingsActionRow(
                    title = lang.t("Demo data", "Демо-данные"),
                    description = lang.t(
                        "Works only on a fresh profile",
                        "Работает только на чистом профиле"
                    ),
                    onClick = { confirmDemo = true }
                )
                SettingsDivider()
                ObsidianImportSection(
                    state = obsidian,
                    vm = obsidianVm,
                    lang = lang,
                    onPickFolder = { folderPicker.launch(null) }
                )
            }
        }

        // ---------- About ----------
        item {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.gap20)) {
                SettingsGroup(title = lang.t("About", "О приложении")) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        Text(
                            text = lang.t(
                                "11 — offline daily-task tracker with a game layer.",
                                "11 — офлайн-трекер ежедневных задач с игровым слоем."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.TextPrimary
                        )
                        Text(
                            text = lang.t(
                                "Data is stored in an encrypted SQLCipher database on this device.",
                                "Данные хранятся в зашифрованной базе SQLCipher на этом устройстве."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.TextSecondary
                        )
                        Text(
                            text = lang.t(
                                "No account, no network, no cloud.",
                                "Без аккаунта, без сети, без облака."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.TextSecondary
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = AppSpacing.sm),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Canvas(Modifier.size(18.dp)) {
                        drawSettingsBrandStar(AppColors.TextTertiary)
                    }
                    Spacer(Modifier.width(AppSpacing.sm))
                    Text(
                        text = lang.t("Offline by design.", "Офлайн по умолчанию."),
                        style = MaterialTheme.typography.labelMedium,
                        color = AppColors.TextTertiary
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            ),
            color = AppColors.TextSecondary,
            modifier = Modifier.padding(horizontal = AppSpacing.xs)
        )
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

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = AppSpacing.lg),
        color = AppColors.TextPrimary.copy(alpha = 0.06f)
    )
}

@Composable
private fun SettingsValueRow(
    title: String,
    value: String,
    onClick: () -> Unit
) {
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
            color = AppColors.TextPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(AppSpacing.md))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Normal),
            color = AppColors.TextSecondary,
            maxLines = 1
        )
        Spacer(Modifier.width(AppSpacing.sm))
        GlyphIcon(
            Glyph.FORWARD,
            sizeDp = 18.dp,
            tint = AppColors.TextTertiary
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    description: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (description != null) 68.dp else 56.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) AppColors.TextPrimary else AppColors.DisabledContent
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextSecondary
                )
            }
        }
        Spacer(Modifier.width(AppSpacing.sm))
        GlyphIcon(
            Glyph.FORWARD,
            sizeDp = 18.dp,
            tint = if (enabled) AppColors.TextTertiary else AppColors.DisabledContent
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
                color = AppColors.TextPrimary
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextSecondary
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedThumbColor = AppColors.OnPrimary,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                uncheckedThumbColor = AppColors.TextSecondary,
                uncheckedBorderColor = AppColors.TextTertiary.copy(alpha = 0.35f)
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
            color = ErrorRed,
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
private fun ObsidianImportSection(
    state: ObsidianUiState,
    vm: ObsidianImportViewModel,
    lang: Lang,
    onPickFolder: () -> Unit
) {
    SettingsActionRow(
        title = lang.t("Obsidian folder", "Папка Obsidian"),
        description = state.folderLabel ?: lang.t(
            "Import markdown notes from your vault",
            "Импорт заметок (.md) из папки хранилища"
        ),
        enabled = !state.importing,
        onClick = onPickFolder
    )
    if (state.folderLabel != null) {
        SettingsDivider()
        SettingsActionRow(
            title = lang.t("Import notes", "Импорт заметок"),
            enabled = !state.importing,
            onClick = { vm.importSaved() }
        )
    }
    AnimatedVisibility(
        visible = state.importing || state.error != null || state.importedCount != null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
        ) {
            when {
                state.importing -> Text(
                    text = lang.t("Importing notes...", "Импорт заметок..."),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextSecondary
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
                        color = AppColors.TextPrimary
                    )
                    state.titles.forEach { title ->
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            color = AppColors.TextSecondary
                        )
                    }
                }
            }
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
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .widthIn(max = 360.dp),
            shape = DialogShape,
            color = AppColors.DialogSurface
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
                    color = AppColors.TextPrimary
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
                                    unselectedColor = AppColors.TextTertiary
                                )
                            )
                            Text(
                                text = option.label.resolve(lang),
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isSelected) AppColors.TextPrimary else AppColors.TextSecondary
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(lang.t("Cancel", "Отмена"), color = AppColors.TextSecondary)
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
            color = AppColors.DialogSurface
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
                    color = AppColors.TextPrimary,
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
                            color = AppColors.TextSecondary
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) {
                        Text(lang.t("Cancel", "Отмена"), color = AppColors.TextSecondary)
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

private fun DrawScope.drawSettingsBrandStar(fill: Color) {
    val s = size.minDimension / 62f
    val cx = size.width / 2f
    val cy = size.height / 2f
    fun x(v: Float) = cx + (v - 54f) * s
    fun y(v: Float) = cy + (v - 54f) * s

    val petals = Path().apply {
        moveTo(x(54f), y(23f))
        cubicTo(x(58f), y(30f), x(63f), y(42f), x(54f), y(48f))
        cubicTo(x(45f), y(42f), x(50f), y(30f), x(54f), y(23f))
        close()
        moveTo(x(54f), y(85f))
        cubicTo(x(58f), y(78f), x(63f), y(66f), x(54f), y(60f))
        cubicTo(x(45f), y(66f), x(50f), y(78f), x(54f), y(85f))
        close()
        moveTo(x(80f), y(54f))
        cubicTo(x(75f), y(51f), x(66f), y(49f), x(60f), y(54f))
        cubicTo(x(66f), y(59f), x(75f), y(57f), x(80f), y(54f))
        close()
        moveTo(x(28f), y(54f))
        cubicTo(x(33f), y(51f), x(42f), y(49f), x(48f), y(54f))
        cubicTo(x(42f), y(59f), x(33f), y(57f), x(28f), y(54f))
        close()
    }
    drawPath(petals, fill)
}
