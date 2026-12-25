package com.example.app11.shared.module

import platform.Foundation.NSUserDefaults

/**
 * iOS-хранилище состояния модульной платформы поверх NSUserDefaults.
 * Зеркалит Android-реализацию (SharedPreferences) без изменений схемы БД.
 */
class IosModuleStateStore(
    private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults
) : ModuleStateStore {

    override fun getEnabled(number: Int): Boolean? {
        val key = enabledKey(number)
        if (defaults.objectForKey(key) == null) return null
        return defaults.boolForKey(key)
    }

    override fun setEnabled(number: Int, enabled: Boolean) {
        defaults.setBool(enabled, forKey = enabledKey(number))
    }

    override fun get(number: Int, key: String): String? =
        defaults.stringForKey(settingKey(number, key))

    override fun set(number: Int, key: String, value: String) {
        defaults.setObject(value, forKey = settingKey(number, key))
    }

    override fun remove(number: Int, key: String) {
        defaults.removeObjectForKey(settingKey(number, key))
    }

    private fun enabledKey(number: Int): String = "$PREFIX_ENABLED$number"
    private fun settingKey(number: Int, key: String): String = "$PREFIX_SETTING${number}_$key"

    companion object {
        private const val PREFIX_ENABLED = "app11_mod_enabled_"
        private const val PREFIX_SETTING = "app11_mod_setting_"
    }
}
