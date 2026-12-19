package com.example.app11.shared.domain.repository

import com.example.app11.shared.domain.model.Achievement
import kotlinx.coroutines.flow.Flow

/** Факты получения ачивок (таблица achievement). Каталог условий — в AchievementCatalog. */
interface AchievementRepository {

    fun observeAchievements(): Flow<List<Achievement>>

    fun getAchievementIds(): List<String>

    fun countAchievements(): Int

    /** Записать ачивку. Повторная вставка того же id игнорируется (INSERT OR IGNORE). */
    fun insertAchievement(a: Achievement)
}
