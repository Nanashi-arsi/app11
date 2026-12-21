package com.example.app11

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.app11.ui.App11Theme
import com.example.app11.ui.StarColorRow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Ряд цвета звезды в редакторе внешности: образцы видимы (с прокруткой),
 * выбор доходит до onPick.
 */
@RunWith(AndroidJUnit4::class)
class StarColorRowTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun pickSwatch_reportsChoice() {
        var picked: String? = null
        rule.setContent {
            App11Theme(themeId = GameRules.THEME_DEFAULT) {
                StarColorRow(current = "white", onPick = { picked = it })
            }
        }

        // Все образцы доступны, у ряда горизонтальная прокрутка
        listOf("White", "Gold", "Cyan", "Orange", "Purple", "Green", "Red").forEach {
            rule.onNodeWithContentDescription(it).performScrollTo().assertIsDisplayed()
        }

        rule.onNodeWithContentDescription("Gold").performScrollTo().performClick()
        assertEquals("gold", picked)

        rule.onNodeWithContentDescription("Purple").performScrollTo().performClick()
        assertEquals("purple", picked)
    }
}
