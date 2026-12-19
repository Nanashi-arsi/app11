package com.example.app11.shared.module

/**
 * Хранилище состояния модульной платформы: включённость модулей и значения настроек.
 *
 * Намеренно не использует игровую базу (SQLDelight): схема БД не меняется, а платформа
 * живёт в платформенном key-value (Android — SharedPreferences, iOS — NSUserDefaults).
 * Значения хранятся строками; тип и ограничения задаёт [SettingDescriptor], поэтому
 * испорченная строка безопасно заменяется значением по умолчанию в [ModuleRegistry].
 */
interface ModuleStateStore {
    /** Явно сохранённое вкл/выкл или null, если пользователь ещё не переключал модуль. */
    fun getEnabled(number: Int): Boolean?

    fun setEnabled(number: Int, enabled: Boolean)

    /** Сырое значение настройки или null (тогда действует defaultValue дескриптора). */
    fun get(number: Int, key: String): String?

    fun set(number: Int, key: String, value: String)

    /** Сбросить настройку к значению по умолчанию. */
    fun remove(number: Int, key: String)
}
