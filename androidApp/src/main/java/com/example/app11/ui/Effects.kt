package com.example.app11.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.app11.i18n.LocalLang
import com.example.app11.ui.theme.AppSpacing
import com.example.app11.ui.theme.SpecialShape
import com.example.app11.viewmodel.UiEvent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

private val Sq = SpecialShape

/**
 * Слой анимаций поверх экранов. Слушает события из ViewModel и показывает:
 *  - всплывающее «+N XP»;
 *  - экран «LEVEL UP» с эффектом печати;
 *  - баннер ачивки (если ачивок несколько, они идут по очереди).
 */
@Composable
fun EffectsOverlay(events: Flow<UiEvent>, modifier: Modifier = Modifier) {
    var xpEvent by remember { mutableStateOf<Pair<Int, Long>?>(null) }   // (номер события, опыт)
    var counter by remember { mutableIntStateOf(0) }
    var levelUp by remember { mutableStateOf<Int?>(null) }
    val achQueue = remember { mutableStateListOf<UiEvent.AchievementUnlocked>() }

    // Только запоминаем события, показ делают компоненты ниже
    LaunchedEffect(events) {
        events.collect { e ->
            when (e) {
                is UiEvent.XpGained -> { counter++; xpEvent = counter to e.amount }
                is UiEvent.LevelUp -> levelUp = e.level
                is UiEvent.AchievementUnlocked -> achQueue.add(e)
            }
        }
    }

    // Автоматически убираем экран уровня через 2,6 секунды
    LaunchedEffect(levelUp) {
        if (levelUp != null) { delay(2600); levelUp = null }
    }

    // Баннер ачивки: показываем первую в очереди 2,6 секунды
    val currentAch = achQueue.firstOrNull()
    LaunchedEffect(currentAch) {
        if (currentAch != null) { delay(2600); achQueue.removeFirstOrNull() }
    }

    Box(modifier.fillMaxSize()) {
        // +XP: key(номер) перезапускает анимацию при каждом новом событии
        xpEvent?.let { (id, amount) ->
            key(id) { FloatingXp(amount, Modifier.align(Alignment.Center)) { xpEvent = null } }
        }

        // Баннер ачивки
        AnimatedContent(
            targetState = currentAch,
            modifier = Modifier.align(Alignment.TopCenter),
            transitionSpec = {
                (slideInVertically { -it } + fadeIn(tween(250))) togetherWith
                        (slideOutVertically { -it } + fadeOut(tween(200)))
            },
            label = "achievement"
        ) { a -> if (a != null) AchievementBanner(a) }

        // Экран повышения уровня
        AnimatedContent(
            targetState = levelUp,
            transitionSpec = {
                (fadeIn(tween(200)) + scaleIn(tween(300), initialScale = 0.6f)) togetherWith fadeOut(tween(300))
            },
            label = "levelup"
        ) { lvl -> if (lvl != null) LevelUpPanel(lvl) { levelUp = null } }
    }
}

/** «+N XP»: поднимается вверх и растворяется. */
@Composable
private fun FloatingXp(amount: Long, modifier: Modifier, onDone: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val density = LocalDensity.current.density
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(1200, easing = LinearOutSlowInEasing))
        onDone()
    }
    Text(
        "+$amount XP",
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.headlineMedium,
        modifier = modifier.graphicsLayer {
            translationY = -140f * density * progress.value                    // вверх
            alpha = 1f - progress.value * progress.value                       // плавно исчезает
            val s = 1f + 0.3f * (1f - progress.value)                          // чуть уменьшается
            scaleX = s; scaleY = s
        }
    )
}

/** Баннер ачивки сверху. */
@Composable
private fun AchievementBanner(a: UiEvent.AchievementUnlocked) {
    val lang = LocalLang.current
    Row(
        Modifier
            .padding(16.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, Sq)
            .border(1.dp, MaterialTheme.colorScheme.primary, Sq)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlyphIcon(a.glyph, sizeDp = 32.dp, tint = MaterialTheme.colorScheme.primary)
        Column {
            Text(
                lang.t("Achievement", "Ачивка"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(a.title)
        }
    }
}

/** Экран «LEVEL UP»: текст печатается по буквам, как в терминале. */
@Composable
private fun LevelUpPanel(level: Int, onDismiss: () -> Unit) {
    val lang = LocalLang.current
    val full = lang.t("Level $level", "Уровень $level")
    var shown by remember { mutableIntStateOf(0) }
    LaunchedEffect(full) {
        shown = 0
        while (shown < full.length) { delay(40); shown++ }
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.75f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surfaceVariant, Sq)
                .border(1.dp, MaterialTheme.colorScheme.primary, Sq)
                .padding(AppSpacing.gap28)
        ) {
            Text(
                lang.t("Level up", "Новый уровень"),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(full.take(shown) + if (shown < full.length) "_" else "", style = MaterialTheme.typography.bodyLarge)
            Text(lang.t("tap to continue", "нажми, чтобы продолжить"), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
