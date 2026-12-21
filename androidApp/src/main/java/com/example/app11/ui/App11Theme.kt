package com.example.app11.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import com.example.app11.GameRules
import com.example.app11.data.Branch
import com.example.app11.data.TaskType

// ===================== Цвета оформления =====================
// Цвета — это внешний вид, поэтому лежат в UI, а не в GameRules.

/** Цвет рамки дейлика по типу. */
fun taskColor(type: TaskType): Color = when (type) {
    TaskType.EASY -> Color(0xFF2EAD5B)    // зелёный
    TaskType.MEDIUM -> Color(0xFFE8B100)  // жёлтый
    TaskType.HARD -> Color(0xFFE5484D)    // красный
}

val ChallengeColor = Color(0xFFB46BFF)    // фиолетовый: «невозможный дейлик»
val ErrorRed = Color(0xFFFF3B30)          // красный для «системной ошибки»

/** Цвет ветви дерева. */
fun branchColor(b: Branch): Color = when (b) {
    Branch.SPORT -> Color(0xFFEBA36C)
    Branch.STUDY -> Color(0xFF78ABF5)
    Branch.HOBBY -> Color(0xFFDC86B1)
    Branch.BOOKS -> Color(0xFF59C5A8)
}

// ===================== Моноширинная типографика =====================
/** Берём стандартные стили Material и меняем только шрифт на «консольный». */
private fun monoTypography(): Typography {
    val d = Typography()
    fun TextStyle.mono() = copy(fontFamily = FontFamily.Monospace)
    return Typography(
        displayLarge = d.displayLarge.mono(), displayMedium = d.displayMedium.mono(),
        displaySmall = d.displaySmall.mono(),
        headlineLarge = d.headlineLarge.mono(), headlineMedium = d.headlineMedium.mono(),
        headlineSmall = d.headlineSmall.mono(),
        titleLarge = d.titleLarge.mono(), titleMedium = d.titleMedium.mono(),
        titleSmall = d.titleSmall.mono(),
        bodyLarge = d.bodyLarge.mono(), bodyMedium = d.bodyMedium.mono(),
        bodySmall = d.bodySmall.mono(),
        labelLarge = d.labelLarge.mono(), labelMedium = d.labelMedium.mono(),
        labelSmall = d.labelSmall.mono()
    )
}

// ===================== Сама тема =====================
private val Background = Color(0xFF0A0A0A)   // тёмный фон у всех тем
private val Surface = Color(0xFF141414)
private val SurfaceVariant = Color(0xFF1E1E1E)

/**
 * Тема приложения. themeId приходит из базы (UserProgress.activeTheme):
 *   "DEFAULT" — белый текст, "MATRIX" — #00FF00, "AMBER" — #FFB000.
 * Игрок выбрал другую тему → значение в Room изменилось → интерфейс перекрасился сам.
 */
@Composable
fun App11Theme(themeId: String, content: @Composable () -> Unit) {
    val text: Color
    val accent: Color
    when (themeId) {
        GameRules.THEME_MATRIX -> { text = Color(0xFF00FF00); accent = Color(0xFF00FF00) }
        GameRules.THEME_AMBER -> { text = Color(0xFFFFB000); accent = Color(0xFFFFB000) }
        else -> { text = Color.White; accent = Color(0xFF7DD3FC) }   // DEFAULT
    }

    val colors = darkColorScheme(
        primary = accent, onPrimary = Background,
        background = Background, onBackground = text,
        surface = Surface, onSurface = text,
        surfaceVariant = SurfaceVariant, onSurfaceVariant = text.copy(alpha = 0.7f),
        outline = text.copy(alpha = 0.45f),
        primaryContainer = SurfaceVariant, onPrimaryContainer = text,
        secondaryContainer = text.copy(alpha = 0.2f), onSecondaryContainer = text,
        inverseSurface = SurfaceVariant, inverseOnSurface = text,   // цвета Snackbar
        error = ErrorRed
    )
    MaterialTheme(colorScheme = colors, typography = monoTypography(), content = content)
}
