package com.example.app11.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.app11.GameRules
import com.example.app11.data.AchievementCatalog
import com.example.app11.data.AchievementDef
import com.example.app11.data.Glyph
import com.example.app11.i18n.LocalLang
import com.example.app11.i18n.localizedDescription
import com.example.app11.i18n.localizedTitle
import com.example.app11.viewmodel.GameUiState
import com.example.app11.viewmodel.GameViewModel
import java.time.Instant
import java.time.ZoneId

private val Sq = RoundedCornerShape(4.dp)   // «консольные» углы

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
            title = lang.t("> SYSTEM_REBOOT?", "> ПЕРЕЗАГРУЗКА_СИСТЕМЫ?"),
            onDismiss = { confirm = false },
            footer = {
                TextButton(onClick = { confirm = false }) { Text(lang.t("[ NO ]", "[ НЕТ ]")) }
                TextButton(onClick = { confirm = false; vm.rebirth() }) { Text(lang.t("[ YES ]", "[ ДА ]")) }
            }
        ) {
            Text(
                lang.t(
                    "USER_LEVEL will reset to 1.\n" +
                            "PASSIVE multiplier: ${fmtMult(state.passiveMultiplier)} -> ${fmtMult(state.nextPassiveMultiplier)}\n" +
                            "TEMP buff: +$buffPercent% XP for ${GameRules.REBIRTH_BUFF_DAYS} days.\n" +
                            "Achievements and themes are kept forever.",
                    "УРОВЕНЬ пользователя сбросится до 1.\n" +
                            "ПОСТОЯННЫЙ множитель: ${fmtMult(state.passiveMultiplier)} -> ${fmtMult(state.nextPassiveMultiplier)}\n" +
                            "ВРЕМЕННЫЙ бафф: +$buffPercent% XP на ${GameRules.REBIRTH_BUFF_DAYS} дней.\n" +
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
            footer = { TextButton(onClick = { selected = null }) { Text(lang.t("[ OK ]", "[ ОК ]")) } }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlyphIcon(a.glyph, sizeDp = 28.dp)
                Text(
                    if (time != null) lang.t("UNLOCKED", "ПОЛУЧЕНО") else lang.t("LOCKED", "ЗАКРЫТО"),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(a.localizedDescription(lang))
            if (time != null) Text(
                "${lang.t("UNLOCKED", "ПОЛУЧЕНО")}: ${formatDate(time)}",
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
            Panel(borderColor = MaterialTheme.colorScheme.primary) {
                Text("> ${lang.t("SYSTEM_REBOOT", "ПЕРЕЗАГРУЗКА_СИСТЕМЫ")}",
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${lang.t("REBIRTHS", "ПЕРЕРОЖДЕНИЯ")}: ${p.rebirths}",
                    style = MaterialTheme.typography.bodyMedium)
                Text(
                    "${lang.t("REQUIRED_LEVEL", "НУЖЕН_УРОВЕНЬ")}: ${state.rebirthLevel}  " +
                            "(${lang.t("now", "сейчас")}: ${p.level})",
                    style = MaterialTheme.typography.bodyMedium
                )
                LinearProgressIndicator(
                    progress = { GameRules.rebirthProgress(p.level, p.rebirths) },
                    modifier = Modifier.fillMaxWidth().height(10.dp),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Text(
                    "${lang.t("PASSIVE", "ПОСТОЯННЫЙ")}: ${fmtMult(state.passiveMultiplier)} -> ${fmtMult(state.nextPassiveMultiplier)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    lang.t(
                        "[BUFF]: +$buffPercent% XP for ${GameRules.REBIRTH_BUFF_DAYS} days after reboot",
                        "[БАФФ]: +$buffPercent% XP на ${GameRules.REBIRTH_BUFF_DAYS} дней после перерождения"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Button(
                    onClick = { confirm = true },
                    enabled = state.canRebirth,
                    shape = Sq,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(
                        if (state.canRebirth) lang.t("[ REBOOT SYSTEM ]", "[ ПЕРЕЗАГРУЗИТЬ СИСТЕМУ ]")
                        else lang.t(
                            "[ LOCKED: level ${state.rebirthLevel} ]",
                            "[ ЗАКРЫТО: уровень ${state.rebirthLevel} ]"
                        )
                    )
                }
            }
        }

        // ---------- Заголовок ачивок ----------
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text(
                    "# ${lang.t("ACHIEVEMENTS", "АЧИВКИ")}: ${state.unlocked.size}/${AchievementCatalog.all.size}",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    lang.t(
                        "> each achievement gives a permanent XP bonus",
                        "> каждая ачивка даёт постоянный бонус к XP"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ---------- Сетка ачивок ----------
        items(AchievementCatalog.all, key = { it.id }) { a ->
            val got = a.id in state.unlocked
            Column(
                Modifier
                    .aspectRatio(1f)
                    .alpha(if (got) 1f else 0.45f)            // закрытые полупрозрачные
                    .background(MaterialTheme.colorScheme.surface, Sq)
                    .border(2.dp, if (got) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, Sq)
                    .clickable { selected = a }
                    .padding(4.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlyphIcon(
                    if (got) a.glyph else Glyph.LOCK,
                    sizeDp = 30.dp,
                    tint = if (got) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
                Text(a.localizedTitle(lang), style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center, maxLines = 2)
            }
        }
    }
}
