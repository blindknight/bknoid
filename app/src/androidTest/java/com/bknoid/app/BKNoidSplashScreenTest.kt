package com.bknoid.app

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bknoid.app.ui.splash.BKNoidSplashScreen
import com.bknoid.app.ui.splash.BKNoidSplashTestTags
import com.bknoid.app.ui.theme.BKNoidTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BKNoidSplashScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setTitleScreen() {
        composeRule.setContent {
            BKNoidTheme {
                BKNoidSplashScreen()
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
    fun menuButtonsAreDisplayedAndDisabled() {
        setTitleScreen()

        listOf("Start", "Load", "Save", "Options", "Records", "Quit").forEach { label ->
            composeRule.onNodeWithText(label)
                .assertIsDisplayed()
                .assertIsNotEnabled()
            // Decorative glow/sheen text layers are hidden from semantics.
            composeRule.onAllNodesWithText(label, useUnmergedTree = true).assertCountEquals(1)
        }
    }
}
