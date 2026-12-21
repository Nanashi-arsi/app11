package com.example.app11.shared.module

/**
 * Каталог всех номер-модулей семейства «11»: реализованные и заглушки.
 *
 * Неизменяемый список описаний; изменяемое состояние (вкл/выкл, значения настроек)
 * живёт в [ModuleRegistry] поверх [ModuleStateStore].
 */
class ModuleCatalog(modules: List<NumberModule>) {

    /** Модули в порядке возрастания номера. */
    val modules: List<NumberModule> = modules.sortedBy { it.number }

    init {
        require(this.modules.isNotEmpty()) { "Module catalog must not be empty" }
        require(this.modules.map { it.number }.distinct().size == this.modules.size) {
            "Duplicate module numbers in catalog: ${this.modules.map { it.number }}"
        }
        this.modules.forEach { module ->
            val keys = module.settings.map { it.key }
            require(keys.distinct().size == keys.size) {
                "Module ${module.number} has duplicate setting keys: $keys"
            }
            require(module.settings.all { it.validateDefault() }) {
                "Module ${module.number} has a setting with an invalid default value"
            }
        }
    }

    fun find(number: Int): NumberModule? = modules.firstOrNull { it.number == number }

    /** Модуль по номеру; неизвестный номер — ошибка вызывающего кода. */
    operator fun get(number: Int): NumberModule =
        find(number) ?: throw IllegalArgumentException("Unknown number module: $number")

    fun contains(number: Int): Boolean = find(number) != null

    companion object {
        /** Каталог по умолчанию: модули 7 и 11 реализованы, остальные номера — заглушки. */
        fun default(): ModuleCatalog = ModuleCatalog(
            buildList {
                add(Module7)
                add(Module11)
                NumberModule.ALL_NUMBERS
                    .filter { it != Module7.number && it != Module11.number }
                    .forEach { add(PlannedNumberModule(it)) }
            }
        )
    }
}

/** Значение по умолчанию всегда валидно для своего дескриптора и переживает encode/decode. */
private fun SettingDescriptor<*>.validateDefault(): Boolean = when (this) {
    is ToggleSetting -> validate(defaultValue) == null && encode(defaultValue)?.let { decode(it) == defaultValue } == true
    is NumberSetting -> validate(defaultValue) == null && encode(defaultValue)?.let { decode(it) == defaultValue } == true
    is ChoiceSetting -> validate(defaultValue) == null && encode(defaultValue)?.let { decode(it) == defaultValue } == true
    is TextSetting -> validate(defaultValue) == null && encode(defaultValue)?.let { decode(it) == defaultValue } == true
}
