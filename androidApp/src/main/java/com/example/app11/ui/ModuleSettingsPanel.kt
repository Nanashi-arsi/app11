package com.example.app11.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.app11.i18n.LocalLang
import com.example.app11.shared.domain.model.Lang
import com.example.app11.shared.module.ChoiceSetting
import com.example.app11.shared.module.ModuleUpdateResult
import com.example.app11.shared.module.NumberModule
import com.example.app11.shared.module.NumberSetting
import com.example.app11.shared.module.SettingDescriptor
import com.example.app11.shared.module.TextSetting
import com.example.app11.shared.module.ToggleSetting
import com.example.app11.viewmodel.GameViewModel
import com.example.app11.ui.theme.AppShapes
import com.example.app11.ui.theme.AppSpacing
import com.example.app11.ui.theme.GroupShape

/** Текст предупреждения для результата изменения настройки или модуля; null — успех. */
fun ModuleUpdateResult.warningText(lang: Lang): String? = when (this) {
    ModuleUpdateResult.Ok -> null
    ModuleUpdateResult.UnknownModule -> lang.t("Unknown module", "Модуль не найден")
    ModuleUpdateResult.NotImplemented ->
        lang.t("Module is not implemented yet", "Модуль ещё не реализован")
    ModuleUpdateResult.UnknownSetting ->
        lang.t("Setting is not in the module schema", "Настройки нет в схеме модуля")
    is ModuleUpdateResult.InvalidValue ->
        lang.t("Value is out of range — not saved", "Значение вне диапазона — не сохранено")
}

/**
 * Schema-driven блок настроек номер-модуля.
 *
 * Поля не перечислены вручную: обходим [NumberModule.settings] и для каждого
 * [com.example.app11.shared.module.SettingDescriptor] рисуем контрол по его типу
 * (ToggleSetting / NumberSetting / ChoiceSetting / TextSetting). Заголовки, описания,
 * диапазоны, варианты и лимиты берутся из дескриптора; значения — из ModuleRegistry.
 *
 * @param revision ревизия состояния модулей из GameViewModel.ModuleUiState: меняется после
 * каждого setValue/setEnabled и заставляет перечитать значения из реестра.
 * @param onToggle отдельный колбэк для переключателей: UI настроек может сначала
 * запросить системное разрешение на уведомления, а потом уже писать значение в реестр.
 */
@Composable
fun ModuleSettingsPanel(
    vm: GameViewModel,
    module: NumberModule,
    enabled: Boolean,
    revision: Long,
    warning: String?,
    onEnabledChange: (Boolean) -> Unit,
    onToggle: (ToggleSetting, Boolean) -> Unit
) {
    val lang = LocalLang.current
    // Результат записи, сделанной самой панелью (кнопки ±, вариант, текст).
    var writeWarning by remember { mutableStateOf<String?>(null) }

    fun <T : Any> writeValue(descriptor: SettingDescriptor<T>, value: T) {
        writeWarning = vm.setModuleValue(module.number, descriptor, value).warningText(lang)
    }

    Panel(shape = GroupShape) {
        Text(
            "${lang.t("Modules", "Модули")}",
            style = MaterialTheme.typography.titleMedium
        )
        Row(
            modifier = Modifier.fillMaxWidth().clickable { onEnabledChange(!enabled) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    module.title.resolve(lang),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    module.description.resolve(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onEnabledChange,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surface,
                    uncheckedThumbColor = MaterialTheme.colorScheme.secondary
                )
            )
        }
        Text(
            if (enabled) {
                lang.t(
                    "Module is enabled: its tabs are visible",
                    "Модуль включён: его вкладки видны"
                )
            } else {
                lang.t(
                    "Module is disabled: its screens show a placeholder, settings stay available",
                    "Модуль выключен: его экраны заменяются заглушкой, настройки остаются доступны"
                )
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (module.settings.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            module.settings.forEach { descriptor ->
                when (descriptor) {
                    is ToggleSetting -> {
                        val value = remember(revision) { vm.moduleValue(module.number, descriptor) }
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onToggle(descriptor, !value) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    descriptor.title.resolve(lang),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                descriptor.description?.let {
                                    Text(
                                        it.resolve(lang),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = value,
                                onCheckedChange = { onToggle(descriptor, it) },
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    uncheckedTrackColor = MaterialTheme.colorScheme.surface,
                                    uncheckedThumbColor = MaterialTheme.colorScheme.secondary
                                )
                            )
                        }
                    }

                    is NumberSetting -> {
                        val value = remember(revision) { vm.moduleValue(module.number, descriptor) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    descriptor.title.resolve(lang),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                descriptor.description?.let {
                                    Text(
                                        it.resolve(lang),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AppOutlinedButton(
                                    onClick = {
                                        writeValue(descriptor, value - 1)
                                    },
                                    enabled = value > descriptor.range.first,
                                    modifier = Modifier.size(48.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("-", style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    value.toString().padStart(2, '0'),
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.widthIn(min = 32.dp)
                                )
                                AppOutlinedButton(
                                    onClick = {
                                        writeValue(descriptor, value + 1)
                                    },
                                    enabled = value < descriptor.range.last,
                                    modifier = Modifier.size(48.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("+", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }

                    is ChoiceSetting -> {
                        val value = remember(revision) { vm.moduleValue(module.number, descriptor) }
                        val selectedColor = MaterialTheme.colorScheme.primary
                        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                            Text(
                                descriptor.title.resolve(lang),
                                style = MaterialTheme.typography.titleSmall
                            )
                            descriptor.description?.let {
                                Text(
                                    it.resolve(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            ChoiceGrid(
                                options = descriptor.options,
                                selected = descriptor.options.firstOrNull { it.value == value }
                                    ?: descriptor.options.first(),
                                columns = descriptor.options.size.coerceIn(1, 3),
                                label = { it.label.resolve(lang) },
                                color = { selectedColor },
                                onPick = { option ->
                                    writeValue(descriptor, option.value)
                                }
                            )
                        }
                    }

                    is TextSetting -> {
                        val value = remember(revision) { vm.moduleValue(module.number, descriptor) }
                        OutlinedTextField(
                            shape = AppShapes.medium,
                            value = value,
                            onValueChange = { next ->
                                if (descriptor.validate(next) == null) {
                                    writeValue(descriptor, next)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(descriptor.title.resolve(lang)) },
                            supportingText = descriptor.description?.let { d ->
                                {
                                    Text(
                                        d.resolve(lang),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            },
                            singleLine = true
                        )
                    }
                }
            }
        }

        val shownWarning = warning ?: writeWarning
        AnimatedVisibility(visible = shownWarning != null) {
            Text(
                shownWarning.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = ErrorRed
            )
        }
    }
}
