package com.example.app11.shared.obsidian

import com.example.app11.shared.storage.FileStorageException
import com.example.app11.shared.storage.InMemoryFileStorage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ObsidianVaultTest {

    private fun storageWithVault(): InMemoryFileStorage {
        val storage = InMemoryFileStorage()
        storage.writeText(null, "Root.md", "# Root\n")
        storage.writeText(null, "image.png", "not markdown")
        storage.writeText(null, ".hidden.md", "# Hidden\n")
        val sub = storage.createDirectory(null, "Sub")
        storage.writeText(sub, "Nested.md", "---\ntags: [nested]\n---\n# Nested\n")
        val deep = storage.createDirectory(sub, "Deep")
        storage.writeText(deep, "Deep.md", "# Deep\n")
        val obsidian = storage.createDirectory(null, ".obsidian")
        storage.writeText(obsidian, "config.md", "# config\n")
        val trash = storage.createDirectory(null, ".trash")
        storage.writeText(trash, "deleted.md", "# deleted\n")
        return storage
    }

    @Test
    fun importReadsNestedMarkdownAndSkipsHiddenAndNonMarkdown() {
        val storage = storageWithVault()
        val vault = ObsidianVault(storage)

        val files = vault.importNotes()
        assertEquals(setOf("Root.md", "Nested.md", "Deep.md"), files.map { it.entry.name }.toSet())
        assertEquals(
            setOf("Root", "Nested", "Deep"),
            files.map { it.note.title }.toSet()
        )
        val nested = files.first { it.entry.name == "Nested.md" }
        assertEquals(listOf("nested"), nested.note.tags)
        assertEquals("# Nested\n", nested.note.body)

        // Импорт из подпапки — только её заметки
        val sub = storage.find("Sub")!!
        val subFiles = vault.importNotes(sub)
        assertEquals(setOf("Nested.md", "Deep.md"), subFiles.map { it.entry.name }.toSet())
    }

    @Test
    fun readNoteRejectsDirectoryAndOversizedFileAndImportSkipsIt() {
        val storage = InMemoryFileStorage()
        val folder = storage.createDirectory(null, "Folder")
        val huge = "x".repeat((ObsidianVault.MAX_NOTE_BYTES + 1).toInt())
        storage.writeText(null, "Huge.md", huge)
        storage.writeText(null, "Small.md", "# Small\n")
        val vault = ObsidianVault(storage)

        assertFailsWith<FileStorageException> { vault.readNote(folder) }

        val hugeEntry = storage.find("Huge.md")!!
        assertFailsWith<FileStorageException> { vault.readNote(hugeEntry) }

        // importNotes не падает из-за одной слишком большой заметки
        val imported = vault.importNotes()
        assertEquals(listOf("Small.md"), imported.map { it.entry.name })
    }

    @Test
    fun writeNoteSanitizesNameAndAddsExtension() {
        val storage = InMemoryFileStorage()
        val vault = ObsidianVault(storage)

        val e1 = vault.writeNote(ObsidianNote(title = "Моя/заметка: №1?", body = "текст"))
        assertEquals("Моя_заметка_ №1_.md", e1.name)
        assertEquals("текст", storage.readText(e1))

        val e2 = vault.writeNote(ObsidianNote(title = "Игнор", body = "b"), fileName = "custom.MD")
        assertEquals("custom.MD", e2.name)
        val e3 = vault.writeNote(ObsidianNote(title = "Игнор", body = "b"), fileName = "custom2")
        assertEquals("custom2.md", e3.name)
        val e4 = vault.writeNote(ObsidianNote(title = "  ...  ", body = "b"))
        assertEquals("Untitled.md", e4.name)
        val e5 = vault.writeNote(ObsidianNote(title = "", body = "b"), fileName = "  ...  ")
        assertEquals("Untitled.md", e5.name)

        // Повторная запись с тем же именем перезаписывает файл, а не плодит копии
        vault.writeNote(ObsidianNote(title = "Заметка", body = "v1"))
        vault.writeNote(ObsidianNote(title = "Заметка", body = "v2"))
        assertEquals(1, storage.list().count { it.name == "Заметка.md" })
        assertEquals("v2", storage.readText(storage.find("Заметка.md")!!))
    }

    @Test
    fun exportNotesCreatesSubfolderDedupesNamesAndRoundTrips() {
        val storage = InMemoryFileStorage()
        val vault = ObsidianVault(storage)

        val raw = "---\nauthor: Ivan\ntags: [work, ideas]\n---\n" +
            "# День\nТекст #тег [[Связь]] и [сайт](https://e.com)\n"
        val note = ObsidianMarkdownParser.parse(raw, "День.md")
        assertEquals("День", note.title)
        assertEquals(listOf("work", "ideas", "тег"), note.tags)

        val notes = listOf(
            note,
            note,                                                       // дубль заголовка
            ObsidianNote(title = "Note", frontmatter = mapOf("t" to "1"), body = "a"),
            ObsidianNote(title = "note", frontmatter = mapOf("t" to "2"), body = "b"),   // дубль без учёта регистра
            ObsidianNote(title = "a/b", body = "c"),
            ObsidianNote(title = "", body = "d")
        )
        val written = vault.exportNotes(notes, subfolder = "11 Export")
        assertEquals(
            listOf("День.md", "День (2).md", "Note.md", "note (2).md", "a_b.md", "Untitled.md"),
            written.map { it.name }
        )
        assertNotNull(storage.find("11 Export"))
        assertEquals(6, storage.list(storage.find("11 Export")).size)

        // Повторный экспорт в ту же подпапку: папка не дублируется, файлы перезаписываются
        vault.exportNotes(notes, subfolder = "11 Export")
        assertEquals(1, storage.list().count { it.isDirectory && it.name == "11 Export" })
        assertEquals(6, storage.list(storage.find("11 Export")).size)

        // Импорт экспортированного: первая заметка совпадает с исходной
        val imported = vault.importNotes(storage.find("11 Export"))
        assertEquals(6, imported.size)
        assertEquals(note, imported.first().note)
        assertEquals(setOf("1", "2"), imported.filter { it.entry.name.startsWith("Note", true) || it.entry.name.startsWith("note", true) }.map { it.note.frontmatter["t"] }.toSet())

        // Удаление заметки
        val firstEntry = imported.first().entry
        assertTrue(vault.deleteNote(firstEntry))
        assertFalse(vault.deleteNote(firstEntry))
        assertEquals(5, vault.importNotes(storage.find("11 Export")).size)
    }

    @Test
    fun exportIntoExistingFolderDoesNotCreateSubfolder() {
        val storage = InMemoryFileStorage()
        val vault = ObsidianVault(storage)
        val folder = storage.createDirectory(null, "Vault")

        val written = vault.exportNotes(listOf(ObsidianNote(title = "A", body = "a")), folder = folder)
        assertEquals("A.md", written.single().name)
        assertEquals("A.md", storage.find("Vault/A.md")?.name)
        assertNull(storage.find("Vault/11"))
    }

    @Test
    fun unavailableStorageIsReported() {
        val storage = InMemoryFileStorage(available = false)
        val vault = ObsidianVault(storage)
        assertFalse(storage.isAvailable())
        assertFailsWith<FileStorageException> { vault.importNotes() }
        assertFailsWith<FileStorageException> { vault.writeNote(ObsidianNote(title = "A", body = "a")) }
        assertFalse(storage.exists(com.example.app11.shared.storage.StorageEntry("id1", "A.md", false)))
    }

    @Test
    fun sanitizeFileNameReplacesForbiddenCharsAndLimitsLength() {
        assertEquals("a_b_c_d_e_f", ObsidianVault.sanitizeFileName("a/b\\c:d*e?f"))
        assertEquals("a_b_c", ObsidianVault.sanitizeFileName("a<b>c"))
        assertEquals("x_y_z", ObsidianVault.sanitizeFileName("x\"y|z"))
        assertEquals("a_b_c_d_", ObsidianVault.sanitizeFileName("a#b^c[d]"))
        assertEquals("one two", ObsidianVault.sanitizeFileName("  one \n\t two  "))
        assertEquals("name", ObsidianVault.sanitizeFileName("...name..."))
        assertEquals("Untitled", ObsidianVault.sanitizeFileName("   "))
        assertEquals("Untitled", ObsidianVault.sanitizeFileName("..."))
        assertEquals("Untitled", ObsidianVault.sanitizeFileName("", fallback = "Untitled"))
        val long = ObsidianVault.sanitizeFileName("я".repeat(200))
        assertEquals(ObsidianVault.MAX_NAME_LENGTH, long.length)
    }
}
