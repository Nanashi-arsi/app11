package com.example.app11.shared.obsidian

/**
 * Разобранная Obsidian-заметка (Markdown).
 *
 * [frontmatter] — скалярные поля YAML-шапки (ключи `tags`/`tag` сюда не попадают,
 * они нормализуются в [tags]); списки, кроме тегов, склеиваются через ", ".
 * [title] — из frontmatter `title`, иначе первый заголовок `# H1`, иначе имя файла без `.md`.
 * [links] — цели wiki-ссылок `[[Цель]]`, `[[Цель|алиас]]`, `[[Цель#якорь]]`, `![[вложение]]`.
 * [externalLinks] — URL обычных Markdown-ссылок `[текст](url)`.
 * [body] — Markdown без frontmatter (как есть, с сохранением переводов строк).
 */
data class ObsidianNote(
    val title: String = "",
    val frontmatter: Map<String, String> = emptyMap(),
    val tags: List<String> = emptyList(),
    val links: List<String> = emptyList(),
    val externalLinks: List<String> = emptyList(),
    val body: String = ""
)
