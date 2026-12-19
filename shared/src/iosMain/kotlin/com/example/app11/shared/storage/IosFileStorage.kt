@file:OptIn(ExperimentalForeignApi::class)

package com.example.app11.shared.storage

import kotlinx.cinterop.BooleanVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSNumber
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDomainMask
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.writeToFile

/**
 * iOS-реализация [FileStorage] поверх NSFileManager (Foundation, без сторонних библиотек).
 *
 * [rootPath] — путь к папке, выбранной пользователем в UIDocumentPickerViewController
 * (или file:// URL этой папки). Если null — корнем считается песочница приложения
 * `Documents` (доступна без security-scoped разрешения).
 *
 * Для папок вне песочницы iOS выдаёт security-scoped URL: на время каждой операции
 * вызывается `startAccessingSecurityScopedResource()` / `stopAccessingSecurityScopedResource()`.
 *
 * Все операции блокирующие — вызывать с фонового потока/Dispatchers.Default (как и на Android).
 * [StorageEntry.id] — абсолютный путь файла/папки внутри корня.
 */
class IosFileStorage(
    rootPath: String? = null,
    private val maxReadBytes: Long = DEFAULT_MAX_READ_BYTES
) : FileStorage {

    private val fileManager: NSFileManager = NSFileManager.defaultManager

    private val rootDirectory: String? = normalizeRoot(
        rootPath ?: (NSSearchPathForDirectoriesInDomains(
            NSDocumentDirectory, NSUserDomainMask, true
        ).firstOrNull() as? String)
    )

    private val rootUrl: NSURL? = rootDirectory?.let { NSURL.fileURLWithPath(it) }

    override fun isAvailable(): Boolean {
        val path = rootDirectory ?: return false
        val url = rootUrl ?: return false
        val started = url.startAccessingSecurityScopedResource()
        return try {
            isDirectory(path)
        } catch (e: Exception) {
            false
        } finally {
            if (started) url.stopAccessingSecurityScopedResource()
        }
    }

    override fun list(parent: StorageEntry?): List<StorageEntry> = withRootAccess { root ->
        val dirPath = if (parent == null) root else resolveInsideRoot(parent.id, root)
        if (!isDirectory(dirPath)) {
            throw FileStorageException("Not a folder: ${parent?.name ?: dirPath}")
        }
        val names = try {
            fileManager.contentsOfDirectoryAtPath(dirPath, error = null)
        } catch (e: Exception) {
            throw FileStorageException("Cannot list folder ${parent?.name ?: "/"}", e)
        } ?: throw FileStorageException("Cannot list folder ${parent?.name ?: "/"}")

        names.mapNotNull { raw ->
            val name = raw as? String ?: return@mapNotNull null
            entryFor(joinPath(dirPath, name), name)
        }.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
    }

    override fun exists(entry: StorageEntry): Boolean = try {
        withRootAccess { root ->
            fileManager.fileExistsAtPath(resolveInsideRoot(entry.id, root))
        }
    } catch (e: Exception) {
        false
    }

    override fun readText(entry: StorageEntry): String {
        if (entry.isDirectory) throw FileStorageException("Not a file: ${entry.name}")
        return withRootAccess { root ->
            val path = resolveInsideRoot(entry.id, root)
            val size = fileSize(path) ?: entry.size
            if (size != null && size > maxReadBytes) {
                throw FileStorageException("File ${entry.name} is too large ($size bytes, max $maxReadBytes)")
            }
            val text = NSString.stringWithContentsOfFile(
                path,
                NSUTF8StringEncoding,
                null
            ) ?: throw FileStorageException("Cannot read file ${entry.name}")
            // Файл мог вырасти между проверкой размера и чтением — проверяем ещё раз.
            if (text.encodeToByteArray().size > maxReadBytes) {
                throw FileStorageException("File ${entry.name} is too large (max $maxReadBytes bytes)")
            }
            text
        }
    }

    override fun writeText(parent: StorageEntry?, name: String, content: String): StorageEntry {
        validateName(name, "File")
        return withRootAccess { root ->
            val dirPath = parentDir(parent, root)
            if (!isDirectory(dirPath)) {
                throw FileStorageException("Folder not found: ${parent?.name ?: dirPath}")
            }
            val path = joinPath(dirPath, name)
            if (isDirectory(path)) throw FileStorageException("A folder named $name already exists")
            val ok = (content as NSString).writeToFile(
                path,
                atomically = true,
                encoding = NSUTF8StringEncoding,
                error = null
            )
            if (!ok) throw FileStorageException("Cannot write file $name")
            StorageEntry(
                id = path,
                name = name,
                isDirectory = false,
                size = content.encodeToByteArray().size.toLong()
            )
        }
    }

    override fun createDirectory(parent: StorageEntry?, name: String): StorageEntry {
        validateName(name, "Folder")
        return withRootAccess { root ->
            val dirPath = parentDir(parent, root)
            if (!isDirectory(dirPath)) {
                throw FileStorageException("Folder not found: ${parent?.name ?: dirPath}")
            }
            val path = joinPath(dirPath, name)
            if (isDirectory(path)) throw FileStorageException("Folder $name already exists")
            val ok = fileManager.createDirectoryAtPath(
                path,
                withIntermediateDirectories = true,
                attributes = null,
                error = null
            )
            if (!ok && !isDirectory(path)) throw FileStorageException("Cannot create folder $name")
            StorageEntry(id = path, name = name, isDirectory = true, size = null)
        }
    }

    override fun delete(entry: StorageEntry): Boolean = try {
        withRootAccess { root ->
            val path = resolveInsideRoot(entry.id, root)
            if (!fileManager.fileExistsAtPath(path)) {
                false
            } else {
                fileManager.removeItemAtPath(path, error = null)
            }
        }
    } catch (e: Exception) {
        false
    }

    // ============================ Внутренние помощники ============================

    private fun <T> withRootAccess(block: (String) -> T): T {
        val root = rootDirectory ?: throw FileStorageException("Storage root is not configured")
        val url = rootUrl ?: throw FileStorageException("Storage root is not configured")
        val started = url.startAccessingSecurityScopedResource()
        return try {
            block(root)
        } finally {
            if (started) url.stopAccessingSecurityScopedResource()
        }
    }

    private fun normalizeRoot(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val path = if (raw.startsWith("file://")) NSURL.URLWithString(raw)?.path else raw
        return path?.trimEnd('/')?.ifEmpty { "/" }
    }

    private fun joinPath(dir: String, name: String): String =
        if (dir == "/") "/$name" else "$dir/$name"

    private fun isDirectory(path: String): Boolean = memScoped {
        val dir = alloc<BooleanVar>()
        fileManager.fileExistsAtPath(path, isDirectory = dir.ptr) && dir.value
    }

    private fun fileSize(path: String): Long? {
        val attrs = fileManager.attributesOfItemAtPath(path, error = null) ?: return null
        val size = attrs[NSFileSize] as? NSNumber ?: return null
        return size.longLongValue
    }

    private fun entryFor(path: String, name: String): StorageEntry {
        val dir = isDirectory(path)
        return StorageEntry(
            id = path,
            name = name,
            isDirectory = dir,
            size = if (dir) null else fileSize(path)
        )
    }

    private fun parentDir(parent: StorageEntry?, root: String): String =
        if (parent == null) root else resolveInsideRoot(parent.id, root)

    private fun resolveInsideRoot(path: String, root: String): String {
        if (!isInsideRoot(path, root)) {
            throw FileStorageException("Entry is outside storage root: $path")
        }
        return path
    }

    private fun isInsideRoot(path: String, root: String): Boolean {
        if (path.contains("/../") || path.endsWith("/..")) return false
        return path == root || path.startsWith(if (root == "/") "/" else "$root/")
    }

    private fun validateName(name: String, what: String) {
        if (name.isBlank()) throw FileStorageException("$what name must not be blank")
        if (name == "." || name == ".." || name.contains('/') || name.contains('\u0000')) {
            throw FileStorageException("Invalid $what name: $name")
        }
    }

    companion object {
        const val DEFAULT_MAX_READ_BYTES: Long = 2L * 1024 * 1024
    }
}
