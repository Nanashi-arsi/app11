package com.example.app11

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.app11.ui.App11Theme
import com.example.app11.ui.StarColorSection
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Секция выбора цвета звезды в настройках: образцы цвета нажимаются,
 * выбор доходит до onPick, превью звезды отображается рядом с образцами.
 */
@RunWith(AndroidJUnit4::class)
class StarColorSectionTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun pickSwatch_reportsChoiceAndPreviewIsDisplayed() {
        var picked: String? = null
        rule.setContent {
            App11Theme(themeId = GameRules.THEME_DEFAULT) {
                StarColorSection(current = "white", onPick = { picked = it })
            }
        }

        // Все образцы цвета и превью видимы
        listOf("White", "Gold", "Cyan", "Orange", "Purple", "Green", "Red").forEach {
            rule.onNodeWithContentDescription(it).assertIsDisplayed()
        }
        rule.onNodeWithContentDescription("Star preview").assertIsDisplayed()

        rule.onNodeWithContentDescription("Gold").performClick()
        assertEquals("gold", picked)

        rule.onNodeWithContentDescription("Purple").performClick()
        assertEquals("purple", picked)
    }
}
