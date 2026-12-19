package com.example.app11.shared.storage

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import java.io.IOException
import java.io.InputStream

/**
 * Android-реализация [FileStorage] поверх SAF (Storage Access Framework).
 *
 * [treeUri] — папка, выбранная пользователем через `ActivityResultContracts.OpenDocumentTree`
 * (в androidApp, этап 6). Разрешение должно быть сохранено:
 * `contentResolver.takePersistableUriPermission(uri, FLAG_GRANT_READ_URI_PERMISSION or FLAG_GRANT_WRITE_URI_PERMISSION)`.
 *
 * Работает через `DocumentsContract`/`ContentResolver`, без сторонних библиотек (DocumentFile не нужен).
 * Все операции блокирующие — вызывать с IO-диспетчера.
 */
class AndroidFileStorage(
    context: Context,
    private val treeUri: Uri,
    private val maxReadBytes: Long = DEFAULT_MAX_READ_BYTES
) : FileStorage {

    private val resolver: ContentResolver = context.applicationContext.contentResolver
    private val rootDocumentId: String = DocumentsContract.getTreeDocumentId(treeUri)

    /** Доступ есть, если корневую папку дерева сейчас можно прочитать. */
    override fun isAvailable(): Boolean = try {
        resolver.query(
            documentUri(rootDocumentId),
            arrayOf(Document.COLUMN_DOCUMENT_ID),
            null, null, null
        )?.use { it.moveToFirst() } == true
    } catch (e: Exception) {
        false
    }

    override fun list(parent: StorageEntry?): List<StorageEntry> {
        val parentId = parent?.id ?: rootDocumentId
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
        val projection = arrayOf(
            Document.COLUMN_DOCUMENT_ID,
            Document.COLUMN_DISPLAY_NAME,
            Document.COLUMN_MIME_TYPE,
            Document.COLUMN_SIZE
        )
        val result = ArrayList<StorageEntry>()
        try {
            val cursor = resolver.query(childrenUri, projection, null, null, null)
                ?: throw FileStorageException("Cannot list folder $parentId")
            cursor.use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0) ?: continue
                    val name = c.getString(1) ?: continue
                    val mime = c.getString(2)
                    val size = if (c.isNull(3)) null else c.getLong(3)
                    result.add(StorageEntry(id, name, isDirectory = mime == Document.MIME_TYPE_DIR, size = size))
                }
            }
        } catch (e: FileStorageException) {
            throw e
        } catch (e: SecurityException) {
            throw FileStorageException("No access to folder $parentId", e)
        } catch (e: Exception) {
            throw FileStorageException("Cannot list folder $parentId", e)
        }
        return result.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
    }

    override fun exists(entry: StorageEntry): Boolean = try {
        resolver.query(
            documentUri(entry.id),
            arrayOf(Document.COLUMN_DOCUMENT_ID),
            null, null, null
        )?.use { it.moveToFirst() } == true
    } catch (e: Exception) {
        false
    }

    override fun readText(entry: StorageEntry): String {
        if (entry.isDirectory) throw FileStorageException("Not a file: ${entry.name}")
        val size = entry.size
        if (size != null && size > maxReadBytes) {
            throw FileStorageException("File ${entry.name} is too large ($size bytes, max $maxReadBytes)")
        }
        try {
            val input = resolver.openInputStream(documentUri(entry.id))
                ?: throw FileStorageException("Cannot open file ${entry.name}")
            input.use { stream ->
                val bytes = readLimited(stream, maxReadBytes, entry.name)
                return bytes.decodeToString()
            }
        } catch (e: FileStorageException) {
            throw e
        } catch (e: SecurityException) {
            throw FileStorageException("No access to file ${entry.name}", e)
        } catch (e: IOException) {
            throw FileStorageException("Cannot read file ${entry.name}", e)
        }
    }

    override fun writeText(parent: StorageEntry?, name: String, content: String): StorageEntry {
        if (name.isBlank()) throw FileStorageException("File name must not be blank")
        val parentId = parent?.id ?: rootDocumentId
        val bytes = content.encodeToByteArray()
        try {
            val existing = list(parent).firstOrNull { !it.isDirectory && it.name == name }
            if (existing != null) {
                // "wt" — усечь и записать; некоторые провайдеры его не поддерживают
                val out = try {
                    resolver.openOutputStream(documentUri(existing.id), "wt")
                } catch (e: Exception) {
                    null
                }
                if (out != null) {
                    out.use { it.write(bytes) }
                    return existing.copy(size = bytes.size.toLong())
                }
                // Фолбэк: удалить старый документ и создать заново
                DocumentsContract.deleteDocument(resolver, documentUri(existing.id))
            }
            val newUri = DocumentsContract.createDocument(
                resolver, documentUri(parentId), MIME_MARKDOWN, name
            ) ?: throw FileStorageException("Cannot create file $name")
            val newOut = resolver.openOutputStream(newUri, "wt")
                ?: throw FileStorageException("Cannot open created file $name for writing")
            newOut.use { it.write(bytes) }
            return StorageEntry(
                id = DocumentsContract.getDocumentId(newUri),
                name = name,
                isDirectory = false,
                size = bytes.size.toLong()
            )
        } catch (e: FileStorageException) {
            throw e
        } catch (e: SecurityException) {
            throw FileStorageException("No access to write $name", e)
        } catch (e: IOException) {
            throw FileStorageException("Cannot write file $name", e)
        } catch (e: IllegalArgumentException) {
            throw FileStorageException("Cannot write file $name", e)
        } catch (e: IllegalStateException) {
            throw FileStorageException("Cannot write file $name", e)
        }
    }

    override fun createDirectory(parent: StorageEntry?, name: String): StorageEntry {
        if (name.isBlank()) throw FileStorageException("Folder name must not be blank")
        val parentId = parent?.id ?: rootDocumentId
        try {
            val uri = DocumentsContract.createDocument(
                resolver, documentUri(parentId), Document.MIME_TYPE_DIR, name
            ) ?: throw FileStorageException("Cannot create folder $name")
            return StorageEntry(
                id = DocumentsContract.getDocumentId(uri),
                name = name,
                isDirectory = true,
                size = null
            )
        } catch (e: FileStorageException) {
            throw e
        } catch (e: SecurityException) {
            throw FileStorageException("No access to create folder $name", e)
        } catch (e: Exception) {
            throw FileStorageException("Cannot create folder $name", e)
        }
    }

    override fun delete(entry: StorageEntry): Boolean = try {
        DocumentsContract.deleteDocument(resolver, documentUri(entry.id))
    } catch (e: SecurityException) {
        throw FileStorageException("No access to delete ${entry.name}", e)
    } catch (e: Exception) {
        false
    }

    private fun documentUri(documentId: String): Uri =
        DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)

    private fun readLimited(stream: InputStream, limit: Long, name: String): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0L
        while (true) {
            val read = stream.read(buffer)
            if (read < 0) break
            total += read
            if (total > limit) throw FileStorageException("File $name is too large (max $limit bytes)")
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    companion object {
        const val MIME_MARKDOWN: String = "text/markdown"
        const val DEFAULT_MAX_READ_BYTES: Long = 2L * 1024 * 1024
    }
}
