package com.example.app11.shared.module

import com.example.app11.shared.domain.model.Lang
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** Контракт схемы настроек: типы, ограничения, сериализация и локализация. */
class SettingDescriptorTest {

    private val title = LocalizedText("Title", "Заголовок")
    private val desc = LocalizedText("Description", "Описание")

    @Test
    fun localizedText_resolvesByLang() {
        assertEquals("Title", title.resolve(Lang.EN))
        assertEquals("Заголовок", title.resolve(Lang.RU))
    }

    @Test
    fun localizedText_rejectsBlank() {
        assertFailsWith<IllegalArgumentException> { LocalizedText(" ", "x") }
        assertFailsWith<IllegalArgumentException> { LocalizedText("x", "") }
    }

    @Test
    fun invalidKeys_rejected() {
        listOf("", "Language", "1abc", "a-b", "a b", "язык", "_key").forEach { key ->
            assertFailsWith<IllegalArgumentException>("key=$key") { ToggleSetting(key, title) }
        }
        // корректные ключи: lower_snake_case
        ToggleSetting("a", title)
        ToggleSetting("daily_reminder_2", title)
    }

    @Test
    fun toggle_validatesAndRoundTrips() {
        val s = ToggleSetting("flag", title, desc, defaultValue = true)
        assertEquals(true, s.defaultValue)
        assertNull(s.validate(true))
        assertNull(s.validate(false))
        assertEquals("true", s.encode(true))
        assertEquals("false", s.encode(false))
        assertEquals(true, s.decode("true"))
        assertEquals(false, s.decode("false"))
        assertNull(s.decode("TRUE"))
        assertNull(s.decode("1"))
        assertNull(s.decode("yes"))
        assertNull(s.decode(""))

        assertEquals(false, ToggleSetting("flag", title).defaultValue)
    }

    @Test
    fun number_enforcesRange() {
        val s = NumberSetting("hour", title, range = 0..23, defaultValue = 20)
        assertNull(s.validate(0))
        assertNull(s.validate(23))
        assertEquals(SettingViolation.OUT_OF_RANGE, s.validate(-1))
        assertEquals(SettingViolation.OUT_OF_RANGE, s.validate(24))
        assertEquals("7", s.encode(7))
        assertNull(s.encode(24))
        assertEquals(7, s.decode("7"))
        assertNull(s.decode("24"))
        assertNull(s.decode("-1"))
        assertNull(s.decode("x"))
        assertNull(s.decode(" 7"))
    }

    @Test
    fun number_rejectsBadConfig() {
        assertFailsWith<IllegalArgumentException> { NumberSetting("n", title, range = 5..1, defaultValue = 3) }
        assertFailsWith<IllegalArgumentException> { NumberSetting("n", title, range = 0..10, defaultValue = 11) }
        assertFailsWith<IllegalArgumentException> { NumberSetting("n", title, range = 0..10, defaultValue = -1) }
    }

    @Test
    fun choice_validatesOptionsAndLabels() {
        val s = ChoiceSetting(
            "mode", title,
            options = listOf(
                SettingOption("a", LocalizedText("A", "А")),
                SettingOption("b", LocalizedText("B", "Б"))
            ),
            defaultValue = "a"
        )
        assertEquals("a", s.defaultValue)
        assertNull(s.validate("b"))
        assertEquals(SettingViolation.NOT_ALLOWED_OPTION, s.validate("c"))
        assertEquals("b", s.encode("b"))
        assertNull(s.encode("c"))
        assertEquals("a", s.decode("a"))
        assertNull(s.decode("c"))
        assertEquals("A", s.labelOf("a", Lang.EN))
        assertEquals("А", s.labelOf("a", Lang.RU))
        assertNull(s.labelOf("c", Lang.EN))
    }

    @Test
    fun choice_rejectsBadConfig() {
        assertFailsWith<IllegalArgumentException> {
            ChoiceSetting("c", title, options = emptyList(), defaultValue = "a")
        }
        val duplicate = listOf(SettingOption("a", title), SettingOption("a", desc))
        assertFailsWith<IllegalArgumentException> {
            ChoiceSetting("c", title, options = duplicate, defaultValue = "a")
        }
        val options = listOf(SettingOption("a", title))
        assertFailsWith<IllegalArgumentException> {
            ChoiceSetting("c", title, options = options, defaultValue = "b")
        }
        assertFailsWith<IllegalArgumentException> { SettingOption("  ", title) }
    }

    @Test
    fun text_enforcesMaxLength() {
        val s = TextSetting("note", title, maxLength = 5, defaultValue = "abc")
        assertEquals("abc", s.defaultValue)
        assertNull(s.validate(""))
        assertNull(s.validate("12345"))
        assertEquals(SettingViolation.TOO_LONG, s.validate("123456"))
        assertEquals("12345", s.encode("12345"))
        assertNull(s.encode("123456"))
        assertEquals("12345", s.decode("12345"))
        assertNull(s.decode("123456"))
        assertFailsWith<IllegalArgumentException> { TextSetting("t", title, maxLength = 0) }
        assertFailsWith<IllegalArgumentException> { TextSetting("t", title, maxLength = 3, defaultValue = "abcd") }
    }
}
