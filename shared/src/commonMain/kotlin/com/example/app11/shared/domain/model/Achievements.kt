package com.example.app11.shared.domain.model

/**
 * Описание ачивки. В БД хранится только факт получения (таблица achievement),
 * а название, описание и условие лежат здесь, в коде.
 * check отвечает на вопрос «заслужил ли игрок её прямо сейчас?».
 */
data class AchievementDef(
    val id: String,
    val title: String,                         // русское название
    val description: String,                   // русское описание
    val titleEn: String,                       // английское название
    val descriptionEn: String,                 // английское описание
    val glyph: Glyph,                          // минималистичная иконка (рисуется в UI)
    val check: (UserProgress) -> Boolean
)

object AchievementCatalog {
    val all: List<AchievementDef> = listOf(
        AchievementDef("FIRST_DAILY", "Первый коммит", "Выполни первый дейлик", "First commit", "Complete your first daily", Glyph.CHECK) { it.totalDailiesDone >= 1 },
        AchievementDef("DAILY_50", "50 задач закрыто", "Выполни 50 дейликов", "50 tasks closed", "Complete 50 dailies", Glyph.TARGET) { it.totalDailiesDone >= 50 },
        AchievementDef("LVL_5", "LEVEL_5", "Достигни 5 уровня", "LEVEL_5", "Reach level 5", Glyph.STAR) { it.maxLevelEver >= 5 },
        AchievementDef("LVL_10", "LEVEL_10", "Достигни 10 уровня", "LEVEL_10", "Reach level 10", Glyph.SPARKLE) { it.maxLevelEver >= 10 },
        AchievementDef("LVL_20", "LEVEL_20", "Достигни 20 уровня", "LEVEL_20", "Reach level 20", Glyph.DIAMOND) { it.maxLevelEver >= 20 },
        AchievementDef("LVL_50", "LEVEL_50", "Достигни 50 уровня", "LEVEL_50", "Reach level 50", Glyph.CROWN) { it.maxLevelEver >= 50 },
        AchievementDef("REBIRTH_1", "Первая перезагрузка", "Соверши первое перерождение", "First reboot", "Complete your first rebirth", Glyph.REPEAT) { it.rebirths >= 1 },
        AchievementDef("REBIRTH_2", "Вторая перезагрузка", "Соверши второе перерождение", "Second reboot", "Complete your second rebirth", Glyph.BOLT) { it.rebirths >= 2 },
        AchievementDef("REBIRTH_5", "Пять перезагрузок", "Соверши пять перерождений", "Five reboots", "Complete five rebirths", Glyph.TREE) { it.rebirths >= 5 },
        AchievementDef("CHALLENGE_1", "Невозможное возможно", "Пройди невозможный дейлик", "Impossible is possible", "Complete an impossible daily", Glyph.MOUNTAIN) { it.challengesDone >= 1 },
        AchievementDef("PERFECT_1", "Идеальный день", "Выполни ВСЕ дейлики за один день", "Perfect day", "Complete ALL dailies in one day", Glyph.SUN) { it.perfectDays >= 1 },
        AchievementDef("PERFECT_3", "Три идеальных дня", "Заверши три идеальных дня", "Three perfect days", "Finish three perfect days", Glyph.SPARKLE) { it.perfectDays >= 3 },
        AchievementDef("XP_10000", "Накопитель", "Заработай 10 000 XP за всё время", "Accumulator", "Earn 10,000 XP in total", Glyph.CHIP) { it.totalXp >= 10_000 },
        AchievementDef("STREAK_3", "Разогрев", "3 дня подряд", "Warm-up", "3 days in a row", Glyph.FLAME) { it.bestStreak >= 3 },
        AchievementDef("STREAK_7", "Неделя без багов", "7 дней подряд", "Bug-free week", "7 days in a row", Glyph.CALENDAR) { it.bestStreak >= 7 },
        AchievementDef("STREAK_30", "Месяц стабильности", "30 дней подряд", "Month of stability", "30 days in a row", Glyph.TROPHY) { it.bestStreak >= 30 }
    )
}

/** 16 типов личности MBTI для центра дерева. */
object Mbti {
    val ALL: List<String> = listOf(
        "INTJ", "INTP", "ENTJ", "ENTP",
        "INFJ", "INFP", "ENFJ", "ENFP",
        "ISTJ", "ISFJ", "ESTJ", "ESFJ",
        "ISTP", "ISFP", "ESTP", "ESFP"
    )
}
