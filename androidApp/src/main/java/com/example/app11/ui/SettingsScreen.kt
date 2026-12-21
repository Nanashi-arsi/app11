package com.example.app11.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.app11.GameRules
import com.example.app11.i18n.Lang
import com.example.app11.i18n.LocalLang
import com.example.app11.i18n.avatarStarColorLabel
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

/** Подпись темы: "MATRIX" -> "Matrix" (ключи в БД и реестре не меняем). */
private fun prettyThemeId(id: String): String =
    id.lowercase().replaceFirstChar { c -> c.uppercaseChar() }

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
                "Notification permission denied — the reminder was not turned on.",
                "Нет разрешения на уведомления — напоминание не включено."
            )
        }
    }

    if (confirmDemo) {
        ConfirmDialog(
            lang.t("Add demo data?", "Добавить демо-данные?"),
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
            Text("${lang.t("Settings", "Настройки")}",
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
                            "Notifications are disabled in system settings. Turn them on to use reminders.",
                            "Уведомления выключены в системе. Включите их, чтобы пользоваться напоминанием."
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
                Text("${lang.t("Appearance", "Оформление")}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${lang.t("Perfect days", "Идеальных дней")}: ${p.perfectDays}", style = MaterialTheme.typography.bodySmall)
                val active = state.themes.firstOrNull { it.id == p.activeTheme } ?: state.themes.first()
                ChoiceGrid(
                    options = state.themes, selected = active, columns = 3,
                    label = { prettyThemeId(it.id) },
                    color = { themeColor(it.id) },
                    glyph = { if (it.unlocked) null else com.example.app11.data.Glyph.LOCK },
                    onPick = { vm.setTheme(it.id) }          // если закрыта, ViewModel покажет [LOCKED]
                )
                state.themes.filter { !it.unlocked }.forEach {
                    val days = it.needDays
                    Text(
                        lang.t(
                            "${prettyThemeId(it.id)} unlocks after $days perfect ${if (days == 1) "day" else "days"}",
                            "${prettyThemeId(it.id)} откроется после $days ${if (days == 1) "идеального дня" else "идеальных дней"}"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    lang.t(
                        "Perfect day: all tasks done, at least ${GameRules.PERFECT_DAY_MIN_TASKS} tasks",
                        "Идеальный день: все задачи выполнены, минимум ${GameRules.PERFECT_DAY_MIN_TASKS} задач"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ---------- Цвет звезды аватара ----------
        item {
            Panel {
                Text("${lang.t("Star color", "Цвет звезды")}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    lang.t("Accent of the star on the avatar background", "Акцент звезды на фоне аватара"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                StarColorSection(current = p.avatarStarColor, onPick = { vm.setStarColor(it) })
            }
        }

        // ---------- Данные ----------
        item {
            Panel {
                Text("${lang.t("Data", "Данные")}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    lang.t(
                        "Vacuum, compress the database and clean the cache",
                        "Сжать базу данных, заархивировать её и очистить кэш"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AppOutlinedButton(
                    onClick = { vm.optimizeStorage() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(lang.t("Optimize storage", "Оптимизировать память")) }
                AppOutlinedButton(
                    onClick = { confirmDemo = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(lang.t("Demo data", "Демо-данные")) }
                Text(
                    lang.t("Demo data can only be added to a clean profile.", "Демо-данные можно добавить только на чистом профиле."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ---------- Obsidian ----------
        item {
            Panel {
                Text("${lang.t("Obsidian", "Obsidian")}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    lang.t(
                        "Import notes (.md) from your vault folder via the system folder picker",
                        "Импорт заметок (.md) из папки хранилища через системный выбор папки"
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
                Text("${lang.t("About", "О приложении")}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
            "${lang.t("Folder", "Папка")}: $label",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    AppOutlinedButton(
        onClick = onPickFolder,
        enabled = !state.importing,
        modifier = Modifier.fillMaxWidth()
    ) { Text(lang.t("Choose Obsidian folder", "Выбрать папку Obsidian")) }

    if (label != null) {
        AppOutlinedButton(
            onClick = { vm.importSaved() },
            enabled = !state.importing,
            modifier = Modifier.fillMaxWidth()
        ) { Text(lang.t("Import notes", "Импорт заметок")) }
    }

    AnimatedVisibility(
        visible = state.importing || state.error != null || state.importedCount != null
    ) {
        when {
            state.importing -> Text(
                lang.t("Importing notes...", "Импорт заметок..."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            state.error != null -> Text(
                state.error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            state.importedCount != null -> {
                Text(
                    lang.t(
                        "Imported notes: ${state.importedCount}",
                        "Импортировано заметок: ${state.importedCount}"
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
}

/**
 * Выбор цвета звезды аватара: образцы цвета и живое превью в выбранном цвете.
 * Не зависит от выбора темы интерфейса — это акцент внешности, а не оформления.
 */
@Composable
fun StarColorSection(current: String, onPick: (String) -> Unit) {
    val lang = LocalLang.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            GameRules.STAR_COLORS.forEach { id ->
                val sel = id == current
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(GameRules.starColorHex(id)))
                        .border(
                            if (sel) 3.dp else 1.dp,
                            if (sel) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline,
                            CircleShape
                        )
                        .clickable { onPick(id) }
                        .semantics { contentDescription = avatarStarColorLabel(id, lang) }
                )
            }
        }
        // Живое превью звезды в сохранённом цвете
        Canvas(
            Modifier
                .size(40.dp)
                .semantics { contentDescription = lang.t("Star preview", "Превью звезды") }
        ) {
            drawPath(
                avatarStarPath(size.width / 2f, size.height / 2f, size.minDimension * 0.42f),
                Color(GameRules.starColorHex(current))
            )
        }
    }
}
