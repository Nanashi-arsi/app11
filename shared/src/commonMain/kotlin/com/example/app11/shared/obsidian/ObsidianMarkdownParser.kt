package com.example.app11.shared.obsidian

/**
 * Чистый Markdown-парсер Obsidian-заметок (без платформенных зависимостей).
 *
 * Поддерживает:
 *  - YAML frontmatter в начале файла (`---` ... `---`): скаляры `key: value`,
 *    инлайн-списки `key: [a, b]`, блочные списки `key:` + `- item`, кавычки и комментарии;
 *  - теги: из frontmatter (`tags` / `tag`, строкой или списком) и инлайн `#тег` в теле;
 *  - ссылки: wiki `[[Цель]]`, `[[Цель|алиас]]`, `[[Цель#якорь]]`, `![[вложение]]`
 *    и обычные Markdown-ссылки `[текст](url)` (картинки `![...](...)` не считаются ссылками);
 *  - код (блоки ``` / ~~~ и инлайн `...`) исключается из поиска тегов, ссылок и заголовка.
 *
 * Сущности домена «11» парсер не знает — это самостоятельный слой для Obsidian-импорта/экспорта.
 */
object ObsidianMarkdownParser {

    private val YAML_KEYWORDS = setOf("true", "false", "null", "~", "yes", "no", "on", "off")

    /**
     * Разобрать Markdown. [fileName] используется как запасной вариант заголовка
     * (имя файла без `.md`), если нет frontmatter `title` и заголовка `# H1`.
     */
    fun parse(markdown: String, fileName: String? = null): ObsidianNote {
        val normalized = markdown.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')
        val split = splitFrontmatter(normalized)
        val fm = parseFrontmatter(split.frontmatterLines)
        val body = split.body
        val stripped = stripCode(body)

        val tags = ArrayList<String>()
        fm.tags.forEach { addTag(tags, it) }
        extractInlineTags(stripped, tags)

        val links = ArrayList<String>()
        extractWikiLinks(stripped, links)
        val externalLinks = ArrayList<String>()
        extractMarkdownLinks(stripped, externalLinks)

        val title = fm.fields["title"]?.takeIf { it.isNotBlank() }
            ?: firstHeading(body, stripped)
            ?: fileName?.let { fileNameToTitle(it) }
            ?: ""

        return ObsidianNote(
            title = title.trim(),
            frontmatter = fm.fields,
            tags = tags,
            links = links,
            externalLinks = externalLinks,
            body = body
        )
    }

    /**
     * Собрать Markdown обратно. Пишет frontmatter только если есть поля или теги;
     * `title` — производное поле и само в шапку не добавляется (при импорте берётся из имени файла).
     */
    fun render(note: ObsidianNote): String {
        val sb = StringBuilder()
        val fields = note.frontmatter.filterKeys { it != "tags" && it != "tag" }
        if (fields.isNotEmpty() || note.tags.isNotEmpty()) {
            sb.append("---\n")
            for ((key, value) in fields) {
                sb.append(key).append(": ").append(yamlScalar(value)).append('\n')
            }
            if (note.tags.isNotEmpty()) {
                sb.append("tags: [")
                sb.append(note.tags.joinToString(", ") { yamlScalar(it) })
                sb.append("]\n")
            }
            sb.append("---\n")
        }
        sb.append(note.body)
        return sb.toString()
    }

    // ======================= Frontmatter =======================

    private class Split(val frontmatterLines: List<String>, val body: String)

    private class Frontmatter(val fields: Map<String, String>, val tags: List<String>)

    private fun splitFrontmatter(text: String): Split {
        val lines = text.split('\n')
        if (lines.isEmpty() || lines[0].trim() != "---") return Split(emptyList(), text)
        var close = -1
        for (i in 1 until lines.size) {
            val t = lines[i].trim()
            if (t == "---" || t == "...") {
                close = i
                break
            }
        }
        // Незакрытая шапка — считаем это обычным текстом
        if (close == -1) return Split(emptyList(), text)
        return Split(lines.subList(1, close), lines.subList(close + 1, lines.size).joinToString("\n"))
    }

    private fun parseFrontmatter(lines: List<String>): Frontmatter {
        val scalars = LinkedHashMap<String, String>()
        val lists = LinkedHashMap<String, MutableList<String>>()
        var pendingListKey: String? = null

        fun finishPendingList() {
            val key = pendingListKey ?: return
            val items = lists[key]
            if (items.isNullOrEmpty()) {
                lists.remove(key)
                scalars[key] = ""
            } else if (key != "tags" && key != "tag") {
                scalars[key] = items.joinToString(", ")
            }
            pendingListKey = null
        }

        for (raw in lines) {
            val line = raw.trimEnd()
            val trimmed = line.trimStart()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
            if (trimmed == "-" || trimmed.startsWith("- ")) {
                val key = pendingListKey
                if (key != null) {
                    lists.getOrPut(key) { ArrayList() }.add(unquote(trimmed.removePrefix("-").trim()))
                }
                continue
            }
            val colon = trimmed.indexOf(':')
            if (colon <= 0) continue
            val key = trimmed.substring(0, colon).trim()
            if (key.isEmpty() || !key.all { it.isLetterOrDigit() || it == '_' || it == '-' || it == '.' }) continue
            finishPendingList()
            val rawValue = trimmed.substring(colon + 1).trim()
            when {
                rawValue.isEmpty() -> {
                    lists[key] = ArrayList()
                    pendingListKey = key
                }
                rawValue.startsWith("[") && rawValue.endsWith("]") -> {
                    val inner = rawValue.substring(1, rawValue.length - 1).trim()
                    val items = if (inner.isEmpty()) emptyList() else splitInlineList(inner)
                    if (key == "tags" || key == "tag") {
                        lists[key] = items.toMutableList()
                    } else {
                        scalars[key] = items.joinToString(", ")
                    }
                }
                else -> scalars[key] = unquote(rawValue)
            }
        }
        finishPendingList()

        val tags = ArrayList<String>()
        for (tagKey in listOf("tags", "tag")) {
            lists.remove(tagKey)?.forEach { raw -> splitTagValue(raw).forEach { addTag(tags, it) } }
            scalars.remove(tagKey)?.let { raw -> splitTagValue(raw).forEach { addTag(tags, it) } }
        }
        return Frontmatter(scalars, tags)
    }

    private fun splitInlineList(inner: String): List<String> {
        val items = ArrayList<String>()
        val sb = StringBuilder()
        var quote: Char? = null
        var i = 0
        while (i < inner.length) {
            val c = inner[i]
            if (quote != null) {
                if (c == '\\' && quote == '"' && i + 1 < inner.length) {
                    sb.append(c).append(inner[i + 1])
                    i += 2
                    continue
                }
                if (c == quote) quote = null
                sb.append(c)
            } else when {
                c == '"' || c == '\'' -> {
                    quote = c
                    sb.append(c)
                }
                c == ',' -> {
                    items.add(unquote(sb.toString().trim()))
                    sb.clear()
                }
                else -> sb.append(c)
            }
            i++
        }
        if (sb.isNotBlank()) items.add(unquote(sb.toString().trim()))
        return items.filter { it.isNotEmpty() }
    }

    private fun unquote(value: String): String {
        val v = value.trim()
        if (v.length >= 2) {
            if (v.first() == '"' && v.last() == '"') {
                val inner = v.substring(1, v.length - 1)
                val sb = StringBuilder(inner.length)
                var i = 0
                while (i < inner.length) {
                    val c = inner[i]
                    if (c == '\\' && i + 1 < inner.length) {
                        when (inner[i + 1]) {
                            '"' -> { sb.append('"'); i += 2 }
                            '\\' -> { sb.append('\\'); i += 2 }
                            'n' -> { sb.append('\n'); i += 2 }
                            't' -> { sb.append('\t'); i += 2 }
                            'r' -> { sb.append('\r'); i += 2 }
                            else -> { sb.append(c); i++ }
                        }
                    } else {
                        sb.append(c)
                        i++
                    }
                }
                return sb.toString()
            }
            if (v.first() == '\'' && v.last() == '\'') {
                return v.substring(1, v.length - 1).replace("''", "'")
            }
        }
        return v
    }

    private fun splitTagValue(raw: String): List<String> =
        raw.split(',', ' ', '\t', '\n').map { it.trim() }.filter { it.isNotEmpty() }

    private fun addTag(out: MutableList<String>, raw: String) {
        val tag = raw.trim().trimStart('#').trim().trimEnd('/')
        if (tag.isEmpty() || tag.any { it.isWhitespace() }) return
        if (tag !in out) out.add(tag)
    }

    // ======================= Код =======================

    /** Заменить блоки кода и инлайн-код на пробелы, сохранив переводы строк и длину строк. */
    private fun stripCode(text: String): String {
        val out = StringBuilder(text.length)
        val lines = text.split('\n')
        var inFence = false
        var fenceChar = ' '
        var fenceLen = 0
        for ((idx, line) in lines.withIndex()) {
            val trimmed = line.trimStart()
            var isFenceLine = false
            if (!inFence) {
                var n = 0
                while (n < trimmed.length && (trimmed[n] == '`' || trimmed[n] == '~')) n++
                if (n >= 3) {
                    val ch = trimmed[0]
                    // Для ``` информационная строка не должна содержать бэктиков
                    val info = trimmed.substring(n)
                    if (!(ch == '`' && '`' in info)) {
                        inFence = true
                        fenceChar = ch
                        fenceLen = n
                        isFenceLine = true
                    }
                }
            } else {
                var n = 0
                while (n < trimmed.length && trimmed[n] == fenceChar) n++
                if (n >= fenceLen && trimmed.substring(n).isBlank()) {
                    inFence = false
                    isFenceLine = true
                }
            }
            if (idx > 0) out.append('\n')
            if (inFence || isFenceLine) {
                repeat(line.length) { out.append(' ') }
            } else {
                out.append(stripInlineCode(line))
            }
        }
        return out.toString()
    }

    private fun stripInlineCode(line: String): String {
        if ('`' !in line) return line
        val out = StringBuilder(line.length)
        var i = 0
        while (i < line.length) {
            if (line[i] == '`') {
                var n = 0
                while (i + n < line.length && line[i + n] == '`') n++
                val delimiter = "`".repeat(n)
                val end = line.indexOf(delimiter, i + n)
                if (end == -1) {
                    out.append(delimiter)
                    i += n
                } else {
                    repeat(end + n - i) { out.append(' ') }
                    i = end + n
                }
            } else {
                out.append(line[i])
                i++
            }
        }
        return out.toString()
    }

    // ======================= Теги =======================

    private fun extractInlineTags(text: String, out: MutableList<String>) {
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (c == '#' && (i == 0 || isTagBoundary(text[i - 1]))) {
                var j = i + 1
                var hasNonDigit = false
                while (j < text.length && isTagChar(text[j])) {
                    if (!text[j].isDigit()) hasNonDigit = true
                    j++
                }
                if (j > i + 1 && hasNonDigit) {
                    addTag(out, text.substring(i + 1, j))
                    i = j
                    continue
                }
            }
            i++
        }
    }

    private fun isTagBoundary(c: Char): Boolean = c.isWhitespace() || c in "([{<\"'*_~"

    private fun isTagChar(c: Char): Boolean = c.isLetterOrDigit() || c == '_' || c == '-' || c == '/'

    // ======================= Ссылки =======================

    private fun extractWikiLinks(text: String, out: MutableList<String>) {
        var i = 0
        while (i < text.length - 1) {
            if (text[i] == '[' && text[i + 1] == '[') {
                val close = text.indexOf("]]", i + 2)
                if (close == -1) break
                val inner = text.substring(i + 2, close)
                if ('\n' !in inner) {
                    val target = inner.substringBefore('|')
                        .substringBefore('#')
                        .trim()
                        .removeSuffix("\\")
                        .trim()
                    if (target.isNotEmpty() && target !in out) out.add(target)
                }
                i = close + 2
            } else {
                i++
            }
        }
    }

    private fun extractMarkdownLinks(text: String, out: MutableList<String>) {
        var i = 0
        while (i < text.length) {
            if (text[i] == '[' && (i + 1 >= text.length || text[i + 1] != '[')) {
                val closeBracket = text.indexOf(']', i + 1)
                if (closeBracket != -1 && closeBracket + 1 < text.length && text[closeBracket + 1] == '(' &&
                    '\n' !in text.substring(i, closeBracket)
                ) {
                    val closeParen = text.indexOf(')', closeBracket + 2)
                    if (closeParen != -1 && '\n' !in text.substring(closeBracket + 2, closeParen)) {
                        val raw = text.substring(closeBracket + 2, closeParen).trim()
                        val url = raw.substringBefore(' ').trim().removePrefix("<").removeSuffix(">")
                        val isImage = i > 0 && text[i - 1] == '!'
                        if (!isImage && url.isNotEmpty() && url !in out) out.add(url)
                        i = closeParen + 1
                        continue
                    }
                }
            }
            i++
        }
    }

    // ======================= Заголовок =======================

    private fun firstHeading(body: String, stripped: String): String? {
        val lines = body.split('\n')
        val codeFree = stripped.split('\n')
        for (idx in lines.indices) {
            if (idx >= codeFree.size) break
            if (codeFree[idx].trimStart().startsWith("# ")) {
                val heading = lines[idx].trimStart().removePrefix("# ").trim()
                if (heading.isNotEmpty()) return heading
            }
        }
        return null
    }

    private fun fileNameToTitle(fileName: String): String? {
        val base = fileName.substringAfterLast('/').substringAfterLast('\\').trim()
        if (base.isEmpty()) return null
        val title = if (base.endsWith(".md", ignoreCase = true)) base.dropLast(3) else base
        return title.ifBlank { null }
    }

    // ======================= Сериализация YAML =======================

    private fun yamlScalar(value: String): String {
        if (value.isEmpty()) return "\"\""
        val needsQuote = value != value.trim() ||
            value.first() in "-?:,[]{}#&*!|>'\"%@`" ||
            value.any { it in ":#[]{},&*!|>'\"%@`\n\t\r" } ||
            value.lowercase() in YAML_KEYWORDS
        if (!needsQuote) return value
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (c in value) {
            when (c) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\t' -> sb.append("\\t")
                '\r' -> sb.append("\\r")
                else -> sb.append(c)
            }
        }
        sb.append('"')
        return sb.toString()
    }
}
