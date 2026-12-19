package com.example.app11.shared.obsidian

import com.example.app11.shared.storage.FileStorage
import com.example.app11.shared.storage.FileStorageException
import com.example.app11.shared.storage.StorageEntry

/** Заметка, прочитанная из хранилища: [entry] — откуда она взялась. */
data class ObsidianNoteFile(val entry: StorageEntry, val note: ObsidianNote)

/**
 * Импорт/экспорт Obsidian-заметок через [FileStorage].
 *
 * Самостоятельный слой: не знает про ежедневник, задачи и игровые данные.
 * Скрытые папки (`.obsidian`, `.trash`, ...), не-`.md` файлы и пустые имена пропускаются.
 */
class ObsidianVault(private val storage: FileStorage) {

    /** Все `.md`-файлы в [folder] (null — корень), включая вложенные папки, кроме скрытых. */
    fun listNoteEntries(folder: StorageEntry? = null): List<StorageEntry> {
        val out = ArrayList<StorageEntry>()
        collect(folder, out, HashSet())
        return out
    }

    /** Прочитать и разобрать одну заметку. Слишком большие файлы отклоняются. */
    fun readNote(entry: StorageEntry): ObsidianNote {
        if (entry.isDirectory) throw FileStorageException("Not a file: ${entry.name}")
        val size = entry.size
        if (size != null && size > MAX_NOTE_BYTES) {
            throw FileStorageException("Note ${entry.name} is too large ($size bytes, max $MAX_NOTE_BYTES)")
        }
        return ObsidianMarkdownParser.parse(storage.readText(entry), entry.name)
    }

    /**
     * Импорт: прочитать все `.md`-заметки из [folder] (null — корень).
     * Нечитаемые/слишком большие файлы пропускаются, чтобы одна битая заметка не срывала весь импорт.
     * Для явного чтения одной заметки используйте [readNote] — он бросает [FileStorageException].
     */
    fun importNotes(folder: StorageEntry? = null): List<ObsidianNoteFile> =
        listNoteEntries(folder).mapNotNull { entry ->
            try {
                ObsidianNoteFile(entry, readNote(entry))
            } catch (e: FileStorageException) {
                null
            }
        }

    /**
     * Записать одну заметку в [folder] (null — корень).
     * Имя файла: [fileName], иначе заголовок заметки; расширение `.md` добавляется при необходимости.
     */
    fun writeNote(note: ObsidianNote, folder: StorageEntry? = null, fileName: String? = null): StorageEntry {
        val base = sanitizeFileName(fileName ?: note.title.ifBlank { DEFAULT_NOTE_NAME })
        return storage.writeText(folder, ensureMdExtension(base), ObsidianMarkdownParser.render(note))
    }

    /**
     * Экспорт: записать заметки в [folder] (null — корень) или в его подпапку [subfolder].
     * Имена файлов берутся из заголовков; совпадения внутри одного экспорта получают " (2)", " (3)"...
     * Существующие файлы с тем же именем перезаписываются (повторный экспорт обновляет заметки).
     */
    fun exportNotes(
        notes: List<ObsidianNote>,
        folder: StorageEntry? = null,
        subfolder: String? = null
    ): List<StorageEntry> {
        val target = if (subfolder != null) {
            storage.ensureDirectory(folder, sanitizeFileName(subfolder))
        } else {
            folder
        }
        val used = HashSet<String>()
        return notes.map { note ->
            val base = sanitizeFileName(note.title.ifBlank { DEFAULT_NOTE_NAME })
            val unique = uniqueName(base, used)
            storage.writeText(target, "$unique.md", ObsidianMarkdownParser.render(note))
        }
    }

    fun deleteNote(entry: StorageEntry): Boolean = storage.delete(entry)

    private fun collect(folder: StorageEntry?, out: MutableList<StorageEntry>, visited: MutableSet<String>) {
        val entries = try {
            storage.list(folder)
        } catch (e: FileStorageException) {
            if (folder == null) throw e else return   // недоступную вложенную папку пропускаем
        }
        for (entry in entries) {
            if (entry.id.isNotEmpty() && !visited.add(entry.id)) continue   // защита от циклов
            if (entry.isDirectory) {
                if (!isHiddenName(entry.name)) collect(entry, out, visited)
            } else if (!isHiddenName(entry.name) && isMarkdownFile(entry.name)) {
                out.add(entry)
            }
        }
    }

    private fun isHiddenName(name: String): Boolean = name.startsWith(".")

    private fun isMarkdownFile(name: String): Boolean =
        name.length > 3 && name.endsWith(".md", ignoreCase = true)

    private fun uniqueName(base: String, used: MutableSet<String>): String {
        var candidate = base
        var index = 2
        // Сравниваем без учёта регистра: на некоторых файловых системах Note.md и note.md — один файл
        while (!used.add(candidate.lowercase())) {
            candidate = "$base ($index)"
            index++
        }
        return candidate
    }

    private fun ensureMdExtension(name: String): String =
        if (name.endsWith(".md", ignoreCase = true)) name else "$name.md"

    companion object {
        const val DEFAULT_NOTE_NAME: String = "Untitled"

        /** Максимальный размер одной заметки — 1 МиБ. */
        const val MAX_NOTE_BYTES: Long = 1L * 1024 * 1024

        /** Максимальная длина имени файла (без расширения), чтобы не упираться в лимиты SAF/ФС. */
        const val MAX_NAME_LENGTH: Int = 80

        /**
         * Безопасное имя файла/папки: запрещённые в ФС и ломающие wiki-ссылки символы
         * заменяются на `_`, управляющие — на пробел; ведущие/хвостовые точки и пробелы убираются.
         */
        fun sanitizeFileName(raw: String, fallback: String = DEFAULT_NOTE_NAME): String {
            val replaced = buildString(raw.length) {
                for (c in raw.trim()) {
                    when {
                        c.code < 0x20 || c.code == 0x7F -> append(' ')
                        c in "\\/:*?\"<>|#^[]" -> append('_')
                        else -> append(c)
                    }
                }
            }
            val cleaned = replaced.replace(Regex("\\s+"), " ").trim().trim('.').trim()
            val limited = if (cleaned.length > MAX_NAME_LENGTH) cleaned.take(MAX_NAME_LENGTH).trim() else cleaned
            if (limited.isEmpty() || limited == "." || limited == "..") return fallback
            return limited
        }
    }
}
