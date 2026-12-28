package com.example.app11.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.app11.data.Glyph
import com.example.app11.data.toAppearance
import com.example.app11.i18n.LocalLang
import com.example.app11.ui.theme.AppShapes
import com.example.app11.ui.theme.AppSpacing
import com.example.app11.ui.theme.LocalAppColors
import com.example.app11.ui.theme.LocalReduceMotion
import com.example.app11.ui.theme.motionDuration
import com.example.app11.viewmodel.GameUiState
import com.example.app11.viewmodel.GameViewModel

/**
 * Экран прокачки персонажа. Открывается нажатием на персонажа на главной вкладке.
 * Три раздела: прогресс/баффы, дерево духовного состояния, перерождение и ачивки.
 */
@Composable
fun CharacterDetailScreen(state: GameUiState, vm: GameViewModel, onBack: () -> Unit) {
    val lang = LocalLang.current
    val p = state.progress
    val visibleSections = remember(state.treeVisible, state.rebirthVisible) {
        buildList {
            add(0)
            if (state.treeVisible) add(1)
            if (state.rebirthVisible) add(2)
        }
    }
    var section by rememberSaveable { mutableIntStateOf(0) }
    val activeSection = if (section in visibleSections) section else 0
    val activeIndex = visibleSections.indexOf(activeSection).coerceAtLeast(0)
    var showAvatarDialog by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    // Полноэкранный редактор внешности
    if (showAvatarDialog && state.characterVisible) {
        AvatarEditScreen(
            initial = p.toAppearance(),
            firstRun = false,
            level = p.level,
            rebirths = p.rebirths,
            onSave = {
                vm.setAppearance(it)
                showAvatarDialog = false
            },
            onDismiss = { showAvatarDialog = false }
        )
        return
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                GlyphIcon(
                    Glyph.BACK, sizeDp = 24.dp,
                    contentDescription = lang.t("back", "назад")
                )
            }
            Text(
                if (state.characterVisible) lang.t("Character", "Персонаж") else lang.t("Progress", "Прогресс"),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge
            )
            if (state.characterVisible) {
                IconButton(onClick = { showAvatarDialog = true }) {
                    GlyphIcon(
                        Glyph.PENCIL, sizeDp = 24.dp,
                        contentDescription = lang.t("edit appearance", "изменить внешность")
                    )
                }
            }
        }

        if (visibleSections.size > 1) {
            SecondaryTabRow(
                selectedTabIndex = activeIndex,
                containerColor = MaterialTheme.colorScheme.background,
                indicator = { },
                divider = { }
            ) {
                visibleSections.forEach { sec ->
                    val label = when (sec) {
                        0 -> lang.t("Progress", "Прогресс")
                        1 -> lang.t("Tree", "Дерево")
                        else -> lang.t("Rebirth", "Перерождение")
                    }
                    Tab(
                        selected = activeSection == sec,
                        onClick = { section = sec },
                        selectedContentColor = MaterialTheme.colorScheme.primary,
                        unselectedContentColor = LocalAppColors.current.textSecondary,
                        text = {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(label)
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                        .background(
                                            if (activeSection == sec) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            CircleShape
                                        )
                                )
                            }
                        }
                    )
                }
            }
        }

        Box(Modifier.weight(1f)) {
            val reduceMotion = LocalReduceMotion.current
            AnimatedContent(
                targetState = activeSection,
                transitionSpec = {
                    fadeIn(tween(motionDuration(140, reduceMotion))) togetherWith
                        fadeOut(tween(motionDuration(120, reduceMotion)))
                },
                label = "detailSections"
            ) { s -> DetailBody(s, state, vm, onEditLook = { showAvatarDialog = true }) }
        }
    }
}

/** Содержимое вкладок экрана прокачки; вынесено, чтобы вкладки переключались кроссфейдом. */
@Composable
private fun DetailBody(section: Int, state: GameUiState, vm: GameViewModel, onEditLook: () -> Unit) {
    val lang = LocalLang.current
    val p = state.progress
    when (section) {
        0 -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                if (state.characterVisible) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        AvatarView(
                            gender = p.gender, skinColor = p.skinColor, hairColor = p.hairColor,
                            hairStyle = p.hairStyle, eyeStyle = p.eyeStyle,
                            mouthStyle = p.mouthStyle, accessory = p.accessory,
                            outfitColor = p.outfitColor,
                            outfitType = p.outfitType,
                            frameShape = p.avatarFrameShape, frameStyle = p.avatarFrameStyle,
                            glowColor = p.avatarGlowColor, starColor = p.avatarStarColor,
                            modifier = Modifier.size(132.dp).clickable(onClick = onEditLook)
                        )
                        Text(
                            p.nickname,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        AvatarTitle(p.avatarTitleId)
                        Text(
                            "${lang.t("Level", "Уровень")}: ${p.level}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, AppShapes.large)
                            .border(1.dp, MaterialTheme.colorScheme.outline, AppShapes.large)
                            .padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${lang.t("Level", "Уровень")} ${p.level}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "${p.currentXp} / ${state.requiredXp} XP",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        GradientProgress(state.xpFraction, Modifier.fillMaxWidth(), height = 8.dp)
                    }
                }
            }
            item { StatusPanel(state) }
            if (state.prestigeEnabled) {
                item {
                    val bonus = com.example.app11.GameRules.prestigeBonusPercent(p.rebirths, enabled = true)
                    val unlockedCount = com.example.app11.GameRules.prestigeUnlockedNodes(p.rebirths, enabled = true).size
                    val totalCount = com.example.app11.GameRules.PRESTIGE_NODES.size
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, AppShapes.large)
                            .border(1.dp, MaterialTheme.colorScheme.outline, AppShapes.large)
                            .padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                lang.t("Prestige tree", "Дерево престижа"),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                if (bonus > 0) "+$bonus% XP" else "0% XP",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (bonus > 0) MaterialTheme.colorScheme.primary else LocalAppColors.current.textSecondary
                            )
                        }
                        Text(
                            lang.t(
                                "$unlockedCount/$totalCount nodes unlocked · ${p.rebirths} rebirths",
                                "Открыто узлов: $unlockedCount/$totalCount · перерождений: ${p.rebirths}"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalAppColors.current.textSecondary
                        )
                    }
                }
            }
            item { BoostsPanel(state) }
        }

        1 -> TreeScreen(state, vm)

        else -> RebirthScreen(state, vm)
    }
}
