package com.example.app11.shared.domain.repository

import com.example.app11.shared.domain.model.Appearance
import com.example.app11.shared.domain.model.UserProgress
import kotlinx.coroutines.flow.Flow

/** Профиль игрока (таблица user_progress, всегда одна строка id = 1). */
interface ProfileRepository {

    fun observeProgress(): Flow<UserProgress?>

    /** Строка игрока или null, если профиль ещё не создан. */
    fun getProgress(): UserProgress?

    /** Вставить или обновить строку игрока. */
    fun saveProgress(p: UserProgress)

    /** Сохранить внешность персонажа и отметить, что игрок её выбрал. */
    fun setAppearance(a: Appearance)

    /** Сменить тему, только если она разблокирована (правило в GameRules). true — если смена удалась. */
    fun setTheme(themeId: String): Boolean

    /** Сменить тип MBTI (только из списка Mbti.ALL). */
    fun setMbti(type: String)

    /** Сменить цвет звезды аватара (id из GameRules.STAR_COLORS, неизвестные → дефолт). */
    fun setAvatarStarColor(id: String)

    /** Игрок закрыл красный диалог «системная ошибка». */
    fun dismissError()

    /** Сжечь истёкший временный бафф: если buffExpiryTime уже прошёл, обнулить его. */
    fun clearExpiredBuff(now: Long)
}
