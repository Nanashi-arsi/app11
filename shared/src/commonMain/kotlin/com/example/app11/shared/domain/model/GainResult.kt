package com.example.app11.shared.domain.model

/** Результат действия. По нему ViewModel покажет сообщения и анимации. */
data class GainResult(
    val xp: Long = 0,                                    // сколько опыта получено (всего)
    val levelsGained: Int = 0,                           // на сколько уровней выросли
    val newLevel: Int = 1,
    val newAchievements: List<AchievementDef> = emptyList(),
    val newThemes: List<String> = emptyList(),           // темы, разблокированные только что
    val perfectDay: Boolean = false,                     // был ли получен «идеальный день»
    val perfectBonusXp: Long = 0,                        // сколько из xp — бонус за идеальный день
    val streak: Int = 0,                                 // новая серия, если она выросла
    val note: String? = null                             // текстовое сообщение
)
