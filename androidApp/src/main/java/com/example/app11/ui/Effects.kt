package com.example.app11.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.app11.i18n.LocalLang
import com.example.app11.ui.theme.AppShapes
import com.example.app11.ui.theme.AppSpacing
import com.example.app11.ui.theme.DialogShape
import com.example.app11.ui.theme.LocalAppColors
import com.example.app11.viewmodel.UiEvent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

/**
 * Quiet positive-state overlay listening to ViewModel events:
 * floating "+N XP", compact achievement banner, and level-up confirmation.
 * Uses fade transitions only (200-250ms), no bounce or continuous animation.
 */
@Composable
fun EffectsOverlay(events: Flow<UiEvent>, modifier: Modifier = Modifier) {
    var xpEvent by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    var counter by remember { mutableIntStateOf(0) }
    var levelUp by remember { mutableStateOf<Int?>(null) }
    val achQueue = remember { mutableStateListOf<UiEvent.AchievementUnlocked>() }

    LaunchedEffect(events) {
        events.collect { e ->
            when (e) {
                is UiEvent.XpGained -> {
                    counter++
                    xpEvent = counter to e.amount
                }
                is UiEvent.LevelUp -> levelUp = e.level
                is UiEvent.AchievementUnlocked -> achQueue.add(e)
            }
        }
    }

    LaunchedEffect(levelUp) {
        if (levelUp != null) {
            delay(2400)
            levelUp = null
        }
    }

    val currentAch = achQueue.firstOrNull()
    LaunchedEffect(currentAch) {
        if (currentAch != null) {
            delay(2400)
            achQueue.removeFirstOrNull()
        }
    }

    Box(modifier.fillMaxSize()) {
        xpEvent?.let { (id, amount) ->
            key(id) {
                FloatingXp(amount, Modifier.align(Alignment.Center)) { xpEvent = null }
            }
        }

        AnimatedContent(
            targetState = currentAch,
            modifier = Modifier.align(Alignment.TopCenter),
            transitionSpec = {
                fadeIn(tween(220)) togetherWith fadeOut(tween(180))
            },
            label = "achievement"
        ) { a -> if (a != null) AchievementBanner(a) }

        AnimatedContent(
            targetState = levelUp,
            transitionSpec = {
                fadeIn(tween(220)) togetherWith fadeOut(tween(180))
            },
            label = "levelup"
        ) { lvl -> if (lvl != null) LevelUpPanel(lvl) { levelUp = null } }
    }
}

@Composable
private fun FloatingXp(amount: Long, modifier: Modifier, onDone: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val density = LocalDensity.current.density
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(900, easing = LinearOutSlowInEasing))
        onDone()
    }
    Row(
        modifier = modifier.graphicsLayer {
            translationY = -72f * density * progress.value
            alpha = (1f - progress.value).coerceIn(0f, 1f)
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
    ) {
        BrandStar(sizeDp = BrandStarSizes.Xp, color = MaterialTheme.colorScheme.primary)
        Text(
            text = "+$amount XP",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
        )
    }
}

@Composable
private fun AchievementBanner(a: UiEvent.AchievementUnlocked) {
    val lang = LocalLang.current
    val colors = LocalAppColors.current
    Surface(
        shape = AppShapes.large,
        color = colors.dialogSurface,
        modifier = Modifier.padding(AppSpacing.lg)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            BrandStar(sizeDp = BrandStarSizes.Palette, color = MaterialTheme.colorScheme.primary)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = lang.t("Achievement unlocked", "Достижение открыто"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = a.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.onSurface
                )
            }
        }
    }
}

@Composable
private fun LevelUpPanel(level: Int, onDismiss: () -> Unit) {
    val lang = LocalLang.current
    val colors = LocalAppColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = DialogShape,
            color = colors.dialogSurface
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                modifier = Modifier.padding(horizontal = AppSpacing.gap32, vertical = AppSpacing.gap28)
            ) {
                BrandStar(sizeDp = BrandStarSizes.LevelUp, color = MaterialTheme.colorScheme.primary)
                Text(
                    text = lang.t("Level $level", "Уровень $level"),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = lang.t("Tap to continue", "Нажмите, чтобы продолжить"),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
