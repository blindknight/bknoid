package com.bknoid.app.ui.game

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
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
 * 45 degrees with speed 15% of the playfield width per second).
 */
internal fun GameState.launchBalls(): GameState {
    if (status == GameStatus.GAME_OVER) return this
    if (balls.none { it.attached }) return this
    return copy(balls = balls.map { ball -> if (ball.attached) ball.copy(attached = false) else ball })
        .withStatusFromBalls()
}

/** Moves the paddle by a horizontal drag and carries attached balls with it. */
internal fun GameState.movePaddleByDrag(dragDeltaPx: Float): GameState {
    val newCenter = paddleVariant.moveCenter(
        currentCenterFraction = paddleCenterFraction,
        dragDeltaPx = dragDeltaPx,
        fieldWidthPx = fieldWidth,
    )
    return withPaddleCenter(newCenter)
}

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
            val moved = stepBall(ball, dt, paddle)
            if (moved != null) surviving += moved
        }
    }

    if (surviving.isEmpty()) {
        // The last ball left the field: lose a life and either put a fresh ball
        // on the paddle or end the game.
        val remainingLives = (lives - 1).coerceAtLeast(0)
        val afterLoss = copy(balls = emptyList(), lives = remainingLives)
        return if (remainingLives > 0) {
            afterLoss.spawnBallOnPaddle()
        } else {
            afterLoss.copy(status = GameStatus.GAME_OVER)
        }
    }

    return copy(balls = surviving).withStatusFromBalls()
}

private fun GameState.stepBall(ball: Ball, dt: Float, paddle: PaddleGeometry): Ball? {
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
    current = current.resolvePaddle(paddle)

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
 */
private fun Ball.resolvePaddle(paddle: PaddleGeometry): Ball {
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
            pushed.copy(angleRadians = normalizeAngle(-angleRadians))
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
        pushed.copy(angleRadians = reflectVelocity(angleRadians, nx, ny))
    } else {
        pushed
    }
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
