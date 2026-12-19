package com.example.app11.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import com.example.app11.GameRules

/**
 * Цветовые токены темы по её идентификатору из GameRules.
 * Неизвестный id безопасно откатывается на базовую тему.
 */
fun appColorsFor(themeId: String): AppColors = when (themeId) {
    GameRules.THEME_MATRIX -> AppColors.Matrix
    GameRules.THEME_AMBER -> AppColors.Amber
    GameRules.THEME_OCEAN -> AppColors.Ocean
    GameRules.THEME_SUNSET -> AppColors.Sunset
    GameRules.THEME_MONO -> AppColors.Mono
    GameRules.THEME_FOREST -> AppColors.Forest
    GameRules.THEME_DEFAULT -> AppColors.Default
    else -> AppColors.Default
}

/**
 * Точка входа дизайн-системы: собирает MaterialTheme (цвета, типографика, формы)
 * из токенов по themeId. Существующие экраны продолжают работать с тем же
 * набором идентификаторов тем, что и раньше.
 */
@Composable
fun AppTheme(themeId: String, content: @Composable () -> Unit) {
    val colors = appColorsFor(themeId)
    val scheme = darkColorScheme(
        primary = colors.primary,
        onPrimary = colors.background,
        secondary = colors.secondary,
        background = colors.background,
        onBackground = colors.onSurface,
        surface = colors.surface,
        onSurface = colors.onSurface,
        surfaceVariant = colors.surfaceVariant,
        onSurfaceVariant = colors.onSurface.copy(alpha = 0.7f),
        outline = colors.outline,
        primaryContainer = colors.surfaceVariant,
        onPrimaryContainer = colors.onSurface,
        secondaryContainer = colors.onSurface.copy(alpha = 0.2f),
        onSecondaryContainer = colors.onSurface,
        inverseSurface = colors.surfaceVariant,
        inverseOnSurface = colors.onSurface,
        error = colors.error
    )
    MaterialTheme(
        colorScheme = scheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
