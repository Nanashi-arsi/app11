package com.example.app11.shared.storage

/** Ошибка файлового хранилища: нет доступа, файл не найден, слишком большой и т.п. */
class FileStorageException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Элемент хранилища (файл или папка).
 * [id] непрозрачен для вызывающего кода: на Android это documentId SAF, на iOS — путь.
 */
data class StorageEntry(
    val id: String,
    val name: String,
    val isDirectory: Boolean,
    val size: Long? = null
)

/**
 * Платформенное файловое хранилище для Obsidian-импорта/экспорта.
 *
 * На Android корень — папка, выбранная пользователем через SAF (tree URI);
 * на iOS — папка из UIDocumentPicker (или песочница Documents), см. IosFileStorage.
 * Операции синхронные (как и репозитории); вызывать с IO-диспетчера (Dispatchers.IO / Default).
 * К ежедневнику и игровым данным не привязано — только чтение/запись Markdown-файлов.
 */
interface FileStorage {

    /** Есть ли сейчас доступ к корню (SAF: разрешение на папку ещё действует). */
    fun isAvailable(): Boolean = true

    /** Содержимое папки [parent]; null — корень хранилища. */
    fun list(parent: StorageEntry? = null): List<StorageEntry>

    fun exists(entry: StorageEntry): Boolean

    /** Прочитать файл как UTF-8. Для папок и слишком больших файлов — [FileStorageException]. */
    fun readText(entry: StorageEntry): String

    /** Записать UTF-8-текст в файл [name] внутри [parent] (null — корень). Существующий файл перезаписывается. */
    fun writeText(parent: StorageEntry?, name: String, content: String): StorageEntry

    /** Создать папку [name] внутри [parent] (null — корень). */
    fun createDirectory(parent: StorageEntry?, name: String): StorageEntry

    /** Удалить файл или папку (папка — со всем содержимым). true — если удалено. */
    fun delete(entry: StorageEntry): Boolean

    /** Вернуть существующую папку [name] внутри [parent] или создать её. */
    fun ensureDirectory(parent: StorageEntry?, name: String): StorageEntry {
        val existing = list(parent).firstOrNull { it.isDirectory && it.name == name }
        return existing ?: createDirectory(parent, name)
    }
}
