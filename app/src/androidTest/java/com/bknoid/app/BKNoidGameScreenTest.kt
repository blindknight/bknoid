package com.bknoid.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bknoid.app.localization.AppStrings
import com.bknoid.app.localization.EnglishStrings
import com.bknoid.app.localization.LocalAppStrings
import com.bknoid.app.localization.RussianStrings
import com.bknoid.app.ui.game.BKNoidGameScreen
import com.bknoid.app.ui.game.BKNoidGameTestTags
import com.bknoid.app.ui.theme.BKNoidTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun englishHudIsDisplayedAndPlayfieldTapLaunchesBall() {
        var exitRequested = false
        setGameScreen(
            strings = EnglishStrings,
            onExit = { exitRequested = true },
        )

        composeRule.onNodeWithTag(BKNoidGameTestTags.HUD)
            .assertIsDisplayed()
            .assertHasNoClickAction()
        listOf("Level", "Lives", "Speed", "Scores", "01", "03", "25%", "000000").forEach { text ->
            composeRule.onNodeWithText(text).assertIsDisplayed()
        }
        // Glow layers are decorative and hidden from semantics.
        composeRule.onAllNodesWithText("Level", useUnmergedTree = true).assertCountEquals(1)

        composeRule.onNodeWithTag(BKNoidGameTestTags.PLAYFIELD)
            .assertIsDisplayed()
            .assertContentDescriptionEquals("Playfield")
            .assertHasClickAction()
        composeRule.onNodeWithTag(BKNoidGameTestTags.BALL, useUnmergedTree = true)
            .assertIsDisplayed()

        composeRule.onNodeWithTag(BKNoidGameTestTags.PLAYFIELD).performClick()
        composeRule.waitForIdle()

        assertFalse("Tapping the playfield launches the ball instead of exiting", exitRequested)
        composeRule.onNodeWithTag(BKNoidGameTestTags.BALL, useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun russianHudIsDisplayedAndPlayfieldTapLaunchesBall() {
        var exitRequested = false
        setGameScreen(
            strings = RussianStrings,
            onExit = { exitRequested = true },
        )

        listOf("Уровень", "Жизни", "Скорость", "Очки", "25%").forEach { text ->
            composeRule.onNodeWithText(text).assertIsDisplayed()
        }
        composeRule.onNodeWithTag(BKNoidGameTestTags.PLAYFIELD)
            .assertIsDisplayed()
            .assertContentDescriptionEquals("Игровое поле")
            .performClick()
        composeRule.waitForIdle()

        assertFalse("Tapping the playfield launches the ball instead of exiting", exitRequested)
    }

    @Test
    fun hudFormatsProvidedGameValues() {
        setGameScreen(level = 12, lives = 2, scores = 345)

        listOf("12", "02", "25%", "000345").forEach { value ->
            composeRule.onNodeWithText(value).assertIsDisplayed()
        }
    }

    @Test
    fun zeroLivesEndsTheGameAndRequestsExit() {
        var exitRequested = false
        setGameScreen(
            lives = 0,
            onExit = { exitRequested = true },
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithText("00").assertIsDisplayed()
        composeRule.onNodeWithText("0%").assertIsDisplayed()
        assertTrue("Zero lives should end the game and request exit", exitRequested)
    }

    private fun playfieldBounds() = composeRule
        .onNodeWithTag(BKNoidGameTestTags.PLAYFIELD)
        .getUnclippedBoundsInRoot()

    private fun paddleBounds() = composeRule
        .onNodeWithTag(BKNoidGameTestTags.PADDLE, useUnmergedTree = true)
        .getUnclippedBoundsInRoot()

    private fun ballBounds() = composeRule
        .onNodeWithTag(BKNoidGameTestTags.BALL, useUnmergedTree = true)
        .getUnclippedBoundsInRoot()

    @Test
    fun classicBallStartsOnPaddleCentreWithPaddleThickness() {
        setGameScreen()

        val field = playfieldBounds()
        val paddle = paddleBounds()
        val ball = ballBounds()

        val paddleHeight = paddle.bottom.value - paddle.top.value
        val paddleCenterX = (paddle.left.value + paddle.right.value) / 2f
        val ballWidth = ball.right.value - ball.left.value
        val ballHeight = ball.bottom.value - ball.top.value
        val ballCenterX = (ball.left.value + ball.right.value) / 2f

        assertEquals("Ball diameter should equal paddle thickness", paddleHeight, ballHeight, 1.5f)
        assertEquals("Ball should be round", ballHeight, ballWidth, 1.5f)
        assertEquals("Ball should sit in the middle of the paddle", paddleCenterX, ballCenterX, 1.5f)
        assertEquals("Ball should rest on top of the paddle", paddle.top.value, ball.bottom.value, 1.5f)
        assertTrue("Ball should be inside the playfield", ball.top.value > field.top.value)
    }

    @Test
    fun classicPaddleHasExpectedSizeAndSitsAtBottomCenter() {
        setGameScreen()

        val field = playfieldBounds()
        val paddle = paddleBounds()

        val fieldWidth = field.right.value - field.left.value
        val fieldHeight = field.bottom.value - field.top.value
        val paddleWidth = paddle.right.value - paddle.left.value
        val paddleHeight = paddle.bottom.value - paddle.top.value

        assertEquals(1f / 5f, paddleWidth / fieldWidth, 0.01f)
        assertEquals(1f / 30f, paddleHeight / fieldHeight, 0.01f)

        val fieldCenterX = (field.left.value + field.right.value) / 2f
        val paddleCenterX = (paddle.left.value + paddle.right.value) / 2f
        assertEquals(fieldCenterX, paddleCenterX, 1.5f)

        val bottomGap = field.bottom.value - paddle.bottom.value
        assertTrue("Paddle should sit at the bottom of the glass", bottomGap in 0f..24f)
        assertTrue(
            "Paddle should be in the lower part of the field",
            paddle.top.value > field.top.value + fieldHeight * 0.85f,
        )
    }

    @Test
    fun draggingPaddleMovesItHorizontallyAndClampsToGlassWalls() {
        var exitRequested = false
        setGameScreen(onExit = { exitRequested = true })

        val field = playfieldBounds()
        val fieldWidth = field.right.value - field.left.value
        val initial = paddleBounds()
        val initialCenter = (initial.left.value + initial.right.value) / 2f

        composeRule.onNodeWithTag(BKNoidGameTestTags.PLAYFIELD).performTouchInput {
            swipe(
                start = Offset(width * 0.30f, height * 0.5f),
                end = Offset(width * 0.50f, height * 0.5f),
                durationMillis = 200,
            )
        }
        composeRule.waitForIdle()

        val moved = paddleBounds()
        val movedCenter = (moved.left.value + moved.right.value) / 2f
        assertEquals(initialCenter + fieldWidth * 0.20f, movedCenter, fieldWidth * 0.06f)
        assertFalse("Dragging the paddle must not exit the game", exitRequested)

        val ballAfterDrag = ballBounds()
        val ballCenterX = (ballAfterDrag.left.value + ballAfterDrag.right.value) / 2f
        assertEquals("Attached ball should follow the paddle", movedCenter, ballCenterX, 1.5f)
        assertEquals("Attached ball should stay on top of the paddle", moved.top.value, ballAfterDrag.bottom.value, 1.5f)

        composeRule.onNodeWithTag(BKNoidGameTestTags.PLAYFIELD).performTouchInput {
            swipe(
                start = Offset(width * 0.10f, height * 0.5f),
                end = Offset(width * 0.95f, height * 0.5f),
                durationMillis = 200,
            )
        }
        composeRule.waitForIdle()

        val rightmost = paddleBounds()
        assertEquals(field.right.value, rightmost.right.value, 2f)
        assertTrue(rightmost.left.value >= field.left.value - 1f)

        composeRule.onNodeWithTag(BKNoidGameTestTags.PLAYFIELD).performTouchInput {
            swipe(
                start = Offset(width * 0.95f, height * 0.5f),
                end = Offset(width * 0.05f, height * 0.5f),
                durationMillis = 200,
            )
        }
        composeRule.waitForIdle()

        val leftmost = paddleBounds()
        assertEquals(field.left.value, leftmost.left.value, 2f)
        assertTrue(leftmost.right.value <= field.right.value + 1f)
        assertFalse(exitRequested)
    }
}
