package com.example.app11.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Формы углов по шкале: подписи 8, компактный выбор и карточки досок 12,
 * кнопки и поля ввода 14, обычные карточки 16, группы настроек и FAB 18,
 * спецкарточки 20, диалоги 24, нижние шторки 28. Значения подставляются
 * в MaterialTheme(..., shapes = AppShapes, ...).
 */
val AppShapes: Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/** Группа настроек. */
val GroupShape: Shape = RoundedCornerShape(18.dp)

/** Плавающая кнопка. */
val FabShape: Shape = RoundedCornerShape(18.dp)

/** Спецкарточка: всплывающие карточки с акцентной рамкой. */
val SpecialShape: Shape = RoundedCornerShape(20.dp)

/** Диалог. */
val DialogShape: Shape = RoundedCornerShape(24.dp)

/** Базовые отступы макета, чтобы числа не разъезжались по экранам. */
object AppSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val gap20 = 20.dp
    val gap28 = 28.dp
    val gap32 = 32.dp
    val gap40 = 40.dp
}
