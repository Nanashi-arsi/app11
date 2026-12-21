package com.example.app11.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.app11.data.Branch
import com.example.app11.data.TaskType
import com.example.app11.ui.theme.AppColors
import com.example.app11.ui.theme.AppTheme

// ===================== Цвета оформления =====================
// Цвета — это внешний вид, поэтому лежат в UI, а не в GameRules.

/** Цвет рамки дейлика по типу. */
fun taskColor(type: TaskType): Color = when (type) {
    TaskType.EASY -> AppColors.Success      // мятный
    TaskType.MEDIUM -> AppColors.Warning    // янтарный
    TaskType.HARD -> ErrorRed               // светло-красный
}

val ChallengeColor = Color(0xFFB99AF5)    // лавандовый: акцент испытаний
val ChallengeBg = Color(0xFF1D1C27)       // фон карточки испытания
val ErrorRed = Color(0xFFFF8585)          // светло-красный для «системной ошибки»
val CtaOrange = Color(0xFFFF9F43)         // оранжевый для главных действий

/** Цвет ветви дерева. */
fun branchColor(b: Branch): Color = when (b) {
    Branch.SPORT -> Color(0xFFFF9F43)
    Branch.STUDY -> Color(0xFF54A0FF)
    Branch.HOBBY -> Color(0xFFFF6B9D)
    Branch.BOOKS -> Color(0xFF1DD1A1)
}

// ===================== Сама тема =====================

/**
 * Совместимая обёртка над [AppTheme]. themeId приходит из базы (UserProgress.activeTheme);
 * палитра, типографика и формы собираются из токенов пакета ui.theme.
 */
@Composable
fun App11Theme(themeId: String, content: @Composable () -> Unit) =
    AppTheme(themeId = themeId, content = content)
