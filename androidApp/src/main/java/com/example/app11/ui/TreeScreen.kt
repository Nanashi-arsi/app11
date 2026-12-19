package com.example.app11.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.app11.GameRules
import java.util.Locale
import com.example.app11.data.Branch
import com.example.app11.data.Mbti
import com.example.app11.i18n.Lang
import com.example.app11.i18n.LocalLang
import com.example.app11.i18n.localizedTitle
import com.example.app11.viewmodel.GameUiState
import com.example.app11.viewmodel.GameViewModel
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Экран «Духовное состояние»: в центре тип личности (MBTI),
 * от него отходят ветви. Чем больше задач выполнено в ветви,
 * тем ветка толще и ярче. Толщину и яркость считает GameRules.
 * Ветви раскладываются по кругу автоматически, поэтому новую ветвь
 * можно добавить только в enum Branch.
 */
@Composable
fun TreeScreen(state: GameUiState, vm: GameViewModel) {
    val lang = LocalLang.current
    val p = state.progress
    val accent = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                SectionTitle(lang.t("SPIRIT_TREE", "ДЕРЕВО_ДУХА"))
                Text(
                    lang.t(
                        "> every completed task makes its branch thicker and brighter",
                        "> каждая выполненная задача делает ветвь толще и ярче"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ---------- Само дерево ----------
        item {
            Panel { TreeCanvas(mbti = p.mbtiType, branches = state.branches) }
        }

        // ---------- Цифры по ветвям ----------
        item {
            Panel {
                Text("# ${lang.t("BRANCH_STATS", "СТАТИСТИКА_ВЕТВЕЙ")}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Branch.entries.forEach { b ->
                    val n = state.branches[b] ?: 0
                    // Ширину и яркость показываем те же, что рисует Canvas (формулы в GameRules)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GlyphIcon(b.glyph, sizeDp = 16.dp, tint = branchColor(b))
                        Text(
                            if (lang == Lang.RU)
                                "${b.localizedTitle(lang)}: $n задач | ширина ${String.format(Locale.US, "%.1f", GameRules.branchWidth(n))} dp | " +
                                        "яркость ${(GameRules.branchAlpha(n) * 100).roundToInt()}%"
                            else
                                "${b.localizedTitle(lang)}: $n tasks | width ${String.format(Locale.US, "%.1f", GameRules.branchWidth(n))} dp | " +
                                        "glow ${(GameRules.branchAlpha(n) * 100).roundToInt()}%",
                            style = MaterialTheme.typography.bodySmall, color = branchColor(b)
                        )
                    }
                }
            }
        }

        // ---------- Выбор типа MBTI ----------
        item {
            Panel {
                Text(
                    "# ${lang.t("MBTI_TYPE", "ТИП_MBTI")}: ${p.mbtiType}",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
                )
                Text(
                    lang.t(
                        "> self-description scale, not a diagnosis",
                        "> шкала самоописания, а не диагноз"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ChoiceGrid(
                    options = Mbti.ALL, selected = p.mbtiType, columns = 4,
                    label = { it }, color = { accent },
                    onPick = { vm.setMbti(it) }
                )
            }
        }
    }
}

/** Рисуем дерево: центр + линии по кругу (первая ветвь смотрит вверх) и подписи. */
@Composable
private fun TreeCanvas(mbti: String, branches: Map<Branch, Int>) {
    val density = LocalDensity.current.density
    val textColor = MaterialTheme.colorScheme.onBackground
    val list = Branch.entries

    // Угол ветви: первая смотрит вверх, остальные равномерно по кругу
    fun angle(i: Int): Double = -Math.PI / 2 + 2 * Math.PI * i / list.size

    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f)) {
        val w = maxWidth
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            list.forEachIndexed { i, b ->
                val n = branches[b] ?: 0
                val r = size.width * 0.28f
                val end = Offset(c.x + (r * cos(angle(i))).toFloat(), c.y + (r * sin(angle(i))).toFloat())
                val width = GameRules.branchWidth(n) * density                          // толщина из GameRules
                val color = branchColor(b).copy(alpha = GameRules.branchAlpha(n))       // яркость из GameRules
                drawLine(color = color, start = c, end = end, strokeWidth = width, cap = StrokeCap.Round)
                drawCircle(color = color, radius = width / 2f + 6f * density, center = end)
            }
            // Центральный круг
            drawCircle(color = textColor.copy(alpha = 0.12f), radius = size.width * 0.13f, center = c)
            drawCircle(color = textColor, radius = size.width * 0.13f, center = c, style = Stroke(width = 3f * density))
        }

        // Тип личности в центре
        Text(
            mbti, modifier = Modifier.align(Alignment.Center),
            fontWeight = FontWeight.Bold, fontSize = 18.sp, color = textColor
        )

        // Подписи у концов веток (на расстоянии 0.38 ширины от центра по тому же углу)
        list.forEachIndexed { i, b ->
            BranchLabel(
                b, branches,
                Modifier
                    .align(Alignment.Center)
                    .offset(x = w * (0.38 * cos(angle(i))).toFloat(), y = w * (0.38 * sin(angle(i))).toFloat())
            )
        }
    }
}

@Composable
private fun BranchLabel(b: Branch, branches: Map<Branch, Int>, modifier: Modifier) {
    val lang = LocalLang.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GlyphIcon(b.glyph, sizeDp = 12.dp, tint = branchColor(b))
            Text(b.localizedTitle(lang), fontSize = 12.sp, color = branchColor(b), fontWeight = FontWeight.Bold)
        }
        Text("${branches[b] ?: 0}", fontSize = 12.sp, color = branchColor(b))
    }
}
