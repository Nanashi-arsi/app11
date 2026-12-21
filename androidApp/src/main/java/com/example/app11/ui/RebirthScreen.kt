package com.example.app11.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.app11.GameRules
import com.example.app11.data.AchievementCatalog
import com.example.app11.data.AchievementDef
import com.example.app11.data.Glyph
import com.example.app11.i18n.LocalLang
import com.example.app11.i18n.localizedDescription
import com.example.app11.i18n.localizedTitle
import com.example.app11.ui.theme.AppColors
import com.example.app11.ui.theme.AppShapes
import com.example.app11.ui.theme.AppSpacing
import com.example.app11.viewmodel.GameUiState
import com.example.app11.viewmodel.GameViewModel
import java.time.Instant
import java.time.ZoneId

private val Sq = AppShapes.small   // «консольные» углы

private fun formatDate(ms: Long): String =
    Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate().toString()

/** Экран «Перерождение и ачивки»: перезагрузка системы и сетка достижений. */
@Composable
fun RebirthScreen(state: GameUiState, vm: GameViewModel) {
    val lang = LocalLang.current
    var confirm by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<AchievementDef?>(null) }
    val p = state.progress

    // Процент временного баффа берём из GameRules, а не считаем здесь
    val buffPercent = GameRules.bonusPercent(1.0 + GameRules.REBIRTH_BUFF_BONUS)

    // ---- Подтверждение перерождения ----
    if (confirm) {
        ConsoleDialog(
            title = lang.t("System reboot?", "Перезагрузка системы?"),
            onDismiss = { confirm = false },
            footer = {
                TextButton(onClick = { confirm = false }) { Text(lang.t("No", "Нет")) }
                TextButton(onClick = { confirm = false; vm.rebirth() }) { Text(lang.t("Yes", "Да"), color = ErrorRed) }
            }
        ) {
            Text(
                lang.t(
                    "User level will reset to 1.\n" +
                            "Passive multiplier: ${fmtMult(state.passiveMultiplier)} -> ${fmtMult(state.nextPassiveMultiplier)}\n" +
                            "Temp buff: +$buffPercent% XP for ${GameRules.REBIRTH_BUFF_DAYS} days.\n" +
                            "Achievements and themes are kept forever.",
                    "Уровень пользователя сбросится до 1.\n" +
                            "Постоянный множитель: ${fmtMult(state.passiveMultiplier)} -> ${fmtMult(state.nextPassiveMultiplier)}\n" +
                            "Временный бафф: +$buffPercent% XP на ${GameRules.REBIRTH_BUFF_DAYS} дней.\n" +
                            "Ачивки и темы сохраняются навсегда."
                )
            )
        }
    }

    // ---- Окно ачивки ----
    selected?.let { a ->
        val time = state.unlocked[a.id]
        ConsoleDialog(
            title = a.localizedTitle(lang),
            onDismiss = { selected = null },
            footer = { TextButton(onClick = { selected = null }) { Text(lang.t("OK", "ОК")) } }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlyphIcon(a.glyph, sizeDp = 28.dp)
                Text(
                    if (time != null) lang.t("Unlocked", "Получено") else lang.t("Locked", "Закрыто"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(a.localizedDescription(lang))
            if (time != null) Text(
                "${lang.t("Unlocked", "Получено")}: ${formatDate(time)}",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // ---------- Блок перерождения (на всю ширину) ----------
        item(span = { GridItemSpan(maxLineSpan) }) {
            Panel {
                Text("${lang.t("System reboot", "Перезагрузка системы")}",
                    style = MaterialTheme.typography.titleMedium)
                Text("${lang.t("Rebirths", "Перерождения")}: ${p.rebirths}",
                    style = MaterialTheme.typography.bodyMedium)
                Text(
                    "${lang.t("Required level", "Нужен уровень")}: ${state.rebirthLevel}  " +
                            "(${lang.t("now", "сейчас")}: ${p.level})",
                    style = MaterialTheme.typography.bodyMedium
                )
                GradientProgress(GameRules.rebirthProgress(p.level, p.rebirths), Modifier.fillMaxWidth())
                Text(
                    "${lang.t("Passive multiplier", "Постоянный множитель")}: ${fmtMult(state.passiveMultiplier)} -> ${fmtMult(state.nextPassiveMultiplier)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    lang.t(
                        "+$buffPercent% XP for ${GameRules.REBIRTH_BUFF_DAYS} days after reboot",
                        "+$buffPercent% XP на ${GameRules.REBIRTH_BUFF_DAYS} дней после перерождения"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (state.canRebirth) {
                    AppButton(
                        onClick = { confirm = true },
                        color = CtaOrange,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(lang.t("Reboot system", "Перезагрузить систему")) }
                } else {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = AppSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        GlyphIcon(Glyph.LOCK, sizeDp = 16.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            lang.t(
                                "Unlocks at level ${state.rebirthLevel}",
                                "Откроется на уровне ${state.rebirthLevel}"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // ---------- Заголовок ачивок ----------
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text(
                    "${lang.t("Achievements", "Ачивки")}: ${state.unlocked.size}/${AchievementCatalog.all.size}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    lang.t(
                        "Each achievement gives a permanent XP bonus",
                        "Каждая ачивка даёт постоянный бонус к XP"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                GradientProgress(
                    state.unlocked.size.toFloat() / AchievementCatalog.all.size,
                    Modifier.fillMaxWidth(),
                    height = 4.dp
                )
            }
        }

        // ---------- Сетка ачивок ----------
        items(AchievementCatalog.all, key = { it.id }) { a ->
            val got = a.id in state.unlocked
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp)
                    .alpha(if (got) 1f else 0.8f)              // закрытые притушены, но читаемы
                    .background(MaterialTheme.colorScheme.surfaceVariant, Sq)
                    .border(1.dp, MaterialTheme.colorScheme.outline, Sq)
                    .clickable { selected = a }
                    .padding(6.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlyphIcon(
                    if (got) a.glyph else Glyph.LOCK,
                    sizeDp = 26.dp,
                    tint = if (got) AppColors.Success else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(a.localizedTitle(lang), style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    color = if (got) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant)
                Text(a.localizedDescription(lang), style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
