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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.app11.data.Glyph
import com.example.app11.data.toAppearance
import com.example.app11.i18n.LocalLang
import com.example.app11.ui.theme.AppColors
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
    var section by rememberSaveable { mutableIntStateOf(0) }
    var showAvatarDialog by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    if (showAvatarDialog) {
        AvatarEditDialog(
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
                lang.t("Character", "Персонаж"), modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge
            )
            IconButton(onClick = { showAvatarDialog = true }) {
                GlyphIcon(
                    Glyph.PENCIL, sizeDp = 24.dp,
                    contentDescription = lang.t("edit appearance", "изменить внешность")
                )
            }
        }

        TabRow(
            selectedTabIndex = section,
            containerColor = MaterialTheme.colorScheme.background,
            indicator = { },
            divider = { }
        ) {
            Tab(
                selected = section == 0, onClick = { section = 0 },
                colors = TabRowDefaults.tabColors(
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = AppColors.TextSecondary
                ),
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(lang.t("Progress", "Прогресс"))
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(
                                    if (section == 0) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    CircleShape
                                )
                        )
                    }
                }
            )
            Tab(
                selected = section == 1, onClick = { section = 1 },
                colors = TabRowDefaults.tabColors(
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = AppColors.TextSecondary
                ),
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(lang.t("Tree", "Дерево"))
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(
                                    if (section == 1) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    CircleShape
                                )
                        )
                    }
                }
            )
            Tab(
                selected = section == 2, onClick = { section = 2 },
                colors = TabRowDefaults.tabColors(
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = AppColors.TextSecondary
                ),
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(lang.t("Rebirth", "Перерождение"))
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(
                                    if (section == 2) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    CircleShape
                                )
                        )
                    }
                }
            )
        }

        Box(Modifier.weight(1f)) {
            AnimatedContent(
                targetState = section,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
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
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    AvatarView(
                        gender = p.gender, skinColor = p.skinColor, hairColor = p.hairColor,
                        hairStyle = p.hairStyle, eyeStyle = p.eyeStyle,
                        mouthStyle = p.mouthStyle, accessory = p.accessory,
                        outfitColor = p.outfitColor,
                        frameShape = p.avatarFrameShape, frameStyle = p.avatarFrameStyle,
                        glowColor = p.avatarGlowColor, starColor = p.avatarStarColor,
                        modifier = Modifier.size(150.dp).clickable(onClick = onEditLook)
                    )
                    AvatarTitle(p.avatarTitleId)
                    Text(
                        lang.t("Tap avatar to change look", "Нажми на аватара, чтобы изменить внешность"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item { StatusPanel(state) }
            item { BoostsPanel(state) }
            item {
                AppOutlinedButton(
                    onClick = onEditLook,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(lang.t("Customize character", "Настроить персонажа")) }
            }
        }

        1 -> TreeScreen(state, vm)

        else -> RebirthScreen(state, vm)
    }
}
