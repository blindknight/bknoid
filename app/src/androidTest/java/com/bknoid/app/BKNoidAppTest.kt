package com.bknoid.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bknoid.app.localization.AppLanguage
import com.bknoid.app.localization.LanguageSettings
import com.bknoid.app.ui.BKNoidApp
import com.bknoid.app.ui.game.BKNoidGameTestTags
import com.bknoid.app.ui.splash.BKNoidSplashTestTags
import com.bknoid.app.ui.theme.BKNoidTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BKNoidAppTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setApp(language: AppLanguage) {
        composeRule.setContent {
            BKNoidTheme {
                BKNoidApp(
                    onQuit = {},
                    languageSettings = LanguageSettings { language },
                )
            }
        }
    }

    @Test
    fun startOpensGameScreenAndPlayfieldTapReturnsToTitle() {
        setApp(AppLanguage.ENGLISH)

        composeRule.onNodeWithTag(BKNoidSplashTestTags.WORDMARK).assertIsDisplayed()
        composeRule.onNodeWithTag(BKNoidGameTestTags.HUD).assertDoesNotExist()

        composeRule.onNodeWithText("Start")
            .assertIsEnabled()
            .performClick()

        composeRule.onNodeWithTag(BKNoidGameTestTags.HUD).assertIsDisplayed()
        composeRule.onNodeWithTag(BKNoidSplashTestTags.WORDMARK).assertDoesNotExist()
        listOf("Level", "Lives", "Scores").forEach { label ->
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }

        composeRule.onNodeWithTag(BKNoidGameTestTags.PLAYFIELD)
            .assertIsDisplayed()
            .performClick()

        composeRule.onNodeWithTag(BKNoidSplashTestTags.WORDMARK).assertIsDisplayed()
        composeRule.onNodeWithTag(BKNoidGameTestTags.HUD).assertDoesNotExist()
    }

    @Test
    fun russianStartOpensLocalizedGameScreenAndTapReturnsToTitle() {
        setApp(AppLanguage.RUSSIAN)

        composeRule.onNodeWithText("Старт")
            .assertIsEnabled()
            .performClick()

        listOf("Уровень", "Жизни", "Очки").forEach { label ->
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }

        composeRule.onNodeWithTag(BKNoidGameTestTags.PLAYFIELD)
            .assertIsDisplayed()
            .performClick()

        composeRule.onNodeWithTag(BKNoidSplashTestTags.WORDMARK).assertIsDisplayed()
        composeRule.onNodeWithText("Старт").assertIsDisplayed()
        composeRule.onNodeWithTag(BKNoidGameTestTags.HUD).assertDoesNotExist()
    }
}
