package com.example.app11.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.app11.GameRules
import com.example.app11.data.AchievementCatalog
import com.example.app11.data.AchievementDef
import com.example.app11.data.Glyph
import com.example.app11.data.UserProgress
import com.example.app11.i18n.Lang
import com.example.app11.i18n.LocalLang
import com.example.app11.i18n.localizedDescription
import com.example.app11.i18n.localizedTitle
import com.example.app11.ui.theme.LocalAppColors
import com.example.app11.ui.theme.AppShapes
import com.example.app11.ui.theme.AppSpacing
import com.example.app11.ui.theme.DialogShape
import com.example.app11.viewmodel.GameUiState
import com.example.app11.viewmodel.GameViewModel
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val RebirthAccent = Color(0xFFB8A0F2)
private val RebirthOnAccent = Color(0xFF1A1526)
private val RebirthSurface = Color(0xFF211E2C)
private val RebirthTrack = Color(0xFF30303C)
private val LockedBadgeBg = Color(0xFF20252E)
private val LockedIconTint = Color(0xFF8993A3)
private val LockedTitleColor = Color(0xFFB0B7C3)

private data class AchievementProgress(
    val current: Long,
    val target: Long
) {
    val clampedCurrent: Long get() = current.coerceIn(0L, target.coerceAtLeast(1L))
    val fraction: Float get() = if (target <= 0L) 0f else (clampedCurrent.toFloat() / target.toFloat()).coerceIn(0f, 1f)
}

private fun achievementProgress(id: String, p: UserProgress): AchievementProgress = when (id) {
    "FIRST_DAILY" -> AchievementProgress(p.totalDailiesDone.toLong(), 1L)
    "DAILY_50" -> AchievementProgress(p.totalDailiesDone.toLong(), 50L)
    "LVL_5" -> AchievementProgress(p.maxLevelEver.toLong(), 5L)
    "LVL_10" -> AchievementProgress(p.maxLevelEver.toLong(), 10L)
    "LVL_20" -> AchievementProgress(p.maxLevelEver.toLong(), 20L)
    "LVL_50" -> AchievementProgress(p.maxLevelEver.toLong(), 50L)
    "REBIRTH_1" -> AchievementProgress(p.rebirths.toLong(), 1L)
    "REBIRTH_2" -> AchievementProgress(p.rebirths.toLong(), 2L)
    "REBIRTH_5" -> AchievementProgress(p.rebirths.toLong(), 5L)
    "CHALLENGE_1" -> AchievementProgress(p.challengesDone.toLong(), 1L)
    "PERFECT_1" -> AchievementProgress(p.perfectDays.toLong(), 1L)
    "PERFECT_3" -> AchievementProgress(p.perfectDays.toLong(), 3L)
    "XP_10000" -> AchievementProgress(p.totalXp, 10_000L)
    "STREAK_3" -> AchievementProgress(p.bestStreak.toLong(), 3L)
    "STREAK_7" -> AchievementProgress(p.bestStreak.toLong(), 7L)
    "STREAK_30" -> AchievementProgress(p.bestStreak.toLong(), 30L)
    else -> AchievementProgress(0L, 1L)
}

private fun formatDate(ms: Long): String =
    Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate().toString()

private fun formatMultiplier(value: Double): String {
    val raw = String.format(Locale.US, "%.2f", value)
    val trimmed = if (raw.endsWith("0")) raw.dropLast(1) else raw
    return "$trimmed×"
}

private fun formatNumber(value: Long, lang: Lang): String {
    val locale = if (lang == Lang.RU) Locale.forLanguageTag("ru-RU") else Locale.US
    return NumberFormat.getIntegerInstance(locale).format(value)
}

private fun formatDays(days: Int, lang: Lang): String {
    if (lang == Lang.EN) return if (days == 1) "1 day" else "$days days"
    val mod100 = days % 100
    val mod10 = days % 10
    val word = when {
        mod100 in 11..14 -> "дней"
        mod10 == 1 -> "день"
        mod10 in 2..4 -> "дня"
        else -> "дней"
    }
    return "$days $word"
}

/**
 * Экран «Перерождение и достижения»: блок перерождения в спокойной тональной
 * палитре, ближайшие цели и коллекция значков с отдельными векторными иконками.
 */
@Composable
fun RebirthScreen(state: GameUiState, vm: GameViewModel) {
    val lang = LocalLang.current
    var confirm by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<AchievementDef?>(null) }
    val p = state.progress

    val buffPercent = GameRules.bonusPercent(1.0 + GameRules.REBIRTH_BUFF_BONUS)
    val achievementBonusPercent = GameRules.bonusPercent(1.0 + GameRules.ACHIEVEMENT_BONUS_EACH)

    val nearestGoals = remember(p, state.unlocked) {
        AchievementCatalog.all
            .filter { it.id !in state.unlocked }
            .sortedByDescending { achievementProgress(it.id, p).fraction }
            .take(2)
    }

    if (confirm) {
        RebirthConfirmDialog(
            nextMultiplier = state.nextPassiveMultiplier,
            buffPercent = buffPercent,
            buffDays = GameRules.REBIRTH_BUFF_DAYS,
            lang = lang,
            onConfirm = {
                confirm = false
                vm.rebirth()
            },
            onDismiss = { confirm = false }
        )
    }

    selected?.let { achievement ->
        val progress = achievementProgress(achievement.id, p)
        AchievementDetailDialog(
            achievement = achievement,
            unlockedAt = state.unlocked[achievement.id],
            progress = progress,
            bonusPercent = achievementBonusPercent,
            lang = lang,
            onDismiss = { selected = null }
        )
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = if (maxWidth < 340.dp) 2 else 3
        val badgeRows = remember(columns) { AchievementCatalog.all.chunked(columns) }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = AppSpacing.lg, vertical = AppSpacing.gap20),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.gap28)
        ) {
            item {
                RebirthSection(
                    level = p.level,
                    rebirths = p.rebirths,
                    requiredLevel = state.rebirthLevel,
                    canRebirth = state.canRebirth,
                    nextMultiplier = state.nextPassiveMultiplier,
                    buffPercent = buffPercent,
                    buffDays = GameRules.REBIRTH_BUFF_DAYS,
                    lang = lang,
                    onRebirthClick = { confirm = true }
                )
            }

            if (state.prestigeEnabled) {
                item {
                    PrestigeTreeSection(rebirths = p.rebirths, lang = lang)
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                    Text(
                        text = lang.t(
                            "Achievements — ${state.unlocked.size} / ${AchievementCatalog.all.size}",
                            "Достижения — ${state.unlocked.size} / ${AchievementCatalog.all.size}"
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = LocalAppColors.current.onSurface
                    )
                    Text(
                        text = lang.t(
                            "Each badge adds +$achievementBonusPercent% to XP.",
                            "Каждый значок даёт +$achievementBonusPercent% к XP."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalAppColors.current.textSecondary
                    )
                }
            }

            if (nearestGoals.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
                        Text(
                            text = lang.t("Within reach", "Ближе всего"),
                            style = MaterialTheme.typography.titleSmall,
                            color = LocalAppColors.current.textSecondary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                            nearestGoals.forEach { achievement ->
                                NearestAchievementRow(
                                    achievement = achievement,
                                    progress = achievementProgress(achievement.id, p),
                                    lang = lang,
                                    onClick = { selected = achievement }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)) {
                    Text(
                        text = lang.t("Collection", "Коллекция"),
                        style = MaterialTheme.typography.titleSmall,
                        color = LocalAppColors.current.textSecondary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xl)) {
                        badgeRows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
                            ) {
                                rowItems.forEach { achievement ->
                                    AchievementGridBadge(
                                        achievement = achievement,
                                        unlocked = achievement.id in state.unlocked,
                                        lang = lang,
                                        onClick = { selected = achievement },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RebirthSection(
    level: Int,
    rebirths: Int,
    requiredLevel: Int,
    canRebirth: Boolean,
    nextMultiplier: Double,
    buffPercent: Int,
    buffDays: Int,
    lang: Lang,
    onRebirthClick: () -> Unit
) {
    val progress = GameRules.rebirthProgress(level, rebirths)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            Box(
                modifier = Modifier
                    .size(BrandStarSizes.Rebirth)
                    .background(RebirthSurface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                BrandStar(sizeDp = 34.dp, color = RebirthAccent)
            }
            Spacer(Modifier.height(AppSpacing.xs))
            Text(
                text = lang.t("Rebirth", "Перерождение"),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = LocalAppColors.current.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = lang.t(
                    "Begin a new cycle at level 1 while keeping everything you earned.",
                    "Начните новый цикл с 1-го уровня, сохранив всё заработанное."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = LocalAppColors.current.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = AppSpacing.sm)
            )
            if (rebirths > 0) {
                Text(
                    text = lang.t(
                        "Completed cycles: $rebirths",
                        "Завершённых циклов: $rebirths"
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = RebirthAccent
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            GradientProgress(
                fraction = progress,
                modifier = Modifier.fillMaxWidth(),
                height = 8.dp,
                colors = listOf(RebirthAccent, RebirthAccent),
                trackColor = RebirthTrack
            )
            if (!canRebirth) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                ) {
                    GlyphIcon(
                        Glyph.LOCK,
                        sizeDp = 14.dp,
                        tint = LocalAppColors.current.textTertiary
                    )
                    Text(
                        text = lang.t(
                            "Unlocks at level $requiredLevel",
                            "Откроется на уровне $requiredLevel"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = LocalAppColors.current.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "$level / $requiredLevel",
                        style = MaterialTheme.typography.labelMedium,
                        color = LocalAppColors.current.onSurface
                    )
                }
            }
        }

        Surface(
            shape = AppShapes.large,
            color = RebirthSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.lg)
            ) {
                RebirthRewardRow(
                    label = lang.t("XP multiplier", "Множитель XP"),
                    value = formatMultiplier(nextMultiplier),
                    valueColor = RebirthAccent
                )
                HorizontalDivider(color = LocalAppColors.current.onSurface.copy(alpha = 0.06f))
                RebirthRewardRow(
                    label = lang.t("Temporary XP boost", "Временный бонус XP"),
                    value = "+$buffPercent%",
                    valueColor = LocalAppColors.current.onSurface
                )
                HorizontalDivider(color = LocalAppColors.current.onSurface.copy(alpha = 0.06f))
                RebirthRewardRow(
                    label = lang.t("Duration", "Длительность"),
                    value = formatDays(buffDays, lang),
                    valueColor = LocalAppColors.current.onSurface
                )
            }
        }

        if (canRebirth) {
            AppButton(
                onClick = onRebirthClick,
                color = RebirthAccent,
                contentColor = RebirthOnAccent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = lang.t("Rebirth", "Перерождение"),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun PrestigeTreeSection(rebirths: Int, lang: Lang) {
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    val activeBonus = GameRules.prestigeBonusPercent(rebirths, enabled = true)
    val maxRebirths = GameRules.PRESTIGE_NODES.maxOfOrNull { it.requiredRebirths } ?: 1
    val nextNode = GameRules.PRESTIGE_NODES.firstOrNull { rebirths < it.requiredRebirths }
    val progress = (rebirths.toFloat() / maxRebirths.toFloat()).coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = lang.t("Prestige tree", "Дерево престижа"),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface
            )
            Text(
                text = if (activeBonus > 0) "+$activeBonus% XP" else lang.t("0% XP", "0% опыта"),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (activeBonus > 0) primary else colors.textSecondary
            )
        }
        Panel(
            shape = AppShapes.large,
            padding = AppSpacing.lg
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                Text(
                    text = if (nextNode != null) {
                        val left = nextNode.requiredRebirths - rebirths
                        lang.t(
                            "Rebirths: $rebirths · $left more to unlock next node",
                            "Перерождений: $rebirths · ещё $left до следующего узла"
                        )
                    } else {
                        lang.t(
                            "Rebirths: $rebirths · all nodes unlocked",
                            "Перерождений: $rebirths · все узлы открыты"
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                GradientProgress(progress, Modifier.fillMaxWidth(), height = 6.dp)
                GameRules.PRESTIGE_NODES.forEachIndexed { index, node ->
                    val unlocked = rebirths >= node.requiredRebirths
                    val label = when (node.id) {
                        "focus" -> lang.t("Focus", "Фокус")
                        "momentum" -> lang.t("Momentum", "Импульс")
                        "mastery" -> lang.t("Mastery", "Мастерство")
                        else -> node.id
                    }
                    val desc = when (node.id) {
                        "focus" -> lang.t("Steady focus bonus to all XP", "Постоянный бонус концентрации к опыту")
                        "momentum" -> lang.t("Stacks on top of Focus bonus", "Складывается с бонусом «Фокус»")
                        "mastery" -> lang.t("Final passive tier of the tree", "Финальный пассивный уровень дерева")
                        else -> ""
                    }
                    if (index > 0) {
                        Box(
                            modifier = Modifier
                                .padding(start = 7.dp)
                                .width(2.dp)
                                .height(10.dp)
                                .background(
                                    if (unlocked) primary.copy(alpha = 0.65f)
                                    else colors.onSurface.copy(alpha = 0.12f)
                                )
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .background(
                                    if (unlocked) primary else Color.Transparent,
                                    CircleShape
                                )
                                .border(
                                    width = 2.dp,
                                    color = if (unlocked) primary else colors.onSurface.copy(alpha = 0.28f),
                                    shape = CircleShape
                                )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$label (+${node.bonusPercent}% XP)",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (unlocked) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (unlocked) colors.onSurface else colors.textSecondary
                            )
                            if (desc.isNotEmpty()) {
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary
                                )
                            }
                        }
                        Text(
                            text = if (unlocked) lang.t("Active", "Активно")
                            else lang.t("${node.requiredRebirths} rebirths", "${node.requiredRebirths} перер."),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (unlocked) primary else colors.textTertiary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RebirthRewardRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = LocalAppColors.current.textSecondary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor
        )
    }
}

@Composable
private fun RebirthConfirmDialog(
    nextMultiplier: Double,
    buffPercent: Int,
    buffDays: Int,
    lang: Lang,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    ConsoleDialog(
        title = lang.t("Confirm rebirth", "Подтвердить перерождение"),
        onDismiss = onDismiss,
        containerColor = LocalAppColors.current.dialogSurface,
        padding = AppSpacing.xl,
        footer = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = lang.t("Cancel", "Отмена"),
                    color = LocalAppColors.current.textSecondary
                )
            }
            Spacer(Modifier.size(AppSpacing.sm))
            AppButton(
                onClick = onConfirm,
                color = RebirthAccent,
                contentColor = RebirthOnAccent
            ) {
                Text(
                    text = lang.t("Rebirth", "Перерождение"),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                Text(
                    text = lang.t("What resets", "Что сбрасывается"),
                    style = MaterialTheme.typography.labelLarge,
                    color = LocalAppColors.current.onSurface
                )
                Text(
                    text = lang.t(
                        "Level resets to 1 and current level XP clears.",
                        "Уровень сбрасывается до 1, текущий опыт уровня очищается."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalAppColors.current.textSecondary
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                Text(
                    text = lang.t("What stays", "Что сохраняется"),
                    style = MaterialTheme.typography.labelLarge,
                    color = LocalAppColors.current.onSurface
                )
                Text(
                    text = lang.t(
                        "Achievements, streaks, perfect days, themes, and character look.",
                        "Достижения, серии, идеальные дни, темы и внешность персонажа."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalAppColors.current.textSecondary
                )
            }
            Surface(
                shape = AppShapes.small,
                color = RebirthSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                ) {
                    Text(
                        text = lang.t(
                            "XP multiplier — ${formatMultiplier(nextMultiplier)}",
                            "Множитель XP — ${formatMultiplier(nextMultiplier)}"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = RebirthAccent
                    )
                    Text(
                        text = lang.t(
                            "Temporary XP boost — +$buffPercent% for ${formatDays(buffDays, lang)}",
                            "Временный бонус XP — +$buffPercent% на ${formatDays(buffDays, lang)}"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalAppColors.current.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun NearestAchievementRow(
    achievement: AchievementDef,
    progress: AchievementProgress,
    lang: Lang,
    onClick: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val title = achievement.localizedTitle(lang)
    val progressLabel = "${formatNumber(progress.clampedCurrent, lang)} / ${formatNumber(progress.target, lang)}"

    Surface(
        onClick = onClick,
        shape = AppShapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LocalAppColors.current.onSurface.copy(alpha = 0.06f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(LockedBadgeBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                AchievementBadgeIcon(
                    achievementId = achievement.id,
                    sizeDp = 22.dp,
                    tint = LockedIconTint
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = LocalAppColors.current.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.size(AppSpacing.sm))
                    Text(
                        text = progressLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = LocalAppColors.current.textSecondary
                    )
                }
                GradientProgress(
                    fraction = progress.fraction,
                    modifier = Modifier.fillMaxWidth(),
                    height = 4.dp,
                    colors = listOf(accent, accent),
                    trackColor = RebirthTrack
                )
            }
        }
    }
}

@Composable
private fun AchievementGridBadge(
    achievement: AchievementDef,
    unlocked: Boolean,
    lang: Lang,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val title = achievement.localizedTitle(lang)
    val stateLabel = if (unlocked) {
        lang.t("Unlocked", "Открыто")
    } else {
        lang.t("Locked", "Закрыто")
    }

    Column(
        modifier = modifier
            .clip(AppShapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "$title, $stateLabel" }
            .padding(vertical = AppSpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        Box(
            modifier = Modifier.size(56.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        color = if (unlocked) accent.copy(alpha = 0.12f) else LockedBadgeBg,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                AchievementBadgeIcon(
                    achievementId = achievement.id,
                    sizeDp = 26.dp,
                    tint = if (unlocked) accent else LockedIconTint
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(20.dp)
                    .background(
                        color = if (unlocked) accent else MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                GlyphIcon(
                    glyph = if (unlocked) Glyph.CHECK else Glyph.LOCK,
                    sizeDp = 12.dp,
                    tint = if (unlocked) LocalAppColors.current.onPrimary else LockedIconTint
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.5.sp,
                lineHeight = 16.sp
            ),
            color = if (unlocked) LocalAppColors.current.onSurface else LockedTitleColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AchievementDetailDialog(
    achievement: AchievementDef,
    unlockedAt: Long?,
    progress: AchievementProgress,
    bonusPercent: Int,
    lang: Lang,
    onDismiss: () -> Unit
) {
    val unlocked = unlockedAt != null
    val accent = MaterialTheme.colorScheme.primary
    val visible = remember { MutableTransitionState(false) }.apply { targetState = true }
    val progressLabel = "${formatNumber(progress.clampedCurrent, lang)} / ${formatNumber(progress.target, lang)}"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedVisibility(
            visibleState = visible,
            enter = fadeIn(animationSpec = tween(200))
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 360.dp),
                shape = DialogShape,
                color = LocalAppColors.current.dialogSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(AppSpacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
                ) {
                    Box(
                        modifier = Modifier.size(72.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    color = if (unlocked) accent.copy(alpha = 0.12f) else LockedBadgeBg,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AchievementBadgeIcon(
                                achievementId = achievement.id,
                                sizeDp = 40.dp,
                                tint = if (unlocked) accent else LockedIconTint
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp)
                                .background(
                                    color = if (unlocked) accent else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            GlyphIcon(
                                glyph = if (unlocked) Glyph.CHECK else Glyph.LOCK,
                                sizeDp = 14.dp,
                                tint = if (unlocked) LocalAppColors.current.onPrimary else LockedIconTint
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                    ) {
                        Text(
                            text = achievement.localizedTitle(lang),
                            style = MaterialTheme.typography.titleLarge,
                            color = LocalAppColors.current.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = achievement.localizedDescription(lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalAppColors.current.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (unlocked) {
                                    lang.t("Completed", "Выполнено")
                                } else {
                                    lang.t("Progress", "Прогресс")
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = LocalAppColors.current.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = progressLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = LocalAppColors.current.onSurface
                            )
                        }
                        GradientProgress(
                            fraction = if (unlocked) 1f else progress.fraction,
                            modifier = Modifier.fillMaxWidth(),
                            height = 6.dp,
                            colors = listOf(accent, accent),
                            trackColor = RebirthTrack
                        )
                    }

                    Surface(
                        shape = AppShapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lang.t("Permanent bonus", "Постоянный бонус"),
                                style = MaterialTheme.typography.bodySmall,
                                color = LocalAppColors.current.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "+$bonusPercent% XP",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (unlocked) accent else LocalAppColors.current.onSurface
                            )
                        }
                    }

                    if (unlockedAt != null) {
                        Text(
                            text = lang.t(
                                "Unlocked ${formatDate(unlockedAt)}",
                                "Получено ${formatDate(unlockedAt)}"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = LocalAppColors.current.textTertiary
                        )
                    }

                    AppButton(
                        onClick = onDismiss,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = LocalAppColors.current.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = lang.t("Close", "Закрыть"),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

/** Distinct 24x24 vector icon for each achievement in AchievementCatalog. */
@Composable
private fun AchievementBadgeIcon(
    achievementId: String,
    sizeDp: Dp,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier.size(sizeDp)) {
        val u = size.minDimension / 24f
        val sw = 1.75f * u
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(tint, Offset(x1 * u, y1 * u), Offset(x2 * u, y2 * u), sw, StrokeCap.Round)

        fun dot(x: Float, y: Float, r: Float) =
            drawCircle(tint, r * u, Offset(x * u, y * u))

        fun ring(x: Float, y: Float, r: Float) =
            drawCircle(tint, r * u, Offset(x * u, y * u), style = stroke)

        fun path(block: Path.() -> Unit) =
            drawPath(Path().apply(block), tint, style = stroke)

        fun rrect(l: Float, t: Float, r: Float, b: Float, cr: Float) =
            drawRoundRect(
                tint, Offset(l * u, t * u), Size((r - l) * u, (b - t) * u),
                CornerRadius(cr * u), style = stroke
            )

        fun arc(l: Float, t: Float, w: Float, h: Float, start: Float, sweep: Float) =
            drawArc(
                tint, start, sweep, false,
                Offset(l * u, t * u), Size(w * u, h * u), style = stroke
            )

        fun fiveStar(cx: Float, cy: Float, outer: Float, inner: Float) {
            path {
                for (i in 0 until 10) {
                    val r = (if (i % 2 == 0) outer else inner) * u
                    val a = -PI / 2 + i * PI / 5
                    val px = cx * u + (r * cos(a)).toFloat()
                    val py = cy * u + (r * sin(a)).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
        }

        fun fourMark(cx: Float, cy: Float, r: Float) {
            val w = r * 0.25f
            path {
                moveTo(cx * u, (cy - r) * u)
                quadraticTo((cx + w) * u, (cy - w) * u, (cx + r) * u, cy * u)
                quadraticTo((cx + w) * u, (cy + w) * u, cx * u, (cy + r) * u)
                quadraticTo((cx - w) * u, (cy + w) * u, (cx - r) * u, cy * u)
                quadraticTo((cx - w) * u, (cy - w) * u, cx * u, (cy - r) * u)
                close()
            }
        }

        when (achievementId) {
            "FIRST_DAILY" -> path {
                moveTo(5f * u, 12.5f * u)
                lineTo(10f * u, 17.5f * u)
                lineTo(19.5f * u, 6.5f * u)
            }

            "DAILY_50" -> {
                dot(5.5f, 7f, 1.15f); line(9.5f, 7f, 19.5f, 7f)
                dot(5.5f, 12f, 1.15f); line(9.5f, 12f, 19.5f, 12f)
                dot(5.5f, 17f, 1.15f); line(9.5f, 17f, 19.5f, 17f)
            }

            "LVL_5" -> fiveStar(12f, 12f, 8.2f, 3.6f)

            "LVL_10" -> {
                fiveStar(9.2f, 13.6f, 5.6f, 2.5f)
                fiveStar(17.2f, 7.6f, 3.5f, 1.6f)
            }

            "LVL_20" -> {
                path {
                    moveTo(3.5f * u, 17.5f * u)
                    lineTo(4.5f * u, 7.5f * u)
                    lineTo(9.2f * u, 12f * u)
                    lineTo(12f * u, 5.5f * u)
                    lineTo(14.8f * u, 12f * u)
                    lineTo(19.5f * u, 7.5f * u)
                    lineTo(20.5f * u, 17.5f * u)
                    close()
                }
                line(3.5f, 19.5f, 20.5f, 19.5f)
            }

            "LVL_50" -> {
                path {
                    moveTo(12f * u, 3f * u)
                    lineTo(20.5f * u, 9.2f * u)
                    lineTo(12f * u, 21f * u)
                    lineTo(3.5f * u, 9.2f * u)
                    close()
                }
                line(3.5f, 9.2f, 20.5f, 9.2f)
                line(8.2f, 9.2f, 12f, 3f)
                line(15.8f, 9.2f, 12f, 3f)
                line(8.2f, 9.2f, 12f, 21f)
                line(15.8f, 9.2f, 12f, 21f)
            }

            "REBIRTH_1" -> {
                arc(4.5f, 4.5f, 15f, 15f, -35f, 290f)
                path {
                    moveTo(15.2f * u, 4.4f * u)
                    lineTo(18.6f * u, 5.6f * u)
                    lineTo(17.5f * u, 9.0f * u)
                }
            }

            "REBIRTH_2" -> {
                arc(4.5f, 4.5f, 15f, 15f, 200f, 130f)
                arc(4.5f, 4.5f, 15f, 15f, 20f, 130f)
                path {
                    moveTo(16.6f * u, 5.0f * u)
                    lineTo(18.8f * u, 7.6f * u)
                    lineTo(15.6f * u, 8.2f * u)
                }
                path {
                    moveTo(7.4f * u, 19.0f * u)
                    lineTo(5.2f * u, 16.4f * u)
                    lineTo(8.4f * u, 15.8f * u)
                }
            }

            "REBIRTH_5" -> {
                ring(12f, 12f, 8f)
                fourMark(12f, 12f, 4.6f)
            }

            "CHALLENGE_1" -> {
                path {
                    moveTo(2.5f * u, 19.5f * u)
                    lineTo(9.5f * u, 7.5f * u)
                    lineTo(13.5f * u, 14.5f * u)
                    lineTo(16.5f * u, 10f * u)
                    lineTo(21.5f * u, 19.5f * u)
                    close()
                }
                line(7.2f, 12f, 11.4f, 12f)
            }

            "PERFECT_1" -> {
                ring(12f, 12f, 4.2f)
                line(12f, 2.5f, 12f, 4.8f); line(12f, 19.2f, 12f, 21.5f)
                line(2.5f, 12f, 4.8f, 12f); line(19.2f, 12f, 21.5f, 12f)
                line(5.3f, 5.3f, 6.9f, 6.9f); line(17.1f, 17.1f, 18.7f, 18.7f)
                line(18.7f, 5.3f, 17.1f, 6.9f); line(6.9f, 17.1f, 5.3f, 18.7f)
            }

            "PERFECT_3" -> {
                fourMark(7.2f, 14.2f, 3.8f)
                fourMark(12f, 7.2f, 3.8f)
                fourMark(16.8f, 14.2f, 3.8f)
            }

            "XP_10000" -> {
                rrect(3f, 7.5f, 18.5f, 16.5f, 2f)
                line(21f, 10.5f, 21f, 13.5f)
                line(6.8f, 10.5f, 6.8f, 13.5f)
                line(10.8f, 10.5f, 10.8f, 13.5f)
                line(14.8f, 10.5f, 14.8f, 13.5f)
            }

            "STREAK_3" -> path {
                moveTo(12f * u, 21f * u)
                cubicTo(6.5f * u, 21f * u, 5f * u, 16f * u, 6.5f * u, 12f * u)
                cubicTo(7.5f * u, 9.5f * u, 9.2f * u, 9.8f * u, 9.5f * u, 7f * u)
                cubicTo(11f * u, 4.5f * u, 12f * u, 3f * u, 12f * u, 3f * u)
                cubicTo(16f * u, 6f * u, 18.5f * u, 10f * u, 18f * u, 14.5f * u)
                cubicTo(17.5f * u, 18.5f * u, 15.2f * u, 21f * u, 12f * u, 21f * u)
                close()
            }

            "STREAK_7" -> {
                rrect(3.5f, 5.5f, 20.5f, 20f, 2f)
                line(3.5f, 10f, 20.5f, 10f)
                line(8f, 3.2f, 8f, 6.8f)
                line(16f, 3.2f, 16f, 6.8f)
                path {
                    moveTo(9f * u, 14.8f * u)
                    lineTo(11.3f * u, 17f * u)
                    lineTo(15.5f * u, 12.8f * u)
                }
            }

            "STREAK_30" -> {
                rrect(3.5f, 5.5f, 20.5f, 20f, 2f)
                line(3.5f, 10f, 20.5f, 10f)
                line(8f, 3.2f, 8f, 6.8f)
                line(16f, 3.2f, 16f, 6.8f)
                dot(8f, 13.5f, 0.95f); dot(12f, 13.5f, 0.95f); dot(16f, 13.5f, 0.95f)
                dot(8f, 17f, 0.95f); dot(12f, 17f, 0.95f); dot(16f, 17f, 0.95f)
            }

            else -> ring(12f, 12f, 7f)
        }
    }
}
