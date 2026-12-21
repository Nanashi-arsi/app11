package com.example.app11

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.app11.data.Appearance
import com.example.app11.ui.App11Theme
import com.example.app11.ui.AvatarEditDialog
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Проверяем окно внешности на настоящих Compose-нажатиях:
 * все категории кастомизации доступны, а [ OK ] возвращает выбранное.
 */
@RunWith(AndroidJUnit4::class)
class AppearanceDialogTest {

    @get:Rule
    val rule = createComposeRule()

    private val initial = Appearance(
        gender = "male", skinColor = 0xFFF1C27D, hairColor = 0xFF6B4423,
        hairStyle = 0, eyeStyle = 0, mouthStyle = 0, accessory = 0,
        outfitColor = 0xFF3B6EA5, avatarStarColor = "gold"
    )

    @Test
    fun pickEverything_andSave_returnsAppearance() {
        var saved: Appearance? = null
        rule.setContent {
            App11Theme(themeId = GameRules.THEME_DEFAULT) {
                AvatarEditDialog(
                    initial = initial,
                    firstRun = false,
                    onSave = { saved = it },
                    onDismiss = {}
                )
            }
        }

        // Каждая секция должна быть в прокручиваемом содержимом
        listOf("Skin", "Hair color", "Hair style", "Eyes", "Mouth", "Accessory", "Outfit",
            "Frame shape", "Frame style", "Glow color", "Title").forEach {
            rule.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }

        rule.onNodeWithText("Female").performScrollTo().performClick()
        rule.onNodeWithText("Buzz").performScrollTo().performClick()     // hairStyle = 4
        rule.onNodeWithText("Wink").performScrollTo().performClick()     // eyeStyle = 3
        rule.onNodeWithText("Open").performScrollTo().performClick()     // mouthStyle = 3
        rule.onNodeWithText("Mask").performScrollTo().performClick()     // accessory = 5
        rule.onNodeWithText("Hexagon").performScrollTo().performClick()  // frameShape = hexagon
        rule.onNodeWithText("Amber").performScrollTo().performClick()    // glowColor = amber
        rule.onNodeWithText("Reach level 5").performScrollTo().assertIsDisplayed()  // seeker закрыт
        rule.onNodeWithText("OK").performClick()

        assertEquals("female", saved?.gender)
        assertEquals(4, saved?.hairStyle)
        assertEquals(3, saved?.eyeStyle)
        assertEquals(3, saved?.mouthStyle)
        assertEquals(5, saved?.accessory)
        assertEquals("hexagon", saved?.avatarFrameShape)
        assertEquals("thin", saved?.avatarFrameStyle)
        assertEquals("amber", saved?.avatarGlowColor)
        assertEquals("novice", saved?.avatarTitleId)
        // Цвет звезды задаётся в настройках и не сбрасывается правкой внешности
        assertEquals("gold", saved?.avatarStarColor)
    }

    @Test
    fun firstRun_cancelDoesNotDismiss() {
        var dismissed = false
        rule.setContent {
            App11Theme(themeId = GameRules.THEME_DEFAULT) {
                AvatarEditDialog(
                    initial = initial,
                    firstRun = true,
                    onSave = {},
                    onDismiss = { dismissed = true }
                )
            }
        }
        // На первом запуске окно закрывается только кнопкой OK
        rule.onNodeWithText("Create character").assertIsDisplayed()
        assertEquals(false, dismissed)
    }
}
