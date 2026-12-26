package com.bknoid.app.ui.game

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    private val classic = PaddleVariant.Classic
    private val pi = PI.toFloat()

    private fun newTestGame(
        lives: Int = 3,
        blocks: List<GameBlock> = emptyList(),
        ballType: BallType = BallType.Classic,
    ): GameState = newGame(
        fieldWidth = FieldWidth,
        fieldHeight = FieldHeight,
        paddleVariant = classic,
        paddleBottomInset = BottomInset,
        lives = lives,
        level = 1,
        scores = 0,
        blocks = blocks,
        ballType = ballType,
    )

    private fun GameState.withFlyingBalls(vararg balls: Ball): GameState = copy(
        balls = balls.toList(),
        status = GameStatus.PLAYING,
        nextBallId = (balls.maxOfOrNull { it.id } ?: 0L) + 1L,
    )

    private fun classicBall(
        id: Long = 1L,
        x: Float,
        y: Float,
        angleRadians: Float,
        speed: Float = 100f,
        radius: Float = 10f,
    ): Ball = Ball(
        id = id,
        type = BallType.Classic,
        x = x,
        y = y,
        radius = radius,
        angleRadians = angleRadians,
        speed = speed,
    )

    @Test
    fun initialBallRestsOnPaddleCentreWithPaddleThickness() {
        val state = newTestGame()
        val paddle = state.paddleGeometry()
        val ball = state.balls.single()

        assertEquals(GameStatus.READY, state.status)
        assertTrue(ball.attached)
        assertEquals(BallType.Classic, ball.type)
        assertEquals(paddle.centerX, ball.x, 0.001f)
        assertEquals(paddle.top - ball.radius, ball.y, 0.001f)
        assertEquals(paddle.height, ball.radius * 2f, 0.001f)
        assertEquals(-pi / 4f, ball.angleRadians, 0.0001f)
        assertEquals(FieldWidth * 0.25f, ball.speed, 0.001f)
        assertEquals(25, state.fastestBallSpeedPercent())
    }

    @Test
    fun tapLaunchesBallUpRightAtFortyFiveDegrees() {
        val initial = newTestGame()
        val launched = initial.launchBalls()

        assertEquals(GameStatus.PLAYING, launched.status)
        val ball = launched.balls.single()
        assertFalse(ball.attached)
        assertEquals(initial.balls.single().angleRadians, ball.angleRadians, 0.0001f)
        assertEquals(initial.balls.single().speed, ball.speed, 0.001f)

        val after = launched.advance(0.1f).balls.single()
        assertTrue("Ball should fly right", after.x > ball.x)
        assertTrue("Ball should fly up", after.y < ball.y)
        assertEquals("45 degrees means equal horizontal and vertical travel", after.x - ball.x, ball.y - after.y, 0.01f)
    }

    @Test
    fun launchingAgainWhileBallIsFlyingDoesNothing() {
        val launched = newTestGame().launchBalls()

        assertEquals(launched, launched.launchBalls())
    }

    @Test
    fun ballReflectsFromRightWallMirrorLike() {
        val ball = classicBall(x = 980f, y = 500f, angleRadians = -pi / 4f)
        val after = newTestGame().withFlyingBalls(ball).advance(0.5f).balls.single()

        assertEquals(-3f * pi / 4f, after.angleRadians, 0.01f)
        assertTrue(after.velocityX < 0f)
        assertTrue(after.velocityY < 0f)
        assertTrue(after.x <= FieldWidth - ball.radius + 0.01f)
    }

    @Test
    fun ballReflectsFromTopWallMirrorLike() {
        val ball = classicBall(x = 500f, y = 20f, angleRadians = -pi / 4f)
        val after = newTestGame().withFlyingBalls(ball).advance(0.5f).balls.single()

        assertEquals(pi / 4f, after.angleRadians, 0.01f)
        assertTrue(after.velocityX > 0f)
        assertTrue(after.velocityY > 0f)
        assertTrue(after.y >= ball.radius - 0.01f)
    }

    @Test
    fun ballReflectsFromLeftWallMirrorLike() {
        val ball = classicBall(x = 20f, y = 500f, angleRadians = -3f * pi / 4f)
        val after = newTestGame().withFlyingBalls(ball).advance(0.5f).balls.single()

        assertEquals(-pi / 4f, after.angleRadians, 0.01f)
        assertTrue(after.velocityX > 0f)
        assertTrue(after.velocityY < 0f)
        assertTrue(after.x >= ball.radius - 0.01f)
    }

    @Test
    fun ballReflectsFromBlockTopFaceMirrorLike() {
        val block = GameBlock(left = 400f, top = 400f, right = 600f, bottom = 450f)
        val ball = classicBall(x = 500f, y = 380f, angleRadians = pi / 4f)
        val after = newTestGame(blocks = listOf(block))
            .withFlyingBalls(ball)
            .advance(0.5f)
            .balls
            .single()

        assertEquals(-pi / 4f, after.angleRadians, 0.01f)
        assertTrue(after.velocityX > 0f)
        assertTrue(after.velocityY < 0f)
        assertTrue(after.y < block.top)
    }

    @Test
    fun ballReflectsFromBlockLeftFaceMirrorLike() {
        val block = GameBlock(left = 400f, top = 400f, right = 600f, bottom = 450f)
        val ball = classicBall(x = 380f, y = 425f, angleRadians = pi / 4f)
        val after = newTestGame(blocks = listOf(block))
            .withFlyingBalls(ball)
            .advance(0.5f)
            .balls
            .single()

        assertEquals(3f * pi / 4f, after.angleRadians, 0.01f)
        assertTrue(after.velocityX < 0f)
        assertTrue(after.velocityY > 0f)
        assertTrue(after.x < block.left)
    }

    @Test
    fun ballReflectsFromBlockCornerAlongCornerNormal() {
        val block = GameBlock(left = 400f, top = 400f, right = 600f, bottom = 450f)
        // Moving down-right straight into the top-left corner: the corner normal
        // points up-left, so the ball bounces straight back up-left.
        val ball = classicBall(x = 385f, y = 385f, angleRadians = pi / 4f)
        val after = newTestGame(blocks = listOf(block))
            .withFlyingBalls(ball)
            .advance(0.5f)
            .balls
            .single()

        assertEquals(-3f * pi / 4f, after.angleRadians, 0.01f)
        assertTrue(after.velocityX < 0f)
        assertTrue(after.velocityY < 0f)
        assertTrue(after.x < 392.93f)
        assertTrue(after.y < 392.93f)
    }

    @Test
    fun ballReflectsFromFlatPaddleTopMirrorLike() {
        val state = newTestGame()
        val paddle = state.paddleGeometry()
        val radius = paddle.height / 2f
        val ball = classicBall(
            x = paddle.centerX,
            y = paddle.top - 60f,
            angleRadians = pi / 2f,
            radius = radius,
        )
        val after = state.withFlyingBalls(ball).advance(1f).balls.single()

        assertEquals(-pi / 2f, after.angleRadians, 0.01f)
        assertTrue(after.velocityY < 0f)
        assertTrue(after.y < paddle.top - radius)
    }

    @Test
    fun ballHittingLeftRoundedPaddleCornerBouncesUpLeft() {
        val state = newTestGame()
        val paddle = state.paddleGeometry()
        val radius = paddle.height / 2f
        val ball = classicBall(
            x = paddle.left + 5f,
            y = paddle.top - 60f,
            angleRadians = pi / 2f,
            radius = radius,
        )
        val after = state.withFlyingBalls(ball).advance(1f).balls.single()

        assertTrue("Corner hit should send the ball left", after.velocityX < 0f)
        assertTrue("Corner hit should send the ball up", after.velocityY < 0f)
        assertTrue(
            "Corner reflection must differ from a flat mirror bounce",
            after.angleRadians < -pi / 2f - 0.1f,
        )
        assertTrue(after.angleRadians > -pi)
    }

    @Test
    fun ballHittingRightRoundedPaddleCornerBouncesUpRight() {
        val state = newTestGame()
        val paddle = state.paddleGeometry()
        val radius = paddle.height / 2f
        val ball = classicBall(
            x = paddle.right - 5f,
            y = paddle.top - 60f,
            angleRadians = pi / 2f,
            radius = radius,
        )
        val after = state.withFlyingBalls(ball).advance(1f).balls.single()

        assertTrue("Corner hit should send the ball right", after.velocityX > 0f)
        assertTrue("Corner hit should send the ball up", after.velocityY < 0f)
        assertTrue(
            "Corner reflection must differ from a flat mirror bounce",
            after.angleRadians > -pi / 2f + 0.1f,
        )
        assertTrue(after.angleRadians < 0f)
    }

    @Test
    fun ballBelowPaddleIsLostAndRespawnsAfterLosingALife() {
        val state = newTestGame(lives = 3)
        val paddle = state.paddleGeometry()
        val radius = paddle.height / 2f
        val ball = classicBall(
            x = 100f,
            y = paddle.bottom - 5f,
            angleRadians = pi / 2f,
            radius = radius,
        )
        val after = state.withFlyingBalls(ball).advance(0.2f)

        assertEquals(2, after.lives)
        assertEquals(GameStatus.READY, after.status)
        val respawned = after.balls.single()
        assertTrue(respawned.attached)
        assertEquals(2L, respawned.id)
        assertEquals(paddle.centerX, respawned.x, 0.001f)
        assertEquals(paddle.top - respawned.radius, respawned.y, 0.001f)
    }

    @Test
    fun losingLastLifeEndsTheGame() {
        val state = newTestGame(lives = 1)
        val paddle = state.paddleGeometry()
        val radius = paddle.height / 2f
        val ball = classicBall(
            x = 100f,
            y = paddle.bottom - 5f,
            angleRadians = pi / 2f,
            radius = radius,
        )
        val after = state.withFlyingBalls(ball).advance(0.2f)

        assertEquals(0, after.lives)
        assertEquals(GameStatus.GAME_OVER, after.status)
        assertTrue(after.balls.isEmpty())
        assertEquals(after, after.advance(1f))
    }

    @Test
    fun nonPositiveStartingLivesStartInGameOver() {
        val state = newTestGame(lives = 0)

        assertEquals(0, state.lives)
        assertEquals(GameStatus.GAME_OVER, state.status)
        assertTrue(state.balls.isEmpty())
    }

    @Test
    fun multipleBallsKeepTheirOwnAnglesAndSpeeds() {
        val state = newTestGame()
        val classicFlying = Ball(
            id = 1L,
            type = BallType.Classic,
            x = 300f,
            y = 500f,
            radius = 16.667f,
            angleRadians = -pi / 4f,
            speed = 150f,
        )
        val swiftFlying = Ball(
            id = 2L,
            type = BallType.Swift,
            x = 700f,
            y = 500f,
            radius = 13.333f,
            angleRadians = -3f * pi / 4f,
            speed = 200f,
        )
        val after = state.withFlyingBalls(classicFlying, swiftFlying).advance(0.1f)

        assertEquals(2, after.balls.size)
        val classicAfter = after.balls.first { it.id == 1L }
        val swiftAfter = after.balls.first { it.id == 2L }

        assertTrue(classicAfter.x > classicFlying.x)
        assertTrue(classicAfter.y < classicFlying.y)
        assertTrue(swiftAfter.x < swiftFlying.x)
        assertTrue(swiftAfter.y < swiftFlying.y)
        assertEquals(classicFlying.angleRadians, classicAfter.angleRadians, 0.0001f)
        assertEquals(swiftFlying.angleRadians, swiftAfter.angleRadians, 0.0001f)
        assertEquals(classicFlying.speed, classicAfter.speed, 0.0001f)
        assertEquals(swiftFlying.speed, swiftAfter.speed, 0.0001f)
        assertEquals(
            15f,
            hypot(classicAfter.x - classicFlying.x, classicAfter.y - classicFlying.y),
            0.01f,
        )
        assertEquals(
            20f,
            hypot(swiftAfter.x - swiftFlying.x, swiftAfter.y - swiftFlying.y),
            0.01f,
        )
    }

    @Test
    fun losingOneOfSeveralBallsDoesNotCostALife() {
        val state = newTestGame(lives = 3)
        val paddle = state.paddleGeometry()
        val radius = paddle.height / 2f
        val falling = classicBall(
            id = 1L,
            x = 100f,
            y = paddle.bottom - 5f,
            angleRadians = pi / 2f,
            radius = radius,
        )
        val flying = classicBall(
            id = 2L,
            x = 500f,
            y = 500f,
            angleRadians = -pi / 4f,
            radius = radius,
        )
        val after = state.withFlyingBalls(falling, flying).advance(0.2f)

        assertEquals(3, after.lives)
        assertEquals(GameStatus.PLAYING, after.status)
        val remaining = after.balls.single()
        assertEquals(2L, remaining.id)
        assertFalse(remaining.attached)
    }

    @Test
    fun losingAllBallsInOneStepCostsOnlyOneLife() {
        val state = newTestGame(lives = 3)
        val paddle = state.paddleGeometry()
        val radius = paddle.height / 2f
        val fallingOne = classicBall(
            id = 1L,
            x = 100f,
            y = paddle.bottom - 5f,
            angleRadians = pi / 2f,
            radius = radius,
        )
        val fallingTwo = classicBall(
            id = 2L,
            x = 200f,
            y = paddle.bottom - 5f,
            angleRadians = pi / 2f,
            radius = radius,
        )
        val after = state.withFlyingBalls(fallingOne, fallingTwo).advance(0.2f)

        assertEquals(2, after.lives)
        assertEquals(GameStatus.READY, after.status)
        assertTrue(after.balls.single().attached)
    }

    @Test
    fun draggingPaddleMovesAttachedBallAndClampsAtWalls() {
        val initial = newTestGame()
        val moved = initial.movePaddleByDrag(FieldWidth * 0.25f)
        val movedPaddle = moved.paddleGeometry()
        val movedBall = moved.balls.single()

        assertEquals(0.75f, moved.paddleCenterFraction, 0.001f)
        assertEquals(movedPaddle.centerX, movedBall.x, 0.001f)
        assertEquals(movedPaddle.top - movedBall.radius, movedBall.y, 0.001f)

        val clamped = moved.movePaddleByDrag(FieldWidth * 10f)
        assertEquals(0.9f, clamped.paddleCenterFraction, 0.001f)
        assertEquals(clamped.paddleGeometry().centerX, clamped.balls.single().x, 0.001f)
    }

    @Test
    fun ballTypesDefineDistinctSizesAndSpeeds() {
        assertEquals(1f, BallType.Classic.radiusScale, 0.0001f)
        assertEquals(1f, BallType.Classic.speedScale, 0.0001f)
        assertTrue(BallType.Swift.radiusScale < BallType.Classic.radiusScale)
        assertTrue(BallType.Swift.speedScale > BallType.Classic.speedScale)
        assertTrue(BallType.Heavy.radiusScale > BallType.Classic.radiusScale)
        assertTrue(BallType.Heavy.speedScale < BallType.Classic.speedScale)
        assertEquals(FieldWidth * 0.25f, BallType.Classic.launchSpeed(FieldWidth), 0.001f)
        assertEquals(
            FieldWidth * 0.25f * BallType.Swift.speedScale,
            BallType.Swift.launchSpeed(FieldWidth),
            0.001f,
        )
    }

    @Test
    fun paddleMovingTowardBallBoostsBallSpeedOncePerHit() {
        val state = newTestGame()
        val paddle = state.paddleGeometry()
        val radius = paddle.height / 2f
        val ball = classicBall(
            x = paddle.centerX + 40f,
            y = paddle.top - 40f,
            angleRadians = pi / 2f,
            speed = 250f,
            radius = radius,
        )
        val movingRight = state.withFlyingBalls(ball).copy(paddleVelocityX = 500f)
        val after = movingRight.advance(0.2f).balls.single()

        assertEquals(-pi / 2f, after.angleRadians, 0.01f)
        assertEquals(250f * PaddleHitSpeedBoost, after.speed, 0.01f)
        assertTrue(after.velocityY < 0f)

        // The boost happens once per hit, not on every physics substep.
        val later = movingRight.advance(0.2f).advance(0.1f).balls.single()
        assertEquals(250f * PaddleHitSpeedBoost, later.speed, 0.01f)
    }

    @Test
    fun paddleMovingAwayFromBallDoesNotBoostSpeed() {
        val state = newTestGame()
        val paddle = state.paddleGeometry()
        val radius = paddle.height / 2f
        val ball = classicBall(
            x = paddle.centerX + 40f,
            y = paddle.top - 40f,
            angleRadians = pi / 2f,
            speed = 250f,
            radius = radius,
        )
        val movingLeft = state.withFlyingBalls(ball).copy(paddleVelocityX = -500f)
        val after = movingLeft.advance(0.2f).balls.single()

        assertEquals(-pi / 2f, after.angleRadians, 0.01f)
        assertEquals(250f, after.speed, 0.01f)
    }

    @Test
    fun slowPaddleDoesNotBoostBallSpeed() {
        val state = newTestGame()
        val paddle = state.paddleGeometry()
        val radius = paddle.height / 2f
        val ball = classicBall(
            x = paddle.centerX + 40f,
            y = paddle.top - 40f,
            angleRadians = pi / 2f,
            speed = 250f,
            radius = radius,
        )
        // Below MinPaddleBoostSpeedFraction (5% of the 1000 px field = 50 px/s).
        val slow = state.withFlyingBalls(ball).copy(paddleVelocityX = 20f)
        val after = slow.advance(0.2f).balls.single()

        assertEquals(250f, after.speed, 0.01f)
    }

    @Test
    fun draggingPaddleTowardBallBoostsBallSpeed() {
        val moved = newTestGame().movePaddleByDrag(100f, deltaSeconds = 0.05f)
        assertEquals(2000f, moved.paddleVelocityX, 0.01f)

        val paddle = moved.paddleGeometry()
        val radius = paddle.height / 2f
        val ball = classicBall(
            x = paddle.centerX + 40f,
            y = paddle.top - 40f,
            angleRadians = pi / 2f,
            speed = 250f,
            radius = radius,
        )
        val after = moved.withFlyingBalls(ball).advance(0.2f).balls.single()

        assertEquals(250f * PaddleHitSpeedBoost, after.speed, 0.01f)
    }

    @Test
    fun paddleMovingTowardBallBoostsRoundedCornerHitToo() {
        val state = newTestGame()
        val paddle = state.paddleGeometry()
        val radius = paddle.height / 2f
        val ball = classicBall(
            x = paddle.left + 5f,
            y = paddle.top - 40f,
            angleRadians = pi / 2f,
            speed = 250f,
            radius = radius,
        )
        val movingLeft = state.withFlyingBalls(ball).copy(paddleVelocityX = -500f)
        val after = movingLeft.advance(0.2f).balls.single()

        assertTrue("Corner hit should send the ball left", after.velocityX < 0f)
        assertTrue("Corner hit should send the ball up", after.velocityY < 0f)
        assertEquals(250f * PaddleHitSpeedBoost, after.speed, 0.01f)
    }

    @Test
    fun paddleBoostRespectsMaximumBallSpeed() {
        val state = newTestGame()
        val paddle = state.paddleGeometry()
        val radius = paddle.height / 2f
        val nearCap = classicBall(
            x = paddle.centerX + 40f,
            y = paddle.top - 40f,
            angleRadians = pi / 2f,
            speed = FieldWidth * MaxBallSpeedFraction - 10f,
            radius = radius,
        )
        val capped = state.withFlyingBalls(nearCap)
            .copy(paddleVelocityX = 500f)
            .advance(0.2f)
            .balls
            .single()
        assertEquals(FieldWidth * MaxBallSpeedFraction, capped.speed, 0.01f)

        val aboveCap = classicBall(
            x = paddle.centerX + 40f,
            y = paddle.top - 40f,
            angleRadians = pi / 2f,
            speed = 800f,
            radius = radius,
        )
        val unchanged = state.withFlyingBalls(aboveCap)
            .copy(paddleVelocityX = 500f)
            .advance(0.2f)
            .balls
            .single()
        assertEquals(800f, unchanged.speed, 0.01f)
    }

    @Test
    fun paddleVelocityDecaysAndStopsAtWalls() {
        val moved = newTestGame().movePaddleByDrag(100f, deltaSeconds = 0.05f)
        assertEquals(2000f, moved.paddleVelocityX, 0.01f)
        assertEquals(0f, moved.stopPaddle().paddleVelocityX, 0.0001f)

        val atWall = newTestGame().movePaddleByDrag(FieldWidth * 10f, deltaSeconds = 0.05f)
        val pushedIntoWall = atWall.movePaddleByDrag(100f, deltaSeconds = 0.05f)
        assertEquals(0f, pushedIntoWall.paddleVelocityX, 0.0001f)

        val flying = classicBall(x = 100f, y = 100f, angleRadians = -pi / 4f, speed = 100f)
        val decayed = moved.withFlyingBalls(flying).advance(PaddleVelocityDecaySeconds)
        assertEquals(2000f * exp(-1f), decayed.paddleVelocityX, 1f)
    }

    @Test
    fun fastestBallSpeedPercentReportsFastestBallRounded() {
        assertEquals(25, newTestGame().fastestBallSpeedPercent())
        assertEquals(0, newTestGame(lives = 0).fastestBallSpeedPercent())

        val state = newTestGame()
        val slow = classicBall(id = 1L, x = 300f, y = 500f, angleRadians = -pi / 4f, speed = 250f)
        val fast = classicBall(id = 2L, x = 700f, y = 500f, angleRadians = -3f * pi / 4f, speed = 256f)
        assertEquals(26, state.withFlyingBalls(slow, fast).fastestBallSpeedPercent())

        val swift = state.withFlyingBalls(
            Ball(
                id = 1L,
                type = BallType.Swift,
                x = 500f,
                y = 500f,
                radius = 13.333f,
                angleRadians = -pi / 4f,
                speed = BallType.Swift.launchSpeed(FieldWidth),
            ),
        )
        assertEquals(33, swift.fastestBallSpeedPercent())
    }

    @Test
    fun spawnBallAddsAnIndependentBallAndKeepsPlaying() {
        val launched = newTestGame().launchBalls()
        val withExtra = launched.spawnBall(
            type = BallType.Swift,
            x = 500f,
            y = 500f,
            angleRadians = -pi / 3f,
            speed = 200f,
        )

        assertEquals(2, withExtra.balls.size)
        assertEquals(GameStatus.PLAYING, withExtra.status)
        val extra = withExtra.balls.last()
        assertEquals(BallType.Swift, extra.type)
        assertEquals(-pi / 3f, extra.angleRadians, 0.0001f)
        assertEquals(200f, extra.speed, 0.001f)
        assertFalse(extra.attached)
    }

    @Test
    fun defaultBlocksFormRectangularGridInsideField() {
        val blocks = defaultBlocks(FieldWidth, FieldHeight)

        assertEquals(DefaultBlockColumns * DefaultBlockRows, blocks.size)
        blocks.forEach { block ->
            assertTrue(block.right > block.left)
            assertTrue(block.bottom > block.top)
            assertTrue(block.left >= 0f)
            assertTrue(block.right <= FieldWidth)
            assertTrue(block.top >= 0f)
            assertTrue(block.bottom < FieldHeight * 0.5f)
        }
        assertEquals(DefaultBlockRows, blocks.map { it.row }.distinct().size)
    }

    @Test
    fun ballReflectsFromDefaultBlock() {
        val blocks = defaultBlocks(FieldWidth, FieldHeight)
        // Bottom row, middle column: x in [426, 574], y in [212, 250].
        val ball = classicBall(
            x = 500f,
            y = 300f,
            angleRadians = -pi / 2f,
            radius = 16.667f,
        )
        val after = newTestGame(blocks = blocks).withFlyingBalls(ball).advance(0.5f).balls.single()

        assertEquals(pi / 2f, after.angleRadians, 0.01f)
        assertTrue(after.velocityY > 0f)
        assertTrue(after.y > 250f)
    }

    @Test
    fun fastBallDoesNotTunnelThroughPaddle() {
        val state = newTestGame()
        val paddle = state.paddleGeometry()
        val radius = paddle.height / 2f
        val ball = classicBall(
            x = paddle.centerX,
            y = 800f,
            angleRadians = pi / 2f,
            speed = 1000f,
            radius = radius,
        )
        val after = state.withFlyingBalls(ball).advance(1f)

        assertEquals(3, after.lives)
        assertEquals(GameStatus.PLAYING, after.status)
        val bounced = after.balls.single()
        assertEquals(-pi / 2f, bounced.angleRadians, 0.01f)
        assertTrue(bounced.y < paddle.top - radius)
    }

    @Test
    fun fastBallDoesNotTunnelThroughBlock() {
        val block = GameBlock(left = 400f, top = 400f, right = 600f, bottom = 450f)
        val ball = classicBall(
            x = 500f,
            y = 600f,
            angleRadians = -pi / 2f,
            speed = 1000f,
            radius = 16.667f,
        )
        val after = newTestGame(blocks = listOf(block))
            .withFlyingBalls(ball)
            .advance(0.5f)

        assertEquals(3, after.lives)
        val bounced = after.balls.single()
        assertEquals(pi / 2f, bounced.angleRadians, 0.01f)
        assertTrue(bounced.y > block.bottom)
    }

    @Test
    fun normalizeAngleWrapsIntoMinusPiPi() {
        assertEquals(0f, normalizeAngle(0f), 0.0001f)
        assertEquals(-pi / 4f, normalizeAngle(7f * pi / 4f), 0.0001f)
        assertEquals(-pi / 2f, normalizeAngle(3f * pi / 2f), 0.0001f)
        assertEquals(pi, normalizeAngle(-pi), 0.0001f)
        assertEquals(pi, normalizeAngle(pi), 0.0001f)
        assertEquals(pi, normalizeAngle(3f * pi), 0.0001f)
    }

    private companion object {
        const val FieldWidth = 1000f
        const val FieldHeight = 1000f
        const val BottomInset = 12f
    }
}
