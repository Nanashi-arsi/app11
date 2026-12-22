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
 * диалоги, треки прогресса, отключённые состояния, Canvas и нижняя навигация.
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
    val outlineSubtle: Color = Color(0xFF2A2F39),
    val dialogSurface: Color = DialogSurface,
    val progressTrack: Color = ProgressTrack,
    val progressFillStart: Color = primary,
    val progressFillEnd: Color = blend(primary, Color.White, 0.22f),
    val disabledSurface: Color = DisabledSurface,
    val disabledContent: Color = DisabledContent,
    val snackbarSurface: Color = SnackbarSurface,
    val canvasBackground: Color = blend(background, navigationSurface, 0.35f),
    val canvasDot: Color = blend(surfaceVariant, outline, 0.24f),
    val canvasLine: Color = blend(background, outline, 0.12f),
    val canvasLineMajor: Color = blend(background, outline, 0.24f),
    val canvasCard: Color = blend(surfaceVariant, dialogSurface, 0.25f),
    val canvasCardBorder: Color = blend(outlineSubtle, outline, 0.22f),
    val canvasLink: Color = blend(outline, textSecondary, 0.35f),
    val isLight: Boolean = false
) {
    companion object {
        // Базовые значения темы Default (также используются как fallback).
        val TextPrimary = Color(0xFFF1F3F7)
        val TextSecondary = Color(0xFFA5ADBA)
        val TextTertiary = Color(0xFF8A919C)
        val OnPrimary = Color(0xFF161C23)
        val Success = Color(0xFF70D6A0)
        val Warning = Color(0xFFEBC16D)
        val DisabledSurface = Color(0xFF181B22)
        val DisabledContent = Color(0xFF848B96)
        val ProgressTrack = Color(0xFF2B323D)
        val ProgressFillStart = Color(0xFF68BCEB)
        val ProgressFillEnd = Color(0xFF94DBFF)
        val DialogSurface = Color(0xFF24272F)
        val SnackbarSurface = Color(0xFF2B313B)
        val CanvasBackground = Color(0xFF101318)
        val CanvasDot = Color(0xFF29303A)
        val CanvasLine = Color(0xFF1B2029)
        val CanvasLineMajor = Color(0xFF262D38)
        val CanvasCard = Color(0xFF1C212A)
        val CanvasCardBorder = Color(0xFF303845)
        val CanvasLink = Color(0xFF657181)

        /** Default: чернильный графит и спокойный небесный акцент. */
        val Default = AppColors(
            background = Color(0xFF0F1115),
            surface = Color(0xFF12151A),
            surfaceVariant = Color(0xFF1B1F27),
            onSurface = TextPrimary,
            primary = Color(0xFF82CFFF),
            secondary = Color(0xFF5FB4E5),
            error = ErrorRed,
            outline = TextTertiary,
            navigationSurface = Color(0xFF15181E),
            onPrimary = OnPrimary,
            textSecondary = TextSecondary,
            textTertiary = TextTertiary,
            outlineSubtle = Color(0xFF2A2F39),
            dialogSurface = DialogSurface,
            progressTrack = ProgressTrack,
            progressFillStart = ProgressFillStart,
            progressFillEnd = ProgressFillEnd,
            disabledSurface = DisabledSurface,
            disabledContent = DisabledContent,
            snackbarSurface = SnackbarSurface,
            canvasBackground = CanvasBackground,
            canvasDot = CanvasDot,
            canvasLine = CanvasLine,
            canvasLineMajor = CanvasLineMajor,
            canvasCard = CanvasCard,
            canvasCardBorder = CanvasCardBorder,
            canvasLink = CanvasLink
        )

        /** Ocean: глубокий морской переплёт и прозрачная бирюза. */
        val Ocean = AppColors(
            background = Color(0xFF0B141B),
            surface = Color(0xFF0E1A21),
            surfaceVariant = Color(0xFF142630),
            onSurface = Color(0xFFEAF5F7),
            primary = Color(0xFF63D7E7),
            secondary = Color(0xFF4BB6C9),
            error = ErrorRed,
            outline = Color(0xFF849AA4),
            navigationSurface = Color(0xFF101E26),
            onPrimary = Color(0xFF102027),
            textSecondary = Color(0xFF9FB8C2),
            textTertiary = Color(0xFF849AA4),
            outlineSubtle = Color(0xFF263F49),
            dialogSurface = Color(0xFF1D2E38),
            progressTrack = Color(0xFF1E343E),
            progressFillStart = Color(0xFF57BCCA),
            progressFillEnd = Color(0xFF85E0EC),
            disabledSurface = Color(0xFF11212A),
            disabledContent = Color(0xFF7E949D),
            snackbarSurface = Color(0xFF293B44)
        )

        /** Sunset: сливовые сумерки и мягкий персиково-коралловый акцент. */
        val Sunset = AppColors(
            background = Color(0xFF18131C),
            surface = Color(0xFF1D1620),
            surfaceVariant = Color(0xFF281F2C),
            onSurface = Color(0xFFF7EFF3),
            primary = Color(0xFFFF997A),
            secondary = Color(0xFFD596CC),
            error = ErrorRed,
            outline = Color(0xFF9F8E9D),
            navigationSurface = Color(0xFF211923),
            onPrimary = Color(0xFF261B22),
            textSecondary = Color(0xFFBDA9B9),
            textTertiary = Color(0xFF9F8E9D),
            outlineSubtle = Color(0xFF40313F),
            dialogSurface = Color(0xFF302734),
            progressTrack = Color(0xFF352936),
            progressFillStart = Color(0xFFDF866D),
            progressFillEnd = Color(0xFFFFAF97),
            disabledSurface = Color(0xFF241C28),
            disabledContent = Color(0xFF998896),
            snackbarSurface = Color(0xFF3D3440)
        )

        /** Mono: строгий типографский монохром. */
        val Mono = AppColors(
            background = Color(0xFF0D0D0E),
            surface = Color(0xFF121213),
            surfaceVariant = Color(0xFF1C1C1E),
            onSurface = Color(0xFFF4F4F5),
            primary = Color(0xFFE1E1E5),
            secondary = Color(0xFFB5B5BC),
            error = ErrorRed,
            outline = Color(0xFF909095),
            navigationSurface = Color(0xFF161617),
            onPrimary = Color(0xFF1A1A1B),
            textSecondary = Color(0xFFADADB3),
            textTertiary = Color(0xFF909095),
            outlineSubtle = Color(0xFF303033),
            dialogSurface = Color(0xFF252527),
            progressTrack = Color(0xFF27272A),
            progressFillStart = Color(0xFFC3C3C7),
            progressFillEnd = Color(0xFFE8E8EB),
            disabledSurface = Color(0xFF18181A),
            disabledContent = Color(0xFF8A8A8F),
            snackbarSurface = Color(0xFF323234)
        )

        /** Forest: хвойная обложка и приглушённый лиственный зелёный. */
        val Forest = AppColors(
            background = Color(0xFF101712),
            surface = Color(0xFF131B15),
            surfaceVariant = Color(0xFF1B2A20),
            onSurface = Color(0xFFEBF4ED),
            primary = Color(0xFF83CB95),
            secondary = Color(0xFF66B37C),
            error = ErrorRed,
            outline = Color(0xFF899B8D),
            navigationSurface = Color(0xFF151F18),
            onPrimary = Color(0xFF17221A),
            textSecondary = Color(0xFFA3B8A8),
            textTertiary = Color(0xFF899B8D),
            outlineSubtle = Color(0xFF304337),
            dialogSurface = Color(0xFF233228),
            progressTrack = Color(0xFF27382D),
            progressFillStart = Color(0xFF73B283),
            progressFillEnd = Color(0xFF9ED6AC),
            disabledSurface = Color(0xFF18251C),
            disabledContent = Color(0xFF839587),
            snackbarSurface = Color(0xFF303E34)
        )

        /** Matrix: тёмный нефрит и чистый фосфорный акцент. */
        val Matrix = AppColors(
            background = Color(0xFF080E0B),
            surface = Color(0xFF0A130E),
            surfaceVariant = Color(0xFF112019),
            onSurface = Color(0xFFE5F5E9),
            primary = Color(0xFF6CE69B),
            secondary = Color(0xFF4CC67E),
            error = ErrorRed,
            outline = Color(0xFF7B9986),
            navigationSurface = Color(0xFF0C1711),
            onPrimary = Color(0xFF0E1B14),
            textSecondary = Color(0xFF94B7A1),
            textTertiary = Color(0xFF7B9986),
            outlineSubtle = Color(0xFF254232),
            dialogSurface = Color(0xFF192921),
            progressTrack = Color(0xFF1C3327),
            progressFillStart = Color(0xFF5EC887),
            progressFillEnd = Color(0xFF8CECB1),
            disabledSurface = Color(0xFF0E1B15),
            disabledContent = Color(0xFF759280),
            snackbarSurface = Color(0xFF26352E)
        )

        /** Amber: тёплая состаренная бумага и мягкий янтарь. */
        val Amber = AppColors(
            background = Color(0xFF18140E),
            surface = Color(0xFF1D1811),
            surfaceVariant = Color(0xFF292219),
            onSurface = Color(0xFFF7F0E4),
            primary = Color(0xFFE9B96E),
            secondary = Color(0xFFCFA057),
            error = ErrorRed,
            outline = Color(0xFFA3937C),
            navigationSurface = Color(0xFF211B13),
            onPrimary = Color(0xFF251E14),
            textSecondary = Color(0xFFC1AF94),
            textTertiary = Color(0xFFA3937C),
            outlineSubtle = Color(0xFF463824),
            dialogSurface = Color(0xFF312A21),
            progressTrack = Color(0xFF392E1F),
            progressFillStart = Color(0xFFCCA261),
            progressFillEnd = Color(0xFFEEC88E),
            disabledSurface = Color(0xFF241E16),
            disabledContent = Color(0xFF9C8D77),
            snackbarSurface = Color(0xFF3E372D)
        )

        /** Super: светлая минималистичная тема, открывается за завершение 30-дневного испытания. */
        val Super = AppColors(
            background = Color(0xFFF5F5F7),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFEBEBF0),
            onSurface = Color(0xFF1C1C1E),
            primary = Color(0xFF0066CC),
            secondary = Color(0xFF0056B3),
            error = Color(0xFFC9342B),
            outline = Color(0xFF8E8E93),
            navigationSurface = Color(0xFFFAFAFC),
            onPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFF636366),
            textTertiary = Color(0xFF6E6E73),
            outlineSubtle = Color(0xFFE5E5EA),
            dialogSurface = Color(0xFFFFFFFF),
            progressTrack = Color(0xFFE5E5EA),
            progressFillStart = Color(0xFF007AFF),
            progressFillEnd = Color(0xFF4DA3FF),
            disabledSurface = Color(0xFFECECF0),
            disabledContent = Color(0xFF6E6E73),
            snackbarSurface = Color(0xFFE8E8ED),
            canvasBackground = Color(0xFFF2F2F5),
            canvasDot = Color(0xFFD5D5DA),
            canvasLine = Color(0xFFE6E6EB),
            canvasLineMajor = Color(0xFFD4D4DA),
            canvasCard = Color(0xFFFFFFFF),
            canvasCardBorder = Color(0xFFE0E0E6),
            canvasLink = Color(0xFF8E8E93),
            isLight = true
        )
    }
}
