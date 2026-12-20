package com.example.app11.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.app11.i18n.LocalLang
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Те же цвета, что у иконки приложения (Phase 12b)
private val SplashBackground = Color(0xFF0F1115)
private val SplashAccent = Color(0xFF7DD3FC)
private val SplashTagline = Color(0xFF9AA4B2)

/**
 * Сплэш при запуске: тёмный фон, знак «11» (две скруглённые палочки, свечение,
 * искра — тот же глиф, что на иконке) и короткий слоган на языке [LocalLang].
 * Появление знака — fade/scale-in 0.9 → 1.0 за ~500 мс, слоган чуть позже; сам экран
 * закрывается снаружи fade-out'ом, открывая основной интерфейс.
 */
@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    val lang = LocalLang.current
    val appear = remember { Animatable(0f) }
    val taglineAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { appear.animateTo(1f, tween(500, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))) }
        delay(150)
        taglineAlpha.animateTo(1f, tween(300))
    }

    Box(
        modifier = modifier.background(SplashBackground),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val scale = 0.9f + 0.1f * appear.value
            Canvas(
                Modifier
                    .size(140.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = appear.value
                    }
            ) {
                drawSplashGlyph()
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = lang.t("One day at a time", "Один день за раз"),
                color = SplashTagline,
                fontSize = 14.sp,
                letterSpacing = 1.5.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer { alpha = taglineAlpha.value }
            )
        }
    }
}

/**
 * Глиф «11» в координатах вьюпорта 108 — один в один с ic_launcher_foreground:
 * свечение, две палочки и искра.
 */
private fun DrawScope.drawSplashGlyph() {
    val s = size.minDimension / 108f
    val center = Offset(size.width / 2f, size.height / 2f)

    // Мягкое свечение
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(SplashAccent.copy(alpha = 0.18f), SplashAccent.copy(alpha = 0f)),
            center = center,
            radius = 36f * s
        ),
        radius = 36f * s,
        center = center
    )

    // «11»: две скруглённые палочки
    drawRoundRect(
        color = SplashAccent,
        topLeft = Offset(39f * s, 34f * s),
        size = Size(11f * s, 40f * s),
        cornerRadius = CornerRadius(5.5f * s, 5.5f * s)
    )
    drawRoundRect(
        color = SplashAccent,
        topLeft = Offset(58f * s, 34f * s),
        size = Size(11f * s, 40f * s),
        cornerRadius = CornerRadius(5.5f * s, 5.5f * s)
    )

    // Искра в правом верхнем углу знака
    val spark = Path().apply {
        moveTo(73f * s, 28f * s)
        quadraticTo(74.1f * s, 31.9f * s, 78f * s, 33f * s)
        quadraticTo(74.1f * s, 34.1f * s, 73f * s, 38f * s)
        quadraticTo(71.9f * s, 34.1f * s, 68f * s, 33f * s)
        quadraticTo(71.9f * s, 31.9f * s, 73f * s, 28f * s)
        close()
    }
    drawPath(spark, SplashAccent)
}
