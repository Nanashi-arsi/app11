package com.example.app11.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
 * Полоса прогресса: скруглённая, с градиентной заливкой primary → secondary
 * и плавной анимацией значения (700 мс). Стандартная высота — 8 dp.
 */
@Composable
fun GradientProgress(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    colors: List<Color> = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary),
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant
) {
    val progress by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f), animationSpec = tween(700), label = "progress"
    )
    Canvas(modifier.height(height).fillMaxWidth()) {
        val r = size.height / 2f
        drawRoundRect(trackColor, cornerRadius = CornerRadius(r))
        val w = size.width * progress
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
 * Появление секции или карточки: короткий fade со сдвигом снизу (200 мс),
 * без физики и отскока.
 */
@Composable
fun AppearSection(content: @Composable AnimatedVisibilityScope.() -> Unit) {
    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 12 },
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
 * Залитая кнопка действия: лёгкий градиент заливки, тоновая высота,
 * явное состояние нажатия, минимальная высота 48 dp.
 */
@Composable
fun AppButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = Color.Black,
    shape: Shape = AppShapes.medium,
    content: @Composable RowScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f, animationSpec = tween(120), label = "btnPress"
    )
    val fill = if (enabled) listOf(color, color.copy(alpha = 0.78f))
    else listOf(color.copy(alpha = 0.38f), color.copy(alpha = 0.28f))
    Button(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .background(Brush.horizontalGradient(fill), shape),
        enabled = enabled,
        shape = shape,
        interactionSource = interaction,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = contentColor,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = contentColor.copy(alpha = 0.38f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 2.dp, pressedElevation = 4.dp, disabledElevation = 0.dp
        ),
        content = content
    )
}

/**
 * Кнопка-обводка с акцентной рамкой (primary) и акцентным текстом;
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
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        shape = shape,
        border = border ?: BorderStroke(
            1.dp,
            if (enabled) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = if (enabled) contentColor else contentColor.copy(alpha = 0.38f),
            disabledContentColor = contentColor.copy(alpha = 0.38f)
        ),
        contentPadding = contentPadding,
        content = content
    )
}
