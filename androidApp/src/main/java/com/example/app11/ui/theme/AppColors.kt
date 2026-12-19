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
        // Общие для всех тёмных тем поверхности (как в App11Theme).
        private val Background = Color(0xFF0A0A0A)
        private val Surface = Color(0xFF141414)
        private val SurfaceVariant = Color(0xFF1E1E1E)

        /** Базовая тема (DEFAULT): белый текст, голубой акцент. */
        val Default = AppColors(
            background = Background,
            surface = Surface,
            surfaceVariant = SurfaceVariant,
            onSurface = Color.White,
            primary = Color(0xFF7DD3FC),
            secondary = Color(0xFF38BDF8),
            error = ErrorRed,
            outline = Color.White.copy(alpha = 0.45f)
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
    }
}
