package com.example.app11.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale as canvasScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.app11.i18n.LocalLang
import com.example.app11.i18n.avatarTitleLabel
import com.example.app11.ui.theme.blend
import kotlin.math.cos
import kotlin.math.sin

/**
 * Аватар рисуется слоями, один поверх другого (как в графическом редакторе).
 * Пол, цвет кожи, причёска, мимика, одежда, аксессуар и рамка меняются независимо.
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
    outfitType: String = "tshirt",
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
    val isFemale = gender == "female"

    Canvas(modifier.aspectRatio(1f).clipToBounds()) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val strokeBase = (w * 0.016f).coerceAtLeast(1.8f)
        val maxFrameStroke = when (frameStyle) {
            "gradient" -> strokeBase * 1.35f
            "level" -> strokeBase * 1.2f
            else -> strokeBase
        }
        val glowMargin = if (glowColor != "none") w * 0.055f else w * 0.02f
        val frameR = (minOf(w, h) / 2f - maxFrameStroke / 2f - glowMargin).coerceAtLeast(1f)
        val framePath = avatarFramePath(frameShape, cx, cy, frameR)

        // Слой -1: мягкое свечение строго внутри границ контейнера
        if (glowColor != "none") {
            val glow = avatarGlowColor(glowColor)
            val glowR = (minOf(w, h) / 2f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glow.copy(alpha = 0.28f), glow.copy(alpha = 0f)),
                    center = Offset(cx, cy),
                    radius = glowR
                ),
                radius = glowR,
                center = Offset(cx, cy)
            )
        }

        // Все внутренние слои аккуратно обрезаются по форме выбранной рамки
        clipPath(framePath) {
            // Слой 0: радиальный фон строго по форме рамки
            drawPath(
                path = framePath,
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x38FFFFFF), Color(0x14FFFFFF)),
                    center = Offset(cx, cy),
                    radius = frameR
                )
            )

            // Для капсулы слегка масштабируем фигуру, чтобы голова и плечи помещались целиком
            val contentScale = if (frameShape == "capsule") 0.80f else 0.94f
            canvasScale(scale = contentScale, pivot = Offset(cx, cy)) {
                // Пропорции лица, шеи и плеч явно различаются для male / female
                val wearingCap = accessory == 3
                val headY = h * 0.405f
                val headRx = if (isFemale) w * 0.156f else w * 0.178f
                val headRy = if (isFemale) h * 0.174f else h * 0.168f
                val eyeY = h * 0.435f
                val eyeDx = if (isFemale) w * 0.062f else w * 0.070f
                val browY = h * 0.376f
                val mouthY = h * 0.506f
                val hairTopCenterY = headY - h * 0.068f
                val capR = if (isFemale) w * 0.176f else w * 0.194f

                val shoulderW = if (isFemale) w * 0.45f else w * 0.58f
                val shoulderTop = h * 0.635f
                val shoulderRadius = if (isFemale) w * 0.20f else w * 0.115f
                val neckW = if (isFemale) w * 0.092f else w * 0.126f
                val earOffsetX = headRx + w * 0.002f
                val earR = if (isFemale) w * 0.030f else w * 0.036f

                // Слой 1: волосы сзади (зависят от причёски, пола и наличия кепки)
                when (hairStyle) {
                    1 -> {
                        val backW = if (isFemale) w * 0.46f else w * 0.44f
                        val backTop = if (wearingCap) hairTopCenterY + h * 0.005f else headY - headRy * 1.1f
                        val backH = if (wearingCap) (headY + h * 0.31f - backTop) else h * 0.54f
                        drawRoundRect(
                            color = hair,
                            topLeft = Offset(cx - backW / 2f, backTop),
                            size = Size(backW, backH),
                            cornerRadius = CornerRadius(if (wearingCap) w * 0.08f else w * 0.19f)
                        )
                    }
                    2 -> {
                        val backW = if (isFemale) w * 0.44f else w * 0.43f
                        val backTop = if (wearingCap) hairTopCenterY + h * 0.005f else headY - headRy * 1.05f
                        val backH = if (wearingCap) (headY + h * 0.16f - backTop) else h * 0.37f
                        drawRoundRect(
                            color = hair,
                            topLeft = Offset(cx - backW / 2f, backTop),
                            size = Size(backW, backH),
                            cornerRadius = CornerRadius(if (wearingCap) w * 0.08f else w * 0.16f)
                        )
                    }
                    3 -> {
                        // Кудри по контуру затылка и висков (под кепкой скрываем верхние)
                        val r = w * 0.068f
                        val curlAngles = if (wearingCap) listOf(15f, 165f)
                        else listOf(-165f, -135f, -105f, -75f, -45f, -15f, 15f, 165f)
                        curlAngles.forEach { deg ->
                            val rad = Math.toRadians(deg.toDouble())
                            drawCircle(
                                color = hair,
                                radius = r,
                                center = Offset(
                                    cx + (headRx * 1.06f * cos(rad)).toFloat(),
                                    hairTopCenterY + (headRy * 0.92f * sin(rad)).toFloat()
                                )
                            )
                        }
                    }
                    0 -> if (isFemale) {
                        // Мягкий объём короткой женской стрижки за ушами
                        val shortTop = if (wearingCap) hairTopCenterY + h * 0.008f else headY - headRy * 0.95f
                        val shortH = if (wearingCap) (headY + h * 0.105f - shortTop) else h * 0.27f
                        drawRoundRect(
                            color = hair,
                            topLeft = Offset(cx - w * 0.205f, shortTop),
                            size = Size(w * 0.41f, shortH),
                            cornerRadius = CornerRadius(if (wearingCap) w * 0.08f else w * 0.16f)
                        )
                    }
                }

                // Слой 2: плечи и одежда (5 типов силуэтов для обоих полов)
                val outfitDark = blend(outfit, Color.Black, 0.22f)
                val outfitLight = blend(outfit, Color.White, 0.22f)
                val stringColor = if ((0.299f * outfit.red + 0.587f * outfit.green + 0.114f * outfit.blue) > 0.6f) {
                    blend(outfit, Color.Black, 0.45f)
                } else {
                    Color.White.copy(alpha = 0.78f)
                }
                when (outfitType) {
                    "hoodie" -> {
                        val hoodieW = shoulderW + w * 0.03f
                        drawRoundRect(
                            color = outfit,
                            topLeft = Offset(cx - hoodieW / 2f, shoulderTop - h * 0.008f),
                            size = Size(hoodieW, h * 0.39f),
                            cornerRadius = CornerRadius(shoulderRadius * 1.1f)
                        )
                        // Ворот-капюшон вокруг шеи
                        drawRoundRect(
                            color = outfitDark,
                            topLeft = Offset(cx - neckW * 1.18f, shoulderTop - h * 0.025f),
                            size = Size(neckW * 2.36f, h * 0.095f),
                            cornerRadius = CornerRadius(w * 0.06f)
                        )
                        // Вырез шеи внутри капюшона
                        drawRoundRect(
                            color = skin,
                            topLeft = Offset(cx - neckW * 0.62f, shoulderTop - h * 0.014f),
                            size = Size(neckW * 1.24f, h * 0.048f),
                            cornerRadius = CornerRadius(neckW * 0.5f)
                        )
                        // Шнурки худи
                        val stringStroke = (w * 0.010f).coerceAtLeast(1.2f)
                        drawLine(
                            color = stringColor,
                            start = Offset(cx - w * 0.032f, shoulderTop + h * 0.055f),
                            end = Offset(cx - w * 0.032f, shoulderTop + h * 0.155f),
                            strokeWidth = stringStroke,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = stringColor,
                            start = Offset(cx + w * 0.032f, shoulderTop + h * 0.055f),
                            end = Offset(cx + w * 0.032f, shoulderTop + h * 0.140f),
                            strokeWidth = stringStroke,
                            cap = StrokeCap.Round
                        )
                        // Верхний край кармана-кенгуру
                        drawRoundRect(
                            color = outfitDark.copy(alpha = 0.55f),
                            topLeft = Offset(cx - hoodieW * 0.24f, shoulderTop + h * 0.21f),
                            size = Size(hoodieW * 0.48f, h * 0.10f),
                            cornerRadius = CornerRadius(w * 0.035f)
                        )
                    }
                    "tank" -> {
                        // Открытые плечи и руки (кожа)
                        drawRoundRect(
                            color = skin,
                            topLeft = Offset(cx - shoulderW / 2f, shoulderTop),
                            size = Size(shoulderW, h * 0.38f),
                            cornerRadius = CornerRadius(shoulderRadius)
                        )
                        // Узкий корпус майки по центру
                        val bodyW = shoulderW * 0.66f
                        val bodyTop = shoulderTop + h * 0.055f
                        drawRoundRect(
                            color = outfit,
                            topLeft = Offset(cx - bodyW / 2f, bodyTop),
                            size = Size(bodyW, h * 0.33f),
                            cornerRadius = CornerRadius(w * 0.055f)
                        )
                        // Лямки майки
                        val strapW = if (isFemale) w * 0.044f else w * 0.062f
                        val strapXOffset = bodyW * 0.5f - strapW * 0.5f
                        drawRoundRect(
                            color = outfit,
                            topLeft = Offset(cx - strapXOffset - strapW / 2f, shoulderTop - h * 0.004f),
                            size = Size(strapW, h * 0.095f),
                            cornerRadius = CornerRadius(strapW * 0.45f)
                        )
                        drawRoundRect(
                            color = outfit,
                            topLeft = Offset(cx + strapXOffset - strapW / 2f, shoulderTop - h * 0.004f),
                            size = Size(strapW, h * 0.095f),
                            cornerRadius = CornerRadius(strapW * 0.45f)
                        )
                        // Глубокий округлый вырез майки
                        val scoopW = bodyW * 0.56f
                        val scoopH = if (isFemale) h * 0.115f else h * 0.090f
                        drawOval(
                            color = skin,
                            topLeft = Offset(cx - scoopW / 2f, shoulderTop - h * 0.01f),
                            size = Size(scoopW, scoopH)
                        )
                    }
                    "shirt" -> {
                        drawRoundRect(
                            color = outfit,
                            topLeft = Offset(cx - shoulderW / 2f, shoulderTop),
                            size = Size(shoulderW, h * 0.38f),
                            cornerRadius = CornerRadius(shoulderRadius * 0.85f)
                        )
                        // Центральная планка и пуговицы
                        drawLine(
                            color = outfitDark,
                            start = Offset(cx, shoulderTop + h * 0.04f),
                            end = Offset(cx, shoulderTop + h * 0.36f),
                            strokeWidth = (w * 0.012f).coerceAtLeast(1.2f)
                        )
                        val btnR = (w * 0.012f).coerceAtLeast(1.3f)
                        drawCircle(color = outfitLight, radius = btnR, center = Offset(cx, shoulderTop + h * 0.125f))
                        drawCircle(color = outfitLight, radius = btnR, center = Offset(cx, shoulderTop + h * 0.21f))
                        // V-вырез шеи
                        val vW = if (isFemale) w * 0.13f else w * 0.11f
                        val vPath = Path().apply {
                            moveTo(cx - vW / 2f, shoulderTop - h * 0.012f)
                            lineTo(cx + vW / 2f, shoulderTop - h * 0.012f)
                            lineTo(cx, shoulderTop + h * 0.068f)
                            close()
                        }
                        drawPath(vPath, skin)
                        // Левый и правый отложные воротники
                        val leftCollar = Path().apply {
                            moveTo(cx - vW * 0.55f, shoulderTop - h * 0.008f)
                            lineTo(cx - vW * 0.92f, shoulderTop + h * 0.055f)
                            lineTo(cx - w * 0.010f, shoulderTop + h * 0.068f)
                            close()
                        }
                        val rightCollar = Path().apply {
                            moveTo(cx + vW * 0.55f, shoulderTop - h * 0.008f)
                            lineTo(cx + vW * 0.92f, shoulderTop + h * 0.055f)
                            lineTo(cx + w * 0.010f, shoulderTop + h * 0.068f)
                            close()
                        }
                        drawPath(leftCollar, outfitLight)
                        drawPath(rightCollar, outfitLight)
                    }
                    "sweater" -> {
                        val swW = shoulderW + w * 0.02f
                        drawRoundRect(
                            color = outfit,
                            topLeft = Offset(cx - swW / 2f, shoulderTop),
                            size = Size(swW, h * 0.38f),
                            cornerRadius = CornerRadius(shoulderRadius * 1.15f)
                        )
                        // Объёмный трикотажный ворот
                        val bandW = if (isFemale) w * 0.185f else w * 0.165f
                        drawRoundRect(
                            color = outfitDark,
                            topLeft = Offset(cx - bandW / 2f, shoulderTop - h * 0.018f),
                            size = Size(bandW, h * 0.068f),
                            cornerRadius = CornerRadius(w * 0.05f)
                        )
                        drawRoundRect(
                            color = skin,
                            topLeft = Offset(cx - bandW * 0.36f, shoulderTop - h * 0.018f),
                            size = Size(bandW * 0.72f, h * 0.036f),
                            cornerRadius = CornerRadius(w * 0.03f)
                        )
                        // Тонкая вертикальная фактура вязки
                        val ribStroke = (w * 0.008f).coerceAtLeast(1f)
                        listOf(-0.18f, -0.09f, 0f, 0.09f, 0.18f).forEach { rx ->
                            drawLine(
                                color = outfitDark.copy(alpha = 0.42f),
                                start = Offset(cx + w * rx, shoulderTop + h * 0.085f),
                                end = Offset(cx + w * rx, shoulderTop + h * 0.34f),
                                strokeWidth = ribStroke,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    else -> {
                        // Футболка: ровные плечи, классический вырез и швы рукавов
                        drawRoundRect(
                            color = outfit,
                            topLeft = Offset(cx - shoulderW / 2f, shoulderTop),
                            size = Size(shoulderW, h * 0.38f),
                            cornerRadius = CornerRadius(shoulderRadius)
                        )
                        val collarW = if (isFemale) w * 0.155f else w * 0.115f
                        val collarH = if (isFemale) h * 0.068f else h * 0.044f
                        drawRoundRect(
                            color = skin,
                            topLeft = Offset(cx - collarW / 2f, shoulderTop - h * 0.012f),
                            size = Size(collarW, collarH),
                            cornerRadius = CornerRadius(collarW * 0.45f)
                        )
                        val seamStroke = (w * 0.009f).coerceAtLeast(1f)
                        val sleeveInset = shoulderW * 0.32f
                        drawLine(
                            color = outfitDark.copy(alpha = 0.45f),
                            start = Offset(cx - sleeveInset, shoulderTop + h * 0.07f),
                            end = Offset(cx - sleeveInset, shoulderTop + h * 0.21f),
                            strokeWidth = seamStroke,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = outfitDark.copy(alpha = 0.45f),
                            start = Offset(cx + sleeveInset, shoulderTop + h * 0.07f),
                            end = Offset(cx + sleeveInset, shoulderTop + h * 0.21f),
                            strokeWidth = seamStroke,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Слой 3: шея, уши и голова
                drawRect(
                    color = skin,
                    topLeft = Offset(cx - neckW / 2f, h * 0.515f),
                    size = Size(neckW, h * 0.145f)
                )
                drawCircle(color = skin, radius = earR, center = Offset(cx - earOffsetX, eyeY + h * 0.004f))
                drawCircle(color = skin, radius = earR, center = Offset(cx + earOffsetX, eyeY + h * 0.004f))
                // Овал лица: более мягкий/вытянутый для female, более плотный для male
                drawOval(
                    color = skin,
                    topLeft = Offset(cx - headRx, headY - headRy),
                    size = Size(headRx * 2f, headRy * 2f)
                )
                if (!isFemale) {
                    // Более выраженная линия челюсти для male
                    drawRoundRect(
                        color = skin,
                        topLeft = Offset(cx - headRx * 0.78f, headY + headRy * 0.18f),
                        size = Size(headRx * 1.56f, headRy * 0.76f),
                        cornerRadius = CornerRadius(w * 0.075f)
                    )
                }

                // Лёгкий румянец у female — усиливает мягкий характер образа
                if (isFemale) {
                    val blushColor = Color(0x47E57373)
                    drawOval(
                        color = blushColor,
                        topLeft = Offset(cx - eyeDx - w * 0.042f, eyeY + h * 0.028f),
                        size = Size(w * 0.056f, h * 0.028f)
                    )
                    drawOval(
                        color = blushColor,
                        topLeft = Offset(cx + eyeDx - w * 0.014f, eyeY + h * 0.028f),
                        size = Size(w * 0.056f, h * 0.028f)
                    )
                }

                // Слой 4: волосы сверху (под кепкой верх скрыт, остаются только пряди ниже козырька)
                if (wearingCap) {
                    if (hairStyle == 1 || hairStyle == 2) {
                        val sideTop = hairTopCenterY + h * 0.014f
                        val sideH = if (hairStyle == 1) h * 0.315f else h * 0.195f
                        val sideW = w * 0.052f
                        drawRoundRect(
                            color = hair,
                            topLeft = Offset(cx - headRx - sideW * 0.65f, sideTop),
                            size = Size(sideW, sideH),
                            cornerRadius = CornerRadius(w * 0.026f)
                        )
                        drawRoundRect(
                            color = hair,
                            topLeft = Offset(cx + headRx - sideW * 0.35f, sideTop),
                            size = Size(sideW, sideH),
                            cornerRadius = CornerRadius(w * 0.026f)
                        )
                    }
                } else when (hairStyle) {
                    4 -> {
                        // Короткая стрижка «ёжик»
                        drawArc(
                            color = hair, startAngle = 180f, sweepAngle = 180f, useCenter = true,
                            topLeft = Offset(cx - capR * 0.94f, hairTopCenterY - capR * 0.90f),
                            size = Size(capR * 1.88f, capR * 1.80f)
                        )
                        drawArc(
                            color = Color.Black.copy(alpha = 0.12f), startAngle = 200f, sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(cx - capR * 0.84f, hairTopCenterY - capR * 0.80f),
                            size = Size(capR * 1.68f, capR * 1.60f),
                            style = Stroke(width = w * 0.012f)
                        )
                    }
                    3 -> {
                        // Кудри сверху: все круги выше линии бровей
                        drawArc(
                            color = hair, startAngle = 180f, sweepAngle = 180f, useCenter = true,
                            topLeft = Offset(cx - capR * 0.96f, hairTopCenterY - capR * 0.92f),
                            size = Size(capR * 1.92f, capR * 1.84f)
                        )
                        listOf(-155f, -125f, -95f, -65f, -35f).forEach { deg ->
                            val rad = Math.toRadians(deg.toDouble())
                            drawCircle(
                                color = hair,
                                radius = w * 0.050f,
                                center = Offset(
                                    cx + (capR * 0.72f * cos(rad)).toFloat(),
                                    hairTopCenterY - h * 0.012f + (capR * 0.62f * sin(rad)).toFloat()
                                )
                            )
                        }
                    }
                    else -> {
                        drawArc(
                            color = hair, startAngle = 180f, sweepAngle = 180f, useCenter = true,
                            topLeft = Offset(cx - capR, hairTopCenterY - capR * 0.96f),
                            size = Size(capR * 2f, capR * 1.92f)
                        )
                        // Аккуратная чёлка строго выше бровей (не пересекает глаза)
                        val fringeH = h * 0.036f
                        val fringeTop = hairTopCenterY - fringeH * 0.45f
                        if (isFemale && hairStyle == 0) {
                            // Боковой пробор с мягким уклоном для короткой женской стрижки
                            drawRoundRect(
                                color = hair,
                                topLeft = Offset(cx - headRx * 0.90f, fringeTop),
                                size = Size(headRx * 1.25f, fringeH),
                                cornerRadius = CornerRadius(w * 0.025f)
                            )
                        } else {
                            drawRoundRect(
                                color = hair,
                                topLeft = Offset(cx - headRx * 0.92f, fringeTop),
                                size = Size(headRx * 1.84f, fringeH),
                                cornerRadius = CornerRadius(w * 0.025f)
                            )
                        }

                        // Боковые пряди: строго снаружи глаз и бровей
                        if (hairStyle == 1 || hairStyle == 2) {
                            val sideH = if (hairStyle == 1) h * 0.34f else h * 0.22f
                            val sideW = w * 0.052f
                            drawRoundRect(
                                color = hair,
                                topLeft = Offset(cx - headRx - sideW * 0.65f, hairTopCenterY - h * 0.01f),
                                size = Size(sideW, sideH),
                                cornerRadius = CornerRadius(w * 0.026f)
                            )
                            drawRoundRect(
                                color = hair,
                                topLeft = Offset(cx + headRx - sideW * 0.35f, hairTopCenterY - h * 0.01f),
                                size = Size(sideW, sideH),
                                cornerRadius = CornerRadius(w * 0.026f)
                            )
                        }
                    }
                }

                // Слой 5: брови (тонкие и чуть выше для female, плотнее для male)
                val browTilt = when {
                    eyeStyle == 4 -> -h * 0.008f
                    mouthStyle == 0 -> -h * 0.005f
                    else -> h * 0.004f
                }
                val browW = if (isFemale) w * 0.028f else w * 0.034f
                val browStroke = if (isFemale) w * 0.009f else w * 0.013f
                drawLine(
                    color = hair,
                    start = Offset(cx - eyeDx - browW, browY - browTilt),
                    end = Offset(cx - eyeDx + browW, browY + browTilt),
                    strokeWidth = browStroke, cap = StrokeCap.Round
                )
                drawLine(
                    color = hair,
                    start = Offset(cx + eyeDx - browW, browY + browTilt),
                    end = Offset(cx + eyeDx + browW, browY - browTilt),
                    strokeWidth = browStroke, cap = StrokeCap.Round
                )

                // Слой 6: глаза (на чистой зоне лица ниже волос и бровей)
                fun normalEye(x: Float) {
                    drawCircle(color = ink, radius = w * 0.018f, center = Offset(x, eyeY))
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = w * 0.0055f,
                        center = Offset(x - w * 0.006f, eyeY - h * 0.006f)
                    )
                }

                fun happyEye(x: Float) {
                    drawArc(
                        color = ink, startAngle = 200f, sweepAngle = 140f, useCenter = false,
                        topLeft = Offset(x - w * 0.030f, eyeY - h * 0.018f),
                        size = Size(w * 0.060f, h * 0.042f),
                        style = Stroke(width = w * 0.012f, cap = StrokeCap.Round)
                    )
                }

                fun calmEye(x: Float) {
                    drawLine(
                        color = ink, start = Offset(x - w * 0.030f, eyeY),
                        end = Offset(x + w * 0.030f, eyeY),
                        strokeWidth = w * 0.012f, cap = StrokeCap.Round
                    )
                }

                fun surprisedEye(x: Float) {
                    drawCircle(
                        color = ink, radius = w * 0.026f, center = Offset(x, eyeY),
                        style = Stroke(width = w * 0.009f)
                    )
                    drawCircle(color = ink, radius = w * 0.011f, center = Offset(x, eyeY))
                }

                when (eyeStyle) {
                    1 -> { happyEye(cx - eyeDx); happyEye(cx + eyeDx) }
                    2 -> { calmEye(cx - eyeDx); calmEye(cx + eyeDx) }
                    3 -> { normalEye(cx - eyeDx); calmEye(cx + eyeDx) }
                    4 -> { surprisedEye(cx - eyeDx); surprisedEye(cx + eyeDx) }
                    else -> { normalEye(cx - eyeDx); normalEye(cx + eyeDx) }
                }

                // Женский персонаж: выразительные аккуратные ресницы у внешних уголков глаз
                if (isFemale) {
                    val lashStroke = w * 0.010f
                    drawLine(
                        color = ink,
                        start = Offset(cx - eyeDx - w * 0.022f, eyeY - h * 0.008f),
                        end = Offset(cx - eyeDx - w * 0.042f, eyeY - h * 0.024f),
                        strokeWidth = lashStroke, cap = StrokeCap.Round
                    )
                    drawLine(
                        color = ink,
                        start = Offset(cx + eyeDx + w * 0.022f, eyeY - h * 0.008f),
                        end = Offset(cx + eyeDx + w * 0.042f, eyeY - h * 0.024f),
                        strokeWidth = lashStroke, cap = StrokeCap.Round
                    )
                }

                // Слой 7: рот
                when (mouthStyle) {
                    1 -> drawLine(
                        color = ink, start = Offset(cx - w * 0.042f, mouthY),
                        end = Offset(cx + w * 0.042f, mouthY),
                        strokeWidth = w * 0.012f, cap = StrokeCap.Round
                    )
                    2 -> drawArc(
                        color = ink, startAngle = 0f, sweepAngle = 100f, useCenter = false,
                        topLeft = Offset(cx - w * 0.024f, mouthY - h * 0.019f),
                        size = Size(w * 0.072f, h * 0.042f),
                        style = Stroke(width = w * 0.012f, cap = StrokeCap.Round)
                    )
                    3 -> drawOval(
                        color = ink,
                        topLeft = Offset(cx - w * 0.028f, mouthY - h * 0.018f),
                        size = Size(w * 0.056f, h * 0.038f)
                    )
                    else -> drawArc(
                        color = ink, startAngle = 20f, sweepAngle = 140f, useCenter = false,
                        topLeft = Offset(cx - w * 0.052f, mouthY - h * 0.028f),
                        size = Size(w * 0.104f, h * 0.056f),
                        style = Stroke(width = w * 0.012f, cap = StrokeCap.Round)
                    )
                }

                // Слой 8: аксессуар
                when (accessory) {
                    1 -> {
                        val r = w * 0.042f
                        drawCircle(color = ink, radius = r, center = Offset(cx - eyeDx, eyeY), style = Stroke(width = w * 0.010f))
                        drawCircle(color = ink, radius = r, center = Offset(cx + eyeDx, eyeY), style = Stroke(width = w * 0.010f))
                        drawLine(
                            color = ink, start = Offset(cx - eyeDx + r, eyeY), end = Offset(cx + eyeDx - r, eyeY),
                            strokeWidth = w * 0.010f, cap = StrokeCap.Round
                        )
                        drawLine(
                            color = ink, start = Offset(cx - eyeDx - r, eyeY), end = Offset(cx - earOffsetX, eyeY),
                            strokeWidth = w * 0.010f, cap = StrokeCap.Round
                        )
                        drawLine(
                            color = ink, start = Offset(cx + eyeDx + r, eyeY), end = Offset(cx + earOffsetX, eyeY),
                            strokeWidth = w * 0.010f, cap = StrokeCap.Round
                        )
                    }
                    2 -> {
                        val hpR = maxOf(headRx + w * 0.048f, capR + w * 0.025f)
                        drawArc(
                            color = accent, startAngle = 180f, sweepAngle = 180f, useCenter = false,
                            topLeft = Offset(cx - hpR, hairTopCenterY - hpR + h * 0.02f),
                            size = Size(hpR * 2f, hpR * 2f),
                            style = Stroke(width = w * 0.026f, cap = StrokeCap.Round)
                        )
                        drawRoundRect(
                            color = accent, topLeft = Offset(cx - earOffsetX - w * 0.040f, eyeY - h * 0.038f),
                            size = Size(w * 0.052f, h * 0.105f), cornerRadius = CornerRadius(w * 0.024f)
                        )
                        drawRoundRect(
                            color = accent, topLeft = Offset(cx + earOffsetX - w * 0.012f, eyeY - h * 0.038f),
                            size = Size(w * 0.052f, h * 0.105f), cornerRadius = CornerRadius(w * 0.024f)
                        )
                    }
                    3 -> {
                        val capW = maxOf(headRx * 2.40f, capR * 2.18f)
                        val capH = capW * 0.96f
                        drawArc(
                            color = accent, startAngle = 180f, sweepAngle = 180f, useCenter = true,
                            topLeft = Offset(cx - capW / 2f, hairTopCenterY - capH / 2f + h * 0.008f),
                            size = Size(capW, capH)
                        )
                        drawRoundRect(
                            color = accent, topLeft = Offset(cx - capW * 0.54f, hairTopCenterY - h * 0.012f),
                            size = Size(capW * 1.08f, h * 0.032f), cornerRadius = CornerRadius(w * 0.016f)
                        )
                    }
                    4 -> {
                        drawCircle(color = gold, radius = w * 0.017f, center = Offset(cx - earOffsetX - w * 0.008f, eyeY + h * 0.045f))
                        drawCircle(color = gold, radius = w * 0.017f, center = Offset(cx + earOffsetX + w * 0.008f, eyeY + h * 0.045f))
                    }
                    5 -> {
                        drawRoundRect(
                            color = maskColor, topLeft = Offset(cx - w * 0.125f, mouthY - h * 0.042f),
                            size = Size(w * 0.25f, h * 0.092f), cornerRadius = CornerRadius(w * 0.032f)
                        )
                        drawLine(
                            color = maskColor, start = Offset(cx - w * 0.125f, mouthY - h * 0.018f),
                            end = Offset(cx - earOffsetX, mouthY - h * 0.052f),
                            strokeWidth = w * 0.011f, cap = StrokeCap.Round
                        )
                        drawLine(
                            color = maskColor, start = Offset(cx + w * 0.125f, mouthY - h * 0.018f),
                            end = Offset(cx + earOffsetX, mouthY - h * 0.052f),
                            strokeWidth = w * 0.011f, cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        // Слой 9: рамка строго по контуру формы, всегда внутри границ
        drawAvatarFrame(frameShape, frameStyle, glowColor, cx, cy, frameR, strokeBase, w)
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
        val px = cx + (r * cos(a)).toFloat()
        val py = cy + (r * sin(a)).toFloat()
        if (i == 0) moveTo(px, py) else lineTo(px, py)
    }
    close()
}

/** Единый контур формы рамки — используется и для обрезки фона, и для обводки. */
private fun avatarFramePath(shape: String, cx: Float, cy: Float, r: Float): Path = Path().apply {
    when (shape) {
        "rounded_square" -> {
            addRoundRect(
                RoundRect(
                    left = cx - r,
                    top = cy - r,
                    right = cx + r,
                    bottom = cy + r,
                    cornerRadius = CornerRadius(r * 0.34f)
                )
            )
        }
        "capsule" -> {
            val hh = r * 0.72f
            addRoundRect(
                RoundRect(
                    left = cx - r,
                    top = cy - hh,
                    right = cx + r,
                    bottom = cy + hh,
                    cornerRadius = CornerRadius(hh)
                )
            )
        }
        "hexagon" -> addPath(hexagonPath(cx, cy, r))
        else -> addOval(Rect(cx - r, cy - r, cx + r, cy + r))
    }
}

/** Рамка вокруг аватара: форма, стиль и цвет всегда внутри контейнера. */
private fun DrawScope.drawAvatarFrame(
    shape: String,
    style: String,
    glowId: String,
    cx: Float,
    cy: Float,
    outerR: Float,
    thin: Float,
    w: Float
) {
    val col = if (glowId == "none") Color(0x99FFFFFF) else avatarGlowColor(glowId)

    fun paint(
        color: Color = col,
        brush: Brush? = null,
        width: Float,
        inset: Float = 0f,
        effect: PathEffect? = null
    ) {
        val rr = (outerR - inset).coerceAtLeast(1f)
        val path = avatarFramePath(shape, cx, cy, rr)
        val st = Stroke(width = width, pathEffect = effect)
        if (brush != null) drawPath(path, brush, style = st)
        else drawPath(path, color, style = st)
    }

    when (style) {
        "double" -> {
            paint(width = thin)
            paint(width = thin * 0.65f, inset = (w * 0.036f).coerceAtLeast(thin * 1.8f))
        }
        "gradient" -> paint(
            brush = Brush.sweepGradient(listOf(col, col.copy(alpha = 0.35f), col)),
            width = thin * 1.35f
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
    Canvas(modifier.clipToBounds()) {
        val sw = size.minDimension * 0.07f
        val r = (size.minDimension / 2f * 0.82f - sw / 2f).coerceAtLeast(1f)
        drawPath(avatarFramePath(shape, center.x, center.y, r), color, style = Stroke(sw))
    }
}

/** Мини-превью стиля рамки для редактора внешности. */
@Composable
fun FrameStylePreview(style: String, selected: Boolean, modifier: Modifier = Modifier) {
    val color = if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier.clipToBounds()) {
        val sw = size.minDimension * 0.07f
        val maxSw = if (style == "gradient") sw * 1.2f else sw
        val r = (size.minDimension / 2f * 0.82f - maxSw / 2f).coerceAtLeast(1f)
        val c = center
        when (style) {
            "double" -> {
                drawCircle(color, center = c, radius = r, style = Stroke(sw))
                drawCircle(color, center = c, radius = r * 0.68f, style = Stroke(sw * 0.6f))
            }
            "gradient" -> drawCircle(
                Brush.sweepGradient(listOf(color, color.copy(alpha = 0.35f), color)),
                center = c, radius = r, style = Stroke(maxSw)
            )
            "level" -> drawCircle(
                color, center = c, radius = r,
                style = Stroke(sw, pathEffect = PathEffect.dashPathEffect(floatArrayOf(sw * 2.5f, sw * 2f)))
            )
            else -> drawCircle(color, center = c, radius = r, style = Stroke(sw))
        }
    }
}
