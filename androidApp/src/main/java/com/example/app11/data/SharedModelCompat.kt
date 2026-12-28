package com.example.app11.data

/**
 * Совместимость UI и ViewModel со старыми импортами `com.example.app11.data.*`:
 * сами модели теперь живут в :shared (commonMain), здесь только typealias'ы.
 * Новый код может импортировать shared-модели напрямую.
 */
typealias TaskType = com.example.app11.shared.domain.model.TaskType
typealias Branch = com.example.app11.shared.domain.model.Branch
typealias Appearance = com.example.app11.shared.domain.model.Appearance
typealias UserProgress = com.example.app11.shared.domain.model.UserProgress
typealias DailyTask = com.example.app11.shared.domain.model.DailyTask
typealias Challenge = com.example.app11.shared.domain.model.Challenge
typealias Quest = com.example.app11.shared.domain.model.Quest
typealias Achievement = com.example.app11.shared.domain.model.Achievement
typealias TreeBranch = com.example.app11.shared.domain.model.TreeBranch
typealias DayLog = com.example.app11.shared.domain.model.DayLog
typealias UnfinishedTask = com.example.app11.shared.domain.model.UnfinishedTask
typealias Album = com.example.app11.shared.domain.model.Album
typealias AlbumCard = com.example.app11.shared.domain.model.AlbumCard
typealias CardLink = com.example.app11.shared.domain.model.CardLink
typealias Glyph = com.example.app11.shared.domain.model.Glyph
typealias AchievementDef = com.example.app11.shared.domain.model.AchievementDef
typealias AchievementCatalog = com.example.app11.shared.domain.model.AchievementCatalog
typealias Mbti = com.example.app11.shared.domain.model.Mbti

/** Превращает сохранённого игрока в объект внешности (дубль shared-расширения для импорта из data.*). */
fun UserProgress.toAppearance(): Appearance = Appearance(
    gender = gender,
    skinColor = skinColor,
    hairColor = hairColor,
    hairStyle = hairStyle,
    eyeStyle = eyeStyle,
    mouthStyle = mouthStyle,
    accessory = accessory,
    outfitColor = outfitColor,
    outfitType = outfitType,
    avatarFrameShape = avatarFrameShape,
    avatarFrameStyle = avatarFrameStyle,
    avatarGlowColor = avatarGlowColor,
    avatarTitleId = avatarTitleId,
    avatarStarColor = avatarStarColor,
    nickname = nickname
)
