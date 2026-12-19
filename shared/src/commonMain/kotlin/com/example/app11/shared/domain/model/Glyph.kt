package com.example.app11.shared.domain.model

/**
 * Набор минималистичных иконок приложения. Сам рисунок лежит в UI (`GlyphIcon`),
 * а здесь только имена: данные (ветви, ачивки) не должны зависеть от платформы.
 */
enum class Glyph {
    // Навигация
    PLANS, CHARACTER, SETTINGS,
    // Ветви
    SPORT, STUDY, HOBBY, BOOKS,
    // Ачивки
    CHECK, STAR, SPARKLE, DIAMOND, CROWN, TARGET, REPEAT, TREE,
    MOUNTAIN, CHIP, FLAME, CALENDAR, TROPHY, SUN, BOLT, LOCK,
    // Действия в интерфейсе
    PENCIL, TRASH, PLUS, MINUS, BACK, FORWARD, GRID, CLOSE,
    // Заметка Obsidian-хранилища
    NOTE
}
