package com.example.app11.shared.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.example.app11.shared.db.App11Database
import com.example.app11.shared.db.User_progress as UserProgressRow
import com.example.app11.shared.domain.model.Appearance
import com.example.app11.shared.domain.model.Mbti
import com.example.app11.shared.domain.model.UserProgress
import com.example.app11.shared.domain.repository.ProfileRepository
import com.example.app11.shared.domain.rules.GameRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Профиль игрока поверх SQLDelight (таблица user_progress, всегда одна строка id = 1). */
class SqlDelightProfileRepository(private val db: App11Database) : ProfileRepository {

    private val queries = db.user_progressQueries

    override fun observeProgress(): Flow<UserProgress?> =
        queries.selectById().asFlow()
            .mapToOneOrNull(Dispatchers.Default)
            .map { it?.toDomain() }

    override fun getProgress(): UserProgress? =
        queries.selectById().executeAsOneOrNull()?.toDomain()

    override fun saveProgress(p: UserProgress) = db.transaction {
        queries.upsert(
            id = p.id.toLong(),
            level = p.level.toLong(),
            currentXp = p.currentXp,
            totalXp = p.totalXp,
            rebirths = p.rebirths.toLong(),
            maxLevelEver = p.maxLevelEver.toLong(),
            totalDailiesDone = p.totalDailiesDone.toLong(),
            challengesDone = p.challengesDone.toLong(),
            lastResetDate = p.lastResetDate,
            lastCompletionDate = p.lastCompletionDate,
            lastPerfectDate = p.lastPerfectDate,
            perfectDays = p.perfectDays.toLong(),
            streakDays = p.streakDays.toLong(),
            bestStreak = p.bestStreak.toLong(),
            activeTheme = p.activeTheme,
            mbtiType = p.mbtiType,
            buffExpiryTime = p.buffExpiryTime,
            errorPending = p.errorPending,
            avatarChosen = p.avatarChosen,
            gender = p.gender,
            skinColor = p.skinColor,
            hairColor = p.hairColor,
            hairStyle = p.hairStyle.toLong(),
            eyeStyle = p.eyeStyle.toLong(),
            mouthStyle = p.mouthStyle.toLong(),
            accessory = p.accessory.toLong(),
            outfitColor = p.outfitColor,
            avatarFrameShape = p.avatarFrameShape,
            avatarFrameStyle = p.avatarFrameStyle,
            avatarGlowColor = p.avatarGlowColor,
            avatarTitleId = p.avatarTitleId,
            avatarStarColor = p.avatarStarColor,
            outfitType = GameRules.normalizeOutfitType(p.outfitType),
            nickname = GameRules.normalizeNickname(p.nickname)
        )
    }

    override fun setAppearance(a: Appearance) {
        val p = getProgress() ?: return
        // Титул ставим только если он открыт (правило в GameRules), иначе остаётся прежний
        val titleId = a.avatarTitleId
            .takeIf { GameRules.avatarTitleUnlocked(it, p.level, p.rebirths) }
            ?.let { GameRules.normalizeAvatarTitle(it) }
            ?: GameRules.normalizeAvatarTitle(p.avatarTitleId)
        saveProgress(
            p.copy(
                gender = a.gender, skinColor = a.skinColor,
                hairColor = GameRules.normalizeAvatarColor(a.hairColor, GameRules.HAIR_COLOR_DEFAULT),
                hairStyle = a.hairStyle, eyeStyle = a.eyeStyle, mouthStyle = a.mouthStyle,
                accessory = a.accessory,
                outfitColor = GameRules.normalizeAvatarColor(a.outfitColor, GameRules.OUTFIT_COLOR_DEFAULT),
                outfitType = GameRules.normalizeOutfitType(a.outfitType),
                avatarFrameShape = GameRules.normalizeFrameShape(a.avatarFrameShape),
                avatarFrameStyle = GameRules.normalizeFrameStyle(a.avatarFrameStyle),
                avatarGlowColor = GameRules.normalizeGlowColor(a.avatarGlowColor),
                avatarTitleId = titleId,
                avatarStarColor = GameRules.normalizeStarColor(a.avatarStarColor),
                nickname = GameRules.normalizeNickname(a.nickname),
                avatarChosen = true
            )
        )
    }

    override fun setAvatarStarColor(id: String) {
        val p = getProgress() ?: return
        saveProgress(p.copy(avatarStarColor = GameRules.normalizeStarColor(id)))
    }

    override fun setTheme(themeId: String): Boolean {
        val p = getProgress() ?: return false
        if (!GameRules.isThemeUnlocked(themeId, p.perfectDays, p.challengesDone)) return false
        saveProgress(p.copy(activeTheme = themeId))
        return true
    }

    override fun setMbti(type: String) {
        val p = getProgress() ?: return
        if (type in Mbti.ALL) saveProgress(p.copy(mbtiType = type))
    }

    override fun dismissError() {
        val p = getProgress() ?: return
        if (p.errorPending) saveProgress(p.copy(errorPending = false))
    }

    override fun clearExpiredBuff(now: Long) {
        db.transaction {
            val p = getProgress() ?: return@transaction
            if (p.buffExpiryTime != 0L && !GameRules.isBuffActive(p.buffExpiryTime, now)) {
                saveProgress(p.copy(buffExpiryTime = 0L))
            }
        }
    }
}

private fun UserProgressRow.toDomain(): UserProgress = UserProgress(
    id = id.toInt(),
    level = level.toInt(),
    currentXp = currentXp,
    totalXp = totalXp,
    rebirths = rebirths.toInt(),
    maxLevelEver = maxLevelEver.toInt(),
    totalDailiesDone = totalDailiesDone.toInt(),
    challengesDone = challengesDone.toInt(),
    lastResetDate = lastResetDate,
    lastCompletionDate = lastCompletionDate,
    lastPerfectDate = lastPerfectDate,
    perfectDays = perfectDays.toInt(),
    streakDays = streakDays.toInt(),
    bestStreak = bestStreak.toInt(),
    activeTheme = activeTheme,
    mbtiType = mbtiType,
    buffExpiryTime = buffExpiryTime,
    errorPending = errorPending,
    avatarChosen = avatarChosen,
    gender = gender,
    skinColor = skinColor,
    hairColor = GameRules.normalizeAvatarColor(hairColor, GameRules.HAIR_COLOR_DEFAULT),
    hairStyle = hairStyle.toInt(),
    eyeStyle = eyeStyle.toInt(),
    mouthStyle = mouthStyle.toInt(),
    accessory = accessory.toInt(),
    outfitColor = GameRules.normalizeAvatarColor(outfitColor, GameRules.OUTFIT_COLOR_DEFAULT),
    avatarFrameShape = GameRules.normalizeFrameShape(avatarFrameShape),
    avatarFrameStyle = GameRules.normalizeFrameStyle(avatarFrameStyle),
    avatarGlowColor = GameRules.normalizeGlowColor(avatarGlowColor),
    avatarTitleId = GameRules.normalizeAvatarTitle(avatarTitleId),
    avatarStarColor = GameRules.normalizeStarColor(avatarStarColor),
    outfitType = GameRules.normalizeOutfitType(outfitType),
    nickname = GameRules.normalizeNickname(nickname)
)
