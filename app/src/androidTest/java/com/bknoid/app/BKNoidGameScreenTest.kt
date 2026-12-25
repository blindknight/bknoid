package com.bknoid.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bknoid.app.localization.AppStrings
import com.bknoid.app.localization.EnglishStrings
import com.bknoid.app.localization.LocalAppStrings
import com.bknoid.app.localization.RussianStrings
import com.bknoid.app.ui.game.BKNoidGameScreen
import com.bknoid.app.ui.game.BKNoidGameTestTags
import com.bknoid.app.ui.theme.BKNoidTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BKNoidGameScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setGameScreen(
        strings: AppStrings = EnglishStrings,
        level: Int = 1,
        lives: Int = 3,
        scores: Int = 0,
        onExit: () -> Unit = {},
    ) {
        composeRule.setContent {
            BKNoidTheme {
                CompositionLocalProvider(LocalAppStrings provides strings) {
                    BKNoidGameScreen(
                        onExit = onExit,
                        level = level,
                        lives = lives,
                        scores = scores,
                    )
                }
            }
        }
    }

    @Test
    fun englishHudIsDisplayedAndPlayfieldTapExits() {
        var exitRequested = false
        setGameScreen(
            strings = EnglishStrings,
            onExit = { exitRequested = true },
        )

        composeRule.onNodeWithTag(BKNoidGameTestTags.HUD)
            .assertIsDisplayed()
            .assertHasNoClickAction()
        listOf("Level", "Lives", "Scores", "01", "03", "000000").forEach { text ->
            composeRule.onNodeWithText(text).assertIsDisplayed()
        }
        // Glow layers are decorative and hidden from semantics.
        composeRule.onAllNodesWithText("Level", useUnmergedTree = true).assertCountEquals(1)

        composeRule.onNodeWithTag(BKNoidGameTestTags.PLAYFIELD)
            .assertIsDisplayed()
            .assertContentDescriptionEquals("Playfield")
            .assertHasClickAction()
            .performClick()

        assertTrue(exitRequested)
    }

    @Test
    fun russianHudIsDisplayedAndPlayfieldTapExits() {
        var exitRequested = false
        setGameScreen(
            strings = RussianStrings,
            onExit = { exitRequested = true },
        )

        listOf("Уровень", "Жизни", "Очки").forEach { text ->
            composeRule.onNodeWithText(text).assertIsDisplayed()
        }
        composeRule.onNodeWithTag(BKNoidGameTestTags.PLAYFIELD)
            .assertIsDisplayed()
            .assertContentDescriptionEquals("Игровое поле")
            .performClick()

        assertTrue(exitRequested)
    }

    @Test
    fun hudFormatsProvidedGameValues() {
        setGameScreen(level = 12, lives = 2, scores = 345)

        listOf("12", "02", "000345").forEach { value ->
            composeRule.onNodeWithText(value).assertIsDisplayed()
        }
    }
}
