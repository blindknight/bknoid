package com.bknoid.app.ui.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Lifecycle of a single game session. */
internal enum class GameStatus {
    /** A ball is resting on the paddle and waits for a tap to launch. */
    READY,

    /** At least one ball is flying. */
    PLAYING,

    /** No lives are left; the screen should return to the title. */
    GAME_OVER,
}

/** Longest physics substep; keeps fast balls from tunnelling through objects. */
internal const val MaxPhysicsStepSeconds = 1f / 240f

/** Longest frame delta applied to the simulation, e.g. after returning from background. */
internal const val MaxFrameDeltaSeconds = 0.05f

/** Speed multiplier applied when the paddle meets the ball while moving toward it. */
internal const val PaddleHitSpeedBoost = 1.10f

/** Upper limit for a ball's speed as a fraction of the playfield width per second. */
internal const val MaxBallSpeedFraction = 0.60f

/** Minimum paddle speed, as a fraction of the field width per second, that boosts a hit. */
internal const val MinPaddleBoostSpeedFraction = 0.05f

/** Time constant (seconds) for the paddle velocity to fade after the last drag event. */
internal const val PaddleVelocityDecaySeconds = 0.12f

/** Drag interval assumed for the first drag event of a gesture, in seconds. */
internal const val DefaultDragDeltaSeconds = 1f / 60f

private const val MinPaddleVelocityPxPerSecond = 0.01f

/**
 * Immutable snapshot of the playfield.
 *
 * All coordinates are in playfield pixels, with the origin at the top-left
 * corner and y growing downwards. The state is pure Kotlin so the whole
 * simulation can be tested on the JVM without Android.
 */
internal data class GameState(
    val fieldWidth: Float,
    val fieldHeight: Float,
    val paddleVariant: PaddleVariant,
    val paddleBottomInset: Float,
    val paddleCenterFraction: Float,
    /** Horizontal paddle velocity in pixels per second; positive means moving right. */
    val paddleVelocityX: Float = 0f,
    val balls: List<Ball>,
    val blocks: List<GameBlock>,
    val lives: Int,
    val level: Int,
    val scores: Int,
    val status: GameStatus,
    val nextBallId: Long,
) {
    fun paddleGeometry(): PaddleGeometry = paddleVariant.geometry(
        fieldWidth = fieldWidth,
        fieldHeight = fieldHeight,
        centerFraction = paddleCenterFraction,
        bottomInset = paddleBottomInset,
    )

    /**
     * Speed of the fastest ball on the field as a whole percentage of the
     * playfield width per second. With several balls the HUD shows the fastest
     * one; with no balls it shows zero.
     */
    fun fastestBallSpeedPercent(): Int {
        if (fieldWidth <= 0f) return 0
        val fastestSpeed = balls.maxOfOrNull { it.speed } ?: 0f
        return ((fastestSpeed / fieldWidth) * 100f).roundToInt().coerceAtLeast(0)
    }
}

/**
 * Creates a fresh session with one classic ball resting on top of the centred
 * paddle. A non-positive [lives] value starts the session in [GameStatus.GAME_OVER].
 */
internal fun newGame(
    fieldWidth: Float,
    fieldHeight: Float,
    paddleVariant: PaddleVariant,
    paddleBottomInset: Float,
    lives: Int,
    level: Int,
    scores: Int,
    blocks: List<GameBlock> = defaultBlocks(fieldWidth, fieldHeight),
    ballType: BallType = BallType.Classic,
): GameState {
    val safeLives = lives.coerceAtLeast(0)
    val initial = GameState(
        fieldWidth = fieldWidth,
        fieldHeight = fieldHeight,
        paddleVariant = paddleVariant,
        paddleBottomInset = paddleBottomInset,
        paddleCenterFraction = 0.5f,
        balls = emptyList(),
        blocks = blocks,
        lives = safeLives,
        level = level,
        scores = scores,
        status = if (safeLives > 0) GameStatus.READY else GameStatus.GAME_OVER,
        nextBallId = 1L,
    )
    return if (safeLives > 0) initial.spawnBallOnPaddle(ballType) else initial
}

/**
 * Adds a ball resting on the middle of the paddle, ready to be launched.
 */
internal fun GameState.spawnBallOnPaddle(type: BallType = BallType.Classic): GameState {
    if (status == GameStatus.GAME_OVER) return this
    val paddle = paddleGeometry()
    val radius = type.radiusFor(paddle.height)
    val ball = Ball(
        id = nextBallId,
        type = type,
        x = paddle.centerX,
        y = paddle.top - radius,
        radius = radius,
        angleRadians = InitialLaunchAngleRadians,
        speed = type.launchSpeed(fieldWidth),
        attached = true,
    )
    return copy(balls = balls + ball, nextBallId = nextBallId + 1).withStatusFromBalls()
}

/**
 * Adds a flying (or attached) ball of [type] with its own angle and speed.
 * Used by multi-ball mechanics and tests; the ball keeps its own direction and
 * speed independently of every other ball.
 */
internal fun GameState.spawnBall(
    type: BallType,
    x: Float,
    y: Float,
    angleRadians: Float,
    speed: Float = type.launchSpeed(fieldWidth),
    attached: Boolean = false,
): GameState {
    if (status == GameStatus.GAME_OVER) return this
    val radius = type.radiusFor(paddleGeometry().height)
    val ball = Ball(
        id = nextBallId,
        type = type,
        x = x,
        y = y,
        radius = radius,
        angleRadians = normalizeAngle(angleRadians),
        speed = speed,
        attached = attached,
    )
    return copy(balls = balls + ball, nextBallId = nextBallId + 1).withStatusFromBalls()
}

/**
 * Launches every ball that is currently resting on the paddle. Each ball keeps
 * the angle and speed it was spawned with (the initial ball flies up-right at
 * 45 degrees with speed 25% of the playfield width per second).
 */
internal fun GameState.launchBalls(): GameState {
    if (status == GameStatus.GAME_OVER) return this
    if (balls.none { it.attached }) return this
    return copy(balls = balls.map { ball -> if (ball.attached) ball.copy(attached = false) else ball })
        .withStatusFromBalls()
}

/**
 * Moves the paddle by a horizontal drag and carries attached balls with it.
 * [deltaSeconds] is the time since the previous drag event; it is used to
 * estimate the paddle velocity, which in turn lets a hit on a paddle moving
 * toward the ball add speed to the ball.
 */
internal fun GameState.movePaddleByDrag(
    dragDeltaPx: Float,
    deltaSeconds: Float = DefaultDragDeltaSeconds,
): GameState {
    val oldCenter = paddleCenterFraction
    val newCenter = paddleVariant.moveCenter(
        currentCenterFraction = oldCenter,
        dragDeltaPx = dragDeltaPx,
        fieldWidthPx = fieldWidth,
    )
    val moved = withPaddleCenter(newCenter)
    val velocity = if (deltaSeconds.isFinite() && deltaSeconds > 0f && fieldWidth > 0f) {
        // Use the actually applied movement so pushing against a wall stops the paddle.
        (newCenter - oldCenter) * fieldWidth / deltaSeconds
    } else {
        0f
    }
    return moved.copy(paddleVelocityX = velocity)
}

/** Stops the paddle immediately, e.g. when the finger lifts off the screen. */
internal fun GameState.stopPaddle(): GameState =
    if (paddleVelocityX == 0f) this else copy(paddleVelocityX = 0f)

/** Sets the paddle centre (as a fraction of the field width) and clamps it to the walls. */
internal fun GameState.withPaddleCenter(centerFraction: Float): GameState {
    val clamped = paddleVariant.clampCenter(centerFraction)
    if (clamped == paddleCenterFraction) return this
    val paddle = paddleVariant.geometry(fieldWidth, fieldHeight, clamped, paddleBottomInset)
    return copy(
        paddleCenterFraction = clamped,
        balls = balls.map { ball ->
            if (ball.attached) {
                ball.copy(x = paddle.centerX, y = paddle.top - ball.radius)
            } else {
                ball
            }
        },
    )
}

/**
 * Advances the simulation by [deltaSeconds]. The time is split into small
 * substeps so collisions stay reliable even after a long frame or a large test
 * step. Stops early as soon as the session leaves [GameStatus.PLAYING].
 */
internal fun GameState.advance(deltaSeconds: Float): GameState {
    if (status != GameStatus.PLAYING || !deltaSeconds.isFinite() || deltaSeconds <= 0f) return this
    val steps = ceil(deltaSeconds / MaxPhysicsStepSeconds).toInt().coerceAtLeast(1)
    val stepSeconds = deltaSeconds / steps
    var current = this
    repeat(steps) {
        current = current.advanceStep(stepSeconds)
        if (current.status != GameStatus.PLAYING) return current
    }
    return current
}

private fun GameState.advanceStep(dt: Float): GameState {
    val paddle = paddleGeometry()
    val surviving = ArrayList<Ball>(balls.size)
    for (ball in balls) {
        if (ball.attached) {
            surviving += ball
        } else {
            val moved = stepBall(ball, dt, paddle, paddleVelocityX)
            if (moved != null) surviving += moved
        }
    }
    val nextPaddleVelocity = decayPaddleVelocity(paddleVelocityX, dt)

    if (surviving.isEmpty()) {
        // The last ball left the field: lose a life and either put a fresh ball
        // on the paddle or end the game.
        val remainingLives = (lives - 1).coerceAtLeast(0)
        val afterLoss = copy(
            balls = emptyList(),
            lives = remainingLives,
            paddleVelocityX = 0f,
        )
        return if (remainingLives > 0) {
            afterLoss.spawnBallOnPaddle()
        } else {
            afterLoss.copy(status = GameStatus.GAME_OVER)
        }
    }

    return copy(balls = surviving, paddleVelocityX = nextPaddleVelocity).withStatusFromBalls()
}

private fun decayPaddleVelocity(velocityX: Float, dt: Float): Float {
    if (velocityX == 0f) return 0f
    val decayed = velocityX * exp(-dt / PaddleVelocityDecaySeconds)
    return if (abs(decayed) < MinPaddleVelocityPxPerSecond) 0f else decayed
}

private fun GameState.stepBall(
    ball: Ball,
    dt: Float,
    paddle: PaddleGeometry,
    paddleVelocityX: Float,
): Ball? {
    var current = ball.copy(
        x = ball.x + ball.velocityX * dt,
        y = ball.y + ball.velocityY * dt,
    )

    // Once the ball's centre is below the paddle it has left the playfield.
    if (current.y > paddle.bottom) return null

    current = current.resolveWalls(fieldWidth, fieldHeight)
    for (block in blocks) {
        current = current.resolveBlock(block)
    }
    current = current.resolvePaddle(paddle, paddleVelocityX, fieldWidth)

    if (current.y > paddle.bottom) return null
    return current
}

private fun GameState.withStatusFromBalls(): GameState {
    val nextStatus = when {
        lives <= 0 -> GameStatus.GAME_OVER
        balls.any { !it.attached } -> GameStatus.PLAYING
        else -> GameStatus.READY
    }
    return if (nextStatus == status) this else copy(status = nextStatus)
}

private fun Ball.resolveWalls(fieldWidth: Float, fieldHeight: Float): Ball {
    var result = this

    if (result.x - result.radius < 0f) {
        val reflect = result.velocityX < 0f
        result = result.copy(
            x = result.radius,
            angleRadians = if (reflect) {
                normalizeAngle(PI.toFloat() - result.angleRadians)
            } else {
                result.angleRadians
            },
        )
    } else if (result.x + result.radius > fieldWidth) {
        val reflect = result.velocityX > 0f
        result = result.copy(
            x = fieldWidth - result.radius,
            angleRadians = if (reflect) {
                normalizeAngle(PI.toFloat() - result.angleRadians)
            } else {
                result.angleRadians
            },
        )
    }

    if (result.y - result.radius < 0f) {
        val reflect = result.velocityY < 0f
        result = result.copy(
            y = result.radius,
            angleRadians = if (reflect) {
                normalizeAngle(-result.angleRadians)
            } else {
                result.angleRadians
            },
        )
    }

    return result
}

private fun Ball.resolveBlock(block: GameBlock): Ball {
    if (x + radius < block.left || x - radius > block.right ||
        y + radius < block.top || y - radius > block.bottom
    ) {
        return this
    }

    val closestX = x.coerceIn(block.left, block.right)
    val closestY = y.coerceIn(block.top, block.bottom)
    val dx = x - closestX
    val dy = y - closestY
    val distSq = dx * dx + dy * dy
    if (distSq >= radius * radius) return this

    if (distSq > 0f) {
        // Ball centre is outside the block: push out along the contact normal.
        val dist = sqrt(distSq)
        val nx = dx / dist
        val ny = dy / dist
        val penetration = radius - dist
        val pushed = copy(x = x + nx * penetration, y = y + ny * penetration)
        val approaching = velocityX * nx + velocityY * ny < 0f
        return if (approaching) {
            pushed.copy(angleRadians = reflectVelocity(angleRadians, nx, ny))
        } else {
            pushed
        }
    }

    // Ball centre is inside the block: push out through the nearest face.
    val leftPenetration = x - block.left
    val rightPenetration = block.right - x
    val topPenetration = y - block.top
    val bottomPenetration = block.bottom - y
    val minPenetration = minOf(leftPenetration, rightPenetration, topPenetration, bottomPenetration)
    return when (minPenetration) {
        leftPenetration -> copy(
            x = block.left - radius,
            angleRadians = normalizeAngle(PI.toFloat() - angleRadians),
        )

        rightPenetration -> copy(
            x = block.right + radius,
            angleRadians = normalizeAngle(PI.toFloat() - angleRadians),
        )

        topPenetration -> copy(
            y = block.top - radius,
            angleRadians = normalizeAngle(-angleRadians),
        )

        else -> copy(
            y = block.bottom + radius,
            angleRadians = normalizeAngle(-angleRadians),
        )
    }
}

/**
 * Collides the ball with the paddle's rounded rectangle. The paddle is treated
 * as an inner rectangle inflated by its corner radius, so a hit on the flat top
 * reflects the ball like a horizontal wall, while a hit on a rounded corner
 * reflects it around the corner normal and changes the angle accordingly.
 *
 * If the paddle was moving toward the ball at the moment of impact, the ball
 * also gains speed (see [speedAfterPaddleHit]).
 */
private fun Ball.resolvePaddle(
    paddle: PaddleGeometry,
    paddleVelocityX: Float,
    fieldWidth: Float,
): Ball {
    val corner = paddle.cornerRadius
    val innerLeft = paddle.left + corner
    val innerRight = paddle.right - corner
    val innerTop = paddle.top + corner
    val innerBottom = paddle.bottom - corner

    val closestX = x.coerceIn(innerLeft, innerRight)
    val closestY = y.coerceIn(innerTop, innerBottom)
    val dx = x - closestX
    val dy = y - closestY
    val distSq = dx * dx + dy * dy
    val contactDistance = corner + radius
    if (distSq >= contactDistance * contactDistance) return this

    if (distSq <= 0f) {
        // Deep overlap (should not happen with sub-stepping): push out through the top.
        val pushed = copy(y = paddle.top - radius)
        return if (velocityY > 0f) {
            pushed.copy(
                angleRadians = normalizeAngle(-angleRadians),
                speed = speedAfterPaddleHit(paddle, paddleVelocityX, fieldWidth),
            )
        } else {
            pushed
        }
    }

    val dist = sqrt(distSq)
    val nx = dx / dist
    val ny = dy / dist
    val penetration = contactDistance - dist
    val pushed = copy(x = x + nx * penetration, y = y + ny * penetration)
    val approaching = velocityX * nx + velocityY * ny < 0f
    return if (approaching) {
        pushed.copy(
            angleRadians = reflectVelocity(angleRadians, nx, ny),
            speed = speedAfterPaddleHit(paddle, paddleVelocityX, fieldWidth),
        )
    } else {
        pushed
    }
}

/**
 * Speed after a paddle hit. When the paddle moves toward the ball (its
 * horizontal velocity points to the side of the paddle where the ball is) and
 * is fast enough, the ball gains [PaddleHitSpeedBoost], capped at
 * [MaxBallSpeedFraction] of the field width per second. A ball that is already
 * faster than the cap keeps its speed.
 */
private fun Ball.speedAfterPaddleHit(
    paddle: PaddleGeometry,
    paddleVelocityX: Float,
    fieldWidth: Float,
): Float {
    val offsetFromPaddleCentre = x - paddle.centerX
    val paddleMovesTowardBall = offsetFromPaddleCentre * paddleVelocityX > 0f
    val minPaddleSpeed = fieldWidth * MinPaddleBoostSpeedFraction
    if (!paddleMovesTowardBall || abs(paddleVelocityX) < minPaddleSpeed) return speed
    val maxSpeed = fieldWidth * MaxBallSpeedFraction
    return (speed * PaddleHitSpeedBoost).coerceAtMost(maxOf(speed, maxSpeed))
}

/** Reflects a unit velocity at [angleRadians] about the unit normal (normalX, normalY). */
internal fun reflectVelocity(angleRadians: Float, normalX: Float, normalY: Float): Float {
    val vx = cos(angleRadians)
    val vy = sin(angleRadians)
    val dot = vx * normalX + vy * normalY
    val reflectedX = vx - 2f * dot * normalX
    val reflectedY = vy - 2f * dot * normalY
    return normalizeAngle(atan2(reflectedY, reflectedX))
}

/** Wraps an angle into (-pi, pi]. */
internal fun normalizeAngle(radians: Float): Float {
    val pi = PI.toFloat()
    val twoPi = pi * 2f
    var angle = (radians + pi) % twoPi
    if (angle <= 0f) angle += twoPi
    return angle - pi
}
