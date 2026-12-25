package com.bknoid.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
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
import com.bknoid.app.ui.splash.BKNoidSplashScreen
import com.bknoid.app.ui.splash.BKNoidSplashTestTags
import com.bknoid.app.ui.theme.BKNoidTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BKNoidSplashScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setTitleScreen(
        strings: AppStrings = EnglishStrings,
        onStart: () -> Unit = {},
        onQuit: () -> Unit = {},
    ) {
        composeRule.setContent {
            BKNoidTheme {
                CompositionLocalProvider(LocalAppStrings provides strings) {
                    BKNoidSplashScreen(
                        onStart = onStart,
                        onQuit = onQuit,
                    )
                }
            }
        }
    }

    @Test
    fun wordmarkIsDisplayedOnce() {
        setTitleScreen()

        composeRule.onNodeWithTag(BKNoidSplashTestTags.WORDMARK).assertIsDisplayed()
        composeRule.onNodeWithText("BKNoid").assertIsDisplayed()
        // Glow and sheen layers are decorative and must not be announced twice.
        composeRule.onAllNodesWithText("BKNoid").assertCountEquals(1)
    }

    @Test
    fun startAndQuitAreEnabledOthersAreDisabledInEnglish() {
        var startRequested = false
        var quitRequested = false
        setTitleScreen(
            strings = EnglishStrings,
            onStart = { startRequested = true },
            onQuit = { quitRequested = true },
        )

        listOf("Load", "Save", "Options", "Records").forEach { label ->
            composeRule.onNodeWithText(label)
                .assertIsDisplayed()
                .assertIsNotEnabled()
            // Decorative glow/sheen text layers are hidden from semantics.
            composeRule.onAllNodesWithText(label, useUnmergedTree = true).assertCountEquals(1)
        }

        listOf("Start", "Quit").forEach { label ->
            composeRule.onNodeWithText(label)
                .assertIsDisplayed()
                .assertIsEnabled()
            composeRule.onAllNodesWithText(label, useUnmergedTree = true).assertCountEquals(1)
        }

        composeRule.onNodeWithText("Start").performClick()
        assertTrue(startRequested)
        composeRule.onNodeWithText("Quit").performClick()
        assertTrue(quitRequested)
    }

    @Test
    fun russianLabelsAreDisplayedAndCallbacksAreInvoked() {
        var startRequested = false
        var quitRequested = false
        setTitleScreen(
            strings = RussianStrings,
            onStart = { startRequested = true },
            onQuit = { quitRequested = true },
        )

        listOf("Загрузить", "Сохранить", "Настройки", "Рекорды").forEach { label ->
            composeRule.onNodeWithText(label)
                .assertIsDisplayed()
                .assertIsNotEnabled()
            composeRule.onAllNodesWithText(label, useUnmergedTree = true).assertCountEquals(1)
        }

        composeRule.onNodeWithText("Старт")
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()
        assertTrue(startRequested)

        composeRule.onNodeWithText("Выход")
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()
        assertTrue(quitRequested)
    }
}
