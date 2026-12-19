package com.example.app11.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.app11.GameRules
import com.example.app11.i18n.Lang
import com.example.app11.i18n.LocalLang
import com.example.app11.shared.module.Module11
import com.example.app11.viewmodel.ObsidianUiState
import com.example.app11.viewmodel.GameUiState
import com.example.app11.viewmodel.GameViewModel
import com.example.app11.viewmodel.ObsidianImportViewModel

/** Цвет-образец темы для кнопки выбора (это оформление, не математика). */
private fun themeColor(id: String): Color = when (id) {
    GameRules.THEME_MATRIX -> Color(0xFF00FF00)
    GameRules.THEME_AMBER -> Color(0xFFFFB000)
    GameRules.THEME_OCEAN -> Color(0xFF00E5FF)
    GameRules.THEME_SUNSET -> Color(0xFFFF7043)
    GameRules.THEME_MONO -> Color(0xFFE0E0E0)
    GameRules.THEME_FOREST -> Color(0xFF4CAF50)
    else -> Color.White
}

/**
 * Третья вкладка: настройки. Здесь только то, что не меняет игровой прогресс:
 * настройки модуля 11 (schema-driven), оформление, данные и информация о приложении.
 */
@Composable
fun SettingsScreen(state: GameUiState, vm: GameViewModel, obsidianVm: ObsidianImportViewModel) {
    val lang = LocalLang.current
    val ctx = LocalContext.current
    var confirmDemo by remember { mutableStateOf(false) }
    var moduleWarning by remember { mutableStateOf<String?>(null) }
    val moduleState by vm.moduleState.collectAsState()
    val p = state.progress
    val obsidian by obsidianVm.state.collectAsState()
    // SAF-пикер папки Obsidian: возвращает tree-URI через OpenDocumentTree;
    // само разрешение и импорт заметок делает ObsidianImportViewModel.
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) obsidianVm.onFolderPicked(uri)
    }

    // Переключатель «Ежедневное напоминание»: на Android 13+ сначала спрашиваем
    // разрешение на уведомления и только потом пишем значение в реестр.
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            moduleWarning = vm.setModuleValue(Module11.number, Module11.dailyReminder, true).warningText(lang)
        } else {
            moduleWarning = lang.t(
                "[!] notifications are denied — the reminder was not enabled",
                "[!] уведомления запрещены — напоминание не включено"
            )
        }
    }

    if (confirmDemo) {
        ConfirmDialog(
            lang.t("> DEMO_DATA?", "> ДЕМО_ДАННЫЕ?"),
            lang.t(
                "Adds demo tasks, calendar history and progress. Works only on a fresh profile.",
                "Добавляет демо-задачи, историю календаря и прогресс. Работает только на чистом профиле."
            ),
            onYes = { confirmDemo = false; vm.fillDemoData() }, onNo = { confirmDemo = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("# ${lang.t("SETTINGS", "НАСТРОЙКИ")}",
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary)
        }

        // ---------- Модуль 11 (schema-driven) ----------
        item {
            ModuleSettingsPanel(
                vm = vm,
                module = Module11,
                enabled = moduleState.isEnabled(Module11.number),
                revision = moduleState.revision,
                warning = moduleWarning,
                onEnabledChange = { want ->
                    moduleWarning = vm.setModuleEnabled(Module11.number, want).warningText(lang)
                },
                onToggle = { descriptor, want ->
                    val notificationsOff = want && !NotificationManagerCompat.from(ctx).areNotificationsEnabled()
                    val needPermission = want &&
                        Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) !=
                            PackageManager.PERMISSION_GRANTED
                    when {
                        notificationsOff -> moduleWarning = lang.t(
                            "[!] notifications are disabled in system settings — enable them to use the reminder",
                            "[!] уведомления выключены в настройках системы — включи их, чтобы пользоваться напоминанием"
                        )
                        needPermission -> notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else -> moduleWarning = vm.setModuleValue(Module11.number, descriptor, want).warningText(lang)
                    }
                }
            )
        }

        // ---------- Оформление ----------
        item {
            Panel {
                Text("# ${lang.t("APPEARANCE", "ОФОРМЛЕНИЕ")}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${lang.t("PERFECT_DAYS", "ИДЕАЛЬНЫХ_ДНЕЙ")}: ${p.perfectDays}", style = MaterialTheme.typography.bodySmall)
                val active = state.themes.firstOrNull { it.id == p.activeTheme } ?: state.themes.first()
                ChoiceGrid(
                    options = state.themes, selected = active, columns = 3,
                    label = { it.id },
                    color = { themeColor(it.id) },
                    glyph = { if (it.unlocked) null else com.example.app11.data.Glyph.LOCK },
                    onPick = { vm.setTheme(it.id) }          // если закрыта, ViewModel покажет [LOCKED]
                )
                state.themes.filter { !it.unlocked }.forEach {
                    Text(
                        lang.t(
                            "> ${it.id}: need ${it.needDays} perfect day(s)",
                            "> ${it.id}: нужно ${it.needDays} идеальных дн."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    lang.t(
                        "> perfect day = all tasks done, at least ${GameRules.PERFECT_DAY_MIN_TASKS} tasks",
                        "> идеальный день = все задачи выполнены, минимум ${GameRules.PERFECT_DAY_MIN_TASKS} задачи"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ---------- Данные ----------
        item {
            Panel {
                Text("# ${lang.t("DATA", "ДАННЫЕ")}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    lang.t(
                        "> vacuum, compress the database and clean the cache",
                        "> сжать базу данных, заархивировать её и очистить кэш"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { vm.optimizeStorage() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("[ ${lang.t("OPTIMIZE STORAGE", "ОПТИМИЗИРОВАТЬ ПАМЯТЬ")} ]") }
                OutlinedButton(
                    onClick = { confirmDemo = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("[ ${lang.t("DEMO DATA", "ДЕМО-ДАННЫЕ")} ]") }
                Text(
                    lang.t("> demo works only on a clean profile", "> демо работает только на чистом профиле"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ---------- Obsidian ----------
        item {
            Panel {
                Text("# ${lang.t("OBSIDIAN", "OBSIDIAN")}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    lang.t(
                        "> import notes (.md) from your vault folder via the system folder picker",
                        "> импорт заметок (.md) из папки хранилища через системный выбор папки"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ObsidianImportActions(obsidian, obsidianVm, lang) { folderPicker.launch(null) }
            }
        }

        // ---------- О приложении ----------
        item {
            Panel {
                Text("# ${lang.t("ABOUT", "О ПРИЛОЖЕНИИ")}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    lang.t(
                        "11 — offline daily-task tracker with a game layer.",
                        "11 — офлайн-трекер ежедневных задач с игровым слоем."
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    lang.t(
                        "Data is stored in an encrypted SQLCipher database on this device.",
                        "Данные хранятся в зашифрованной базе SQLCipher на этом устройстве."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    lang.t(
                        "No account, no network, no cloud.",
                        "Без аккаунта, без сети, без облака."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Кнопки выбора папки Obsidian и импорта заметок + статус последнего импорта. */
@Composable
private fun ObsidianImportActions(
    state: ObsidianUiState,
    vm: ObsidianImportViewModel,
    lang: Lang,
    onPickFolder: () -> Unit
) {
    val label = state.folderLabel
    if (label != null) {
        Text(
            "> ${lang.t("folder", "папка")}: $label",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    OutlinedButton(
        onClick = onPickFolder,
        enabled = !state.importing,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) { Text("[ ${lang.t("CHOOSE OBSIDIAN FOLDER", "ВЫБРАТЬ ПАПКУ OBSIDIAN")} ]") }

    if (label != null) {
        OutlinedButton(
            onClick = { vm.importSaved() },
            enabled = !state.importing,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("[ ${lang.t("IMPORT NOTES", "ИМПОРТ ЗАМЕТОК")} ]") }
    }

    when {
        state.importing -> Text(
            lang.t("> importing notes...", "> импорт заметок..."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        state.error != null -> Text(
            "[ERROR]: ${state.error}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
        state.importedCount != null -> {
            Text(
                lang.t(
                    "> imported notes: ${state.importedCount}",
                    "> импортировано заметок: ${state.importedCount}"
                ),
                style = MaterialTheme.typography.bodySmall
            )
            state.titles.forEach { title ->
                Text(
                    "  • $title",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
