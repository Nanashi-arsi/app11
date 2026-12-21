package com.example.app11.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Canonical sizes for the single four-petal brand mark across the app. */
object BrandStarSizes {
    val Splash: Dp = 72.dp
    val About: Dp = 52.dp
    val SpiritTree: Dp = 40.dp
    val Rebirth: Dp = 56.dp
    val LevelUp: Dp = 36.dp
    val Avatar: Dp = 18.dp
    val Xp: Dp = 15.dp
    val Palette: Dp = 24.dp
    val EmptyState: Dp = 40.dp
}

/**
 * Builds the single brand four-petal cross/star path (matching ic_launcher_foreground
 * in its 108-unit viewport centered at 54, vertical span 23..85 = 62 units).
 */
fun buildBrandStarPath(center: Offset, diameterPx: Float): Path {
    val s = diameterPx / 62f
    fun x(v: Float) = center.x + (v - 54f) * s
    fun y(v: Float) = center.y + (v - 54f) * s

    return Path().apply {
        moveTo(x(54f), y(23f))
        cubicTo(x(58f), y(30f), x(63f), y(42f), x(54f), y(48f))
        cubicTo(x(45f), y(42f), x(50f), y(30f), x(54f), y(23f))
        close()
        moveTo(x(54f), y(85f))
        cubicTo(x(58f), y(78f), x(63f), y(66f), x(54f), y(60f))
        cubicTo(x(45f), y(66f), x(50f), y(78f), x(54f), y(85f))
        close()
        moveTo(x(80f), y(54f))
        cubicTo(x(75f), y(51f), x(66f), y(49f), x(60f), y(54f))
        cubicTo(x(66f), y(59f), x(75f), y(57f), x(80f), y(54f))
        close()
        moveTo(x(28f), y(54f))
        cubicTo(x(33f), y(51f), x(42f), y(49f), x(48f), y(54f))
        cubicTo(x(42f), y(59f), x(33f), y(57f), x(28f), y(54f))
        close()
    }
}

/** Draws the single brand four-petal star geometry. */
fun DrawScope.drawBrandStar(
    fill: Color,
    center: Offset = Offset(size.width / 2f, size.height / 2f),
    diameterPx: Float = size.minDimension
) {
    drawPath(buildBrandStarPath(center, diameterPx), fill)
}

/** Composable wrapper for the single brand four-petal star mark. */
@Composable
fun BrandStar(
    sizeDp: Dp,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Canvas(modifier.size(sizeDp)) {
        drawBrandStar(fill = color)
    }
}
