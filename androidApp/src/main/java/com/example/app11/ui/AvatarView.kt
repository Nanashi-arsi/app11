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
                // Нормализация неизвестных индексов для совместимости со старыми данными
                val safeHairStyle = if (hairStyle in 0..9) hairStyle else 0
                val safeAccessory = if (accessory in 0..7) accessory else 0
                // Пропорции лица, шеи и плеч явно различаются для male / female
                val wearingHeadwear = safeAccessory == 3 || safeAccessory == 7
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
                val hairDark = blend(hair, Color.Black, 0.20f)

                // Слой 1: волосы сзади (зависят от причёски, пола и наличия головного убора)
                when (safeHairStyle) {
                    1 -> {
                        val backW = if (isFemale) w * 0.46f else w * 0.44f
                        val backTop = if (wearingHeadwear) hairTopCenterY + h * 0.005f else headY - headRy * 1.1f
                        val backH = if (wearingHeadwear) (headY + h * 0.31f - backTop) else h * 0.54f
                        drawRoundRect(
                            color = hair,
                            topLeft = Offset(cx - backW / 2f, backTop),
                            size = Size(backW, backH),
                            cornerRadius = CornerRadius(if (wearingHeadwear) w * 0.08f else w * 0.19f)
                        )
                    }
                    2 -> {
                        val backW = if (isFemale) w * 0.44f else w * 0.43f
                        val backTop = if (wearingHeadwear) hairTopCenterY + h * 0.005f else headY - headRy * 1.05f
                        val backH = if (wearingHeadwear) (headY + h * 0.16f - backTop) else h * 0.37f
                        drawRoundRect(
                            color = hair,
                            topLeft = Offset(cx - backW / 2f, backTop),
                            size = Size(backW, backH),
                            cornerRadius = CornerRadius(if (wearingHeadwear) w * 0.08f else w * 0.16f)
                        )
                    }
                    3 -> {
                        // Кудри по контуру затылка и висков (под головным убором скрываем верхние)
                        val r = w * 0.068f
                        val curlAngles = if (wearingHeadwear) listOf(15f, 165f)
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
                    5 -> {
                        // Хвост: боковой поток волос сзади и резинка (виден даже под кепкой/шляпой)
                        val tailDir = if (isFemale) 1f else 1f
                        val tieX = cx + tailDir * headRx * 0.92f
                        val tieY = if (wearingHeadwear) headY + h * 0.03f else hairTopCenterY + h * 0.01f
                        val tailPath = Path().apply {
                            moveTo(tieX, tieY)
                            quadraticTo(
                                cx + headRx * 1.72f, tieY + h * 0.04f,
                                cx + headRx * 1.48f, headY + h * 0.25f
                            )
                            quadraticTo(
                                cx + headRx * 1.12f, headY + h * 0.27f,
                                cx + headRx * 0.98f, headY + h * 0.16f
                            )
                            quadraticTo(
                                cx + headRx * 1.18f, tieY + h * 0.06f,
                                tieX - w * 0.015f, tieY + h * 0.015f
                            )
                            close()
                        }
                        drawPath(tailPath, hair)
                        drawCircle(color = accent, radius = w * 0.026f, center = Offset(tieX, tieY + h * 0.006f))
                    }
                    6 -> {
                        // Пучок: высокий круглый пучок на макушке с резинкой (прячем верх под головным убором)
                        if (!wearingHeadwear) {
                            val bunY = hairTopCenterY - capR * 0.92f
                            val bunR = if (isFemale) w * 0.095f else w * 0.082f
                            drawCircle(color = hair, radius = bunR, center = Offset(cx, bunY))
                            drawCircle(
                                color = hairDark.copy(alpha = 0.28f),
                                radius = bunR * 0.72f,
                                center = Offset(cx, bunY),
                                style = Stroke(width = w * 0.011f)
                            )
                            drawRoundRect(
                                color = accent,
                                topLeft = Offset(cx - bunR * 0.70f, bunY + bunR * 0.58f),
                                size = Size(bunR * 1.40f, h * 0.024f),
                                cornerRadius = CornerRadius(w * 0.014f)
                            )
                        }
                    }
                    7 -> {
                        // Волны: мягкие волнистые пряди до плеч с обеих сторон
                        val waveTop = if (wearingHeadwear) hairTopCenterY + h * 0.008f else headY - headRy * 1.05f
                        val waveBottom = headY + h * 0.34f
                        val backW = if (isFemale) w * 0.45f else w * 0.43f
                        drawRoundRect(
                            color = hair,
                            topLeft = Offset(cx - backW / 2f, waveTop),
                            size = Size(backW, waveBottom - waveTop),
                            cornerRadius = CornerRadius(w * 0.14f)
                        )
                        val scallopR = w * 0.056f
                        listOf(0.06f, 0.16f, 0.26f).forEachIndexed { idx, dy ->
                            val rx = if (idx % 2 == 0) w * 0.225f else w * 0.205f
                            drawCircle(color = hair, radius = scallopR, center = Offset(cx - rx, headY + h * dy))
                            drawCircle(color = hair, radius = scallopR, center = Offset(cx + rx, headY + h * dy))
                        }
                    }
                    8 -> {
                        // Пикси: компактный затылок и мягко очерченный силуэт
                        if (!wearingHeadwear) {
                            drawRoundRect(
                                color = hair,
                                topLeft = Offset(cx - headRx * 1.12f, headY - headRy * 0.96f),
                                size = Size(headRx * 2.24f, h * 0.22f),
                                cornerRadius = CornerRadius(w * 0.12f)
                            )
                        }
                    }
                    0 -> if (isFemale) {
                        // Мягкий объём короткой женской стрижки за ушами
                        val shortTop = if (wearingHeadwear) hairTopCenterY + h * 0.008f else headY - headRy * 0.95f
                        val shortH = if (wearingHeadwear) (headY + h * 0.105f - shortTop) else h * 0.27f
                        drawRoundRect(
                            color = hair,
                            topLeft = Offset(cx - w * 0.205f, shortTop),
                            size = Size(w * 0.41f, shortH),
                            cornerRadius = CornerRadius(if (wearingHeadwear) w * 0.08f else w * 0.16f)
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
                    "jacket" -> {
                        val jkW = shoulderW + w * 0.036f
                        // Внешний корпус куртки
                        drawRoundRect(
                            color = outfit,
                            topLeft = Offset(cx - jkW / 2f, shoulderTop - h * 0.004f),
                            size = Size(jkW, h * 0.39f),
                            cornerRadius = CornerRadius(shoulderRadius * 0.92f)
                        )
                        // Стоячий воротник
                        drawRoundRect(
                            color = outfitDark,
                            topLeft = Offset(cx - neckW * 1.15f, shoulderTop - h * 0.028f),
                            size = Size(neckW * 2.30f, h * 0.082f),
                            cornerRadius = CornerRadius(w * 0.04f)
                        )
                        // Внутренняя футболка в разрезе молнии
                        val innerW = neckW * 0.98f
                        drawRoundRect(
                            color = Color(0xFFE9EDF3),
                            topLeft = Offset(cx - innerW / 2f, shoulderTop + h * 0.01f),
                            size = Size(innerW, h * 0.37f),
                            cornerRadius = CornerRadius(w * 0.02f)
                        )
                        // Вырез шеи
                        drawOval(
                            color = skin,
                            topLeft = Offset(cx - neckW * 0.62f, shoulderTop - h * 0.02f),
                            size = Size(neckW * 1.24f, h * 0.066f)
                        )
                        // Молнии по краям борта и нагрудный карман
                        val zipStroke = (w * 0.010f).coerceAtLeast(1.2f)
                        drawLine(
                            color = outfitLight,
                            start = Offset(cx - innerW / 2f, shoulderTop + h * 0.045f),
                            end = Offset(cx - innerW / 2f, shoulderTop + h * 0.36f),
                            strokeWidth = zipStroke
                        )
                        drawLine(
                            color = outfitLight,
                            start = Offset(cx + innerW / 2f, shoulderTop + h * 0.045f),
                            end = Offset(cx + innerW / 2f, shoulderTop + h * 0.36f),
                            strokeWidth = zipStroke
                        )
                        drawLine(
                            color = outfitDark,
                            start = Offset(cx + jkW * 0.16f, shoulderTop + h * 0.145f),
                            end = Offset(cx + jkW * 0.30f, shoulderTop + h * 0.145f),
                            strokeWidth = zipStroke,
                            cap = StrokeCap.Round
                        )
                    }
                    "suit" -> {
                        val suitW = shoulderW + w * 0.024f
                        drawRoundRect(
                            color = outfit,
                            topLeft = Offset(cx - suitW / 2f, shoulderTop),
                            size = Size(suitW, h * 0.39f),
                            cornerRadius = CornerRadius(shoulderRadius * 0.72f)
                        )
                        // Белая рубашка V-клином
                        val vW = if (isFemale) w * 0.16f else w * 0.14f
                        val shirtPath = Path().apply {
                            moveTo(cx - vW / 2f, shoulderTop - h * 0.01f)
                            lineTo(cx + vW / 2f, shoulderTop - h * 0.01f)
                            lineTo(cx, shoulderTop + h * 0.25f)
                            close()
                        }
                        drawPath(shirtPath, Color(0xFFF3F5F8))
                        // Острые лацканы пиджака
                        val lapelL = Path().apply {
                            moveTo(cx - vW * 0.50f, shoulderTop - h * 0.008f)
                            lineTo(cx - vW * 1.02f, shoulderTop + h * 0.095f)
                            lineTo(cx - vW * 0.56f, shoulderTop + h * 0.145f)
                            lineTo(cx, shoulderTop + h * 0.25f)
                            close()
                        }
                        val lapelR = Path().apply {
                            moveTo(cx + vW * 0.50f, shoulderTop - h * 0.008f)
                            lineTo(cx + vW * 1.02f, shoulderTop + h * 0.095f)
                            lineTo(cx + vW * 0.56f, shoulderTop + h * 0.145f)
                            lineTo(cx, shoulderTop + h * 0.25f)
                            close()
                        }
                        drawPath(lapelL, outfitDark)
                        drawPath(lapelR, outfitDark)
                        // Галстук (для мужского силуэта) или брошь/платок
                        if (!isFemale) {
                            val tiePath = Path().apply {
                                moveTo(cx - w * 0.016f, shoulderTop + h * 0.032f)
                                lineTo(cx + w * 0.016f, shoulderTop + h * 0.032f)
                                lineTo(cx + w * 0.024f, shoulderTop + h * 0.19f)
                                lineTo(cx, shoulderTop + h * 0.225f)
                                lineTo(cx - w * 0.024f, shoulderTop + h * 0.19f)
                                close()
                            }
                            drawPath(tiePath, accent)
                        }
                        // Нагрудный платок
                        drawRect(
                            color = Color(0xFFF3F5F8),
                            topLeft = Offset(cx + suitW * 0.17f, shoulderTop + h * 0.155f),
                            size = Size(w * 0.055f, h * 0.020f)
                        )
                        // Вырез шеи
                        drawOval(
                            color = skin,
                            topLeft = Offset(cx - vW * 0.36f, shoulderTop - h * 0.02f),
                            size = Size(vW * 0.72f, h * 0.055f)
                        )
                    }
                    "dress" -> {
                        // Открытые плечи (кожа) + элегантный лиф и расклешённая юбка
                        drawRoundRect(
                            color = skin,
                            topLeft = Offset(cx - shoulderW / 2f, shoulderTop),
                            size = Size(shoulderW, h * 0.20f),
                            cornerRadius = CornerRadius(shoulderRadius)
                        )
                        val waistW = shoulderW * 0.62f
                        val skirtW = shoulderW * 0.96f
                        val bodicePath = Path().apply {
                            moveTo(cx - shoulderW * 0.36f, shoulderTop + h * 0.03f)
                            lineTo(cx + shoulderW * 0.36f, shoulderTop + h * 0.03f)
                            lineTo(cx + waistW / 2f, shoulderTop + h * 0.20f)
                            lineTo(cx + skirtW / 2f, shoulderTop + h * 0.39f)
                            lineTo(cx - skirtW / 2f, shoulderTop + h * 0.39f)
                            lineTo(cx - waistW / 2f, shoulderTop + h * 0.20f)
                            close()
                        }
                        drawPath(bodicePath, outfit)
                        // Тонкие бретели
                        val strapW = w * 0.028f
                        drawRoundRect(
                            color = outfit,
                            topLeft = Offset(cx - shoulderW * 0.31f, shoulderTop - h * 0.004f),
                            size = Size(strapW, h * 0.075f),
                            cornerRadius = CornerRadius(strapW * 0.5f)
                        )
                        drawRoundRect(
                            color = outfit,
                            topLeft = Offset(cx + shoulderW * 0.31f - strapW, shoulderTop - h * 0.004f),
                            size = Size(strapW, h * 0.075f),
                            cornerRadius = CornerRadius(strapW * 0.5f)
                        )
                        // Вырез и поясок на талии
                        drawOval(
                            color = skin,
                            topLeft = Offset(cx - waistW * 0.42f, shoulderTop - h * 0.01f),
                            size = Size(waistW * 0.84f, h * 0.095f)
                        )
                        drawRoundRect(
                            color = outfitDark,
                            topLeft = Offset(cx - waistW / 2f, shoulderTop + h * 0.19f),
                            size = Size(waistW, h * 0.028f),
                            cornerRadius = CornerRadius(w * 0.012f)
                        )
                    }
                    "sport" -> {
                        // Спортивная джерси с контрастными рукавами реглан и полосами
                        drawRoundRect(
                            color = outfit,
                            topLeft = Offset(cx - shoulderW / 2f, shoulderTop),
                            size = Size(shoulderW, h * 0.38f),
                            cornerRadius = CornerRadius(shoulderRadius * 0.9f)
                        )
                        // Контрастные плечевые вставки реглан
                        val leftPanel = Path().apply {
                            moveTo(cx - shoulderW * 0.50f, shoulderTop + h * 0.03f)
                            lineTo(cx - shoulderW * 0.19f, shoulderTop)
                            lineTo(cx - shoulderW * 0.30f, shoulderTop + h * 0.38f)
                            lineTo(cx - shoulderW * 0.50f, shoulderTop + h * 0.38f)
                            close()
                        }
                        val rightPanel = Path().apply {
                            moveTo(cx + shoulderW * 0.50f, shoulderTop + h * 0.03f)
                            lineTo(cx + shoulderW * 0.19f, shoulderTop)
                            lineTo(cx + shoulderW * 0.30f, shoulderTop + h * 0.38f)
                            lineTo(cx + shoulderW * 0.50f, shoulderTop + h * 0.38f)
                            close()
                        }
                        drawPath(leftPanel, outfitDark)
                        drawPath(rightPanel, outfitDark)
                        // Спортивные полосы на груди
                        drawLine(
                            color = stringColor.copy(alpha = 0.72f),
                            start = Offset(cx - shoulderW * 0.24f, shoulderTop + h * 0.14f),
                            end = Offset(cx + shoulderW * 0.24f, shoulderTop + h * 0.14f),
                            strokeWidth = (w * 0.016f).coerceAtLeast(1.4f),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = stringColor.copy(alpha = 0.48f),
                            start = Offset(cx - shoulderW * 0.22f, shoulderTop + h * 0.185f),
                            end = Offset(cx + shoulderW * 0.22f, shoulderTop + h * 0.185f),
                            strokeWidth = (w * 0.010f).coerceAtLeast(1f),
                            cap = StrokeCap.Round
                        )
                        // V-образный спортивный ворот
                        val vW = if (isFemale) w * 0.14f else w * 0.13f
                        val sportV = Path().apply {
                            moveTo(cx - vW / 2f, shoulderTop - h * 0.012f)
                            lineTo(cx + vW / 2f, shoulderTop - h * 0.012f)
                            lineTo(cx, shoulderTop + h * 0.068f)
                            close()
                        }
                        drawPath(sportV, skin)
                        drawPath(
                            sportV,
                            color = stringColor,
                            style = Stroke(width = (w * 0.012f).coerceAtLeast(1.2f))
                        )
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

                // Слой 4: волосы сверху (под головным убором верх скрыт, остаются только пряди ниже козырька/полей)
                if (wearingHeadwear) {
                    if (safeHairStyle == 1 || safeHairStyle == 2 || safeHairStyle == 7) {
                        val sideTop = hairTopCenterY + h * 0.014f
                        val sideH = if (safeHairStyle == 2) h * 0.195f else h * 0.315f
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
                } else when (safeHairStyle) {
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
                    5, 6 -> {
                        // Гладкая зачёсанная основа для хвоста / пучка
                        drawArc(
                            color = hair, startAngle = 180f, sweepAngle = 180f, useCenter = true,
                            topLeft = Offset(cx - capR * 0.98f, hairTopCenterY - capR * 0.94f),
                            size = Size(capR * 1.96f, capR * 1.88f)
                        )
                        val shineStroke = (w * 0.011f).coerceAtLeast(1.1f)
                        drawArc(
                            color = hairDark.copy(alpha = 0.25f),
                            startAngle = 210f, sweepAngle = 120f, useCenter = false,
                            topLeft = Offset(cx - capR * 0.72f, hairTopCenterY - capR * 0.68f),
                            size = Size(capR * 1.44f, capR * 1.24f),
                            style = Stroke(width = shineStroke, cap = StrokeCap.Round)
                        )
                        // Тонкая боковая прядь у висков
                        val sideW = w * 0.032f
                        drawRoundRect(
                            color = hair,
                            topLeft = Offset(cx - headRx - sideW * 0.3f, hairTopCenterY - h * 0.01f),
                            size = Size(sideW, h * 0.11f),
                            cornerRadius = CornerRadius(w * 0.02f)
                        )
                        drawRoundRect(
                            color = hair,
                            topLeft = Offset(cx + headRx - sideW * 0.7f, hairTopCenterY - h * 0.01f),
                            size = Size(sideW, h * 0.11f),
                            cornerRadius = CornerRadius(w * 0.02f)
                        )
                    }
                    7 -> {
                        // Волны сверху: мягкий объём и боковые пряди-волны
                        drawArc(
                            color = hair, startAngle = 180f, sweepAngle = 180f, useCenter = true,
                            topLeft = Offset(cx - capR * 1.02f, hairTopCenterY - capR * 0.96f),
                            size = Size(capR * 2.04f, capR * 1.94f)
                        )
                        // Центральный мягкий пробор
                        drawLine(
                            color = hairDark.copy(alpha = 0.30f),
                            start = Offset(cx, hairTopCenterY - capR * 0.85f),
                            end = Offset(cx, hairTopCenterY - h * 0.01f),
                            strokeWidth = (w * 0.010f).coerceAtLeast(1f),
                            cap = StrokeCap.Round
                        )
                        listOf(-1f, 1f).forEach { dir ->
                            val waveSide = Path().apply {
                                val x0 = cx + dir * headRx * 0.94f
                                moveTo(x0, hairTopCenterY - h * 0.01f)
                                quadraticTo(x0 + dir * w * 0.05f, headY + h * 0.06f, x0 + dir * w * 0.015f, headY + h * 0.14f)
                                quadraticTo(x0 + dir * w * 0.06f, headY + h * 0.22f, x0 + dir * w * 0.015f, headY + h * 0.31f)
                                lineTo(x0 - dir * w * 0.032f, headY + h * 0.31f)
                                lineTo(x0 - dir * w * 0.022f, hairTopCenterY - h * 0.01f)
                                close()
                            }
                            drawPath(waveSide, hair)
                        }
                    }
                    8 -> {
                        // Пикси: компактная асимметричная стрижка с перьевой чёлкой набок
                        drawArc(
                            color = hair, startAngle = 180f, sweepAngle = 180f, useCenter = true,
                            topLeft = Offset(cx - capR * 0.98f, hairTopCenterY - capR * 0.96f),
                            size = Size(capR * 1.96f, capR * 1.88f)
                        )
                        val pixieFringe = Path().apply {
                            moveTo(cx - headRx * 0.95f, hairTopCenterY - h * 0.05f)
                            quadraticTo(cx - headRx * 0.25f, hairTopCenterY + h * 0.035f, cx + headRx * 0.85f, hairTopCenterY - h * 0.012f)
                            lineTo(cx + headRx * 0.96f, hairTopCenterY - h * 0.08f)
                            lineTo(cx - headRx * 0.95f, hairTopCenterY - h * 0.09f)
                            close()
                        }
                        drawPath(pixieFringe, hair)
                        // Короткая остроконечная прядь сбоку
                        val spikeL = Path().apply {
                            moveTo(cx - headRx * 1.02f, hairTopCenterY - h * 0.02f)
                            lineTo(cx - headRx * 1.18f, hairTopCenterY + h * 0.08f)
                            lineTo(cx - headRx * 0.88f, hairTopCenterY + h * 0.09f)
                            close()
                        }
                        drawPath(spikeL, hair)
                    }
                    9 -> {
                        // Ирокез: бритые виски и высокий выразительный гребень по центру
                        drawArc(
                            color = hair.copy(alpha = 0.28f), startAngle = 180f, sweepAngle = 180f, useCenter = true,
                            topLeft = Offset(cx - capR * 0.94f, hairTopCenterY - capR * 0.88f),
                            size = Size(capR * 1.88f, capR * 1.76f)
                        )
                        val crestPath = Path().apply {
                            moveTo(cx - w * 0.072f, hairTopCenterY - h * 0.02f)
                            lineTo(cx - w * 0.068f, hairTopCenterY - capR * 1.18f)
                            lineTo(cx - w * 0.022f, hairTopCenterY - capR * 0.98f)
                            lineTo(cx + w * 0.004f, hairTopCenterY - capR * 1.32f)
                            lineTo(cx + w * 0.036f, hairTopCenterY - capR * 1.02f)
                            lineTo(cx + w * 0.072f, hairTopCenterY - capR * 1.16f)
                            lineTo(cx + w * 0.068f, hairTopCenterY - h * 0.02f)
                            close()
                        }
                        drawPath(crestPath, hair)
                        drawLine(
                            color = hairDark.copy(alpha = 0.30f),
                            start = Offset(cx, hairTopCenterY - capR * 1.24f),
                            end = Offset(cx, hairTopCenterY - h * 0.02f),
                            strokeWidth = (w * 0.010f).coerceAtLeast(1f),
                            cap = StrokeCap.Round
                        )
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
                        if (isFemale && safeHairStyle == 0) {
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
                        if (safeHairStyle == 1 || safeHairStyle == 2) {
                            val sideH = if (safeHairStyle == 1) h * 0.34f else h * 0.22f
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
                when (safeAccessory) {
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
                    6 -> {
                        // Шарф: мягкий виток вокруг шеи и спадающий конец с бахромой
                        val scarfColor = Color(0xFFD96459)
                        val scarfShade = Color(0xFFAE463D)
                        val wrapW = maxOf(neckW * 2.15f, shoulderW * 0.50f)
                        val wrapY = shoulderTop - h * 0.032f
                        // Свисающий хвост шарфа справа
                        drawRoundRect(
                            color = scarfShade,
                            topLeft = Offset(cx + w * 0.035f, wrapY + h * 0.04f),
                            size = Size(w * 0.072f, h * 0.20f),
                            cornerRadius = CornerRadius(w * 0.022f)
                        )
                        // Короткая бахрома на конце шарфа
                        val fringeStroke = (w * 0.008f).coerceAtLeast(1f)
                        listOf(0.046f, 0.062f, 0.078f, 0.094f).forEach { fx ->
                            drawLine(
                                color = Color(0xFFF3D5C1),
                                start = Offset(cx + w * fx, wrapY + h * 0.232f),
                                end = Offset(cx + w * fx, wrapY + h * 0.262f),
                                strokeWidth = fringeStroke,
                                cap = StrokeCap.Round
                            )
                        }
                        // Основной ворот шарфа
                        drawRoundRect(
                            color = scarfColor,
                            topLeft = Offset(cx - wrapW / 2f, wrapY),
                            size = Size(wrapW, h * 0.088f),
                            cornerRadius = CornerRadius(w * 0.045f)
                        )
                        // Текстурный шов по центру витка
                        drawLine(
                            color = scarfShade.copy(alpha = 0.45f),
                            start = Offset(cx - wrapW * 0.36f, wrapY + h * 0.044f),
                            end = Offset(cx + wrapW * 0.36f, wrapY + h * 0.044f),
                            strokeWidth = (w * 0.009f).coerceAtLeast(1f),
                            cap = StrokeCap.Round
                        )
                    }
                    7 -> {
                        // Шляпа: купол, широкие поля и контрастная лента
                        val hatColor = Color(0xFF3A3542)
                        val ribbonColor = gold
                        val crownW = maxOf(headRx * 2.10f, capR * 1.92f)
                        val crownH = h * 0.165f
                        val brimY = hairTopCenterY - h * 0.005f
                        // Поля шляпы
                        drawOval(
                            color = hatColor,
                            topLeft = Offset(cx - crownW * 0.80f, brimY - h * 0.018f),
                            size = Size(crownW * 1.60f, h * 0.068f)
                        )
                        // Тулья (купол)
                        drawRoundRect(
                            color = hatColor,
                            topLeft = Offset(cx - crownW / 2f, brimY - crownH + h * 0.012f),
                            size = Size(crownW, crownH),
                            cornerRadius = CornerRadius(w * 0.075f)
                        )
                        // Лента на шляпе
                        drawRoundRect(
                            color = ribbonColor,
                            topLeft = Offset(cx - crownW * 0.50f, brimY - h * 0.036f),
                            size = Size(crownW * 1.00f, h * 0.028f),
                            cornerRadius = CornerRadius(w * 0.010f)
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
