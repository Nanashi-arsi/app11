package com.example.app11.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.app11.R

/**
 * Локальный шрифт Manrope: одно семейство на всём приложении, файл лежит в
 * res/font и не тянется из сети. Переменный шрифт отдаёт веса через ось wght.
 */
private fun manrope(weight: Int): Font = Font(
    resId = R.font.manrope,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight))
)

/** Семейство приложения: Manrope 400/500/600/700. */
val AppFontFamily: FontFamily = FontFamily(
    manrope(400),
    manrope(500),
    manrope(600),
    manrope(700)
)

/**
 * Типографическая шкала: display, заголовки экранов и диалогов, секции и
 * карточки, текст и подписи, кнопки, навигация и числовые статы.
 * Заголовки крупнее набираются с лёгным отрицательным кеглем, числовые
 * стили берут табличные цифры.
 */
val AppTypography: Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = AppFontFamily, fontSize = 57.sp, lineHeight = 64.sp
    ),
    displayMedium = TextStyle(
        fontFamily = AppFontFamily, fontSize = 45.sp, lineHeight = 52.sp
    ),
    displaySmall = TextStyle(
        fontFamily = AppFontFamily, fontWeight = FontWeight.Bold, fontSize = 32.sp,
        lineHeight = 40.sp, letterSpacing = (-0.4).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = AppFontFamily, fontSize = 32.sp, lineHeight = 40.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = AppFontFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp,
        lineHeight = 36.sp, letterSpacing = (-0.4).sp, fontFeatureSettings = "'tnum'"
    ),
    headlineSmall = TextStyle(
        fontFamily = AppFontFamily, fontSize = 24.sp, lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
        fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp,
        lineHeight = 28.sp, fontFeatureSettings = "'tnum'"
    ),
    titleMedium = TextStyle(
        fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 18.sp,
        lineHeight = 24.sp, fontFeatureSettings = "'tnum'"
    ),
    titleSmall = TextStyle(
        fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = AppFontFamily, fontSize = 16.sp, lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = AppFontFamily, fontSize = 15.sp, lineHeight = 22.sp,
        fontFeatureSettings = "'tnum'"
    ),
    bodySmall = TextStyle(
        fontFamily = AppFontFamily, fontSize = 14.sp, lineHeight = 20.sp,
        fontFeatureSettings = "'tnum'"
    ),
    labelLarge = TextStyle(
        fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp,
        lineHeight = 16.sp, fontFeatureSettings = "'tnum'"
    ),
    labelSmall = TextStyle(
        fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp,
        lineHeight = 16.sp
    )
)
