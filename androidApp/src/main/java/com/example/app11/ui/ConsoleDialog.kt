package com.example.app11.ui

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.app11.ui.theme.AppShapes
import com.example.app11.ui.theme.AppSpacing

private val Corner = AppShapes.small   // скруглённые углы из AppShapes

/**
 * Окно в стиле консоли: заголовок, прокручиваемое тело и закреплённая нижняя панель.
 *
 * Кнопки всегда остаются на экране, даже если содержимое длинное или экран низкий —
 * обычный [androidx.compose.material3.AlertDialog] в таких случаях обрезал их снизу.
 * Прокручивается только тело, поэтому футер не «уезжает».
 */
// Для диалога потолок высоты берём из размеров экрана: окно диалога живёт
// отдельно от окна Activity, и его собственные ограничения не всегда конечны.
@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
fun ConsoleDialog(
    title: String,
    onDismiss: () -> Unit,
    dismissible: Boolean = true,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    footer: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = { if (dismissible) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        // Высота окна диалога не ограничена, поэтому вес тела работал бы нулевым:
        // задаём потолок высоты вручную — короткое окно сжимается по содержимому,
        // длинное упирается в потолок и прокручивается.
        val maxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.9f
        // Плавное появление содержимого окна: лёгкий fade без физики и тяжёлых переходов.
        val visible = remember { MutableTransitionState<Boolean>(false) }.apply { targetState = true }
        AnimatedVisibility(visibleState = visible, enter = fadeIn(animationSpec = tween(150))) {
            Surface(
                modifier = Modifier.fillMaxWidth(0.95f).heightIn(max = maxHeight),
                shape = Corner,
                border = BorderStroke(1.dp, borderColor),
                color = containerColor
            ) {
                Column(Modifier.padding(AppSpacing.lg)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                    Spacer(Modifier.height(AppSpacing.md))
                    // fill = false: короткое содержимое не растягивает окно на весь экран,
                    // длинное упирается в доступную высоту и прокручивается.
                    Column(
                        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        content = content
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(top = AppSpacing.md),
                        horizontalArrangement = Arrangement.End,
                        content = footer
                    )
                }
            }
        }
    }
}
