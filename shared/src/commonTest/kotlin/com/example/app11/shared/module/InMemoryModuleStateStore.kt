package com.example.app11.shared.module

/**
 * In-memory реализация [ModuleStateStore] для commonTest.
 * Повторяет контракт персистентных реализаций: явное вкл/выкл и сырые строки значений.
 */
class InMemoryModuleStateStore(
    val enabledState: MutableMap<Int, Boolean> = mutableMapOf(),
    val settingValues: MutableMap<String, String> = mutableMapOf()
) : ModuleStateStore {

    override fun getEnabled(number: Int): Boolean? = enabledState[number]

    override fun setEnabled(number: Int, enabled: Boolean) {
        enabledState[number] = enabled
    }

    override fun get(number: Int, key: String): String? = settingValues[storeKey(number, key)]

    override fun set(number: Int, key: String, value: String) {
        settingValues[storeKey(number, key)] = value
    }

    override fun remove(number: Int, key: String) {
        settingValues.remove(storeKey(number, key))
    }

    /** Сырое значение, как его увидит [ModuleRegistry] (null — не сохранено). */
    fun raw(number: Int, key: String): String? = get(number, key)

    private fun storeKey(number: Int, key: String): String = "$number:$key"
}
