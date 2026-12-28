package com.example.app11.shared.domain.rules

import com.example.app11.shared.domain.model.Appearance
import com.example.app11.shared.domain.model.TaskType
import com.example.app11.shared.domain.model.UserProgress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Проверяем игровую математику. Платформа не нужна: GameRules не знает ни про Android, ни про iOS. */
class GameRulesTest {

    @Test fun requiredXp_level1_is100() = assertEquals(100L, GameRules.requiredXp(1))
    @Test fun requiredXp_level10_is3162() = assertEquals(3162L, GameRules.requiredXp(10))

    @Test fun passiveMultiplier_2rebirths_3achievements() =
        assertEquals(1.23, GameRules.passiveMultiplier(2, 3), 1e-9)

    @Test fun tempMultiplier_active() = assertEquals(1.2, GameRules.tempMultiplier(2000L, 1000L), 1e-9)
    @Test fun tempMultiplier_expired() = assertEquals(1.0, GameRules.tempMultiplier(1000L, 2000L), 1e-9)

    @Test fun finalXp_withBuff_is74() =
        assertEquals(74L, GameRules.finalXp(50, 2, 3, buffExpiryTime = 2000L, now = 1000L))

    @Test fun finalXp_noBonuses_isBase() =
        assertEquals(50L, GameRules.finalXp(50, 0, 0, buffExpiryTime = 0L, now = 1000L))

    @Test fun finalXp_withStreak_is77() =
        assertEquals(77L, GameRules.finalXp(50, 2, 3, 2000L, 1000L, 5))

    @Test fun rebirthLevel_growsAndCaps() {
        assertEquals(10, GameRules.rebirthLevel(0))
        assertEquals(15, GameRules.rebirthLevel(1))
        assertEquals(50, GameRules.rebirthLevel(20))
    }

    @Test fun addXp_exactBorder_levelsUp() {
        val r = GameRules.addXp(1, 0, 100)
        assertEquals(2, r.level); assertEquals(0L, r.currentXp); assertEquals(1, r.levelsGained)
    }

    @Test fun addXp_severalLevelsAtOnce() {
        val r = GameRules.addXp(1, 0, 388)          // 100 + 283 + 5
        assertEquals(3, r.level); assertEquals(5L, r.currentXp); assertEquals(2, r.levelsGained)
    }

    @Test fun dailyXp_medium_5_30min_level1_is25() =
        assertEquals(25, GameRules.dailyXp(TaskType.MEDIUM, 5, 30, 1))

    @Test fun dailyXp_easy_neverBelowMin() =
        assertEquals(5, GameRules.dailyXp(TaskType.EASY, 1, 5, 1))

    @Test fun challengeReward_30days_is600() = assertEquals(600, GameRules.challengeReward(30))

    @Test fun themes_unlockByPerfectDays() {
        assertTrue(GameRules.isThemeUnlocked(GameRules.THEME_DEFAULT, 0))
        assertFalse(GameRules.isThemeUnlocked(GameRules.THEME_MATRIX, 0))
        assertTrue(GameRules.isThemeUnlocked(GameRules.THEME_MATRIX, 1))
        assertFalse(GameRules.isThemeUnlocked(GameRules.THEME_AMBER, 2))
        assertTrue(GameRules.isThemeUnlocked(GameRules.THEME_AMBER, 3))
    }

    @Test fun newThemes_availableImmediately() {
        listOf(
            GameRules.THEME_OCEAN, GameRules.THEME_SUNSET,
            GameRules.THEME_MONO, GameRules.THEME_FOREST
        ).forEach { id ->
            assertEquals(0, GameRules.themeUnlockDays(id))
            assertTrue(GameRules.isThemeUnlocked(id, 0))
        }
    }

    // ===== Аватар: рамка, свечение, титул, звезда =====
    @Test fun avatarDefaults_onNewProgressAndAppearance() {
        val p = UserProgress()
        assertEquals("circle", p.avatarFrameShape)
        assertEquals("thin", p.avatarFrameStyle)
        assertEquals("primary", p.avatarGlowColor)
        assertEquals("novice", p.avatarTitleId)
        assertEquals("white", p.avatarStarColor)
        assertEquals("tshirt", p.outfitType)
        assertEquals("Novice", p.nickname)
        val a = Appearance()
        assertEquals("circle", a.avatarFrameShape)
        assertEquals("thin", a.avatarFrameStyle)
        assertEquals("primary", a.avatarGlowColor)
        assertEquals("novice", a.avatarTitleId)
        assertEquals("white", a.avatarStarColor)
        assertEquals("tshirt", a.outfitType)
        assertEquals("Novice", a.nickname)
    }

    @Test fun normalizeNickname_trimsCollapsesCapsAndDefaults() {
        assertEquals("Novice", GameRules.normalizeNickname(""))
        assertEquals("Novice", GameRules.normalizeNickname("   "))
        assertEquals("Alex Kim", GameRules.normalizeNickname("  Alex   Kim  "))
        assertEquals(24, GameRules.normalizeNickname("a".repeat(40)).length)
    }

    @Test fun outfitTypeAndColors_validAndFallback() {
        assertEquals("hoodie", GameRules.normalizeOutfitType("hoodie"))
        assertEquals("tshirt", GameRules.normalizeOutfitType("cape"))
        assertEquals(0xFF123456L, GameRules.parseHexColor("#123456"))
        assertEquals(0xFFABCDEFL, GameRules.parseHexColor("abcdef"))
        assertEquals(0xFF112233L, GameRules.parseHexColor("#80112233"))
        assertEquals(null, GameRules.parseHexColor("not-a-color"))
        assertEquals("#123456", GameRules.formatHexColor(0xFF123456L))
        assertEquals(GameRules.OUTFIT_COLOR_DEFAULT, GameRules.normalizeAvatarColor(0L, GameRules.OUTFIT_COLOR_DEFAULT))
        assertEquals(0xFF334455L, GameRules.normalizeAvatarColor(0x00334455L, GameRules.OUTFIT_COLOR_DEFAULT))
    }

    @Test fun comboAndPrestige_disabledByDefaultAndNoEffect() {
        assertEquals(false, GameRules.FEATURE_COMBO_DEFAULT)
        assertEquals(false, GameRules.FEATURE_PRESTIGE_DEFAULT)
        assertEquals(0, GameRules.comboTier(10, enabled = false))
        assertEquals(1.0, GameRules.comboBonusMultiplier(10, enabled = false))
        assertEquals(0, GameRules.comboBonusPercent(10, enabled = false))
        assertEquals(emptyList(), GameRules.prestigeUnlockedNodes(5, enabled = false))
        assertEquals(0, GameRules.prestigeBonusPercent(5, enabled = false))
        assertEquals(1.0, GameRules.prestigePassiveMultiplier(5, enabled = false))
        assertEquals(50L, GameRules.applyOptionalBonuses(50L, 10, 5, comboEnabled = false, prestigeEnabled = false))
    }

    @Test fun combo_enabledCalculatesTiersAndBonus() {
        assertEquals(0, GameRules.comboTier(0, enabled = true))
        assertEquals(0, GameRules.comboTier(2, enabled = true))
        assertEquals(1, GameRules.comboTier(3, enabled = true))
        assertEquals(5, GameRules.comboBonusPercent(3, enabled = true))
        assertEquals(2, GameRules.comboTier(5, enabled = true))
        assertEquals(10, GameRules.comboBonusPercent(5, enabled = true))
        assertEquals(3, GameRules.comboTier(8, enabled = true))
        assertEquals(15, GameRules.comboBonusPercent(8, enabled = true))
        assertEquals(110L, GameRules.applyOptionalBonuses(100L, 5, 0, comboEnabled = true, prestigeEnabled = false))
    }

    @Test fun prestige_enabledUnlocksNodesByRebirths() {
        assertEquals(0, GameRules.prestigeUnlockedNodes(0, enabled = true).size)
        assertEquals(1, GameRules.prestigeUnlockedNodes(1, enabled = true).size)
        assertEquals(3, GameRules.prestigeBonusPercent(1, enabled = true))
        assertEquals(2, GameRules.prestigeUnlockedNodes(2, enabled = true).size)
        assertEquals(8, GameRules.prestigeBonusPercent(2, enabled = true))
        assertEquals(3, GameRules.prestigeUnlockedNodes(3, enabled = true).size)
        assertEquals(15, GameRules.prestigeBonusPercent(3, enabled = true))
        assertEquals(115L, GameRules.applyOptionalBonuses(100L, 0, 3, comboEnabled = false, prestigeEnabled = true))
    }

    @Test fun superTheme_unlocksAfterCompletingChallenge() {
        assertEquals(false, GameRules.isThemeUnlocked(GameRules.THEME_SUPER, perfectDays = 10, challengesDone = 0))
        assertEquals(true, GameRules.isThemeUnlocked(GameRules.THEME_SUPER, perfectDays = 0, challengesDone = 1))
        assertEquals(true, GameRules.isThemeUnlocked(GameRules.THEME_DEFAULT, perfectDays = 0, challengesDone = 0))
    }

    @Test fun avatarIds_validPassThroughAndUnknownFallBackToDefaults() {
        assertEquals("hexagon", GameRules.normalizeFrameShape("hexagon"))
        assertEquals("circle", GameRules.normalizeFrameShape("star"))
        assertEquals("double", GameRules.normalizeFrameStyle("double"))
        assertEquals("thin", GameRules.normalizeFrameStyle("thick"))
        assertEquals("purple", GameRules.normalizeGlowColor("purple"))
        assertEquals("primary", GameRules.normalizeGlowColor("neon"))
        assertEquals("legend", GameRules.normalizeAvatarTitle("legend"))
        assertEquals("novice", GameRules.normalizeAvatarTitle("vip"))
        assertEquals("gold", GameRules.normalizeStarColor("gold"))
        assertEquals("white", GameRules.normalizeStarColor("neon"))
    }

    @Test fun starColorHex_paletteCoversListAndUnknownFallsBackToDefault() {
        assertEquals(7, GameRules.STAR_COLORS.size)
        GameRules.STAR_COLORS.forEach { id ->
            assertEquals(GameRules.STAR_COLOR_HEX[id], GameRules.starColorHex(id))
        }
        assertEquals(0xFFF2F1E9L, GameRules.starColorHex("white"))
        assertEquals(0xFFF2F1E9L, GameRules.starColorHex("neon"))
        assertEquals(0xFFF2F1E9L, GameRules.starColorHex(GameRules.STAR_COLOR_DEFAULT))
        assertEquals(0xFFF1CA78L, GameRules.starColorHex("gold"))
        assertTrue(GameRules.starColorHex("gold") != GameRules.starColorHex("white"))
    }

    @Test fun avatarTitleUnlocked_byLevelOrRebirths() {
        assertTrue(GameRules.avatarTitleUnlocked("novice", 1, 0))
        assertFalse(GameRules.avatarTitleUnlocked("seeker", 4, 0))
        assertTrue(GameRules.avatarTitleUnlocked("seeker", 5, 0))
        assertFalse(GameRules.avatarTitleUnlocked("master", 9, 0))
        assertTrue(GameRules.avatarTitleUnlocked("master", 10, 0))
        assertTrue(GameRules.avatarTitleUnlocked("master", 1, 1))
        assertFalse(GameRules.avatarTitleUnlocked("legend", 19, 2))
        assertTrue(GameRules.avatarTitleUnlocked("legend", 20, 0))
        assertTrue(GameRules.avatarTitleUnlocked("legend", 1, 3))
        assertFalse(GameRules.avatarTitleUnlocked("unknown", 99, 99))
    }

    @Test fun branchWidth_growsAndCaps() {
        assertEquals(3f, GameRules.branchWidth(0), 1e-6f)
        assertEquals(9f, GameRules.branchWidth(10), 1e-6f)
        assertEquals(16f, GameRules.branchWidth(100), 1e-6f)
    }

    // ----- серия дней -----
    @Test fun streak_nextStreak_rules() {
        assertEquals(1, GameRules.nextStreak(0, null))   // первое выполнение
        assertEquals(3, GameRules.nextStreak(2, 1L))     // вчера выполняли: растёт
        assertEquals(2, GameRules.nextStreak(2, 0L))     // сегодня уже выполняли
        assertEquals(1, GameRules.nextStreak(5, 2L))     // пропуск: заново
    }
    @Test fun streak_activeStreak() {
        assertEquals(4, GameRules.activeStreak(4, 1L))
        assertEquals(0, GameRules.activeStreak(4, 2L))
    }
    @Test fun streakMultiplier_growsAndCaps() {
        assertEquals(1.05, GameRules.streakMultiplier(5), 1e-9)
        assertEquals(1.20, GameRules.streakMultiplier(100), 1e-9)
    }
    @Test fun daysSince_oneDay() =
        assertEquals(1L, GameRules.daysSince("2026-12-09", "2026-12-10"))

    @Test fun daysSince_nullWhenNoCompletions() =
        assertEquals(null, GameRules.daysSince(null, "2026-12-10"))

    // ----- идеальный день и календарь -----
    @Test fun perfectDay_needsMinimumTasks() {
        assertFalse(GameRules.isPerfectDay(1, true))     // одна задача — мало
        assertFalse(GameRules.isPerfectDay(3, false))    // не все выполнены
        assertTrue(GameRules.isPerfectDay(3, true))
    }
    @Test fun dayStatus_rules() {
        assertEquals(GameRules.DayStatus.FULL, GameRules.dayStatus(3, 3, false))
        assertEquals(GameRules.DayStatus.PARTIAL, GameRules.dayStatus(3, 1, false))
        assertEquals(GameRules.DayStatus.MISSED, GameRules.dayStatus(3, 0, false))
        assertEquals(GameRules.DayStatus.PENDING, GameRules.dayStatus(3, 0, true))
        assertEquals(GameRules.DayStatus.NONE, GameRules.dayStatus(0, 0, false))
    }
}
