package com.example.app11

/**
 * Совместимость UI: математика игры теперь одна — в :shared (commonMain).
 * Старые импорты `com.example.app11.GameRules` продолжают работать через typealias.
 * Вложенный enum DayStatus через typealias не виден — его импортируют из shared напрямую.
 */
typealias GameRules = com.example.app11.shared.domain.rules.GameRules
