package com.example.app11.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.app11.i18n.LocalLang
import com.example.app11.i18n.avatarTitleLabel
import com.example.app11.shared.domain.rules.GameRules

/**
 * Аватар рисуется слоями, один поверх другого (как в графическом редакторе).
 * Пол, цвет кожи, причёска, мимика, одежда и аксессуар меняются независимо.
 */
@Composable
fun AvatarView(
    gender: String,
    skinColor: Long,
    hairColor: Long,
    modifier: Modifier = Modifier,
    hairStyle: Int = 0,
    eyeStyle: Int = 0,
    mouthStyle: Int = 0,
    accessory: Int = 0,
    outfitColor: Long = 0xFF3B6EA5,
    frameShape: String = "circle",
    frameStyle: String = "thin",
    glowColor: String = "none",
    starColor: String = "white"
) {
    val skin = Color(skinColor)
    val hair = Color(hairColor)
    val outfit = Color(outfitColor)
    val ink = Color(0xFF1B1B1B)
    val accent = Color(0xFF2F6FED)
    val gold = Color(0xFFFFD166)
    val maskColor = Color(0xFFB8C7D9)

    Canvas(modifier.aspectRatio(1f)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val headY = h * 0.40f
        val headR = w * 0.18f
        val eyeY = h * 0.405f
        val eyeDx = w * 0.07f
        val mouthY = h * 0.475f

        // Слой -1: мягкое свечение вокруг аватара (glowColor = "none" — без свечения)
        if (glowColor != "none") {
            val glow = avatarGlowColor(glowColor)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glow.copy(alpha = 0.22f), glow.copy(alpha = 0f)),
                    center = Offset(cx, h / 2f),
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = Offset(cx, h / 2f)
            )
        }

        // Слой 0: мягкий радиальный фон
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x38FFFFFF), Color(0x14FFFFFF)),
                center = Offset(cx, h / 2f),
                radius = w / 2f
            ),
            radius = w / 2f,
            center = Offset(cx, h / 2f)
        )

        // Четырёхлучевая звезда на фоне: цвет берётся из настроек аватара, не из темы
        drawPath(
            avatarStarPath(cx + w * 0.245f, h * 0.245f, w * 0.065f),
            Color(GameRules.starColorHex(starColor))
        )

        // Тонкое кольцо по краю: акцентный градиент «акцент -> прозрачный»
        val ringAccent = if (glowColor == "none") Color(0x66FFFFFF) else avatarGlowColor(glowColor)
        drawCircle(
            brush = Brush.linearGradient(
                listOf(ringAccent, ringAccent.copy(alpha = 0.06f)),
                start = Offset(cx - w / 2f, h / 2f - w / 2f),
                end = Offset(cx + w / 2f, h / 2f + w / 2f)
            ),
            radius = (w / 2f - 1f).coerceAtLeast(1f),
            center = Offset(cx, h / 2f),
            style = Stroke(width = (w * 0.014f).coerceAtLeast(2f))
        )

        // Слой 0.5: рамка — форма и стиль берутся из настроек аватара
        drawAvatarFrame(frameShape, frameStyle, glowColor, cx, h / 2f, w)

        // Слой 1: волосы сзади (зависят от причёски)
        when (hairStyle) {
            1 -> drawRoundRect(
                color = hair,
                topLeft = Offset(cx - w * 0.24f, h * 0.20f),
                size = Size(w * 0.48f, h * 0.50f),
                cornerRadius = CornerRadius(w * 0.20f)
            )
            2 -> drawRoundRect(
                color = hair,
                topLeft = Offset(cx - w * 0.23f, h * 0.22f),
                size = Size(w * 0.46f, h * 0.36f),
                cornerRadius = CornerRadius(w * 0.18f)
            )
            3 -> {
                // Кудри: несколько кругов по кругу головы
                val r = w * 0.075f
                listOf(-160f, -130f, -100f, -70f, -40f, -10f, 20f).forEach { deg ->
                    val rad = Math.toRadians(deg.toDouble())
                    drawCircle(
                        color = hair,
                        radius = r,
                        center = Offset(
                            cx + (w * 0.20f * kotlin.math.cos(rad)).toFloat(),
                            headY + (w * 0.20f * kotlin.math.sin(rad)).toFloat()
                        )
                    )
                }
            }
        }

        // Слой 2: одежда
        drawRoundRect(
            color = outfit,
            topLeft = Offset(cx - w * 0.28f, h * 0.62f),
            size = Size(w * 0.56f, h * 0.36f),
            cornerRadius = CornerRadius(w * 0.15f)
        )
        // Вырез футболки: небольшой участок кожи у шеи
        drawRoundRect(
            color = skin,
            topLeft = Offset(cx - w * 0.055f, h * 0.615f),
            size = Size(w * 0.11f, h * 0.045f),
            cornerRadius = CornerRadius(w * 0.03f)
        )

        // Слой 3: шея, уши и голова
        drawRect(color = skin, topLeft = Offset(cx - w * 0.06f, h * 0.50f), size = Size(w * 0.12f, h * 0.16f))
        drawCircle(color = skin, radius = w * 0.035f, center = Offset(cx - w * 0.175f, headY))
        drawCircle(color = skin, radius = w * 0.035f, center = Offset(cx + w * 0.175f, headY))
        drawCircle(color = skin, radius = headR, center = Offset(cx, headY))

        // Слой 4: волосы сверху
        val capR = w * 0.19f
        when (hairStyle) {
            4 -> {
                // Buzz: тонкая шапочка по голове
                drawArc(
                    color = hair, startAngle = 180f, sweepAngle = 180f, useCenter = true,
                    topLeft = Offset(cx - capR, headY - capR), size = Size(capR * 2, capR * 2)
                )
                drawArc(
                    color = Color.Black.copy(alpha = 0.12f), startAngle = 200f, sweepAngle = 140f,
                    useCenter = false, topLeft = Offset(cx - capR * 0.9f, headY - capR * 0.9f),
                    size = Size(capR * 1.8f, capR * 1.8f), style = Stroke(width = w * 0.012f)
                )
            }
            3 -> {
                // Кудри сверху
                drawArc(
                    color = hair, startAngle = 180f, sweepAngle = 180f, useCenter = true,
                    topLeft = Offset(cx - capR, headY - capR), size = Size(capR * 2, capR * 2)
                )
                listOf(-150f, -120f, -90f, -60f, -30f).forEach { deg ->
                    val rad = Math.toRadians(deg.toDouble())
                    drawCircle(
                        color = hair, radius = w * 0.055f,
                        center = Offset(
                            cx + (capR * 0.78f * kotlin.math.cos(rad)).toFloat(),
                            headY + (capR * 0.78f * kotlin.math.sin(rad)).toFloat()
                        )
                    )
                }
            }
            else -> {
                drawArc(
                    color = hair, startAngle = 180f, sweepAngle = 180f, useCenter = true,
                    topLeft = Offset(cx - capR, headY - capR), size = Size(capR * 2, capR * 2)
                )
                // Чёлка: короткая/длинная/каре
                val fringeW = if (hairStyle == 1) 0.16f else 0.12f
                drawRoundRect(
                    color = hair,
                    topLeft = Offset(cx - w * 0.17f, headY - headR * 0.85f),
                    size = Size(w * fringeW, h * 0.10f),
                    cornerRadius = CornerRadius(w * 0.04f)
                )
                if (hairStyle == 1 || hairStyle == 2) {
                    // Боковые пряди
                    val sideH = if (hairStyle == 1) 0.34f else 0.22f
                    drawRoundRect(
                        color = hair,
                        topLeft = Offset(cx - w * 0.215f, headY - headR * 0.4f),
                        size = Size(w * 0.065f, h * sideH),
                        cornerRadius = CornerRadius(w * 0.03f)
                    )
                    drawRoundRect(
                        color = hair,
                        topLeft = Offset(cx + w * 0.15f, headY - headR * 0.4f),
                        size = Size(w * 0.065f, h * sideH),
                        cornerRadius = CornerRadius(w * 0.03f)
                    )
                }
            }
        }

        // Слой 5: брови
        val browY = eyeY - h * 0.055f
        val browTilt = if (mouthStyle == 0) -h * 0.008f else h * 0.006f
        drawLine(
            color = hair, start = Offset(cx - eyeDx - w * 0.035f, browY - browTilt),
            end = Offset(cx - eyeDx + w * 0.035f, browY + browTilt),
            strokeWidth = w * 0.012f, cap = StrokeCap.Round
        )
        drawLine(
            color = hair, start = Offset(cx + eyeDx - w * 0.035f, browY + browTilt),
            end = Offset(cx + eyeDx + w * 0.035f, browY - browTilt),
            strokeWidth = w * 0.012f, cap = StrokeCap.Round
        )

        // Слой 6: глаза (мимика)
        fun normalEye(x: Float) {
            drawCircle(color = ink, radius = w * 0.018f, center = Offset(x, eyeY))
            drawCircle(color = Color.White.copy(alpha = 0.8f), radius = w * 0.005f, center = Offset(x - w * 0.006f, eyeY - h * 0.006f))
        }

        fun happyEye(x: Float) {
            drawArc(
                color = ink, startAngle = 200f, sweepAngle = 140f, useCenter = false,
                topLeft = Offset(x - w * 0.032f, eyeY - h * 0.020f),
                size = Size(w * 0.064f, h * 0.045f),
                style = Stroke(width = w * 0.012f, cap = StrokeCap.Round)
            )
        }

        fun calmEye(x: Float) {
            drawLine(
                color = ink, start = Offset(x - w * 0.032f, eyeY),
                end = Offset(x + w * 0.032f, eyeY),
                strokeWidth = w * 0.012f, cap = StrokeCap.Round
            )
        }

        fun surprisedEye(x: Float) {
            drawCircle(color = ink, radius = w * 0.028f, center = Offset(x, eyeY), style = Stroke(width = w * 0.009f))
            drawCircle(color = ink, radius = w * 0.012f, center = Offset(x, eyeY))
        }

        when (eyeStyle) {
            1 -> { happyEye(cx - eyeDx); happyEye(cx + eyeDx) }
            2 -> { calmEye(cx - eyeDx); calmEye(cx + eyeDx) }
            3 -> { normalEye(cx - eyeDx); calmEye(cx + eyeDx) }
            4 -> { surprisedEye(cx - eyeDx); surprisedEye(cx + eyeDx) }
            else -> { normalEye(cx - eyeDx); normalEye(cx + eyeDx) }
        }

        // Женский персонаж: небольшие ресницы (пол тоже влияет на внешность)
        if (gender == "female") {
            drawLine(
                color = ink, start = Offset(cx - eyeDx - w * 0.030f, eyeY - h * 0.012f),
                end = Offset(cx - eyeDx - w * 0.046f, eyeY - h * 0.024f),
                strokeWidth = w * 0.010f, cap = StrokeCap.Round
            )
            drawLine(
                color = ink, start = Offset(cx + eyeDx + w * 0.030f, eyeY - h * 0.012f),
                end = Offset(cx + eyeDx + w * 0.046f, eyeY - h * 0.024f),
                strokeWidth = w * 0.010f, cap = StrokeCap.Round
            )
        }

        // Слой 7: рот
        when (mouthStyle) {
            1 -> drawLine(
                color = ink, start = Offset(cx - w * 0.045f, mouthY),
                end = Offset(cx + w * 0.045f, mouthY),
                strokeWidth = w * 0.012f, cap = StrokeCap.Round
            )
            2 -> drawArc(
                color = ink, startAngle = 0f, sweepAngle = 100f, useCenter = false,
                topLeft = Offset(cx - w * 0.025f, mouthY - h * 0.020f),
                size = Size(w * 0.075f, h * 0.045f),
                style = Stroke(width = w * 0.012f, cap = StrokeCap.Round)
            )
            3 -> drawOval(
                color = ink,
                topLeft = Offset(cx - w * 0.030f, mouthY - h * 0.018f),
                size = Size(w * 0.060f, h * 0.040f)
            )
            else -> drawArc(
                color = ink, startAngle = 20f, sweepAngle = 140f, useCenter = false,
                topLeft = Offset(cx - w * 0.055f, mouthY - h * 0.030f),
                size = Size(w * 0.11f, h * 0.060f),
                style = Stroke(width = w * 0.012f, cap = StrokeCap.Round)
            )
        }

        // Слой 8: аксессуар
        when (accessory) {
            1 -> {
                // Очки
                val r = w * 0.045f
                drawCircle(color = ink, radius = r, center = Offset(cx - eyeDx, eyeY), style = Stroke(width = w * 0.010f))
                drawCircle(color = ink, radius = r, center = Offset(cx + eyeDx, eyeY), style = Stroke(width = w * 0.010f))
                drawLine(
                    color = ink, start = Offset(cx - eyeDx + r, eyeY), end = Offset(cx + eyeDx - r, eyeY),
                    strokeWidth = w * 0.010f, cap = StrokeCap.Round
                )
                drawLine(
                    color = ink, start = Offset(cx - eyeDx - r, eyeY), end = Offset(cx - w * 0.175f, eyeY),
                    strokeWidth = w * 0.010f, cap = StrokeCap.Round
                )
                drawLine(
                    color = ink, start = Offset(cx + eyeDx + r, eyeY), end = Offset(cx + w * 0.175f, eyeY),
                    strokeWidth = w * 0.010f, cap = StrokeCap.Round
                )
            }
            2 -> {
                // Наушники
                drawArc(
                    color = accent, startAngle = 180f, sweepAngle = 180f, useCenter = false,
                    topLeft = Offset(cx - w * 0.215f, headY - w * 0.215f),
                    size = Size(w * 0.43f, w * 0.43f),
                    style = Stroke(width = w * 0.028f, cap = StrokeCap.Round)
                )
                drawRoundRect(
                    color = accent, topLeft = Offset(cx - w * 0.225f, eyeY - h * 0.035f),
                    size = Size(w * 0.055f, h * 0.11f), cornerRadius = CornerRadius(w * 0.025f)
                )
                drawRoundRect(
                    color = accent, topLeft = Offset(cx + w * 0.17f, eyeY - h * 0.035f),
                    size = Size(w * 0.055f, h * 0.11f), cornerRadius = CornerRadius(w * 0.025f)
                )
            }
            3 -> {
                // Кепка
                drawArc(
                    color = accent, startAngle = 180f, sweepAngle = 180f, useCenter = true,
                    topLeft = Offset(cx - w * 0.205f, headY - w * 0.205f),
                    size = Size(w * 0.41f, w * 0.41f)
                )
                drawRoundRect(
                    color = accent, topLeft = Offset(cx - w * 0.23f, headY - h * 0.075f),
                    size = Size(w * 0.46f, h * 0.035f), cornerRadius = CornerRadius(w * 0.02f)
                )
            }
            4 -> {
                // Серьги
                drawCircle(color = gold, radius = w * 0.018f, center = Offset(cx - w * 0.185f, headY + h * 0.045f))
                drawCircle(color = gold, radius = w * 0.018f, center = Offset(cx + w * 0.185f, headY + h * 0.045f))
            }
            5 -> {
                // Маска
                drawRoundRect(
                    color = maskColor, topLeft = Offset(cx - w * 0.13f, mouthY - h * 0.045f),
                    size = Size(w * 0.26f, h * 0.095f), cornerRadius = CornerRadius(w * 0.035f)
                )
                drawLine(
                    color = maskColor, start = Offset(cx - w * 0.13f, mouthY - h * 0.02f),
                    end = Offset(cx - w * 0.175f, mouthY - h * 0.055f),
                    strokeWidth = w * 0.012f, cap = StrokeCap.Round
                )
                drawLine(
                    color = maskColor, start = Offset(cx + w * 0.13f, mouthY - h * 0.02f),
                    end = Offset(cx + w * 0.175f, mouthY - h * 0.055f),
                    strokeWidth = w * 0.012f, cap = StrokeCap.Round
                )
            }
        }
    }
}

/** Цвет свечения и рамки по id из GameRules.GLOW_COLORS. */
private fun avatarGlowColor(id: String): Color = when (id) {
    "amber" -> Color(0xFFFFB000)
    "green" -> Color(0xFF4CAF50)
    "purple" -> Color(0xFFB46BFF)
    else -> Color(0xFF7DD3FC)
}

/** Путь четырёхлучевой звезды: общий для фона аватара и превью в настройках. */
fun avatarStarPath(cx: Float, cy: Float, r: Float): Path = Path().apply {
    val q = r * 0.22f
    moveTo(cx, cy - r)
    quadraticTo(cx + q, cy - q, cx + r, cy)
    quadraticTo(cx + q, cy + q, cx, cy + r)
    quadraticTo(cx - q, cy + q, cx - r, cy)
    quadraticTo(cx - q, cy - q, cx, cy - r)
    close()
}

/** Контур шестиугольника (общий для рамки и мини-превью). */
private fun hexagonPath(cx: Float, cy: Float, r: Float): Path = Path().apply {
    for (i in 0 until 6) {
        val a = Math.toRadians(60.0 * i - 90.0)
        val px = cx + (r * kotlin.math.cos(a)).toFloat()
        val py = cy + (r * kotlin.math.sin(a)).toFloat()
        if (i == 0) moveTo(px, py) else lineTo(px, py)
    }
    close()
}

/** Рамка вокруг фона аватара: форма, стиль и цвет берутся из настроек. */
private fun DrawScope.drawAvatarFrame(
    shape: String, style: String, glowId: String, cx: Float, cy: Float, w: Float
) {
    val col = if (glowId == "none") Color(0x99FFFFFF) else avatarGlowColor(glowId)
    val r = w * 0.475f
    val thin = (w * 0.015f).coerceAtLeast(2f)

    fun paint(
        color: Color = col, brush: Brush? = null, width: Float,
        inset: Float = 0f, effect: PathEffect? = null
    ) {
        val rr = r - inset
        val st = Stroke(width = width, pathEffect = effect)
        when (shape) {
            "rounded_square" -> {
                val tl = Offset(cx - rr, cy - rr)
                val sz = Size(rr * 2f, rr * 2f)
                val cr = CornerRadius(rr * 0.34f)
                if (brush != null) drawRoundRect(brush, tl, sz, cr, style = st)
                else drawRoundRect(color, tl, sz, cr, style = st)
            }
            "capsule" -> {
                val hh = rr * 0.72f
                val tl = Offset(cx - rr, cy - hh)
                val sz = Size(rr * 2f, hh * 2f)
                if (brush != null) drawRoundRect(brush, tl, sz, CornerRadius(hh), style = st)
                else drawRoundRect(color, tl, sz, CornerRadius(hh), style = st)
            }
            "hexagon" -> {
                val path = hexagonPath(cx, cy, rr)
                if (brush != null) drawPath(path, brush, style = st)
                else drawPath(path, color, style = st)
            }
            else -> {
                if (brush != null) drawCircle(brush, center = Offset(cx, cy), radius = rr, style = st)
                else drawCircle(color, center = Offset(cx, cy), radius = rr, style = st)
            }
        }
    }

    when (style) {
        "double" -> {
            paint(width = thin)
            paint(width = thin * 0.6f, inset = w * 0.035f)
        }
        "gradient" -> paint(
            brush = Brush.sweepGradient(listOf(col, col.copy(alpha = 0.35f), col)),
            width = thin * 1.3f
        )
        "level" -> paint(
            width = thin * 1.2f,
            effect = PathEffect.dashPathEffect(floatArrayOf(w * 0.06f, w * 0.045f))
        )
        else -> paint(width = thin)
    }
}

/** Титул под аватаром: подпись выбранного звания. */
@Composable
fun AvatarTitle(titleId: String, modifier: Modifier = Modifier) {
    val lang = LocalLang.current
    Text(
        avatarTitleLabel(titleId, lang),
        modifier = modifier,
        style = MaterialTheme.typography.titleMedium.copy(
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold
        ),
        color = MaterialTheme.colorScheme.primary
    )
}

/** Мини-превью формы рамки для редактора внешности. */
@Composable
fun FrameShapePreview(shape: String, selected: Boolean, modifier: Modifier = Modifier) {
    val color = if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier) {
        val r = size.minDimension / 2f * 0.82f
        val c = center
        val sw = size.minDimension * 0.07f
        when (shape) {
            "rounded_square" -> drawRoundRect(
                color, Offset(c.x - r, c.y - r), Size(r * 2f, r * 2f),
                CornerRadius(r * 0.34f), style = Stroke(sw)
            )
            "capsule" -> {
                val hh = r * 0.72f
                drawRoundRect(
                    color, Offset(c.x - r, c.y - hh), Size(r * 2f, hh * 2f),
                    CornerRadius(hh), style = Stroke(sw)
                )
            }
            "hexagon" -> drawPath(hexagonPath(c.x, c.y, r), color, style = Stroke(sw))
            else -> drawCircle(color, center = c, radius = r, style = Stroke(sw))
        }
    }
}

/** Мини-превью стиля рамки для редактора внешности. */
@Composable
fun FrameStylePreview(style: String, selected: Boolean, modifier: Modifier = Modifier) {
    val color = if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier) {
        val r = size.minDimension / 2f * 0.82f
        val c = center
        val sw = size.minDimension * 0.07f
        when (style) {
            "double" -> {
                drawCircle(color, center = c, radius = r, style = Stroke(sw))
                drawCircle(color, center = c, radius = r * 0.68f, style = Stroke(sw * 0.6f))
            }
            "gradient" -> drawCircle(
                Brush.sweepGradient(listOf(color, color.copy(alpha = 0.35f), color)),
                center = c, radius = r, style = Stroke(sw * 1.2f)
            )
            "level" -> drawCircle(
                color, center = c, radius = r,
                style = Stroke(sw, pathEffect = PathEffect.dashPathEffect(floatArrayOf(sw * 2.5f, sw * 2f)))
            )
            else -> drawCircle(color, center = c, radius = r, style = Stroke(sw))
        }
    }
}
