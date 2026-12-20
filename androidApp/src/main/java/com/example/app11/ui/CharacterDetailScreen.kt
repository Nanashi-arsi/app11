package com.example.app11.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.app11.data.Glyph
import com.example.app11.data.toAppearance
import com.example.app11.i18n.LocalLang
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
                    Glyph.BACK, sizeDp = 22.dp,
                    contentDescription = lang.t("back", "назад")
                )
            }
            Text(
                lang.t("Character", "Персонаж"), modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { showAvatarDialog = true }) {
                GlyphIcon(
                    Glyph.PENCIL, sizeDp = 20.dp,
                    contentDescription = lang.t("edit appearance", "изменить внешность")
                )
            }
        }

        PrimaryTabRow(selectedTabIndex = section) {
            Tab(
                selected = section == 0, onClick = { section = 0 },
                text = { Text(lang.t("Progress", "Прогресс")) }
            )
            Tab(
                selected = section == 1, onClick = { section = 1 },
                text = { Text(lang.t("Tree", "Дерево")) }
            )
            Tab(
                selected = section == 2, onClick = { section = 2 },
                text = { Text(lang.t("Rebirth", "Перерождение")) }
            )
        }

        when (section) {
            0 -> LazyColumn(
                modifier = Modifier.weight(1f),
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
                            glowColor = p.avatarGlowColor,
                            modifier = Modifier.size(150.dp).clickable { showAvatarDialog = true }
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
                    OutlinedButton(
                        onClick = { showAvatarDialog = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text(lang.t("Customize character", "Настроить персонажа")) }
                }
            }

            1 -> Box(Modifier.weight(1f)) { TreeScreen(state, vm) }

            else -> Box(Modifier.weight(1f)) { RebirthScreen(state, vm) }
        }
    }
}
