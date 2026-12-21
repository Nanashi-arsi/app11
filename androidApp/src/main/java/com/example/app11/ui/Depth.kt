package com.example.app11.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.app11.ui.theme.AppShapes
import com.example.app11.ui.theme.LocalAppColors

/**
 * Элементы глубины и живости оформления: градиентный фон, полосы прогресса,
 * появление секций и кнопки действий. Только вид — игровые правила не трогают.
 */

/** Вертикальный градиент фона приложения: от background к surface, еле заметный. */
@Composable
fun appBackgroundBrush(): Brush = Brush.verticalGradient(
    listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surface)
)

/**
 * Полоса прогресса: скруглённая, с градиентной заливкой и плавной анимацией
 * значения (700 мс). Высоты по контексту: основной XP 8 dp, компактный XP и
 * испытание 6 dp, перерождение 6–8 dp, ачивки и сравнительная статистика 4 dp.
 * При 0% виден только трек; при любой положительной доле — сегмент не меньше
 * половины высоты, чтобы малая доля не выглядела нулевой.
 */
@Composable
fun GradientProgress(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    colors: List<Color> = listOf(
        LocalAppColors.current.progressFillStart,
        LocalAppColors.current.progressFillEnd
    ),
    trackColor: Color = LocalAppColors.current.progressTrack
) {
    val progress by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f), animationSpec = tween(700), label = "progress"
    )
    Canvas(modifier.height(height).fillMaxWidth()) {
        val r = size.height / 2f
        drawRoundRect(trackColor, cornerRadius = CornerRadius(r))
        val minW = if (progress > 0f) size.height else 0f
        val w = (size.width * progress).coerceAtLeast(minW).coerceAtMost(size.width)
        if (w > 0f) {
            drawRoundRect(
                Brush.horizontalGradient(colors, startX = 0f, endX = size.width),
                size = Size(w, size.height),
                cornerRadius = CornerRadius(r)
            )
        }
    }
}

/**
 * Появление секции или карточки: короткий fade (200 мс),
 * без сдвига, физики и отскока.
 */
@Composable
fun AppearSection(content: @Composable AnimatedVisibilityScope.() -> Unit) {
    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(200)),
        content = content
    )
}

/** Элемент ленивого списка с появлением — вместо обычного item. */
fun LazyListScope.appearItem(content: @Composable () -> Unit) {
    item { AppearSection { content() } }
}

/** Список элементов ленивого списка с появлением — вместо обычного items. */
fun <T> LazyListScope.appearItems(
    list: List<T>,
    key: ((T) -> Any)? = null,
    content: @Composable (T) -> Unit
) {
    items(list, key = key) { AppearSection { content(it) } }
}

/**
 * Залитая кнопка действия: однотонная акцентная заливка, лёгкая тоновая
 * высота (до 2 dp), состояние нажатия, минимальная высота 52 dp.
 */
@Composable
fun AppButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    shape: Shape = AppShapes.medium,
    content: @Composable RowScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f, animationSpec = tween(120), label = "btnPress"
    )
    Button(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 52.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale },
        enabled = enabled,
        shape = shape,
        interactionSource = interaction,
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor = contentColor,
            disabledContainerColor = LocalAppColors.current.disabledSurface,
            disabledContentColor = LocalAppColors.current.disabledContent
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 2.dp, pressedElevation = 2.dp, disabledElevation = 0.dp
        ),
        content = content
    )
}

/**
 * Кнопка-обводка: прозрачная заливка, нейтральная рамка и акцентный текст;
 * минимальная высота 48 dp. Цвет текста можно переопределить.
 */
@Composable
fun AppOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color = MaterialTheme.colorScheme.primary,
    border: BorderStroke? = null,
    shape: Shape = AppShapes.medium,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val disabledContent = LocalAppColors.current.disabledContent
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        shape = shape,
        border = border ?: BorderStroke(
            1.dp,
            if (enabled) MaterialTheme.colorScheme.outline
            else disabledContent
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = if (enabled) contentColor else disabledContent,
            disabledContentColor = disabledContent
        ),
        contentPadding = contentPadding,
        content = content
    )
}
