package com.example.app11.shared.module

import android.content.Context

/**
 * Android-хранилище состояния модульной платформы: SharedPreferences("app11_modules").
 *
 * Лежит отдельно от игровой базы (схема БД не меняется) и от "app11_settings"
 * (язык/напоминание текущих экранов), чтобы платформа не зависела от legacy-настроек.
 * Ключи: "module.<number>.enabled" и "module.<number>.setting.<key>".
 */
class AndroidModuleStateStore(context: Context) : ModuleStateStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun getEnabled(number: Int): Boolean? {
        val key = enabledKey(number)
        return if (prefs.contains(key)) prefs.getBoolean(key, false) else null
    }

    override fun setEnabled(number: Int, enabled: Boolean) {
        prefs.edit().putBoolean(enabledKey(number), enabled).apply()
    }

    override fun get(number: Int, key: String): String? =
        prefs.getString(valueKey(number, key), null)

    override fun set(number: Int, key: String, value: String) {
        prefs.edit().putString(valueKey(number, key), value).apply()
    }

    override fun remove(number: Int, key: String) {
        prefs.edit().remove(valueKey(number, key)).apply()
    }

    companion object {
        const val PREFS: String = "app11_modules"

        fun enabledKey(number: Int): String = "module.$number.enabled"

        fun valueKey(number: Int, key: String): String = "module.$number.setting.$key"
    }
}
