package com.example.app11.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.app11.data.Glyph
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Минималистичные иконки приложения: тонкие линии, круглые концы, без эмодзи.
 * Рисуются в системе координат 24×24 и масштабируются под нужный размер,
 * поэтому одинаково выглядят в нижней панели, в сетке ачивок и в дереве.
 */
@Composable
fun GlyphIcon(
    glyph: Glyph,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    contentDescription: String? = null
) {
    val iconModifier = if (contentDescription == null) modifier.size(sizeDp)
    else modifier.size(sizeDp).semantics { this.contentDescription = contentDescription }
    Canvas(iconModifier) {
        val u = size.minDimension / 24f
        val sw = 1.75f * u
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(tint, Offset(x1 * u, y1 * u), Offset(x2 * u, y2 * u), sw, StrokeCap.Round)

        fun dot(x: Float, y: Float, r: Float) =
            drawCircle(tint, r * u, Offset(x * u, y * u))

        fun ring(x: Float, y: Float, r: Float) =
            drawCircle(tint, r * u, Offset(x * u, y * u), style = stroke)

        fun rrect(l: Float, t: Float, r: Float, b: Float, rad: Float) =
            drawRoundRect(
                tint, Offset(l * u, t * u), Size((r - l) * u, (b - t) * u),
                CornerRadius(rad * u), style = stroke
            )

        fun arc(l: Float, t: Float, w: Float, h: Float, start: Float, sweep: Float) =
            drawArc(
                tint, start, sweep, false,
                Offset(l * u, t * u), Size(w * u, h * u), style = stroke
            )

        fun path(block: Path.() -> Unit) {
            val p = Path(); p.block(); drawPath(p, tint, style = stroke)
        }

        fun star(cx: Float, cy: Float, outer: Float, inner: Float) {
            val p = Path()
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) outer else inner
                val a = -PI / 2 + i * PI / 5
                val x = (cx + r * cos(a)).toFloat() * u
                val y = (cy + r * sin(a)).toFloat() * u
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
            drawPath(p, tint, style = stroke)
        }

        when (glyph) {
            Glyph.PLANS -> {
                line(8f, 8f, 10.5f, 16f)
                line(16f, 8f, 13.5f, 16f)
                line(8f, 7f, 16f, 7f)
                ring(6f, 7f, 2.2f); ring(18f, 7f, 2.2f); ring(12f, 18f, 2.2f)
            }

            Glyph.CHARACTER -> {
                ring(12f, 8.5f, 3.6f)
                path {
                    moveTo(5f * u, 20f * u)
                    cubicTo(5f * u, 15.8f * u, 8.2f * u, 14f * u, 12f * u, 14f * u)
                    cubicTo(15.8f * u, 14f * u, 19f * u, 15.8f * u, 19f * u, 20f * u)
                }
            }

            Glyph.SETTINGS -> {
                line(4f, 6f, 20f, 6f); line(4f, 12f, 20f, 12f); line(4f, 18f, 20f, 18f)
                dot(9f, 6f, 2.1f); dot(15f, 12f, 2.1f); dot(8f, 18f, 2.1f)
            }

            Glyph.SPORT -> {
                line(7f, 12f, 17f, 12f)
                line(5f, 8f, 5f, 16f); line(7f, 9f, 7f, 15f)
                line(17f, 9f, 17f, 15f); line(19f, 8f, 19f, 16f)
            }

            Glyph.STUDY -> {
                path {
                    moveTo(2f * u, 9f * u); lineTo(12f * u, 4.5f * u)
                    lineTo(22f * u, 9f * u); lineTo(12f * u, 13.5f * u); close()
                }
                line(6.5f, 11f, 6.5f, 15.5f)
                path {
                    moveTo(6.5f * u, 15.5f * u)
                    cubicTo(8.5f * u, 17.5f * u, 15.5f * u, 17.5f * u, 17.5f * u, 15.5f * u)
                }
                line(17.5f, 11f, 17.5f, 15.5f)
                line(20f, 10f, 20f, 14f); dot(20f, 15.2f, 1f)
            }

            Glyph.HOBBY -> {
                line(5f, 19f, 15f, 9f)
                path {
                    moveTo(14.5f * u, 8.5f * u); lineTo(18.5f * u, 4.5f * u)
                    lineTo(20.5f * u, 6.5f * u); lineTo(16.5f * u, 10.5f * u); close()
                }
                line(4.5f, 19.5f, 6.5f, 17.5f)
            }

            Glyph.BOOKS -> {
                path {
                    moveTo(12f * u, 7f * u)
                    cubicTo(9f * u, 5f * u, 5f * u, 5f * u, 3f * u, 6.5f * u)
                    lineTo(3f * u, 18f * u)
                    cubicTo(5f * u, 16.5f * u, 9f * u, 16.5f * u, 12f * u, 18f * u)
                    cubicTo(15f * u, 16.5f * u, 19f * u, 16.5f * u, 21f * u, 18f * u)
                    lineTo(21f * u, 6.5f * u)
                    cubicTo(19f * u, 5f * u, 15f * u, 5f * u, 12f * u, 7f * u)
                    close()
                }
                line(12f, 7f, 12f, 18f)
            }

            Glyph.LOCK -> {
                rrect(5f, 11f, 19f, 20f, 2f)
                arc(8f, 5f, 8f, 9f, 180f, 180f)
            }

            Glyph.CHECK -> path {
                moveTo(5f * u, 12.5f * u); lineTo(10f * u, 17.5f * u); lineTo(19.5f * u, 6.5f * u)
            }

            Glyph.STAR -> star(12f, 12f, 8.5f, 3.8f)

            Glyph.SPARKLE -> path {
                moveTo(12f * u, 3f * u)
                quadraticTo(13.5f * u, 10.5f * u, 21f * u, 12f * u)
                quadraticTo(13.5f * u, 13.5f * u, 12f * u, 21f * u)
                quadraticTo(10.5f * u, 13.5f * u, 3f * u, 12f * u)
                quadraticTo(10.5f * u, 10.5f * u, 12f * u, 3f * u)
                close()
            }

            Glyph.DIAMOND -> {
                path {
                    moveTo(12f * u, 3f * u); lineTo(21f * u, 9f * u)
                    lineTo(12f * u, 21f * u); lineTo(3f * u, 9f * u); close()
                }
                line(3f, 9f, 21f, 9f)
                line(8f, 9f, 12f, 3f); line(16f, 9f, 12f, 3f)
                line(8f, 9f, 12f, 21f); line(16f, 9f, 12f, 21f)
            }

            Glyph.CROWN -> {
                path {
                    moveTo(3f * u, 18f * u); lineTo(4f * u, 7f * u); lineTo(9f * u, 12f * u)
                    lineTo(12f * u, 5f * u); lineTo(15f * u, 12f * u); lineTo(20f * u, 7f * u)
                    lineTo(21f * u, 18f * u); close()
                }
                line(3f, 18f, 21f, 18f)
            }

            Glyph.TARGET -> {
                ring(12f, 12f, 8f); ring(12f, 12f, 4.5f); dot(12f, 12f, 1.5f)
            }

            Glyph.REPEAT -> {
                arc(4f, 4f, 16f, 16f, 40f, 280f)
                line(18.1f, 6.9f, 15.6f, 5.7f)
                line(18.1f, 6.9f, 16.8f, 9.4f)
            }

            Glyph.TREE -> {
                line(12f, 21f, 12f, 12f)
                line(12f, 16f, 7f, 11f); line(12f, 16f, 17f, 11f)
                line(12f, 13f, 12f, 8f)
                ring(7f, 9f, 2.4f); ring(17f, 9f, 2.4f); ring(12f, 6f, 2.8f)
            }

            Glyph.MOUNTAIN -> {
                path {
                    moveTo(2f * u, 20f * u); lineTo(9f * u, 8f * u); lineTo(13f * u, 15f * u)
                    lineTo(16f * u, 10f * u); lineTo(22f * u, 20f * u); close()
                }
                line(6.5f, 13f, 11f, 13f)
            }

            Glyph.CHIP -> {
                rrect(7f, 7f, 17f, 17f, 2f)
                rrect(10f, 10f, 14f, 14f, 1f)
                line(9f, 3f, 9f, 7f); line(12f, 3f, 12f, 7f); line(15f, 3f, 15f, 7f)
                line(9f, 17f, 9f, 21f); line(12f, 17f, 12f, 21f); line(15f, 17f, 15f, 21f)
                line(3f, 9f, 7f, 9f); line(3f, 12f, 7f, 12f); line(3f, 15f, 7f, 15f)
                line(17f, 9f, 21f, 9f); line(17f, 12f, 21f, 12f); line(17f, 15f, 21f, 15f)
            }

            Glyph.FLAME -> path {
                moveTo(12f * u, 21f * u)
                cubicTo(7f * u, 21f * u, 5f * u, 17.5f * u, 7f * u, 13.5f * u)
                cubicTo(8f * u, 11f * u, 10f * u, 10f * u, 10.5f * u, 5.5f * u)
                cubicTo(13f * u, 8f * u, 15f * u, 9.5f * u, 15f * u, 12.5f * u)
                cubicTo(17f * u, 11f * u, 17f * u, 9f * u, 17f * u, 9f * u)
                cubicTo(20f * u, 12.5f * u, 19f * u, 21f * u, 12f * u, 21f * u)
                close()
            }

            Glyph.CALENDAR -> {
                rrect(4f, 6f, 20f, 20f, 2f)
                line(4f, 10f, 20f, 10f)
                line(8f, 3f, 8f, 7f); line(16f, 3f, 16f, 7f)
                dot(8f, 14f, 0.9f); dot(12f, 14f, 0.9f); dot(16f, 14f, 0.9f)
                dot(8f, 17f, 0.9f); dot(12f, 17f, 0.9f)
            }

            Glyph.TROPHY -> {
                path {
                    moveTo(8f * u, 4f * u); lineTo(16f * u, 4f * u); lineTo(15f * u, 10f * u)
                    cubicTo(15f * u, 13f * u, 13.5f * u, 14f * u, 12f * u, 14f * u)
                    cubicTo(10.5f * u, 14f * u, 9f * u, 13f * u, 9f * u, 10f * u)
                    close()
                }
                line(9f, 6f, 6f, 6f); line(6f, 6f, 6f, 8f); line(6f, 8f, 9f, 9f)
                line(15f, 6f, 18f, 6f); line(18f, 6f, 18f, 8f); line(18f, 8f, 15f, 9f)
                line(12f, 14f, 12f, 18f); line(9f, 18f, 15f, 18f); line(8f, 20f, 16f, 20f)
            }

            Glyph.SUN -> {
                ring(12f, 12f, 4.5f)
                line(12f, 2f, 12f, 4f); line(12f, 20f, 12f, 22f)
                line(2f, 12f, 4f, 12f); line(20f, 12f, 22f, 12f)
                line(4.9f, 4.9f, 6.3f, 6.3f); line(17.7f, 17.7f, 19.1f, 19.1f)
                line(19.1f, 4.9f, 17.7f, 6.3f); line(6.3f, 17.7f, 4.9f, 19.1f)
            }

            Glyph.BOLT -> path {
                moveTo(13f * u, 2f * u); lineTo(5f * u, 14f * u); lineTo(11f * u, 14f * u)
                lineTo(10f * u, 22f * u); lineTo(19f * u, 10f * u); lineTo(13f * u, 10f * u)
                close()
            }

            Glyph.PENCIL -> {
                path {
                    moveTo(4f * u, 20f * u); lineTo(5f * u, 16f * u); lineTo(16f * u, 5f * u)
                    lineTo(19f * u, 8f * u); lineTo(8f * u, 19f * u); close()
                }
                line(4f, 20f, 8f, 19f); line(14f, 7f, 17f, 10f)
            }

            Glyph.TRASH -> {
                line(4f, 6f, 20f, 6f)
                path {
                    moveTo(9f * u, 6f * u); lineTo(9f * u, 4f * u)
                    lineTo(15f * u, 4f * u); lineTo(15f * u, 6f * u)
                }
                path {
                    moveTo(6f * u, 6f * u); lineTo(7f * u, 20f * u)
                    lineTo(17f * u, 20f * u); lineTo(18f * u, 6f * u)
                }
                line(10f, 9f, 10f, 17f); line(14f, 9f, 14f, 17f)
            }

            Glyph.PLUS -> {
                line(12f, 5f, 12f, 19f); line(5f, 12f, 19f, 12f)
            }

            Glyph.MINUS -> line(5f, 12f, 19f, 12f)

            Glyph.BACK -> path {
                moveTo(15f * u, 5f * u); lineTo(8f * u, 12f * u); lineTo(15f * u, 19f * u)
            }

            Glyph.FORWARD -> path {
                moveTo(9f * u, 5f * u); lineTo(16f * u, 12f * u); lineTo(9f * u, 19f * u)
            }

            Glyph.GRID -> {
                rrect(4f, 4f, 10f, 10f, 1f); rrect(14f, 4f, 20f, 10f, 1f)
                rrect(4f, 14f, 10f, 20f, 1f); rrect(14f, 14f, 20f, 20f, 1f)
            }

            Glyph.CLOSE -> {
                line(6f, 6f, 18f, 18f); line(18f, 6f, 6f, 18f)
            }

            Glyph.NOTE -> {
                path {
                    moveTo(5f * u, 3f * u); lineTo(14f * u, 3f * u); lineTo(19f * u, 8f * u)
                    lineTo(19f * u, 21f * u); lineTo(5f * u, 21f * u); close()
                }
                line(14f, 3f, 14f, 8f); line(14f, 8f, 19f, 8f)
                line(8f, 12f, 16f, 12f); line(8f, 15.5f, 16f, 15.5f)
            }
        }
    }
}
