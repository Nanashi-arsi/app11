package com.example.app11.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.app11.ui.theme.AppSpacing
import com.example.app11.ui.theme.LocalAppColors

/** Unified set of minimal vector empty-state illustrations. */
enum class EmptyStateKind {
    NO_TASKS,
    NO_BOARDS,
    NO_BOOSTS,
    ALL_DONE,
    FIRST_CHALLENGE,
    NEW_LEVEL,
    FIRST_THEME
}

/**
 * Simple 64-unit vector illustration in a single line-art style (1.5-2dp strokes,
 * 2-3 theme colors, no emojis or heavy fills).
 */
@Composable
fun EmptyStateIllustration(
    kind: EmptyStateKind,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 68.dp
) {
    val colors = LocalAppColors.current
    val strokeColor = colors.textTertiary
    val softFill = MaterialTheme.colorScheme.surfaceVariant
    val accent = MaterialTheme.colorScheme.primary

    Canvas(modifier.size(sizeDp)) {
        val u = size.minDimension / 64f
        val sw = (1.75f * u).coerceAtLeast(1.5f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: androidx.compose.ui.graphics.Color = strokeColor) =
            drawLine(color, Offset(x1 * u, y1 * u), Offset(x2 * u, y2 * u), sw, StrokeCap.Round)

        fun rrect(
            l: Float,
            t: Float,
            r: Float,
            b: Float,
            cr: Float,
            color: androidx.compose.ui.graphics.Color = strokeColor
        ) = drawRoundRect(
            color,
            Offset(l * u, t * u),
            Size((r - l) * u, (b - t) * u),
            CornerRadius(cr * u),
            style = stroke
        )

        fun fillRrect(
            l: Float,
            t: Float,
            r: Float,
            b: Float,
            cr: Float,
            color: androidx.compose.ui.graphics.Color = softFill
        ) = drawRoundRect(
            color,
            Offset(l * u, t * u),
            Size((r - l) * u, (b - t) * u),
            CornerRadius(cr * u)
        )

        when (kind) {
            EmptyStateKind.NO_TASKS -> {
                fillRrect(12f, 14f, 52f, 50f, 8f)
                rrect(12f, 14f, 52f, 50f, 8f)
                rrect(20f, 23f, 28f, 31f, 2.5f, accent)
                line(34f, 27f, 44f, 27f)
                rrect(20f, 36f, 28f, 44f, 2.5f)
                line(34f, 40f, 44f, 40f)
            }

            EmptyStateKind.NO_BOARDS -> {
                fillRrect(10f, 16f, 30f, 36f, 6f)
                rrect(10f, 16f, 30f, 36f, 6f)
                fillRrect(34f, 28f, 54f, 48f, 6f)
                rrect(34f, 28f, 54f, 48f, 6f, accent)
                line(30f, 26f, 38f, 26f)
                line(38f, 26f, 38f, 28f)
                line(16f, 24f, 24f, 24f)
                line(40f, 38f, 48f, 38f)
            }

            EmptyStateKind.NO_BOOSTS -> {
                val starOutline = Path().apply {
                    moveTo(32f * u, 11f * u)
                    cubicTo(36f * u, 21f * u, 41f * u, 28f * u, 53f * u, 32f * u)
                    cubicTo(41f * u, 36f * u, 36f * u, 43f * u, 32f * u, 53f * u)
                    cubicTo(28f * u, 43f * u, 23f * u, 36f * u, 11f * u, 32f * u)
                    cubicTo(23f * u, 28f * u, 28f * u, 21f * u, 32f * u, 11f * u)
                    close()
                }
                drawPath(starOutline, strokeColor.copy(alpha = 0.72f), style = stroke)
                drawCircle(accent.copy(alpha = 0.65f), 2.5f * u, Offset(32f * u, 32f * u))
            }

            EmptyStateKind.ALL_DONE -> {
                drawCircle(softFill, 23f * u, Offset(32f * u, 32f * u))
                drawCircle(accent.copy(alpha = 0.45f), 23f * u, Offset(32f * u, 32f * u), style = stroke)
                drawBrandStar(fill = accent, center = Offset(24f * u, 24f * u), diameterPx = 18f * u)
                val check = Path().apply {
                    moveTo(28f * u, 36f * u)
                    lineTo(34f * u, 42f * u)
                    lineTo(44f * u, 30f * u)
                }
                drawPath(check, strokeColor, style = stroke)
            }

            EmptyStateKind.FIRST_CHALLENGE -> {
                fillRrect(12f, 16f, 52f, 50f, 8f)
                rrect(12f, 16f, 52f, 50f, 8f)
                line(12f, 26f, 52f, 26f)
                line(23f, 11f, 23f, 19f)
                line(41f, 11f, 41f, 19f)
                // Calendar chain links
                drawCircle(accent, 3.2f * u, Offset(23f * u, 38f * u))
                drawCircle(accent.copy(alpha = 0.72f), 3.2f * u, Offset(32f * u, 38f * u))
                drawCircle(strokeColor, 3.2f * u, Offset(41f * u, 38f * u), style = stroke)
                line(26f, 38f, 29f, 38f, accent)
                line(35f, 38f, 38f, 38f, strokeColor)
            }

            EmptyStateKind.NEW_LEVEL -> {
                drawCircle(softFill, 22f * u, Offset(32f * u, 32f * u))
                drawBrandStar(fill = accent, center = Offset(32f * u, 32f * u), diameterPx = 30f * u)
            }

            EmptyStateKind.FIRST_THEME -> {
                fillRrect(10f, 18f, 26f, 46f, 5f)
                rrect(10f, 18f, 26f, 46f, 5f)
                fillRrect(24f, 14f, 40f, 42f, 5f)
                rrect(24f, 14f, 40f, 42f, 5f, accent)
                fillRrect(38f, 20f, 54f, 48f, 5f)
                rrect(38f, 20f, 54f, 48f, 5f)
                drawCircle(accent, 2.8f * u, Offset(32f * u, 26f * u))
            }
        }
    }
}

/** Standard centered empty-state block with illustration, title, and optional subtitle. */
@Composable
fun EmptyStateBlock(
    kind: EmptyStateKind,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    illustrationSize: Dp = 68.dp
) {
    val colors = LocalAppColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        EmptyStateIllustration(kind = kind, sizeDp = illustrationSize)
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.onSurface,
            textAlign = TextAlign.Center
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
