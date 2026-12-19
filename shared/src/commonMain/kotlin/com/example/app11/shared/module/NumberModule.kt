package com.example.app11.shared.module

/** Готовность номер-модуля в каталоге. */
enum class ModuleStatus {
    /** Модуль реализован и его можно включать. */
    AVAILABLE,

    /** Заглушка: место в каталоге есть, реализации и настроек ещё нет. */
    PLANNED
}

/**
 * Контракт номер-модуля семейства «11»: число = фреймворк (см. SPEC-11).
 *
 * Модуль описывает себя (номер, название, статус) и схему своих настроек.
 * Включением/выключением и значениями настроек управляет [ModuleRegistry];
 * сам модуль — неизменяемое описание, без состояния и без привязки к платформе.
 */
interface NumberModule {
    /** Число-фреймворк: 0, 1, 3, 5, 7, 8, 10, 11 или 20. */
    val number: Int

    /** Отображаемое имя модуля (EN/RU). */
    val title: LocalizedText

    /** Короткое описание практики (EN/RU). */
    val description: LocalizedText

    /** Реализован модуль или это заглушка. */
    val status: ModuleStatus

    /** Включён ли модуль, пока пользователь не переключил его явно. */
    val defaultEnabled: Boolean

    /** Схема настроек модуля: по ней строится UI и проверяются значения. */
    val settings: List<SettingDescriptor<*>>

    val isAvailable: Boolean get() = status == ModuleStatus.AVAILABLE

    /** Дескриптор настройки по ключу или null. */
    fun setting(key: String): SettingDescriptor<*>? = settings.firstOrNull { it.key == key }

    companion object {
        /** Все номера семейства «11» по возрастанию; 11 — текущее приложение. */
        val ALL_NUMBERS: List<Int> = listOf(0, 1, 3, 5, 7, 8, 10, 11, 20)
    }
}
