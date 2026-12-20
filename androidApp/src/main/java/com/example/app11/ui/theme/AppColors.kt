package com.example.app11.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.app11.ui.ErrorRed

/**
 * Токены цветов оформления: одна структура описывает палитру темы.
 * Тема (см. [AppTheme]) собирает MaterialTheme colorScheme из этих значений,
 * поэтому новая тема — это новый набор токенов, а не новая логика.
 */
data class AppColors(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val onSurface: Color,
    val primary: Color,
    val secondary: Color,
    val error: Color,
    val outline: Color
) {
    companion object {
        // Общие для всех тёмных тем поверхности.
        private val Background = Color(0xFF0A0A0A)
        private val Surface = Color(0xFF141414)
        private val SurfaceVariant = Color(0xFF1E1E1E)

        /** Базовая тема (DEFAULT): белый текст, голубой акцент, глубокие тёмные поверхности. */
        val Default = AppColors(
            background = Color(0xFF0F1115),
            surface = Color(0xFF141A22),
            surfaceVariant = Color(0xFF1A2028),
            onSurface = Color.White,
            primary = Color(0xFF7DD3FC),
            secondary = Color(0xFF38BDF8),
            error = ErrorRed,
            outline = Color(0xFF2A3441)
        )

        /** Тема MATRIX: зелёный текст и акцент. */
        val Matrix = AppColors(
            background = Background,
            surface = Surface,
            surfaceVariant = SurfaceVariant,
            onSurface = Color(0xFF00FF00),
            primary = Color(0xFF00FF00),
            secondary = Color(0xFF00CC00),
            error = ErrorRed,
            outline = Color(0xFF00FF00).copy(alpha = 0.45f)
        )

        /** Тема AMBER: янтарный текст и акцент. */
        val Amber = AppColors(
            background = Background,
            surface = Surface,
            surfaceVariant = SurfaceVariant,
            onSurface = Color(0xFFFFB000),
            primary = Color(0xFFFFB000),
            secondary = Color(0xFFCC8F00),
            error = ErrorRed,
            outline = Color(0xFFFFB000).copy(alpha = 0.45f)
        )

        /** Тема OCEAN: глубокий сине-бирюзовый. */
        val Ocean = AppColors(
            background = Color(0xFF021A24),
            surface = Color(0xFF082530),
            surfaceVariant = Color(0xFF0E3440),
            onSurface = Color(0xFFE0F7FA),
            primary = Color(0xFF00E5FF),
            secondary = Color(0xFF00ACC1),
            error = ErrorRed,
            outline = Color(0xFFE0F7FA).copy(alpha = 0.45f)
        )

        /** Тема SUNSET: тёплый оранжево-фиолетовый. */
        val Sunset = AppColors(
            background = Color(0xFF1C1020),
            surface = Color(0xFF25162B),
            surfaceVariant = Color(0xFF31203A),
            onSurface = Color(0xFFFFE0D2),
            primary = Color(0xFFFF7043),
            secondary = Color(0xFFBA68C8),
            error = ErrorRed,
            outline = Color(0xFFFFE0D2).copy(alpha = 0.45f)
        )

        /** Тема MONO: чёрно-белая. */
        val Mono = AppColors(
            background = Color(0xFF000000),
            surface = Color(0xFF121212),
            surfaceVariant = Color(0xFF1E1E1E),
            onSurface = Color(0xFFFFFFFF),
            primary = Color(0xFFE0E0E0),
            secondary = Color(0xFF9E9E9E),
            error = ErrorRed,
            outline = Color(0xFFFFFFFF).copy(alpha = 0.45f)
        )

        /** Тема FOREST: зелёная. */
        val Forest = AppColors(
            background = Color(0xFF0A140C),
            surface = Color(0xFF122015),
            surfaceVariant = Color(0xFF1A2C1E),
            onSurface = Color(0xFFE8F5E9),
            primary = Color(0xFF4CAF50),
            secondary = Color(0xFF2E7D32),
            error = ErrorRed,
            outline = Color(0xFFE8F5E9).copy(alpha = 0.45f)
        )
    }
}
