package com.example.app11.shared.module

import com.example.app11.shared.domain.model.Lang
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Каталог номер-модулей: все 9 номеров, модули 7 и 11 реализованы, остальные — заглушки. */
class ModuleCatalogTest {

    @Test
    fun defaultCatalog_hasAllNineNumbersSorted() {
        val catalog = ModuleCatalog.default()
        assertEquals(listOf(0, 1, 3, 5, 7, 8, 10, 11, 20), catalog.modules.map { it.number })
        assertEquals(NumberModule.ALL_NUMBERS, catalog.modules.map { it.number })
    }

    @Test
    fun module11_isImplementedAndEnabledByDefault() {
        val module = ModuleCatalog.default()[11]
        assertSame(Module11, module)
        assertEquals(ModuleStatus.AVAILABLE, module.status)
        assertTrue(module.isAvailable)
        assertTrue(module.defaultEnabled)
        assertEquals(
            listOf("language", "daily_reminder", "reminder_hour", "reminder_minute"),
            module.settings.map { it.key }
        )
        assertSame(Module11.language, module.setting("language"))
        assertSame(Module11.reminderHour, module.setting("reminder_hour"))
        assertNull(module.setting("missing"))
    }

    @Test
    fun module7_isImplementedAndEnabledByDefault() {
        val module = ModuleCatalog.default()[7]
        assertSame(Module7, module)
        assertEquals(ModuleStatus.AVAILABLE, module.status)
        assertTrue(module.isAvailable)
        assertTrue(module.defaultEnabled)
        assertTrue(module.settings.isEmpty())
        assertEquals("7 whys", module.title.en)
        assertEquals("7 почему", module.title.ru)
        assertEquals("7 whys", Module7.title.resolve(Lang.EN))
        assertEquals("7 почему", Module7.title.resolve(Lang.RU))
    }

    @Test
    fun otherNumbers_arePlaceholders() {
        val catalog = ModuleCatalog.default()
        listOf(0, 1, 3, 5, 8, 10, 20).forEach { number ->
            val module = catalog[number]
            assertEquals(ModuleStatus.PLANNED, module.status, "number=$number")
            assertFalse(module.isAvailable, "number=$number")
            assertFalse(module.defaultEnabled, "number=$number")
            assertTrue(module.settings.isEmpty(), "number=$number")
            assertEquals(number.toString(), module.title.en)
            assertEquals(number.toString(), module.title.ru)
            assertTrue(module.description.en.isNotBlank() && module.description.ru.isNotBlank())
        }
    }

    @Test
    fun titlesAndDescriptions_areLocalized() {
        assertEquals("11 · Daily tracker", Module11.title.resolve(Lang.EN))
        assertEquals("11 · Ежедневник", Module11.title.resolve(Lang.RU))

        assertEquals("7 whys", Module7.title.resolve(Lang.EN))
        assertEquals("7 почему", Module7.title.resolve(Lang.RU))
        assertEquals(
            "Ask a question, answer it seven times in a row and draw a conclusion — that's how the real cause of a problem shows itself.",
            Module7.description.resolve(Lang.EN)
        )
        assertEquals(
            "Задай вопрос, ответь на него семь раз подряд и сделай вывод — так видно настоящая причина проблемы.",
            Module7.description.resolve(Lang.RU)
        )

        val placeholder = PlannedNumberModule(0)
        assertEquals(
            "Planned module: the framework is not implemented yet",
            placeholder.description.resolve(Lang.EN)
        )
        assertEquals(
            "Планируемый модуль: фреймворк ещё не реализован",
            placeholder.description.resolve(Lang.RU)
        )
    }

    @Test
    fun module11_schemaDefaultsAreValid() {
        assertEquals("en", Module11.language.defaultValue)
        assertEquals(false, Module11.dailyReminder.defaultValue)
        assertEquals(20, Module11.reminderHour.defaultValue)
        assertEquals(0, Module11.reminderMinute.defaultValue)
        assertEquals(0..23, Module11.reminderHour.range)
        assertEquals(0..59, Module11.reminderMinute.range)
        assertEquals(listOf("en", "ru"), Module11.language.options.map { it.value })
        assertEquals("Русский", Module11.language.labelOf("ru", Lang.EN))
    }

    @Test
    fun findAndContains() {
        val catalog = ModuleCatalog.default()
        assertNotNull(catalog.find(11))
        assertNull(catalog.find(2))
        assertTrue(catalog.contains(20))
        assertFalse(catalog.contains(99))
        assertFailsWith<IllegalArgumentException> { catalog[2] }
    }

    @Test
    fun catalog_rejectsEmptyAndDuplicateNumbers() {
        assertFailsWith<IllegalArgumentException> { ModuleCatalog(emptyList()) }
        assertFailsWith<IllegalArgumentException> {
            ModuleCatalog(listOf(Module11, PlannedNumberModule(0), PlannedNumberModule(0)))
        }
    }

    @Test
    fun catalog_rejectsDuplicateSettingKeys() {
        val duplicateSettings = object : NumberModule {
            override val number: Int = 99
            override val title = LocalizedText("x", "x")
            override val description = LocalizedText("x", "x")
            override val status = ModuleStatus.AVAILABLE
            override val defaultEnabled: Boolean = false
            override val settings: List<SettingDescriptor<*>> = listOf(
                ToggleSetting("dup", LocalizedText("a", "a")),
                ToggleSetting("dup", LocalizedText("b", "b"))
            )
        }
        assertFailsWith<IllegalArgumentException> { ModuleCatalog(listOf(duplicateSettings)) }
    }

    @Test
    fun plannedModule_rejectsForeignNumbers() {
        assertFailsWith<IllegalArgumentException> { PlannedNumberModule(2) }
        assertFailsWith<IllegalArgumentException> { PlannedNumberModule(7) }
        assertFailsWith<IllegalArgumentException> { PlannedNumberModule(11) }
        assertFailsWith<IllegalArgumentException> { PlannedNumberModule(99) }
    }
}
