package com.example.app11.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.app11.GameRules

/** Текущие токены активной темы для кастомной отрисовки (Canvas, прогресс, диалоги). */
val LocalAppColors = staticCompositionLocalOf { AppColors.Default }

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
    GameRules.THEME_SUPER -> AppColors.Super
    GameRules.THEME_DEFAULT -> AppColors.Default
    else -> AppColors.Default
}

/**
 * Точка входа дизайн-системы: собирает MaterialTheme (все роли colorScheme,
 * типографика, формы) и пробрасывает [LocalAppColors] из токенов по themeId.
 */
@Composable
fun AppTheme(themeId: String, content: @Composable () -> Unit) {
    val colors = appColorsFor(themeId)
    val scheme = if (colors.isLight) {
        lightColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            primaryContainer = blend(colors.surfaceVariant, colors.primary, 0.14f),
            onPrimaryContainer = colors.onSurface,
            secondary = colors.secondary,
            onSecondary = colors.onPrimary,
            secondaryContainer = blend(colors.surfaceVariant, colors.secondary, 0.14f),
            onSecondaryContainer = colors.onSurface,
            background = colors.background,
            onBackground = colors.onSurface,
            surface = colors.surface,
            onSurface = colors.onSurface,
            surfaceVariant = colors.surfaceVariant,
            onSurfaceVariant = colors.textSecondary,
            surfaceContainerLowest = colors.surface,
            surfaceContainerLow = colors.background,
            surfaceContainer = colors.navigationSurface,
            surfaceContainerHigh = colors.surfaceVariant,
            surfaceContainerHighest = colors.dialogSurface,
            outline = colors.outline,
            outlineVariant = colors.outlineSubtle,
            inverseSurface = colors.snackbarSurface,
            inverseOnSurface = colors.onSurface,
            inversePrimary = colors.primary,
            error = colors.error,
            onError = Color.White
        )
    } else {
        darkColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            primaryContainer = blend(colors.surfaceVariant, colors.primary, 0.16f),
            onPrimaryContainer = colors.onSurface,
            secondary = colors.secondary,
            onSecondary = colors.onPrimary,
            secondaryContainer = blend(colors.surfaceVariant, colors.secondary, 0.18f),
            onSecondaryContainer = colors.onSurface,
            background = colors.background,
            onBackground = colors.onSurface,
            surface = colors.surface,
            onSurface = colors.onSurface,
            surfaceVariant = colors.surfaceVariant,
            onSurfaceVariant = colors.textSecondary,
            surfaceContainerLowest = colors.background,
            surfaceContainerLow = colors.surface,
            surfaceContainer = colors.navigationSurface,
            surfaceContainerHigh = colors.surfaceVariant,
            surfaceContainerHighest = colors.dialogSurface,
            outline = colors.outline,
            outlineVariant = colors.outlineSubtle,
            inverseSurface = colors.snackbarSurface,
            inverseOnSurface = colors.onSurface,
            inversePrimary = colors.primary,
            error = colors.error,
            onError = Color(0xFF2B0B0B)
        )
    }
    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
