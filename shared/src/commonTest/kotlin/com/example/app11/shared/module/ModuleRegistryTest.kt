package com.example.app11.shared.module

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Реестр модулей: включение/выключение, схема и значения настроек, устойчивость к мусору. */
class ModuleRegistryTest {

    private fun registry(store: InMemoryModuleStateStore = InMemoryModuleStateStore()) =
        ModuleRegistry(ModuleCatalog.default(), store)

    @Test
    fun defaults_module7AndModule11Enabled() {
        val r = registry()
        assertTrue(r.isEnabled(7))
        assertTrue(r.isEnabled(11))
        listOf(0, 1, 3, 5, 8, 10, 20).forEach { assertFalse(r.isEnabled(it), "number=$it") }
        assertFalse(r.isEnabled(2))
        assertFalse(r.isEnabled(99))
        assertEquals(listOf(7, 11), r.enabledModules().map { it.number })
    }

    @Test
    fun toggleModule11_persistsAcrossRegistryInstances() {
        val store = InMemoryModuleStateStore()
        val first = registry(store)
        assertEquals(ModuleUpdateResult.Ok, first.setEnabled(11, false))
        assertFalse(first.isEnabled(11))
        assertEquals(listOf(7), first.enabledModules().map { it.number }) // 7 остаётся включённым
        assertEquals(false, store.enabledState[11])

        val second = registry(store)
        assertFalse(second.isEnabled(11))
        assertEquals(ModuleUpdateResult.Ok, second.setEnabled(11, true))
        assertTrue(second.isEnabled(11))
        assertEquals(listOf(7, 11), second.enabledModules().map { it.number })
    }

    @Test
    fun plannedModules_cannotBeEnabled() {
        val store = InMemoryModuleStateStore()
        store.enabledState[8] = true // даже если в хранилище осталось true от старой версии
        val r = registry(store)
        assertFalse(r.isEnabled(8))
        listOf(0, 1, 3, 5, 8, 10, 20).forEach { number ->
            assertEquals(ModuleUpdateResult.NotImplemented, r.setEnabled(number, true), "number=$number")
            assertFalse(r.isEnabled(number))
        }
        assertNull(store.enabledState[3])
        assertEquals(ModuleUpdateResult.UnknownModule, r.setEnabled(42, true))
        assertEquals(ModuleUpdateResult.UnknownModule, r.setEnabled(-1, false))
    }

    @Test
    fun module7_canBeEnabledAndDisabled() {
        val r = registry()
        assertTrue(r.isEnabled(7), "по умолчанию включён")
        assertEquals(ModuleUpdateResult.Ok, r.setEnabled(7, false))
        assertFalse(r.isEnabled(7))
        assertEquals(ModuleUpdateResult.Ok, r.setEnabled(7, true))
        assertTrue(r.isEnabled(7))
        assertEquals(listOf(7, 11), r.enabledModules().map { it.number })
    }

    @Test
    fun schema_returnsModuleSettings() {
        val r = registry()
        assertEquals(
            listOf("language", "daily_reminder", "reminder_hour", "reminder_minute"),
            r.schema(11).map { it.key }
        )
        assertTrue(r.schema(0).isEmpty())
        assertTrue(r.schema(999).isEmpty())
        assertEquals(ModuleCatalog.default().modules, r.modules)
        assertSame(Module11, r.find(11))
        assertNull(r.find(999))
    }

    @Test
    fun settings_defaults() {
        val r = registry()
        assertEquals("en", r.value(11, Module11.language))
        assertEquals(false, r.value(11, Module11.dailyReminder))
        assertEquals(20, r.value(11, Module11.reminderHour))
        assertEquals(0, r.value(11, Module11.reminderMinute))
    }

    @Test
    fun setValue_valid_persistsAndResets() {
        val store = InMemoryModuleStateStore()
        val r = registry(store)
        assertEquals(ModuleUpdateResult.Ok, r.setValue(11, Module11.language, "ru"))
        assertEquals(ModuleUpdateResult.Ok, r.setValue(11, Module11.dailyReminder, true))
        assertEquals(ModuleUpdateResult.Ok, r.setValue(11, Module11.reminderHour, 7))
        assertEquals(ModuleUpdateResult.Ok, r.setValue(11, Module11.reminderMinute, 45))
        assertEquals("ru", store.raw(11, "language"))
        assertEquals("true", store.raw(11, "daily_reminder"))
        assertEquals("7", store.raw(11, "reminder_hour"))
        assertEquals("45", store.raw(11, "reminder_minute"))

        val restarted = registry(store)
        assertEquals("ru", restarted.value(11, Module11.language))
        assertEquals(true, restarted.value(11, Module11.dailyReminder))
        assertEquals(7, restarted.value(11, Module11.reminderHour))
        assertEquals(45, restarted.value(11, Module11.reminderMinute))

        assertEquals(ModuleUpdateResult.Ok, restarted.resetValue(11, Module11.language))
        assertNull(store.raw(11, "language"))
        assertEquals("en", restarted.value(11, Module11.language))
        // остальные значения не тронуты
        assertEquals(7, restarted.value(11, Module11.reminderHour))
    }

    @Test
    fun setValue_invalid_isRejectedAndNotStored() {
        val store = InMemoryModuleStateStore()
        val r = registry(store)
        assertEquals(ModuleUpdateResult.Ok, r.setValue(11, Module11.reminderHour, 9))

        assertEquals(
            ModuleUpdateResult.InvalidValue(SettingViolation.OUT_OF_RANGE),
            r.setValue(11, Module11.reminderHour, 24)
        )
        assertEquals(
            ModuleUpdateResult.InvalidValue(SettingViolation.OUT_OF_RANGE),
            r.setValue(11, Module11.reminderHour, -1)
        )
        assertEquals(
            ModuleUpdateResult.InvalidValue(SettingViolation.OUT_OF_RANGE),
            r.setValue(11, Module11.reminderMinute, 60)
        )
        assertEquals(
            ModuleUpdateResult.InvalidValue(SettingViolation.NOT_ALLOWED_OPTION),
            r.setValue(11, Module11.language, "de")
        )

        assertEquals(9, r.value(11, Module11.reminderHour))
        assertEquals("en", r.value(11, Module11.language))
        assertNull(store.raw(11, "reminder_minute"))
    }

    @Test
    fun setValue_unknownModuleOrForeignDescriptor_rejected() {
        val store = InMemoryModuleStateStore()
        val r = registry(store)
        assertEquals(ModuleUpdateResult.UnknownModule, r.setValue(999, Module11.language, "ru"))
        assertEquals(ModuleUpdateResult.UnknownModule, r.resetValue(999, Module11.language))
        // заглушка без настроек
        assertEquals(ModuleUpdateResult.UnknownSetting, r.setValue(0, Module11.language, "ru"))
        // дескриптор с тем же ключом, но не из схемы модуля
        val foreign = ChoiceSetting(
            "language", LocalizedText("Lang", "Язык"),
            options = listOf(SettingOption("de", LocalizedText("Deutsch", "Deutsch"))),
            defaultValue = "de"
        )
        assertEquals(ModuleUpdateResult.UnknownSetting, r.setValue(11, foreign, "de"))
        assertEquals(ModuleUpdateResult.UnknownSetting, r.resetValue(11, foreign))
        assertTrue(store.settingValues.isEmpty())
    }

    @Test
    fun value_withForeignDescriptor_throws() {
        val r = registry()
        val foreign = ToggleSetting("language", LocalizedText("Lang", "Язык"))
        assertFailsWith<IllegalArgumentException> { r.value(11, foreign) }
        assertFailsWith<IllegalArgumentException> { r.value(0, Module11.language) }
        assertFailsWith<IllegalArgumentException> { r.value(999, Module11.language) }
    }

    @Test
    fun corruptStoredValues_fallBackToDefaults() {
        val store = InMemoryModuleStateStore()
        store.settingValues["11:language"] = "de"
        store.settingValues["11:daily_reminder"] = "yes"
        store.settingValues["11:reminder_hour"] = "99"
        store.settingValues["11:reminder_minute"] = "oops"
        val r = registry(store)
        assertEquals("en", r.value(11, Module11.language))
        assertEquals(false, r.value(11, Module11.dailyReminder))
        assertEquals(20, r.value(11, Module11.reminderHour))
        assertEquals(0, r.value(11, Module11.reminderMinute))
    }

    @Test
    fun setValue_overwritesCorruptValue() {
        val store = InMemoryModuleStateStore()
        store.settingValues["11:reminder_hour"] = "99"
        val r = registry(store)
        assertEquals(20, r.value(11, Module11.reminderHour))
        assertEquals(ModuleUpdateResult.Ok, r.setValue(11, Module11.reminderHour, 8))
        assertEquals(8, r.value(11, Module11.reminderHour))
        assertEquals("8", store.raw(11, "reminder_hour"))
    }

    @Test
    fun customModule_supportsTextAndToggleSchema() {
        val note = TextSetting("note", LocalizedText("Note", "Заметка"), maxLength = 5, defaultValue = "hi")
        val auto = ToggleSetting("auto", LocalizedText("Auto", "Авто"), defaultValue = true)
        val custom = object : NumberModule {
            override val number: Int = 100
            override val title = LocalizedText("Custom", "Свой")
            override val description = LocalizedText("Test module", "Тестовый модуль")
            override val status = ModuleStatus.AVAILABLE
            override val defaultEnabled: Boolean = false
            override val settings: List<SettingDescriptor<*>> = listOf(note, auto)
        }
        val r = ModuleRegistry(ModuleCatalog(listOf(Module11, custom)), InMemoryModuleStateStore())

        assertFalse(r.isEnabled(100))
        assertEquals(ModuleUpdateResult.Ok, r.setEnabled(100, true))
        assertTrue(r.isEnabled(100))
        assertEquals(listOf(11, 100), r.enabledModules().map { it.number })

        assertEquals("hi", r.value(100, note))
        assertEquals(true, r.value(100, auto))
        assertEquals(ModuleUpdateResult.Ok, r.setValue(100, note, "12345"))
        assertEquals("12345", r.value(100, note))
        assertEquals(
            ModuleUpdateResult.InvalidValue(SettingViolation.TOO_LONG),
            r.setValue(100, note, "123456")
        )
        assertEquals("12345", r.value(100, note))
    }
}
