package com.bknoid.app.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bknoid.app.ui.theme.BKNoidTheme
import com.bknoid.app.ui.theme.CobaltBlue
import com.bknoid.app.ui.theme.ElectricBlue
import com.bknoid.app.ui.theme.IceBlue
import com.bknoid.app.ui.theme.PureBlack
import com.bknoid.app.ui.theme.Silver
import com.bknoid.app.ui.theme.SilverSteel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Family of a ball: its size relative to the classic ball (whose diameter
 * equals the paddle thickness) and its speed relative to the initial launch
 * speed.
 *
 * To add a new ball type, add a subtype here and a matching branch in
 * [ballColors] and [ballRimColor].
 */
sealed class BallType(
    val radiusScale: Float,
    val speedScale: Float,
) {
    /** Base ball: silver-gray, as thick as the paddle. */
    data object Classic : BallType(radiusScale = 1f, speedScale = 1f)

    /** Smaller, faster ball with an ice-blue face. */
    data object Swift : BallType(radiusScale = 0.8f, speedScale = 1.3f)

    /** Larger, slower ball with a dark steel-blue face. */
    data object Heavy : BallType(radiusScale = 1.25f, speedScale = 0.8f)
}

/** Initial launch speed as a fraction of the playfield width per second. */
internal const val InitialBallSpeedFraction = 0.25f

/** Up-right at 45 degrees; angles are measured from +x, negative points up. */
internal val InitialLaunchAngleRadians: Float = (-PI / 4.0).toFloat()

internal fun BallType.launchSpeed(fieldWidth: Float): Float =
    InitialBallSpeedFraction * fieldWidth * speedScale

internal fun BallType.radiusFor(paddleHeight: Float): Float =
    paddleHeight / 2f * radiusScale

/**
 * One ball instance on the playfield.
 *
 * [angleRadians] and [speed] (pixels per second) belong to the instance, so
 * every ball on the field can fly in its own direction and at its own speed.
 */
internal data class Ball(
    val id: Long,
    val type: BallType,
    val x: Float,
    val y: Float,
    val radius: Float,
    val angleRadians: Float,
    val speed: Float,
    val attached: Boolean = false,
) {
    val velocityX: Float get() = cos(angleRadians) * speed
    val velocityY: Float get() = sin(angleRadians) * speed
}

/**
 * Draws the face of a ball of [type] inside the bounds supplied by [modifier].
 * The caller owns the ball's size and position.
 */
@Composable
fun BKNoidBall(
    type: BallType,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        if (radius <= 0f) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        // Light centre fading to a dark rim gives the ball its silver volume.
        drawCircle(
            brush = Brush.radialGradient(
                colors = ballColors(type),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
        drawCircle(
            color = ballRimColor(type),
            radius = radius,
            center = center,
            style = Stroke(width = (radius * 0.08f).coerceAtLeast(1f)),
        )
    }
}

private fun ballColors(type: BallType): List<Color> = when (type) {
    BallType.Classic -> listOf(
        Color(0xFFF8FBFF),
        Silver,
        SilverSteel,
        Color(0xFF4F5E70),
    )

    BallType.Swift -> listOf(
        Color(0xFFF2FBFF),
        IceBlue,
        ElectricBlue,
        CobaltBlue,
    )

    BallType.Heavy -> listOf(
        Color(0xFFE4F2FF),
        Color(0xFF9DB9D6),
        Color(0xFF4A6B92),
        Color(0xFF1B2E47),
    )
}

private fun ballRimColor(type: BallType): Color = when (type) {
    BallType.Classic -> Color(0xFF3F4C5C).copy(alpha = 0.75f)
    BallType.Swift -> CobaltBlue.copy(alpha = 0.8f)
    BallType.Heavy -> Color(0xFF0E1B2C).copy(alpha = 0.85f)
}

@Preview(
    name = "BKNoid ball types",
    widthDp = 240,
    heightDp = 100,
    showBackground = true,
    backgroundColor = 0xFF000000,
)
@Composable
private fun BallTypesPreview() {
    BKNoidTheme {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(PureBlack),
            horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BKNoidBall(BallType.Classic, Modifier.size(56.dp))
            BKNoidBall(BallType.Swift, Modifier.size(45.dp))
            BKNoidBall(BallType.Heavy, Modifier.size(70.dp))
        }
    }
}
