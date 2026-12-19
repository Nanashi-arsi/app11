package com.example.app11.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Формы углов: small/medium/large — 8/12/16 dp.
 * Значения подставляются в MaterialTheme(..., shapes = AppShapes, ...).
 */
val AppShapes: Shapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp)
)

/** Базовые отступы макета, чтобы числа не разъезжались по экранам. */
object AppSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
}
