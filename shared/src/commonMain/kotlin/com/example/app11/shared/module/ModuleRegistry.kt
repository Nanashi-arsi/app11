package com.example.app11.shared.module

/** Результат изменения состояния модуля или значения его настройки. */
sealed interface ModuleUpdateResult {
    data object Ok : ModuleUpdateResult
    data object UnknownModule : ModuleUpdateResult

    /** Модуль — заглушка ([ModuleStatus.PLANNED]): включать нечего. */
    data object NotImplemented : ModuleUpdateResult

    /** Настройки нет в схеме модуля или передан дескриптор не из схемы. */
    data object UnknownSetting : ModuleUpdateResult

    /** Значение не прошло проверку дескриптора; в хранилище ничего не записано. */
    data class InvalidValue(val violation: SettingViolation) : ModuleUpdateResult
}

/**
 * Реестр номер-модулей: каталог + состояние (вкл/выкл и значения настроек).
 *
 * Правила:
 *  - по умолчанию модуль включён, если [NumberModule.defaultEnabled]; заглушки
 *    не включаются никогда ([setEnabled] → [ModuleUpdateResult.NotImplemented]),
 *    даже если в хранилище осталось сохранённое true;
 *  - настройки читаются и пишутся только через дескрипторы из схемы модуля
 *    (ключ + тип + ограничения); битая строка в хранилище даёт defaultValue;
 *  - состояние переживает перезапуск, если [ModuleStateStore] персистентный.
 */
class ModuleRegistry(
    val catalog: ModuleCatalog,
    private val store: ModuleStateStore
) {
    val modules: List<NumberModule> get() = catalog.modules

    fun find(number: Int): NumberModule? = catalog.find(number)

    /** Включён ли модуль. Заглушки выключены всегда. */
    fun isEnabled(number: Int): Boolean {
        val module = catalog.find(number) ?: return false
        if (!module.isAvailable) return false
        return store.getEnabled(number) ?: module.defaultEnabled
    }

    /** Только включённые реализованные модули в порядке номеров. */
    fun enabledModules(): List<NumberModule> = modules.filter { isEnabled(it.number) }

    /** Включить/выключить модуль. Заглушку включить нельзя. */
    fun setEnabled(number: Int, enabled: Boolean): ModuleUpdateResult {
        val module = catalog.find(number) ?: return ModuleUpdateResult.UnknownModule
        if (!module.isAvailable) return ModuleUpdateResult.NotImplemented
        store.setEnabled(number, enabled)
        return ModuleUpdateResult.Ok
    }

    /** Схема настроек модуля; для неизвестного номера — пустой список. */
    fun schema(number: Int): List<SettingDescriptor<*>> = catalog.find(number)?.settings ?: emptyList()

    /**
     * Текущее значение настройки: из хранилища или defaultValue (в том числе если
     * сохранённая строка не проходит decode). [descriptor] должен быть из схемы модуля.
     */
    fun <T : Any> value(number: Int, descriptor: SettingDescriptor<T>): T {
        val module = catalog[number]
        require(module.setting(descriptor.key) === descriptor) {
            "Setting '${descriptor.key}' does not belong to the schema of module $number"
        }
        val raw = store.get(number, descriptor.key) ?: return descriptor.defaultValue
        return descriptor.decode(raw) ?: descriptor.defaultValue
    }

    /** Проверить и записать значение настройки. При ошибке хранилище не меняется. */
    fun <T : Any> setValue(
        number: Int,
        descriptor: SettingDescriptor<T>,
        value: T
    ): ModuleUpdateResult {
        val module = catalog.find(number) ?: return ModuleUpdateResult.UnknownModule
        if (module.setting(descriptor.key) !== descriptor) return ModuleUpdateResult.UnknownSetting
        descriptor.validate(value)?.let { return ModuleUpdateResult.InvalidValue(it) }
        val raw = descriptor.encode(value)
            ?: error("Setting '${descriptor.key}' failed to encode a valid value")
        store.set(number, descriptor.key, raw)
        return ModuleUpdateResult.Ok
    }

    /** Сбросить настройку к значению по умолчанию. */
    fun resetValue(number: Int, descriptor: SettingDescriptor<*>): ModuleUpdateResult {
        val module = catalog.find(number) ?: return ModuleUpdateResult.UnknownModule
        if (module.setting(descriptor.key) !== descriptor) return ModuleUpdateResult.UnknownSetting
        store.remove(number, descriptor.key)
        return ModuleUpdateResult.Ok
    }
}
