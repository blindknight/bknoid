package com.bknoid.app

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bknoid.app.ui.components.BKNoidButton
import com.bknoid.app.ui.theme.BKNoidTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BKNoidButtonTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun enabledButtonInvokesClick() {
        var clicked = false
        composeRule.setContent {
            BKNoidTheme {
                BKNoidButton(
                    text = "Start",
                    onClick = { clicked = true },
                    enabled = true,
                )
            }
        }

        composeRule.onNodeWithText("Start")
            .assertIsEnabled()
            .performClick()

        assertTrue(clicked)
    }
}
