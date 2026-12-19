package com.example.app11.shared.obsidian

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ObsidianMarkdownParserTest {

    @Test
    fun parsesFrontmatterScalarsListsAndQuotes() {
        val note = ObsidianMarkdownParser.parse(
            """
            ---
            title: "Моя заметка: тест"
            author: 'Иван'
            draft: true
            date: 2026-12-18
            aliases: [One, "Two, too"]
            tags: [work, "#ideas"]
            numbers:
              - one
              - two
            empty:
            # YAML-комментарий
            ---
            Текст заметки
            """.trimIndent()
        )

        assertEquals("Моя заметка: тест", note.title)
        assertEquals("Иван", note.frontmatter["author"])
        assertEquals("true", note.frontmatter["draft"])
        assertEquals("2026-12-18", note.frontmatter["date"])
        assertEquals("One, Two, too", note.frontmatter["aliases"])
        assertEquals("one, two", note.frontmatter["numbers"])
        assertEquals("", note.frontmatter["empty"])
        assertEquals("Моя заметка: тест", note.frontmatter["title"])
        // tags/tag не остаются в frontmatter — они нормализуются в note.tags
        assertFalse("tags" in note.frontmatter)
        assertFalse("tag" in note.frontmatter)
        assertEquals(listOf("work", "ideas"), note.tags)
        assertEquals("Текст заметки", note.body)
    }

    @Test
    fun noFrontmatterAndTitleFallbacks() {
        // Заголовок H1 важнее имени файла
        val withH1 = ObsidianMarkdownParser.parse("# Привет\n\nТекст", "My Note.md")
        assertEquals("Привет", withH1.title)
        assertEquals("# Привет\n\nТекст", withH1.body)
        assertTrue(withH1.frontmatter.isEmpty())
        assertTrue(withH1.tags.isEmpty())
        assertTrue(withH1.links.isEmpty())

        // Нет H1 — берём имя файла без .md (в т.ч. из пути)
        assertEquals("Note", ObsidianMarkdownParser.parse("Просто текст", "Folder/Note.md").title)
        assertEquals("Note", ObsidianMarkdownParser.parse("Просто текст", "Note.MD").title)

        // Совсем нет зацепок — пустой заголовок
        assertEquals("", ObsidianMarkdownParser.parse("Просто текст").title)

        // frontmatter title важнее H1
        val withFm = ObsidianMarkdownParser.parse("---\ntitle: A\n---\n# H1\n")
        assertEquals("A", withFm.title)
        assertEquals("# H1\n", withFm.body)

        // "#БезПробела" — не заголовок
        assertEquals("File", ObsidianMarkdownParser.parse("#БезПробела", "File.md").title)
    }

    @Test
    fun unclosedFrontmatterIsTreatedAsBody() {
        val text = "---\ntitle: A\n# H1"
        val note = ObsidianMarkdownParser.parse(text, "File.md")
        assertTrue(note.frontmatter.isEmpty())
        assertEquals("H1", note.title)
        assertEquals(text, note.body)
    }

    @Test
    fun bodyWithoutFrontmatterStaysIntact() {
        val text = "Просто\nтекст\n"
        val note = ObsidianMarkdownParser.parse(text, "File.md")
        assertEquals(text, note.body)
        assertEquals("File", note.title)
    }

    @Test
    fun bomAndCrlfAreNormalized() {
        val note = ObsidianMarkdownParser.parse("\uFEFF---\r\ntitle: X\r\ntags: [a]\r\n---\r\n# Заголовок\r\n")
        assertEquals("X", note.title)
        assertEquals(listOf("a"), note.tags)
        assertEquals("# Заголовок\n", note.body)
    }

    @Test
    fun headingInsideCodeBlockIsIgnoredForTitle() {
        val note = ObsidianMarkdownParser.parse(
            "```\n# not heading\n```\n~~~~\n# also not\n~~~~\n# Real\n",
            "File.md"
        )
        assertEquals("Real", note.title)
    }

    @Test
    fun extractsInlineTagsAndIgnoresCodeHeadingsNumbersAndUrls() {
        val note = ObsidianMarkdownParser.parse(
            """
            # Heading не тег
            Обычный #тег и #work/urgent, плюс (#in-parens) и \#escaped.
            #123 числа не тег, #2026work тег.
            Ссылка https://example.com/#anchor не тег.
            `#code` и ``#code2`` не теги.
            ```kotlin
            #fenced не тег
            ```
            #дубль и снова #тег
            """.trimIndent()
        )
        assertEquals(listOf("тег", "work/urgent", "in-parens", "2026work", "дубль"), note.tags)
    }

    @Test
    fun frontmatterTagVariants() {
        assertEquals(
            listOf("one", "two", "three"),
            ObsidianMarkdownParser.parse("---\ntags: one, two three\n---\n").tags
        )
        assertEquals(
            listOf("solo"),
            ObsidianMarkdownParser.parse("---\ntag: solo\n---\n").tags
        )
        assertEquals(
            listOf("alpha", "beta"),
            ObsidianMarkdownParser.parse("---\ntags:\n  - alpha\n  - \"#beta\"\n---\n").tags
        )
        assertEquals(
            emptyList(),
            ObsidianMarkdownParser.parse("---\ntags: []\n---\n").tags
        )
        // Теги из frontmatter и тела объединяются без дублей
        val combined = ObsidianMarkdownParser.parse("---\ntags: [a, b]\n---\n#b #c\n")
        assertEquals(listOf("a", "b", "c"), combined.tags)
    }

    @Test
    fun extractsWikiAndMarkdownLinks() {
        val note = ObsidianMarkdownParser.parse(
            """
            Смотри [[Заметка]] и [[Другая|алиас]], [[Третья#Раздел]], [[#Только якорь]], ![[image.png]].
            [[Target\|alias in table]] и [[ Dup ]] и снова [[Заметка]].
            Обычная [ссылка](https://example.com/page), [угол](<https://example.com/angle>), ![картинка](pic.png).
            В коде: `[[CodeLink]]` и `[code](https://code.example)`.
            ```md
            [[FencedLink]] [fenced](https://fenced.example)
            ```
            """.trimIndent()
        )

        assertEquals(
            listOf("Заметка", "Другая", "Третья", "image.png", "Target", "Dup"),
            note.links
        )
        assertEquals(
            listOf("https://example.com/page", "https://example.com/angle"),
            note.externalLinks
        )
    }

    @Test
    fun renderWritesFrontmatterAndTags() {
        val note = ObsidianNote(
            title = "Заголовок",
            frontmatter = linkedMapOf(
                "author" to "Ivan",
                "title" to "Моя: заметка",
                "weird" to "a #b",
                "empty" to ""
            ),
            tags = listOf("work", "ideas"),
            body = "# Body\n"
        )
        val expected = "---\n" +
            "author: Ivan\n" +
            "title: \"Моя: заметка\"\n" +
            "weird: \"a #b\"\n" +
            "empty: \"\"\n" +
            "tags: [work, ideas]\n" +
            "---\n" +
            "# Body\n"
        assertEquals(expected, ObsidianMarkdownParser.render(note))
    }

    @Test
    fun renderWithoutFrontmatterIsJustBody() {
        val note = ObsidianNote(title = "T", body = "# T\nпросто текст\n")
        assertEquals("# T\nпросто текст\n", ObsidianMarkdownParser.render(note))
    }

    @Test
    fun renderDoesNotInjectDerivedTitle() {
        val note = ObsidianNote(title = "Только заголовок", body = "# Только заголовок\n")
        assertEquals("# Только заголовок\n", ObsidianMarkdownParser.render(note))

        val withTags = ObsidianNote(title = "T", tags = listOf("a"), body = "text")
        assertEquals("---\ntags: [a]\n---\ntext", ObsidianMarkdownParser.render(withTags))
    }

    @Test
    fun renderParseRoundTrip() {
        val note = ObsidianNote(
            title = "Моя: заметка",
            frontmatter = linkedMapOf(
                "title" to "Моя: заметка",
                "author" to "Ivan",
                "flag" to "true",
                "quoted" to "\"кавычки\" и \\ слэш"
            ),
            tags = listOf("work", "ideas"),
            body = "# H1\n\nТекст\n"
        )
        val rendered = ObsidianMarkdownParser.render(note)
        val parsed = ObsidianMarkdownParser.parse(rendered, "file.md")
        assertEquals(note, parsed)
    }

    @Test
    fun parsedComplexNoteRoundTripsThroughRender() {
        val original = """
            ---
            title: Заметка
            author: Ivan
            tags: [a, b]
            ---
            # H1
            Текст #inline [[Link]] [ext](https://e.com)
        """.trimIndent()
        val first = ObsidianMarkdownParser.parse(original, "Заметка.md")
        val second = ObsidianMarkdownParser.parse(ObsidianMarkdownParser.render(first), "Заметка.md")
        assertEquals(first, second)
        assertEquals("Заметка", second.title)
        assertEquals(listOf("a", "b", "inline"), second.tags)
        assertEquals(listOf("Link"), second.links)
        assertEquals(listOf("https://e.com"), second.externalLinks)
    }
}
