package com.bknoid.app.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bknoid.app.ui.theme.BKNoidTheme
import com.bknoid.app.ui.theme.PureBlack
import com.bknoid.app.ui.theme.Silver

/**
 * Visual variant of the player's paddle.
 *
 * A variant defines both its proportions and its face: [widthFraction] and
 * [heightFraction] are fractions of the playfield width and height, so the
 * paddle scales together with the "glass" on any screen. [cornerRadiusRatio]
 * is the corner radius as a share of the paddle height and is used both for
 * drawing and for the rounded-corner bounce. To add a new paddle, add a
 * subtype here and a matching branch in [BKNoidPaddle].
 */
sealed interface PaddleVariant {
    val widthFraction: Float
    val heightFraction: Float
    val cornerRadiusRatio: Float

    /** Base paddle: a silver rounded rectangle. */
    data object Classic : PaddleVariant {
        override val widthFraction: Float = 1f / 5f
        override val heightFraction: Float = 1f / 30f
        override val cornerRadiusRatio: Float = 0.28f
    }
}

/**
 * Renders [variant] inside the bounds supplied by [modifier]. The caller owns
 * the paddle's size and position; the variant only draws its face.
 */
@Composable
fun BKNoidPaddle(
    variant: PaddleVariant,
    modifier: Modifier = Modifier,
) {
    when (variant) {
        PaddleVariant.Classic -> ClassicPaddleFace(
            cornerRadiusRatio = variant.cornerRadiusRatio,
            modifier = modifier,
        )
    }
}

@Composable
private fun ClassicPaddleFace(
    cornerRadiusRatio: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        // Silver matches the second shade of the metallic button palette.
        drawRoundRect(
            color = Silver,
            cornerRadius = CornerRadius(size.height * cornerRadiusRatio),
        )
    }
}

/** Axis-aligned bounds and corner radius of a paddle in playfield pixels. */
internal data class PaddleGeometry(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val cornerRadius: Float,
) {
    val centerX: Float get() = (left + right) / 2f
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

/**
 * Computes the paddle's bounds for a playfield of [fieldWidth] x [fieldHeight]
 * pixels. The paddle is centred at [centerFraction] of the width (clamped to
 * the glass walls) and sits [bottomInset] pixels above the open bottom.
 */
internal fun PaddleVariant.geometry(
    fieldWidth: Float,
    fieldHeight: Float,
    centerFraction: Float,
    bottomInset: Float,
): PaddleGeometry {
    val width = fieldWidth * widthFraction
    val height = fieldHeight * heightFraction
    val centerX = clampCenter(centerFraction) * fieldWidth
    val left = centerX - width / 2f
    val top = fieldHeight - height - bottomInset
    val corner = minOf(height * cornerRadiusRatio.coerceIn(0f, 0.5f), width / 2f)
    return PaddleGeometry(
        left = left,
        top = top,
        right = left + width,
        bottom = top + height,
        cornerRadius = corner,
    )
}

/**
 * Clamps the paddle centre, expressed as a fraction of the playfield width, so
 * that the whole paddle stays between the glass walls.
 */
internal fun PaddleVariant.clampCenter(centerFraction: Float): Float {
    val halfWidth = (widthFraction / 2f).coerceIn(0f, 0.5f)
    return centerFraction.coerceIn(halfWidth, 1f - halfWidth)
}

/**
 * Shifts the paddle centre by a horizontal [dragDeltaPx] across a playfield
 * that is [fieldWidthPx] wide, keeping the paddle inside the glass.
 */
internal fun PaddleVariant.moveCenter(
    currentCenterFraction: Float,
    dragDeltaPx: Float,
    fieldWidthPx: Float,
): Float {
    if (fieldWidthPx <= 0f) return clampCenter(currentCenterFraction)
    return clampCenter(currentCenterFraction + dragDeltaPx / fieldWidthPx)
}

@Preview(
    name = "BKNoid paddle — classic",
    widthDp = 200,
    heightDp = 100,
    showBackground = true,
    backgroundColor = 0xFF000000,
)
@Composable
private fun ClassicPaddlePreview() {
    BKNoidTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PureBlack),
            contentAlignment = Alignment.Center,
        ) {
            BKNoidPaddle(
                variant = PaddleVariant.Classic,
                modifier = Modifier.size(width = 120.dp, height = 24.dp),
            )
        }
    }
}
