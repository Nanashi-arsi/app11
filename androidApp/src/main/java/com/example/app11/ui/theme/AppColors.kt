package com.example.app11.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.app11.ui.ErrorRed

/**
 * Токены цветов оформления: одна структура описывает палитру темы.
 * Тема (см. [AppTheme]) собирает MaterialTheme colorScheme из этих значений,
 * поэтому новая тема — это новый набор токенов, а не новая логика.
 *
 * Семантические роли контента (текст, отключённые состояния, трек прогресса)
 * общие для всех тем: акцент темы окрашивает только интерактивные элементы.
 */
/**
 * Мягкая заливка поверх базы: доля [fraction] акцента [accent] в цвете [base].
 * Сплошной цвет без прозрачности — для тонких подложек карточек.
 */
fun blend(base: Color, accent: Color, fraction: Float): Color = Color(
    red = base.red + (accent.red - base.red) * fraction,
    green = base.green + (accent.green - base.green) * fraction,
    blue = base.blue + (accent.blue - base.blue) * fraction,
    alpha = base.alpha
)

data class AppColors(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val onSurface: Color,
    val primary: Color,
    val secondary: Color,
    val error: Color,
    val outline: Color,
    val navigationSurface: Color
) {
    companion object {
        // Семантические роли контента — общие для всех тем.
        val TextPrimary = Color(0xFFF1F3F7)
        val TextSecondary = Color(0xFFA5ADBA)
        val TextTertiary = Color(0xFF8993A3)
        val OnPrimary = Color(0xFF102331)
        val Success = Color(0xFF70D6A0)
        val Warning = Color(0xFFEBC16D)
        val DisabledSurface = Color(0xFF252A33)
        val DisabledContent = Color(0xFF8D96A5)
        val ProgressTrack = Color(0xFF2B323D)
        val ProgressFillStart = Color(0xFF68BCEB)
        val ProgressFillEnd = Color(0xFF94DBFF)
        val DialogSurface = Color(0xFF222630)

        // Общие для всех тёмных тем поверхности.
        private val Background = Color(0xFF0A0A0A)
        private val Surface = Color(0xFF141414)
        private val SurfaceVariant = Color(0xFF1E1E1E)

        /** Базовая тема (DEFAULT): нейтральный текст, голубой акцент, глубокие тёмные поверхности. */
        val Default = AppColors(
            background = Color(0xFF0F1115),
            surface = Color(0xFF12161C),
            surfaceVariant = Color(0xFF1B1F27),
            onSurface = TextPrimary,
            primary = Color(0xFF82CFFF),
            secondary = Color(0xFF38BDF8),
            error = ErrorRed,
            outline = TextTertiary,
            navigationSurface = Color(0xFF15181E)
        )

        /** Тема MATRIX: зелёный акцент. */
        val Matrix = AppColors(
            background = Background,
            surface = Surface,
            surfaceVariant = SurfaceVariant,
            onSurface = TextPrimary,
            primary = Color(0xFF00FF00),
            secondary = Color(0xFF00CC00),
            error = ErrorRed,
            outline = TextTertiary,
            navigationSurface = Surface
        )

        /** Тема AMBER: янтарный акцент. */
        val Amber = AppColors(
            background = Background,
            surface = Surface,
            surfaceVariant = SurfaceVariant,
            onSurface = TextPrimary,
            primary = Color(0xFFFFB000),
            secondary = Color(0xFFCC8F00),
            error = ErrorRed,
            outline = TextTertiary,
            navigationSurface = Surface
        )

        /** Тема OCEAN: глубокий сине-бирюзовый. */
        val Ocean = AppColors(
            background = Color(0xFF021A24),
            surface = Color(0xFF082530),
            surfaceVariant = Color(0xFF0E3440),
            onSurface = TextPrimary,
            primary = Color(0xFF00E5FF),
            secondary = Color(0xFF00ACC1),
            error = ErrorRed,
            outline = TextTertiary,
            navigationSurface = Color(0xFF082530)
        )

        /** Тема SUNSET: тёплый оранжево-фиолетовый. */
        val Sunset = AppColors(
            background = Color(0xFF1C1020),
            surface = Color(0xFF25162B),
            surfaceVariant = Color(0xFF31203A),
            onSurface = TextPrimary,
            primary = Color(0xFFFF7043),
            secondary = Color(0xFFBA68C8),
            error = ErrorRed,
            outline = TextTertiary,
            navigationSurface = Color(0xFF25162B)
        )

        /** Тема MONO: чёрно-белая. */
        val Mono = AppColors(
            background = Color(0xFF000000),
            surface = Color(0xFF121212),
            surfaceVariant = Color(0xFF1E1E1E),
            onSurface = TextPrimary,
            primary = Color(0xFFE0E0E0),
            secondary = Color(0xFF9E9E9E),
            error = ErrorRed,
            outline = TextTertiary,
            navigationSurface = Color(0xFF121212)
        )

        /** Тема FOREST: зелёная. */
        val Forest = AppColors(
            background = Color(0xFF0A140C),
            surface = Color(0xFF122015),
            surfaceVariant = Color(0xFF1A2C1E),
            onSurface = TextPrimary,
            primary = Color(0xFF4CAF50),
            secondary = Color(0xFF2E7D32),
            error = ErrorRed,
            outline = TextTertiary,
            navigationSurface = Color(0xFF122015)
        )
    }
}
