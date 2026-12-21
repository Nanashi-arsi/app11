package com.example.app11.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.app11.data.Branch
import com.example.app11.data.Glyph
import com.example.app11.data.Mbti
import com.example.app11.i18n.Lang
import com.example.app11.i18n.LocalLang
import com.example.app11.i18n.localizedTitle
import com.example.app11.ui.theme.AppShapes
import com.example.app11.ui.theme.AppSpacing
import com.example.app11.ui.theme.LocalAppColors
import com.example.app11.ui.theme.blend
import com.example.app11.viewmodel.GameUiState
import com.example.app11.viewmodel.GameViewModel
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val TreeAreaHeight = 320.dp
private val CoreDiameter = 64.dp
private val CoreStarSize = BrandStarSizes.SpiritTree
private val MinBranchDp = 1.5f
private val MaxBranchDp = 5.0f
private val MinNodeDp = 12.0f
private val MaxNodeDp = 20.0f
private val MaxGlowDp = 48.0f
private val LabelBoxWidth = 112.dp
private val LabelBoxHeight = 46.dp

private data class BranchLayout(
    val angleDeg: Double,
    val bendSign: Float
)

private val BranchLayouts: Map<Branch, BranchLayout> = mapOf(
    Branch.SPORT to BranchLayout(angleDeg = -140.0, bendSign = 1f),
    Branch.STUDY to BranchLayout(angleDeg = -40.0, bendSign = -1f),
    Branch.HOBBY to BranchLayout(angleDeg = 140.0, bendSign = -1f),
    Branch.BOOKS to BranchLayout(angleDeg = 40.0, bendSign = 1f)
)

/** Visualization-only growth parameters derived from completed task count. */
private data class BranchVisual(
    val stage: Int,
    val strokeDp: Float,
    val alpha: Float,
    val mutedMix: Float,
    val nodeDp: Float,
    val glowDp: Float,
    val offshootCount: Int,
    val leafCount: Int
)

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction.coerceIn(0f, 1f)

private fun branchVisual(tasksDone: Int): BranchVisual {
    val count = tasksDone.coerceAtLeast(0)
    return when {
        count == 0 -> BranchVisual(
            stage = 0,
            strokeDp = MinBranchDp,
            alpha = 0.28f,
            mutedMix = 0.65f,
            nodeDp = MinNodeDp,
            glowDp = 0f,
            offshootCount = 0,
            leafCount = 0
        )
        count in 1..5 -> {
            val t = (count - 1) / 4f
            BranchVisual(
                stage = 1,
                strokeDp = lerpFloat(1.9f, 2.3f, t),
                alpha = lerpFloat(0.60f, 0.76f, t),
                mutedMix = lerpFloat(0.18f, 0.04f, t),
                nodeDp = lerpFloat(12.5f, 13.5f, t),
                glowDp = lerpFloat(18f, 24f, t),
                offshootCount = 0,
                leafCount = 0
            )
        }
        count in 6..15 -> {
            val t = (count - 6) / 9f
            BranchVisual(
                stage = 2,
                strokeDp = lerpFloat(2.5f, 3.0f, t),
                alpha = lerpFloat(0.78f, 0.86f, t),
                mutedMix = 0f,
                nodeDp = lerpFloat(14.0f, 15.5f, t),
                glowDp = lerpFloat(26f, 32f, t),
                offshootCount = 2,
                leafCount = 1
            )
        }
        count in 16..30 -> {
            val t = (count - 16) / 14f
            BranchVisual(
                stage = 3,
                strokeDp = lerpFloat(3.2f, 3.8f, t),
                alpha = lerpFloat(0.88f, 0.94f, t),
                mutedMix = 0f,
                nodeDp = lerpFloat(16.0f, 17.5f, t),
                glowDp = lerpFloat(34f, 39f, t),
                offshootCount = 3,
                leafCount = 2
            )
        }
        count in 31..60 -> {
            val t = (count - 31) / 29f
            BranchVisual(
                stage = 4,
                strokeDp = lerpFloat(4.0f, 4.6f, t),
                alpha = lerpFloat(0.94f, 0.98f, t),
                mutedMix = 0f,
                nodeDp = lerpFloat(18.0f, 19.2f, t),
                glowDp = lerpFloat(40f, 45f, t),
                offshootCount = 4,
                leafCount = 4
            )
        }
        else -> BranchVisual(
            stage = 5,
            strokeDp = MaxBranchDp,
            alpha = 1.0f,
            mutedMix = 0f,
            nodeDp = MaxNodeDp,
            glowDp = MaxGlowDp,
            offshootCount = 5,
            leafCount = 6
        )
    }
}

private data class BranchCurve(
    val branch: Branch,
    val start: Offset,
    val cp1: Offset,
    val cp2: Offset,
    val end: Offset,
    val bendSign: Float
)

private fun buildBranchCurve(
    branch: Branch,
    center: Offset,
    startOffsetPx: Float,
    lengthPx: Float
): BranchCurve {
    val layout = BranchLayouts[branch] ?: BranchLayout(angleDeg = -90.0, bendSign = 1f)
    val rad = layout.angleDeg * (PI / 180.0)
    val ux = cos(rad).toFloat()
    val uy = sin(rad).toFloat()
    val px = -uy
    val py = ux
    val bend = layout.bendSign

    val start = Offset(center.x + ux * startOffsetPx, center.y + uy * startOffsetPx)
    val end = Offset(start.x + ux * lengthPx, start.y + uy * lengthPx)
    val cp1 = Offset(
        start.x + ux * (lengthPx * 0.36f) + px * (lengthPx * 0.16f * bend),
        start.y + uy * (lengthPx * 0.36f) + py * (lengthPx * 0.16f * bend)
    )
    val cp2 = Offset(
        start.x + ux * (lengthPx * 0.72f) - px * (lengthPx * 0.11f * bend),
        start.y + uy * (lengthPx * 0.72f) - py * (lengthPx * 0.11f * bend)
    )
    return BranchCurve(branch, start, cp1, cp2, end, bend)
}

private fun cubicPoint(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    val tt = t * t
    val uu = u * u
    val uuu = uu * u
    val ttt = tt * t
    return Offset(
        x = uuu * p0.x + 3f * uu * t * p1.x + 3f * u * tt * p2.x + ttt * p3.x,
        y = uuu * p0.y + 3f * uu * t * p1.y + 3f * u * tt * p2.y + ttt * p3.y
    )
}

private fun cubicTangent(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    val dx = 3f * u * u * (p1.x - p0.x) + 6f * u * t * (p2.x - p1.x) + 3f * t * t * (p3.x - p2.x)
    val dy = 3f * u * u * (p1.y - p0.y) + 6f * u * t * (p2.y - p1.y) + 3f * t * t * (p3.y - p2.y)
    val len = hypot(dx, dy).coerceAtLeast(1e-4f)
    return Offset(dx / len, dy / len)
}

private fun distanceToSegment(p: Offset, a: Offset, b: Offset): Float {
    val abx = b.x - a.x
    val aby = b.y - a.y
    val lenSq = abx * abx + aby * aby
    if (lenSq <= 1e-4f) return hypot(p.x - a.x, p.y - a.y)
    val t = (((p.x - a.x) * abx + (p.y - a.y) * aby) / lenSq).coerceIn(0f, 1f)
    val cx = a.x + abx * t
    val cy = a.y + aby * t
    return hypot(p.x - cx, p.y - cy)
}

/**
 * Экран «Дерево духа»: органичная визуализация четырёх направлений вокруг
 * фирменной четырёхлепестковой звезды. Нажатие на ветвь открывает компактную
 * статистику активности; тип MBTI выбирается в нижней шторке.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TreeScreen(state: GameUiState, vm: GameViewModel) {
    val lang = LocalLang.current
    val p = state.progress
    var selectedBranch by remember { mutableStateOf<Branch?>(null) }
    var showMbtiSheet by remember { mutableStateOf(false) }

    val totalTasks = remember(state.branches) {
        Branch.entries.sumOf { (state.branches[it] ?: 0).coerceAtLeast(0) }
    }

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val revealAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "spiritTreeReveal"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = AppSpacing.lg, vertical = AppSpacing.gap20),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.gap20)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                Text(
                    text = lang.t("Spirit tree", "Дерево духа"),
                    style = MaterialTheme.typography.titleLarge,
                    color = LocalAppColors.current.onSurface
                )
                Text(
                    text = lang.t(
                        "Completed tasks gradually shape each direction.",
                        "Выполненные задачи постепенно развивают каждое направление."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalAppColors.current.textSecondary
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(revealAlpha),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                SpiritTreeVisualization(
                    mbti = p.mbtiType,
                    branches = state.branches,
                    selectedBranch = selectedBranch,
                    onBranchTap = { selectedBranch = it }
                )
                Text(
                    text = lang.t(
                        "Tap a branch to view its activity.",
                        "Нажмите на ветвь, чтобы посмотреть активность."
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = LocalAppColors.current.textTertiary,
                    textAlign = TextAlign.Center
                )
            }
        }

        item {
            MbtiSelectorRow(
                mbti = p.mbtiType,
                onClick = { showMbtiSheet = true }
            )
        }
    }

    selectedBranch?.let { branch ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedBranch = null },
            sheetState = sheetState,
            shape = AppShapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = LocalAppColors.current.onSurface
        ) {
            BranchStatsSheetContent(
                branch = branch,
                completedCount = (state.branches[branch] ?: 0).coerceAtLeast(0),
                totalCount = totalTasks,
                lang = lang
            )
        }
    }

    if (showMbtiSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMbtiSheet = false },
            sheetState = sheetState,
            shape = AppShapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = LocalAppColors.current.onSurface
        ) {
            MbtiPickerSheetContent(
                selected = p.mbtiType,
                lang = lang,
                onPick = { picked ->
                    vm.setMbti(picked)
                    showMbtiSheet = false
                }
            )
        }
    }
}

@Composable
private fun SpiritTreeVisualization(
    mbti: String,
    branches: Map<Branch, Int>,
    selectedBranch: Branch?,
    onBranchTap: (Branch) -> Unit
) {
    val lang = LocalLang.current
    val density = LocalDensity.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val mutedBase = LocalAppColors.current.textTertiary

    val visuals = Branch.entries.associateWith { branch ->
        branchVisual(branches[branch] ?: 0)
    }
    val offshootProgress = Branch.entries.associateWith { branch ->
        val target = (visuals[branch]?.offshootCount ?: 0).toFloat()
        val animated by animateFloatAsState(
            targetValue = target,
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            label = "offshoot_${branch.name}"
        )
        animated
    }
    val leafProgress = Branch.entries.associateWith { branch ->
        val target = (visuals[branch]?.leafCount ?: 0).toFloat()
        val animated by animateFloatAsState(
            targetValue = target,
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            label = "leaf_${branch.name}"
        )
        animated
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(TreeAreaHeight)
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val d = density.density
        val centerPx = Offset(widthPx / 2f, heightPx * 0.48f)
        val startOffsetPx = with(density) { 18.dp.toPx() }
        val branchLengthPx = min(widthPx * 0.25f, heightPx * 0.27f)
        val hitThresholdPx = with(density) { 28.dp.toPx() }
        val coreRadiusPx = with(density) { (CoreDiameter / 2).toPx() }
        val starRadiusPx = with(density) { (CoreStarSize / 2).toPx() }

        val curves = remember(widthPx, heightPx, d) {
            Branch.entries.map { b ->
                buildBranchCurve(b, centerPx, startOffsetPx, branchLengthPx)
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(curves, hitThresholdPx) {
                    detectTapGestures { tap ->
                        var bestBranch: Branch? = null
                        var bestDist = Float.MAX_VALUE
                        curves.forEach { curve ->
                            val nodeDist = hypot(tap.x - curve.end.x, tap.y - curve.end.y)
                            val segDist = minOf(
                                distanceToSegment(tap, curve.start, curve.cp1),
                                distanceToSegment(tap, curve.cp1, curve.cp2),
                                distanceToSegment(tap, curve.cp2, curve.end),
                                nodeDist
                            )
                            if (segDist < bestDist) {
                                bestDist = segDist
                                bestBranch = curve.branch
                            }
                        }
                        bestBranch?.takeIf { bestDist <= hitThresholdPx }?.let(onBranchTap)
                    }
                }
        ) {
            // Subtle ambient glow behind the central core (no thick white ring).
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.16f),
                        primaryColor.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = centerPx,
                    radius = coreRadiusPx * 1.45f
                ),
                radius = coreRadiusPx * 1.45f,
                center = centerPx
            )

            // Draw organic branches radiating from the central core.
            curves.forEach { curve ->
                val v = visuals[curve.branch] ?: branchVisual(0)
                val baseColor = branchColor(curve.branch)
                val tint = lerp(baseColor, mutedBase, v.mutedMix)
                val isSelected = selectedBranch == curve.branch

                val mainStrokePx = v.strokeDp * d
                val nodeRadiusPx = (v.nodeDp / 2f) * d
                val glowRadiusPx = (v.glowDp / 2f) * d

                // Soft terminal glow scaled by growth stage (up to 48dp diameter).
                if (glowRadiusPx > 0f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tint.copy(alpha = (if (isSelected) 0.34f else 0.24f) * v.alpha),
                                tint.copy(alpha = 0.06f * v.alpha),
                                Color.Transparent
                            ),
                            center = curve.end,
                            radius = glowRadiusPx
                        ),
                        radius = glowRadiusPx,
                        center = curve.end
                    )
                }

                // Organic curved main branch.
                val branchPath = Path().apply {
                    moveTo(curve.start.x, curve.start.y)
                    cubicTo(
                        curve.cp1.x, curve.cp1.y,
                        curve.cp2.x, curve.cp2.y,
                        curve.end.x, curve.end.y
                    )
                }
                drawPath(
                    path = branchPath,
                    color = tint.copy(alpha = v.alpha),
                    style = Stroke(
                        width = mainStrokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Offshoots and delicate leaves appear progressively at stages 2-5.
                drawOffshootsAndLeaves(
                    curve = curve,
                    visual = v,
                    offshootFade = offshootProgress[curve.branch] ?: 0f,
                    leafFade = leafProgress[curve.branch] ?: 0f,
                    tint = tint,
                    density = d
                )

                // Terminal node (12-20dp diameter).
                if (v.stage == 0) {
                    drawCircle(
                        color = surfaceColor,
                        radius = nodeRadiusPx,
                        center = curve.end
                    )
                    drawCircle(
                        color = tint.copy(alpha = v.alpha),
                        radius = nodeRadiusPx,
                        center = curve.end,
                        style = Stroke(width = 1.5f * d)
                    )
                } else {
                    drawCircle(
                        color = tint.copy(alpha = (v.alpha * 0.22f).coerceAtMost(0.32f)),
                        radius = nodeRadiusPx,
                        center = curve.end
                    )
                    drawCircle(
                        color = tint.copy(alpha = v.alpha),
                        radius = nodeRadiusPx * 0.56f,
                        center = curve.end
                    )
                    if (isSelected) {
                        drawCircle(
                            color = tint.copy(alpha = 0.65f),
                            radius = nodeRadiusPx + 3f * d,
                            center = curve.end,
                            style = Stroke(width = 1.5f * d)
                        )
                    }
                }
            }

            // Soft 64dp central core housing the themed MBTI type symbol.
            drawCircle(
                color = surfaceColor.copy(alpha = 0.90f),
                radius = coreRadiusPx,
                center = centerPx
            )
            drawCircle(
                color = primaryColor.copy(alpha = 0.10f),
                radius = coreRadiusPx,
                center = centerPx
            )
            drawCircle(
                color = primaryColor.copy(alpha = 0.32f),
                radius = coreRadiusPx,
                center = centerPx,
                style = Stroke(width = 1.25f * d)
            )
            drawMbtiSymbol(
                mbti = mbti,
                center = centerPx,
                radiusPx = (starRadiusPx * 0.88f).coerceAtMost(coreRadiusPx * 0.52f),
                color = primaryColor,
                strokeWidthPx = 2f * d
            )
        }

        // Compact MBTI label beneath the central core.
        val mbtiOffsetY = with(density) { (centerPx.y + coreRadiusPx + 6.dp.toPx()).roundToInt() }
        Text(
            text = mbti,
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.sp),
            color = LocalAppColors.current.textSecondary,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset { IntOffset(x = 0, y = mbtiOffsetY) }
        )

        // Branch labels anchored cleanly outside each branch tip.
        val labelWidthPx = with(density) { LabelBoxWidth.toPx() }
        val labelHeightPx = with(density) { LabelBoxHeight.toPx() }
        val labelVerticalGapPx = with(density) { 22.dp.toPx() }
        val edgePadPx = with(density) { AppSpacing.xs.toPx() }

        curves.forEach { curve ->
            val b = curve.branch
            val count = (branches[b] ?: 0).coerceAtLeast(0)
            val v = visuals[b] ?: branchVisual(0)
            val isUpper = curve.end.y < centerPx.y
            val rawX = curve.end.x - labelWidthPx / 2f
            val rawY = if (isUpper) {
                curve.end.y - labelVerticalGapPx - labelHeightPx
            } else {
                curve.end.y + labelVerticalGapPx
            }
            val x = rawX.coerceIn(edgePadPx, (widthPx - labelWidthPx - edgePadPx).coerceAtLeast(edgePadPx))
            val y = rawY.coerceIn(0f, (heightPx - labelHeightPx).coerceAtLeast(0f))

            val labelTint = lerp(branchColor(b), mutedBase, v.mutedMix)
            val valueColor = if (count == 0) LocalAppColors.current.textTertiary else LocalAppColors.current.onSurface

            BranchTreeLabel(
                branch = b,
                count = count,
                tint = labelTint,
                valueColor = valueColor,
                lang = lang,
                onClick = { onBranchTap(b) },
                modifier = Modifier
                    .width(LabelBoxWidth)
                    .heightIn(min = LabelBoxHeight)
                    .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
            )
        }
    }
}

private data class OffshootSpec(
    val t: Float,
    val side: Float,
    val lengthDp: Float,
    val angleRad: Float
)

private val OffshootSpecs: List<OffshootSpec> = listOf(
    OffshootSpec(t = 0.56f, side = 1f, lengthDp = 17f, angleRad = 0.68f),
    OffshootSpec(t = 0.72f, side = -1f, lengthDp = 15f, angleRad = 0.62f),
    OffshootSpec(t = 0.40f, side = -1f, lengthDp = 14f, angleRad = 0.74f),
    OffshootSpec(t = 0.84f, side = 1f, lengthDp = 12f, angleRad = 0.56f),
    OffshootSpec(t = 0.30f, side = 1f, lengthDp = 11f, angleRad = 0.78f)
)

private fun DrawScope.drawOffshootsAndLeaves(
    curve: BranchCurve,
    visual: BranchVisual,
    offshootFade: Float,
    leafFade: Float,
    tint: Color,
    density: Float
) {
    val mainStrokePx = visual.strokeDp * density

    OffshootSpecs.forEachIndexed { index, spec ->
        val elemAlpha = (offshootFade - index).coerceIn(0f, 1f)
        if (elemAlpha <= 0.01f) return@forEachIndexed

        val anchor = cubicPoint(curve.start, curve.cp1, curve.cp2, curve.end, spec.t)
        val tangent = cubicTangent(curve.start, curve.cp1, curve.cp2, curve.end, spec.t)
        val baseAngle = atan2(tangent.y, tangent.x)
        val sideSign = spec.side * curve.bendSign
        val twigAngle = baseAngle + sideSign * spec.angleRad
        val twigLenPx = spec.lengthDp * density * (if (visual.stage >= 5) 1.08f else 1.0f)

        val end = Offset(
            anchor.x + cos(twigAngle) * twigLenPx,
            anchor.y + sin(twigAngle) * twigLenPx
        )
        val perpX = -sin(twigAngle)
        val perpY = cos(twigAngle)
        val ctrl = Offset(
            (anchor.x + end.x) / 2f + perpX * (twigLenPx * 0.18f * sideSign),
            (anchor.y + end.y) / 2f + perpY * (twigLenPx * 0.18f * sideSign)
        )

        val twigPath = Path().apply {
            moveTo(anchor.x, anchor.y)
            quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
        }
        drawPath(
            path = twigPath,
            color = tint.copy(alpha = (visual.alpha * 0.85f * elemAlpha).coerceIn(0f, 1f)),
            style = Stroke(
                width = (mainStrokePx * 0.54f).coerceAtLeast(1.1f * density),
                cap = StrokeCap.Round
            )
        )

        val leafElemAlpha = (leafFade - index).coerceIn(0f, 1f) * elemAlpha
        if (leafElemAlpha > 0.01f) {
            drawLeaf(
                base = end,
                angle = twigAngle,
                lengthPx = (6.8f + visual.stage * 0.6f) * density,
                widthPx = (3.4f + visual.stage * 0.35f) * density,
                color = tint.copy(alpha = (visual.alpha * 0.72f * leafElemAlpha).coerceIn(0f, 1f))
            )
        } else {
            drawCircle(
                color = tint.copy(alpha = (visual.alpha * 0.8f * elemAlpha).coerceIn(0f, 1f)),
                radius = (2.1f + visual.stage * 0.25f) * density,
                center = end
            )
        }
    }

    // Extra crowning leaf near the tip when fully developed (60+).
    val crownLeafAlpha = (leafFade - OffshootSpecs.size).coerceIn(0f, 1f)
    if (crownLeafAlpha > 0.01f) {
        val tipTangent = cubicTangent(curve.start, curve.cp1, curve.cp2, curve.end, 0.92f)
        val tipAngle = atan2(tipTangent.y, tipTangent.x)
        val base = Offset(
            curve.end.x - tipTangent.x * (6f * density),
            curve.end.y - tipTangent.y * (6f * density)
        )
        drawLeaf(
            base = Offset(base.x - tipTangent.y * (4f * density), base.y + tipTangent.x * (4f * density)),
            angle = tipAngle - 0.55f * curve.bendSign,
            lengthPx = 9.0f * density,
            widthPx = 4.6f * density,
            color = tint.copy(alpha = (visual.alpha * 0.65f * crownLeafAlpha).coerceIn(0f, 1f))
        )
    }
}

private fun DrawScope.drawLeaf(
    base: Offset,
    angle: Float,
    lengthPx: Float,
    widthPx: Float,
    color: Color
) {
    val dx = cos(angle)
    val dy = sin(angle)
    val px = -dy
    val py = dx
    val tip = Offset(base.x + dx * lengthPx, base.y + dy * lengthPx)
    val mid = Offset(base.x + dx * (lengthPx * 0.45f), base.y + dy * (lengthPx * 0.45f))

    val leafPath = Path().apply {
        moveTo(base.x, base.y)
        quadraticTo(mid.x + px * widthPx, mid.y + py * widthPx, tip.x, tip.y)
        quadraticTo(mid.x - px * widthPx, mid.y - py * widthPx, base.x, base.y)
        close()
    }
    drawPath(path = leafPath, color = color)
}

@Composable
private fun BranchTreeLabel(
    branch: Branch,
    count: Int,
    tint: Color,
    valueColor: Color,
    lang: Lang,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title = branch.localizedTitle(lang)
    Column(
        modifier = modifier
            .clip(AppShapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "$title, $count"
            }
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
        ) {
            GlyphIcon(branch.glyph, sizeDp = 14.dp, tint = tint)
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "$count",
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun BranchStatsSheetContent(
    branch: Branch,
    completedCount: Int,
    totalCount: Int,
    lang: Lang
) {
    val color = branchColor(branch)
    val shareFraction = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f
    val sharePercent = (shareFraction * 100f).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.xl)
            .padding(top = AppSpacing.xs, bottom = AppSpacing.gap32),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(blend(MaterialTheme.colorScheme.surface, color, 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                GlyphIcon(branch.glyph, sizeDp = 20.dp, tint = color)
            }
            Column {
                Text(
                    text = branch.localizedTitle(lang),
                    style = MaterialTheme.typography.titleMedium,
                    color = LocalAppColors.current.onSurface
                )
                Text(
                    text = formatCompletedTasks(completedCount, lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalAppColors.current.textSecondary
                )
            }
        }

        if (totalCount > 0) {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                Text(
                    text = lang.t(
                        "$sharePercent% of your activity",
                        "$sharePercent% вашей активности"
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = LocalAppColors.current.onSurface
                )
                GradientProgress(
                    fraction = shareFraction,
                    modifier = Modifier.fillMaxWidth(),
                    height = 4.dp,
                    colors = listOf(color, color),
                    trackColor = LocalAppColors.current.progressTrack
                )
            }
        } else {
            Text(
                text = lang.t(
                    "No completed tasks yet.",
                    "Пока нет завершённых задач."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = LocalAppColors.current.textSecondary
            )
        }
    }
}

private fun formatCompletedTasks(count: Int, lang: Lang): String {
    if (lang == Lang.EN) {
        val noun = if (count == 1) "completed task" else "completed tasks"
        return "$count $noun"
    }
    val mod100 = count % 100
    val mod10 = count % 10
    val noun = when {
        mod100 in 11..14 -> "завершённых задач"
        mod10 == 1 -> "завершённая задача"
        mod10 in 2..4 -> "завершённые задачи"
        else -> "завершённых задач"
    }
    return "$count $noun"
}

@Composable
private fun MbtiSelectorRow(
    mbti: String,
    onClick: () -> Unit
) {
    val lang = LocalLang.current
    Surface(
        onClick = onClick,
        shape = AppShapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LocalAppColors.current.onSurface.copy(alpha = 0.08f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = lang.t("Personality type", "Тип личности"),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = LocalAppColors.current.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = mbti,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = LocalAppColors.current.textSecondary
            )
            Spacer(Modifier.width(AppSpacing.sm))
            GlyphIcon(
                Glyph.FORWARD,
                sizeDp = 20.dp,
                tint = LocalAppColors.current.textTertiary
            )
        }
    }
}

@Composable
private fun MbtiPickerSheetContent(
    selected: String,
    lang: Lang,
    onPick: (String) -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.gap20)
            .padding(top = AppSpacing.xs, bottom = AppSpacing.gap28),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
            Text(
                text = lang.t("Personality type", "Тип личности"),
                style = MaterialTheme.typography.titleMedium,
                color = LocalAppColors.current.onSurface
            )
            Text(
                text = lang.t(
                    "This is a self-description scale, not a diagnosis.",
                    "Это шкала самоописания, а не диагноз."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = LocalAppColors.current.textSecondary
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
            Mbti.ALL.chunked(4).forEach { rowTypes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    rowTypes.forEach { code ->
                        val isSelected = code == selected
                        Surface(
                            onClick = { onPick(code) },
                            shape = AppShapes.small,
                            color = if (isSelected) {
                                blend(surface, accent, 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) {
                                    accent.copy(alpha = 0.45f)
                                } else {
                                    LocalAppColors.current.onSurface.copy(alpha = 0.06f)
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = AppSpacing.md)
                            ) {
                                Text(
                                    text = code,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) accent else LocalAppColors.current.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Draws a minimal, theme-colored geometric vector symbol for each of the 16 MBTI types
 * inside the Spirit tree center core. Falls back to the four-petal brand star if unknown.
 */
private fun DrawScope.drawMbtiSymbol(
    mbti: String,
    center: Offset,
    radiusPx: Float,
    color: Color,
    strokeWidthPx: Float
) {
    val r = radiusPx
    val stroke = Stroke(width = strokeWidthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun pt(nx: Float, ny: Float) = Offset(center.x + nx * r, center.y + ny * r)

    when (mbti) {
        // Analysts (NT)
        "INTJ" -> {
            // Architect spire: triangle with central vertical axis and apex dot
            val p = Path().apply {
                moveTo(pt(0f, -0.88f).x, pt(0f, -0.88f).y)
                lineTo(pt(0.78f, 0.72f).x, pt(0.78f, 0.72f).y)
                lineTo(pt(-0.78f, 0.72f).x, pt(-0.78f, 0.72f).y)
                close()
            }
            drawPath(p, color, style = stroke)
            drawLine(color, pt(0f, -0.25f), pt(0f, 0.72f), strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
            drawCircle(color, radius = strokeWidthPx * 0.9f, center = pt(0f, -0.35f))
        }
        "INTP" -> {
            // Analytical orbit: outer circle + rotated diamond + center dot
            drawCircle(color, radius = r * 0.74f, center = center, style = stroke)
            val d = Path().apply {
                moveTo(pt(0f, -0.92f).x, pt(0f, -0.92f).y)
                lineTo(pt(0.46f, 0f).x, pt(0.46f, 0f).y)
                lineTo(pt(0f, 0.92f).x, pt(0f, 0.92f).y)
                lineTo(pt(-0.46f, 0f).x, pt(-0.46f, 0f).y)
                close()
            }
            drawPath(d, color, style = stroke)
            drawCircle(color, radius = strokeWidthPx * 0.95f, center = center)
        }
        "ENTJ" -> {
            // Command crest: three-peak crown above a solid base line
            val crown = Path().apply {
                moveTo(pt(-0.82f, 0.36f).x, pt(-0.82f, 0.36f).y)
                lineTo(pt(-0.68f, -0.52f).x, pt(-0.68f, -0.52f).y)
                lineTo(pt(-0.26f, -0.02f).x, pt(-0.26f, -0.02f).y)
                lineTo(pt(0f, -0.78f).x, pt(0f, -0.78f).y)
                lineTo(pt(0.26f, -0.02f).x, pt(0.26f, -0.02f).y)
                lineTo(pt(0.68f, -0.52f).x, pt(0.68f, -0.52f).y)
                lineTo(pt(0.82f, 0.36f).x, pt(0.82f, 0.36f).y)
                close()
            }
            drawPath(crown, color, style = stroke)
            drawLine(color, pt(-0.76f, 0.70f), pt(0.76f, 0.70f), strokeWidth = strokeWidthPx * 1.1f, cap = StrokeCap.Round)
        }
        "ENTP" -> {
            // Spark bolt: crisp minimal lightning mark
            val bolt = Path().apply {
                moveTo(pt(0.18f, -0.90f).x, pt(0.18f, -0.90f).y)
                lineTo(pt(-0.56f, 0.08f).x, pt(-0.56f, 0.08f).y)
                lineTo(pt(0.02f, 0.08f).x, pt(0.02f, 0.08f).y)
                lineTo(pt(-0.18f, 0.90f).x, pt(-0.18f, 0.90f).y)
                lineTo(pt(0.56f, -0.10f).x, pt(0.56f, -0.10f).y)
                lineTo(pt(-0.02f, -0.10f).x, pt(-0.02f, -0.10f).y)
                close()
            }
            drawPath(bolt, color, style = stroke)
        }

        // Diplomats (NF)
        "INFJ" -> {
            // Insight eye: symmetric almond contour with inner iris and pupil
            val eye = Path().apply {
                moveTo(pt(-0.92f, 0f).x, pt(-0.92f, 0f).y)
                quadraticTo(pt(0f, -0.82f).x, pt(0f, -0.82f).y, pt(0.92f, 0f).x, pt(0.92f, 0f).y)
                quadraticTo(pt(0f, 0.82f).x, pt(0f, 0.82f).y, pt(-0.92f, 0f).x, pt(-0.92f, 0f).y)
                close()
            }
            drawPath(eye, color, style = stroke)
            drawCircle(color, radius = r * 0.28f, center = center, style = stroke)
            drawCircle(color, radius = strokeWidthPx * 0.7f, center = center)
        }
        "INFP" -> {
            // Quiet bloom: vertical stem with symmetric sprout leaves and blossom dot
            drawLine(color, pt(0f, 0.82f), pt(0f, -0.18f), strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
            val leftLeaf = Path().apply {
                moveTo(pt(0f, 0.34f).x, pt(0f, 0.34f).y)
                quadraticTo(pt(-0.78f, 0.16f).x, pt(-0.78f, 0.16f).y, pt(-0.62f, -0.34f).x, pt(-0.62f, -0.34f).y)
                quadraticTo(pt(-0.18f, -0.18f).x, pt(-0.18f, -0.18f).y, pt(0f, 0.34f).x, pt(0f, 0.34f).y)
            }
            val rightLeaf = Path().apply {
                moveTo(pt(0f, 0.34f).x, pt(0f, 0.34f).y)
                quadraticTo(pt(0.78f, 0.16f).x, pt(0.78f, 0.16f).y, pt(0.62f, -0.34f).x, pt(0.62f, -0.34f).y)
                quadraticTo(pt(0.18f, -0.18f).x, pt(0.18f, -0.18f).y, pt(0f, 0.34f).x, pt(0f, 0.34f).y)
            }
            drawPath(leftLeaf, color, style = stroke)
            drawPath(rightLeaf, color, style = stroke)
            drawCircle(color, radius = r * 0.22f, center = pt(0f, -0.56f), style = stroke)
        }
        "ENFJ" -> {
            // Guiding sun: inner ring with 8 radial rays
            drawCircle(color, radius = r * 0.36f, center = center, style = stroke)
            for (i in 0 until 8) {
                val angle = i * (PI / 4.0)
                val cx = cos(angle).toFloat()
                val sy = sin(angle).toFloat()
                drawLine(
                    color,
                    Offset(center.x + cx * r * 0.56f, center.y + sy * r * 0.56f),
                    Offset(center.x + cx * r * 0.90f, center.y + sy * r * 0.90f),
                    strokeWidth = strokeWidthPx,
                    cap = StrokeCap.Round
                )
            }
        }
        "ENFP" -> {
            // Four-point radiant spark with two subtle satellite dots
            val spark = Path().apply {
                moveTo(pt(0f, -0.88f).x, pt(0f, -0.88f).y)
                quadraticTo(pt(0.16f, -0.16f).x, pt(0.16f, -0.16f).y, pt(0.88f, 0f).x, pt(0.88f, 0f).y)
                quadraticTo(pt(0.16f, 0.16f).x, pt(0.16f, 0.16f).y, pt(0f, 0.88f).x, pt(0f, 0.88f).y)
                quadraticTo(pt(-0.16f, 0.16f).x, pt(-0.16f, 0.16f).y, pt(-0.88f, 0f).x, pt(-0.88f, 0f).y)
                quadraticTo(pt(-0.16f, -0.16f).x, pt(-0.16f, -0.16f).y, pt(0f, -0.88f).x, pt(0f, -0.88f).y)
                close()
            }
            drawPath(spark, color, style = stroke)
            drawCircle(color, radius = strokeWidthPx * 0.75f, center = pt(0.60f, -0.60f))
            drawCircle(color, radius = strokeWidthPx * 0.65f, center = pt(-0.62f, 0.58f))
        }

        // Sentinels (SJ)
        "ISTJ" -> {
            // Shield with central pillar
            val shield = Path().apply {
                moveTo(pt(0f, -0.88f).x, pt(0f, -0.88f).y)
                lineTo(pt(0.72f, -0.58f).x, pt(0.72f, -0.58f).y)
                lineTo(pt(0.64f, 0.24f).x, pt(0.64f, 0.24f).y)
                quadraticTo(pt(0.32f, 0.72f).x, pt(0.32f, 0.72f).y, pt(0f, 0.90f).x, pt(0f, 0.90f).y)
                quadraticTo(pt(-0.32f, 0.72f).x, pt(-0.32f, 0.72f).y, pt(-0.64f, 0.24f).x, pt(-0.64f, 0.24f).y)
                lineTo(pt(-0.72f, -0.58f).x, pt(-0.72f, -0.58f).y)
                close()
            }
            drawPath(shield, color, style = stroke)
            drawLine(color, pt(0f, -0.52f), pt(0f, 0.52f), strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
        }
        "ISFJ" -> {
            // Minimal balanced heart outline
            val heart = Path().apply {
                moveTo(pt(0f, 0.80f).x, pt(0f, 0.80f).y)
                cubicTo(pt(-0.96f, 0.18f).x, pt(-0.96f, 0.18f).y, pt(-0.88f, -0.78f).x, pt(-0.88f, -0.78f).y, pt(0f, -0.32f).x, pt(0f, -0.32f).y)
                cubicTo(pt(0.88f, -0.78f).x, pt(0.88f, -0.78f).y, pt(0.96f, 0.18f).x, pt(0.96f, 0.18f).y, pt(0f, 0.80f).x, pt(0f, 0.80f).y)
                close()
            }
            drawPath(heart, color, style = stroke)
        }
        "ESTJ" -> {
            // Twin pillars between top and bottom bars (order & structure)
            drawLine(color, pt(-0.76f, -0.62f), pt(0.76f, -0.62f), strokeWidth = strokeWidthPx * 1.1f, cap = StrokeCap.Round)
            drawLine(color, pt(-0.76f, 0.62f), pt(0.76f, 0.62f), strokeWidth = strokeWidthPx * 1.1f, cap = StrokeCap.Round)
            drawLine(color, pt(-0.42f, -0.56f), pt(-0.42f, 0.56f), strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
            drawLine(color, pt(0f, -0.56f), pt(0f, 0.56f), strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
            drawLine(color, pt(0.42f, -0.56f), pt(0.42f, 0.56f), strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
        }
        "ESFJ" -> {
            // Interlocking twin rings (harmony & connection)
            drawCircle(color, radius = r * 0.48f, center = pt(-0.34f, 0f), style = stroke)
            drawCircle(color, radius = r * 0.48f, center = pt(0.34f, 0f), style = stroke)
        }

        // Explorers (SP)
        "ISTP" -> {
            // Precision diamond with inner crosshair ticks
            val diamond = Path().apply {
                moveTo(pt(0f, -0.84f).x, pt(0f, -0.84f).y)
                lineTo(pt(0.84f, 0f).x, pt(0.84f, 0f).y)
                lineTo(pt(0f, 0.84f).x, pt(0f, 0.84f).y)
                lineTo(pt(-0.84f, 0f).x, pt(-0.84f, 0f).y)
                close()
            }
            drawPath(diamond, color, style = stroke)
            drawLine(color, pt(-0.34f, 0f), pt(0.34f, 0f), strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
            drawLine(color, pt(0f, -0.34f), pt(0f, 0.34f), strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
        }
        "ISFP" -> {
            // Crescent moon with subtle dot accent
            val crescent = Path().apply {
                moveTo(pt(0.26f, -0.78f).x, pt(0.26f, -0.78f).y)
                cubicTo(pt(-0.76f, -0.70f).x, pt(-0.76f, -0.70f).y, pt(-0.76f, 0.70f).x, pt(-0.76f, 0.70f).y, pt(0.26f, 0.78f).x, pt(0.26f, 0.78f).y)
                cubicTo(pt(-0.22f, 0.48f).x, pt(-0.22f, 0.48f).y, pt(-0.22f, -0.48f).x, pt(-0.22f, -0.48f).y, pt(0.26f, -0.78f).x, pt(0.26f, -0.78f).y)
                close()
            }
            drawPath(crescent, color, style = stroke)
            drawCircle(color, radius = strokeWidthPx * 0.9f, center = pt(0.56f, -0.36f))
        }
        "ESTP" -> {
            // Double forward chevrons (momentum)
            val left = Path().apply {
                moveTo(pt(-0.66f, -0.60f).x, pt(-0.66f, -0.60f).y)
                lineTo(pt(-0.08f, 0f).x, pt(-0.08f, 0f).y)
                lineTo(pt(-0.66f, 0.60f).x, pt(-0.66f, 0.60f).y)
            }
            val right = Path().apply {
                moveTo(pt(0.08f, -0.60f).x, pt(0.08f, -0.60f).y)
                lineTo(pt(0.66f, 0f).x, pt(0.66f, 0f).y)
                lineTo(pt(0.08f, 0.60f).x, pt(0.08f, 0.60f).y)
            }
            drawPath(left, color, style = stroke)
            drawPath(right, color, style = stroke)
        }
        "ESFP" -> {
            // Expressive four-circle constellation
            val dr = r * 0.24f
            drawCircle(color, radius = dr, center = pt(0f, -0.52f), style = stroke)
            drawCircle(color, radius = dr, center = pt(0.52f, 0f), style = stroke)
            drawCircle(color, radius = dr, center = pt(0f, 0.52f), style = stroke)
            drawCircle(color, radius = dr, center = pt(-0.52f, 0f), style = stroke)
            drawCircle(color, radius = strokeWidthPx * 0.85f, center = center)
        }
        else -> {
            drawBrandStar(fill = color, center = center, diameterPx = r * 2f)
        }
    }
}
