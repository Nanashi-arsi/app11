package com.example.app11.shared.module

import com.example.app11.shared.domain.model.Lang

/** Почему значение настройки не подходит описанию [SettingDescriptor]. */
enum class SettingViolation {
    /** NumberSetting: значение вне диапазона. */
    OUT_OF_RANGE,
    /** ChoiceSetting: такого варианта нет среди options. */
    NOT_ALLOWED_OPTION,
    /** TextSetting: строка длиннее maxLength. */
    TOO_LONG
}

/** Вариант выбора для [ChoiceSetting]. [value] хранится в настройках, [label] показывается в UI. */
data class SettingOption(val value: String, val label: LocalizedText) {
    init {
        require(value.isNotBlank()) { "Option value must not be blank" }
    }
}

/**
 * Описание одной настройки модуля (schema-driven settings).
 *
 * Дескриптор — единственный источник правды о настройке: ключ, заголовок, тип значения,
 * значение по умолчанию и ограничения. По списку дескрипторов строится UI, а
 * [ModuleRegistry] проверяет и сериализует значения только через них.
 *
 * Наследники: [ToggleSetting] (Boolean), [NumberSetting] (Int в диапазоне),
 * [ChoiceSetting] (String из списка вариантов), [TextSetting] (String с лимитом длины).
 */
sealed class SettingDescriptor<T : Any>(
    val key: String,
    val title: LocalizedText,
    val description: LocalizedText? = null
) {
    init {
        require(KEY_REGEX.matches(key)) { "Invalid setting key: '$key'" }
    }

    /** Значение по умолчанию; всегда валидно для этого дескриптора. */
    abstract val defaultValue: T

    /** Проверка значения: null — значение допустимо. */
    abstract fun validate(value: T): SettingViolation?

    /** Строка для хранилища или null, если значение не прошло [validate]. */
    fun encode(value: T): String? = if (validate(value) == null) encodeRaw(value) else null

    /** Разбор строки из хранилища; null — строка не подходит (тогда берётся [defaultValue]). */
    abstract fun decode(raw: String): T?

    protected abstract fun encodeRaw(value: T): String

    companion object {
        private val KEY_REGEX = Regex("[a-z][a-z0-9_]*")
    }
}

/** Переключатель: Boolean, в хранилище — "true"/"false". */
class ToggleSetting(
    key: String,
    title: LocalizedText,
    description: LocalizedText? = null,
    override val defaultValue: Boolean = false
) : SettingDescriptor<Boolean>(key, title, description) {
    override fun validate(value: Boolean): SettingViolation? = null
    override fun encodeRaw(value: Boolean): String = value.toString()
    override fun decode(raw: String): Boolean? = raw.toBooleanStrictOrNull()
}

/** Целое число в диапазоне [range], в хранилище — десятичная строка. */
class NumberSetting(
    key: String,
    title: LocalizedText,
    description: LocalizedText? = null,
    val range: IntRange,
    override val defaultValue: Int
) : SettingDescriptor<Int>(key, title, description) {
    init {
        require(range.first <= range.last) { "Range of '$key' must not be empty" }
        require(defaultValue in range) { "Default $defaultValue of '$key' is out of range $range" }
    }

    override fun validate(value: Int): SettingViolation? =
        if (value in range) null else SettingViolation.OUT_OF_RANGE

    override fun encodeRaw(value: Int): String = value.toString()
    override fun decode(raw: String): Int? = raw.toIntOrNull()?.takeIf { it in range }
}

/** Выбор одного варианта из [options]; хранится значение варианта ([SettingOption.value]). */
class ChoiceSetting(
    key: String,
    title: LocalizedText,
    description: LocalizedText? = null,
    val options: List<SettingOption>,
    override val defaultValue: String
) : SettingDescriptor<String>(key, title, description) {
    private val optionValues: List<String> = options.map { it.value }

    init {
        require(options.isNotEmpty()) { "Choice '$key' must have at least one option" }
        require(optionValues.distinct().size == optionValues.size) {
            "Choice '$key' has duplicate option values: $optionValues"
        }
        require(defaultValue in optionValues) {
            "Default '$defaultValue' of '$key' is not among options $optionValues"
        }
    }

    /** Подпись варианта для языка [lang] или null, если варианта нет. */
    fun labelOf(value: String, lang: Lang): String? =
        options.firstOrNull { it.value == value }?.label?.resolve(lang)

    override fun validate(value: String): SettingViolation? =
        if (value in optionValues) null else SettingViolation.NOT_ALLOWED_OPTION

    override fun encodeRaw(value: String): String = value
    override fun decode(raw: String): String? = raw.takeIf { it in optionValues }
}

/** Текстовая настройка длиной не больше [maxLength] символов. */
class TextSetting(
    key: String,
    title: LocalizedText,
    description: LocalizedText? = null,
    val maxLength: Int = DEFAULT_MAX_LENGTH,
    override val defaultValue: String = ""
) : SettingDescriptor<String>(key, title, description) {
    init {
        require(maxLength > 0) { "maxLength of '$key' must be positive" }
        require(defaultValue.length <= maxLength) { "Default of '$key' is longer than $maxLength" }
    }

    override fun validate(value: String): SettingViolation? =
        if (value.length <= maxLength) null else SettingViolation.TOO_LONG

    override fun encodeRaw(value: String): String = value
    override fun decode(raw: String): String? = raw.takeIf { it.length <= maxLength }

    companion object {
        const val DEFAULT_MAX_LENGTH: Int = 200
    }
}
