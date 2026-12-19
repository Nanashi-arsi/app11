package com.example.app11.shared.storage

/** Простое in-memory хранилище для commonTest (эмуляция SAF-дерева). */
class InMemoryFileStorage(available: Boolean = true) : FileStorage {

    private class Node(
        val id: String,
        val parentId: String?,
        val name: String,
        val isDirectory: Boolean,
        var content: String
    )

    private var available: Boolean = available
    private val nodes = LinkedHashMap<String, Node>()
    private var nextId = 1

    fun setAvailable(value: Boolean) {
        available = value
    }

    override fun isAvailable(): Boolean = available

    override fun list(parent: StorageEntry?): List<StorageEntry> {
        requireAvailable()
        val parentId = parent?.id
        ensureParent(parentId, parent)
        return nodes.values
            .filter { it.parentId == parentId }
            .map { it.toEntry() }
    }

    override fun exists(entry: StorageEntry): Boolean = nodes.containsKey(entry.id)

    override fun readText(entry: StorageEntry): String {
        requireAvailable()
        val node = nodes[entry.id] ?: throw FileStorageException("No such file: ${entry.name}")
        if (node.isDirectory) throw FileStorageException("Not a file: ${entry.name}")
        return node.content
    }

    override fun writeText(parent: StorageEntry?, name: String, content: String): StorageEntry {
        requireAvailable()
        if (name.isBlank()) throw FileStorageException("File name must not be blank")
        val parentId = parent?.id
        ensureParent(parentId, parent)
        val existing = nodes.values.firstOrNull { it.parentId == parentId && it.name == name }
        if (existing != null) {
            if (existing.isDirectory) throw FileStorageException("Is a folder: $name")
            existing.content = content
            return existing.toEntry()
        }
        val node = Node("id${nextId++}", parentId, name, isDirectory = false, content = content)
        nodes[node.id] = node
        return node.toEntry()
    }

    override fun createDirectory(parent: StorageEntry?, name: String): StorageEntry {
        requireAvailable()
        if (name.isBlank()) throw FileStorageException("Folder name must not be blank")
        val parentId = parent?.id
        ensureParent(parentId, parent)
        val node = Node("id${nextId++}", parentId, name, isDirectory = true, content = "")
        nodes[node.id] = node
        return node.toEntry()
    }

    override fun delete(entry: StorageEntry): Boolean {
        requireAvailable()
        val node = nodes.remove(entry.id) ?: return false
        if (node.isDirectory) removeChildren(node.id)
        return true
    }

    /** Найти элемент по пути от корня, например `"11/День.md"`. */
    fun find(path: String): StorageEntry? {
        var parentId: String? = null
        var current: Node? = null
        for (part in path.split('/').filter { it.isNotEmpty() }) {
            current = nodes.values.firstOrNull { it.parentId == parentId && it.name == part } ?: return null
            parentId = current.id
        }
        return current?.toEntry()
    }

    private fun requireAvailable() {
        if (!available) throw FileStorageException("Storage is not available")
    }

    private fun ensureParent(parentId: String?, parent: StorageEntry?) {
        if (parentId == null) return
        val node = nodes[parentId] ?: throw FileStorageException("No such folder: ${parent?.name}")
        if (!node.isDirectory) throw FileStorageException("Not a folder: ${parent?.name}")
    }

    private fun removeChildren(parentId: String) {
        val children = nodes.values.filter { it.parentId == parentId }
        for (child in children) {
            nodes.remove(child.id)
            if (child.isDirectory) removeChildren(child.id)
        }
    }

    private fun Node.toEntry(): StorageEntry = StorageEntry(
        id = id,
        name = name,
        isDirectory = isDirectory,
        size = if (isDirectory) null else content.encodeToByteArray().size.toLong()
    )
}
