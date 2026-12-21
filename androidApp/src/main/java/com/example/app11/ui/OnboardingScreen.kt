package com.example.app11.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.app11.i18n.LocalLang
import com.example.app11.ui.theme.AppSpacing
import com.example.app11.ui.theme.LocalAppColors
import kotlinx.coroutines.launch

/** Хранение флага первого запуска и выбора языка без миграции базы данных. */
object OnboardingPrefs {
    private const val PREFS = "app11_onboarding"
    private const val KEY_COMPLETED = "onboarding_completed"
    private const val KEY_LANGUAGE_CHOSEN = "language_chosen"

    fun isCompleted(ctx: Context): Boolean =
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_COMPLETED, false)

    fun markCompleted(ctx: Context) {
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_COMPLETED, true)
            .apply()
    }

    fun isLanguageChosen(ctx: Context): Boolean =
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_LANGUAGE_CHOSEN, false)

    fun markLanguageChosen(ctx: Context) {
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LANGUAGE_CHOSEN, true)
            .apply()
    }
}

/**
 * Экран выбора языка перед онбордингом на первом запуске.
 * Две спокойные карточки (English / Русский) с использованием токенов темы.
 */
@Composable
fun LanguagePickScreen(onPick: (com.example.app11.i18n.Lang) -> Unit) {
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .padding(horizontal = AppSpacing.xl, vertical = AppSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .background(primary.copy(alpha = 0.10f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            BrandStar(sizeDp = 48.dp, color = primary)
        }
        Spacer(Modifier.height(AppSpacing.xl))
        Text(
            text = "Choose language",
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(AppSpacing.xs))
        Text(
            text = "Выберите язык",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(AppSpacing.xl))
        AppButton(
            onClick = { onPick(com.example.app11.i18n.Lang.EN) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "English",
                style = MaterialTheme.typography.labelLarge
            )
        }
        Spacer(Modifier.height(AppSpacing.md))
        AppButton(
            onClick = { onPick(com.example.app11.i18n.Lang.RU) },
            color = colors.surfaceVariant,
            contentColor = colors.onSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Русский",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

/**
 * Короткий онбординг на 4 экрана при первом запуске: спокойный стиль,
 * Manrope, семантические цвета темы, без длинных текстов и эмодзи.
 */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val lang = LocalLang.current
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == 3

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .padding(horizontal = AppSpacing.xl, vertical = AppSpacing.lg)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            if (!isLast) {
                TextButton(onClick = onFinish) {
                    Text(
                        text = lang.t("Skip", "Пропустить"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                }
            } else {
                Spacer(Modifier.height(40.dp))
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            val title = when (page) {
                0 -> lang.t("Welcome to 11", "Добро пожаловать в 11")
                1 -> lang.t("Quiet progression", "Спокойный прогресс")
                2 -> lang.t("Make it yours", "Настрой под себя")
                else -> lang.t("Offline and private", "Офлайн и приватно")
            }
            val body = when (page) {
                0 -> lang.t(
                    "A calm daily tracker built around focus and consistency.",
                    "Спокойный трекер привычек вокруг фокуса и регулярности."
                )
                1 -> lang.t(
                    "Earn XP for tasks, keep your streak alive, and grow through rebirths.",
                    "Получайте опыт за задачи, держите серию и растите через перерождения."
                )
                2 -> lang.t(
                    "Customize your avatar, choose a personality symbol, and pick from seven themes.",
                    "Настройте аватар, выберите символ типа личности и одну из семи тем."
                )
                else -> lang.t(
                    "Everything stays encrypted on your device with no accounts or cloud.",
                    "Все данные хранятся зашифрованно на устройстве, без аккаунтов и облака."
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = AppSpacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .background(primary.copy(alpha = 0.10f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (page == 0) {
                        BrandStar(sizeDp = 52.dp, color = primary)
                    } else {
                        OnboardingGlyph(page = page, color = primary)
                    }
                }
                Spacer(Modifier.height(AppSpacing.xl))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(AppSpacing.md))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Индикатор страниц
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = AppSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(4) { index ->
                val active = index == pagerState.currentPage
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .size(width = if (active) 20.dp else 6.dp, height = 6.dp)
                        .background(
                            color = if (active) primary else colors.outlineSubtle,
                            shape = CircleShape
                        )
                )
            }
        }

        AppButton(
            onClick = {
                if (isLast) {
                    onFinish()
                } else {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (isLast) lang.t("Start", "Начать") else lang.t("Next", "Далее"),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun OnboardingGlyph(page: Int, color: Color) {
    Canvas(Modifier.size(44.dp)) {
        val r = size.minDimension * 0.42f
        val c = Offset(size.width / 2f, size.height / 2f)
        val stroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun pt(nx: Float, ny: Float) = Offset(c.x + nx * r, c.y + ny * r)

        when (page) {
            1 -> {
                // Восходящая линия прогресса
                val path = Path().apply {
                    moveTo(pt(-0.82f, 0.56f).x, pt(-0.82f, 0.56f).y)
                    lineTo(pt(-0.20f, 0.08f).x, pt(-0.20f, 0.08f).y)
                    lineTo(pt(0.20f, 0.30f).x, pt(0.20f, 0.30f).y)
                    lineTo(pt(0.80f, -0.56f).x, pt(0.80f, -0.56f).y)
                }
                drawPath(path, color, style = stroke)
                drawLine(color, pt(0.38f, -0.56f), pt(0.80f, -0.56f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, pt(0.80f, -0.56f), pt(0.80f, -0.14f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
            2 -> {
                // Три пересекающихся круга тем
                drawCircle(color, radius = r * 0.46f, center = pt(-0.34f, 0.24f), style = stroke)
                drawCircle(color, radius = r * 0.46f, center = pt(0.34f, 0.24f), style = stroke)
                drawCircle(color, radius = r * 0.46f, center = pt(0f, -0.34f), style = stroke)
            }
            else -> {
                // Щит локального хранения
                val shield = Path().apply {
                    moveTo(pt(0f, -0.88f).x, pt(0f, -0.88f).y)
                    lineTo(pt(0.74f, -0.56f).x, pt(0.74f, -0.56f).y)
                    lineTo(pt(0.64f, 0.24f).x, pt(0.64f, 0.24f).y)
                    quadraticTo(pt(0.32f, 0.72f).x, pt(0.32f, 0.72f).y, pt(0f, 0.90f).x, pt(0f, 0.90f).y)
                    quadraticTo(pt(-0.32f, 0.72f).x, pt(-0.32f, 0.72f).y, pt(-0.64f, 0.24f).x, pt(-0.64f, 0.24f).y)
                    lineTo(pt(-0.74f, -0.56f).x, pt(-0.74f, -0.56f).y)
                    close()
                }
                drawPath(shield, color, style = stroke)
                val check = Path().apply {
                    moveTo(pt(-0.30f, 0.02f).x, pt(-0.30f, 0.02f).y)
                    lineTo(pt(-0.06f, 0.26f).x, pt(-0.06f, 0.26f).y)
                    lineTo(pt(0.34f, -0.22f).x, pt(0.34f, -0.22f).y)
                }
                drawPath(check, color, style = stroke)
            }
        }
    }
}
