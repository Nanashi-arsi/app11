package com.example.app11.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily

/** Консольный моноширинный шрифт для ключевых стилей. */
private fun TextStyle.mono() = copy(fontFamily = FontFamily.Monospace)

/**
 * Типографика приложения: переопределяем основные стили Material
 * (titleLarge, titleMedium, bodyMedium, bodySmall, labelSmall), остальные
 * остаются стандартными.
 */
val AppTypography: Typography = run {
    val base = Typography()
    Typography(
        titleLarge = base.titleLarge.mono(),
        titleMedium = base.titleMedium.mono(),
        bodyMedium = base.bodyMedium.mono(),
        bodySmall = base.bodySmall.mono(),
        labelSmall = base.labelSmall.mono()
    )
}
