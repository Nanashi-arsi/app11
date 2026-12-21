package com.example.app11.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.app11.ui.ErrorRed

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

/**
 * Полный набор цветовых токенов одной темы оформления.
 * При переключении темы обновляются поверхности, акценты, текст, контуры,
 * диалоги, треки прогресса, отключённые состояния и нижняя навигация.
 */
data class AppColors(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val onSurface: Color,
    val primary: Color,
    val secondary: Color,
    val error: Color,
    val outline: Color,
    val navigationSurface: Color,
    val onPrimary: Color = OnPrimary,
    val textSecondary: Color = TextSecondary,
    val textTertiary: Color = TextTertiary,
    val outlineSubtle: Color = Color(0xFF2A313D),
    val dialogSurface: Color = DialogSurface,
    val progressTrack: Color = ProgressTrack,
    val progressFillStart: Color = primary,
    val progressFillEnd: Color = blend(primary, Color.White, 0.22f),
    val disabledSurface: Color = DisabledSurface,
    val disabledContent: Color = DisabledContent,
    val snackbarSurface: Color = SnackbarSurface,
    val canvasBackground: Color = blend(background, Color(0xFF101318), 0.35f),
    val canvasDot: Color = blend(surfaceVariant, outline, 0.24f),
    val canvasLine: Color = blend(background, outline, 0.12f),
    val canvasLineMajor: Color = blend(background, outline, 0.24f),
    val canvasCard: Color = blend(surfaceVariant, Color(0xFF1C212A), 0.25f),
    val canvasCardBorder: Color = blend(outlineSubtle, outline, 0.22f),
    val canvasLink: Color = blend(outline, textSecondary, 0.35f)
) {
    companion object {
        // Значения по умолчанию для совместимости со старыми вызовами.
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
        val DialogSurface = Color(0xFF20252E)
        val SnackbarSurface = Color(0xFF2B313B)
        val CanvasBackground = Color(0xFF101318)
        val CanvasDot = Color(0xFF29303A)
        val CanvasLine = Color(0xFF1B2029)
        val CanvasLineMajor = Color(0xFF262D38)
        val CanvasCard = Color(0xFF1C212A)
        val CanvasCardBorder = Color(0xFF303845)
        val CanvasLink = Color(0xFF657181)

        /** Default: спокойный графитовый фон и голубой акцент. */
        val Default = AppColors(
            background = Color(0xFF0F1115),
            surface = Color(0xFF12161C),
            surfaceVariant = Color(0xFF1B1F27),
            onSurface = TextPrimary,
            primary = Color(0xFF82CFFF),
            secondary = Color(0xFF38BDF8),
            error = ErrorRed,
            outline = TextTertiary,
            navigationSurface = Color(0xFF15181E),
            onPrimary = OnPrimary,
            textSecondary = TextSecondary,
            textTertiary = TextTertiary,
            outlineSubtle = Color(0xFF2A313D),
            dialogSurface = DialogSurface,
            progressTrack = ProgressTrack,
            progressFillStart = ProgressFillStart,
            progressFillEnd = ProgressFillEnd,
            disabledSurface = DisabledSurface,
            disabledContent = DisabledContent,
            canvasBackground = CanvasBackground,
            canvasDot = CanvasDot,
            canvasLine = CanvasLine,
            canvasLineMajor = CanvasLineMajor,
            canvasCard = CanvasCard,
            canvasCardBorder = CanvasCardBorder,
            canvasLink = CanvasLink
        )

        /** Ocean: глубокий морской фон и бирюзовый акцент. */
        val Ocean = AppColors(
            background = Color(0xFF07141B),
            surface = Color(0xFF0B1D26),
            surfaceVariant = Color(0xFF112936),
            onSurface = Color(0xFFEAF6F9),
            primary = Color(0xFF56CFE1),
            secondary = Color(0xFF38B2C5),
            error = ErrorRed,
            outline = Color(0xFF7094A0),
            navigationSurface = Color(0xFF0A1922),
            onPrimary = Color(0xFF072229),
            textSecondary = Color(0xFF9BBAC4),
            textTertiary = Color(0xFF7094A0),
            outlineSubtle = Color(0xFF1D3B49),
            dialogSurface = Color(0xFF132B38),
            progressTrack = Color(0xFF1C3644),
            progressFillStart = Color(0xFF3FB8CC),
            progressFillEnd = Color(0xFF80DCE9),
            disabledSurface = Color(0xFF152933),
            disabledContent = Color(0xFF6B8A96),
            snackbarSurface = Color(0xFF183645)
        )

        /** Sunset: тёплый сливовый фон и кораллово-персиковый акцент. */
        val Sunset = AppColors(
            background = Color(0xFF171019),
            surface = Color(0xFF201624),
            surfaceVariant = Color(0xFF2B1E30),
            onSurface = Color(0xFFF6EEF2),
            primary = Color(0xFFFF9B71),
            secondary = Color(0xFFD28CE2),
            error = ErrorRed,
            outline = Color(0xFF97808E),
            navigationSurface = Color(0xFF1B131F),
            onPrimary = Color(0xFF2E150B),
            textSecondary = Color(0xFFBFAAB6),
            textTertiary = Color(0xFF97808E),
            outlineSubtle = Color(0xFF3B2B40),
            dialogSurface = Color(0xFF2D2033),
            progressTrack = Color(0xFF38283F),
            progressFillStart = Color(0xFFE88660),
            progressFillEnd = Color(0xFFFFB796),
            disabledSurface = Color(0xFF2E2233),
            disabledContent = Color(0xFF8E7A88),
            snackbarSurface = Color(0xFF38273E)
        )

        /** Mono: сдержанный нейтральный монохром. */
        val Mono = AppColors(
            background = Color(0xFF0D0D0E),
            surface = Color(0xFF151517),
            surfaceVariant = Color(0xFF1F1F22),
            onSurface = Color(0xFFF4F4F5),
            primary = Color(0xFFE4E4E7),
            secondary = Color(0xFFA1A1AA),
            error = ErrorRed,
            outline = Color(0xFF7D7D86),
            navigationSurface = Color(0xFF121214),
            onPrimary = Color(0xFF141416),
            textSecondary = Color(0xFFA1A1AA),
            textTertiary = Color(0xFF7D7D86),
            outlineSubtle = Color(0xFF2D2D32),
            dialogSurface = Color(0xFF222226),
            progressTrack = Color(0xFF2E2E33),
            progressFillStart = Color(0xFFB8B8BE),
            progressFillEnd = Color(0xFFECECF0),
            disabledSurface = Color(0xFF242428),
            disabledContent = Color(0xFF76767E),
            snackbarSurface = Color(0xFF2B2B30)
        )

        /** Forest: хвойный фон и мягкий мятно-лесной акцент. */
        val Forest = AppColors(
            background = Color(0xFF0B140E),
            surface = Color(0xFF101D15),
            surfaceVariant = Color(0xFF18291E),
            onSurface = Color(0xFFECF4EE),
            primary = Color(0xFF76C893),
            secondary = Color(0xFF52B788),
            error = ErrorRed,
            outline = Color(0xFF76917F),
            navigationSurface = Color(0xFF0E1A12),
            onPrimary = Color(0xFF0D2417),
            textSecondary = Color(0xFF9FB7A7),
            textTertiary = Color(0xFF76917F),
            outlineSubtle = Color(0xFF243A2C),
            dialogSurface = Color(0xFF1B2D21),
            progressTrack = Color(0xFF23372A),
            progressFillStart = Color(0xFF5BB47D),
            progressFillEnd = Color(0xFF9BD9B0),
            disabledSurface = Color(0xFF1B2920),
            disabledContent = Color(0xFF6F8A78),
            snackbarSurface = Color(0xFF22372A)
        )

        /** Matrix: тёмно-изумрудный фон и спокойный зелёный акцент. */
        val Matrix = AppColors(
            background = Color(0xFF08100A),
            surface = Color(0xFF0D1810),
            surfaceVariant = Color(0xFF142519),
            onSurface = Color(0xFFE7F6EC),
            primary = Color(0xFF4ADE80),
            secondary = Color(0xFF22C55E),
            error = ErrorRed,
            outline = Color(0xFF678E75),
            navigationSurface = Color(0xFF0B150E),
            onPrimary = Color(0xFF072111),
            textSecondary = Color(0xFF8FB59C),
            textTertiary = Color(0xFF678E75),
            outlineSubtle = Color(0xFF1F3827),
            dialogSurface = Color(0xFF16281C),
            progressTrack = Color(0xFF1E3426),
            progressFillStart = Color(0xFF34C76A),
            progressFillEnd = Color(0xFF7BEBA3),
            disabledSurface = Color(0xFF18281D),
            disabledContent = Color(0xFF638770),
            snackbarSurface = Color(0xFF1D3324)
        )

        /** Amber: тёплый угольный фон и янтарный акцент. */
        val Amber = AppColors(
            background = Color(0xFF141009),
            surface = Color(0xFF1D170E),
            surfaceVariant = Color(0xFF282013),
            onSurface = Color(0xFFF7F1E6),
            primary = Color(0xFFF4B860),
            secondary = Color(0xFFE09F3E),
            error = ErrorRed,
            outline = Color(0xFF99886B),
            navigationSurface = Color(0xFF18130B),
            onPrimary = Color(0xFF291B05),
            textSecondary = Color(0xFFC1B093),
            textTertiary = Color(0xFF99886B),
            outlineSubtle = Color(0xFF3A2F1E),
            dialogSurface = Color(0xFF2B2215),
            progressTrack = Color(0xFF382D1C),
            progressFillStart = Color(0xFFDF9E43),
            progressFillEnd = Color(0xFFFAD08A),
            disabledSurface = Color(0xFF2A2318),
            disabledContent = Color(0xFF8C7E66),
            snackbarSurface = Color(0xFF362A19)
        )
    }
}
