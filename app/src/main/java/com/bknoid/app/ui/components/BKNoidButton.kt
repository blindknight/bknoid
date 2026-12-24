package com.bknoid.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bknoid.app.ui.theme.BKNoidTheme
import com.bknoid.app.ui.theme.ElectricBlue
import com.bknoid.app.ui.theme.FlowingGradientBrush
import com.bknoid.app.ui.theme.MetallicColors
import com.bknoid.app.ui.theme.MetallicStops
import com.bknoid.app.ui.theme.OrbitronFamily
import com.bknoid.app.ui.theme.PureBlack
import com.bknoid.app.ui.theme.grayscaleColorInts

private val ButtonCornerRadius = 14.dp
private val ButtonBorderWidth = 1.5.dp
private val ButtonHorizontalPadding = 16.dp
private val ButtonTextGlowRadius = 9.dp
private val ButtonPressScale = 0.97f

private const val ButtonLabelLetterSpacingRatio = 0.075f
private const val ButtonLabelLineHeightRatio = 1.08f

// Same cadence as the wordmark so the whole title screen moves together.
private const val GradientFlowDurationMs = 5_200
private const val GlintCycleDurationMs = 3_900
private const val GlowPulseDurationMs = 2_300

// Disabled controls keep the metallic gradient shape but drop it to muted
// grayscale values, losing the sheen, glow and motion.
private const val DisabledLabelDim = 0.62f
private const val DisabledBorderDim = 0.42f

private const val SurfaceSheenBandFactor = 0.32f
private const val SurfaceSheenAngleDegrees = -18f

private val EnabledSurfaceBrush = Brush.verticalGradient(
    0f to Color(0xFF0B1B34),
    0.55f to Color(0xFF030A16),
    1f to Color(0xFF000205),
)

private val DisabledSurfaceBrush = Brush.verticalGradient(
    0f to Color(0xFF151515),
    1f to Color(0xFF070707),
)

private val DisabledLabelColorInts = grayscaleColorInts(MetallicColors, DisabledLabelDim)
private val DisabledBorderColorInts = grayscaleColorInts(MetallicColors, DisabledBorderDim)

private val SurfaceSheenColors = listOf(
    Color.Transparent,
    Color.White.copy(alpha = 0.06f),
    Color.White.copy(alpha = 0.15f),
    Color(0x339BD9FF),
    Color.Transparent,
)

/**
 * Game menu button styled after the BKNoid wordmark.
 *
 * When [enabled], the button sits on a dark blue-black surface with a flowing
 * blue-silver border and label, a moving specular sheen, and a soft pulsing
 * blue glow. When disabled, the same gradients and surface are rendered in
 * muted grayscale without animation.
 */
@Composable
fun BKNoidButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fontSize: TextUnit = 18.sp,
    height: Dp = 56.dp,
) {
    val shape = RoundedCornerShape(ButtonCornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val motion = rememberButtonMotion(enabled)

    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) ButtonPressScale else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "button_press_scale",
    )

    val borderBrush = remember(enabled, motion.gradientPhase) {
        if (enabled) {
            FlowingGradientBrush(phase = motion.gradientPhase)
        } else {
            FlowingGradientBrush(
                phase = 0f,
                colors = DisabledBorderColorInts,
                stops = MetallicStops,
            )
        }
    }
    val labelBrush = remember(enabled, motion.gradientPhase) {
        if (enabled) {
            FlowingGradientBrush(phase = motion.gradientPhase)
        } else {
            FlowingGradientBrush(
                phase = 0f,
                colors = DisabledLabelColorInts,
                stops = MetallicStops,
            )
        }
    }
    val glintBrush = remember(motion.glintPhase) {
        SpecularSweepBrush(position = motion.glintPhase, bandWidthFactor = 0.42f)
    }

    val labelStyle = TextStyle(
        fontFamily = OrbitronFamily,
        fontWeight = FontWeight.Black,
        fontSize = fontSize,
        lineHeight = (fontSize.value * ButtonLabelLineHeightRatio).sp,
        letterSpacing = (fontSize.value * ButtonLabelLetterSpacingRatio).sp,
        color = Color.Unspecified,
    )

    Box(
        modifier = modifier
            .drawBehind {
                if (enabled) {
                    drawGlowHalo(alpha = motion.glowPulse * 0.6f)
                }
            }
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(if (enabled) EnabledSurfaceBrush else DisabledSurfaceBrush)
            .drawBehind {
                if (enabled) {
                    drawSurfaceSheen(position = motion.glintPhase)
                }
            }
            .border(width = ButtonBorderWidth, brush = borderBrush, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .height(height)
            .padding(horizontal = ButtonHorizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        if (enabled) {
            // Soft blue halo behind the label, like the wordmark glow.
            BasicText(
                text = text,
                modifier = Modifier
                    .blur(radius = ButtonTextGlowRadius, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                    .alpha(motion.glowPulse)
                    .clearAndSetSemantics {},
                style = labelStyle.copy(color = ElectricBlue),
                maxLines = 1,
                softWrap = false,
            )
        }

        // Base metallic label; this is the only text layer exposed to semantics.
        BasicText(
            text = text,
            style = labelStyle.copy(brush = labelBrush),
            maxLines = 1,
            softWrap = false,
        )

        if (enabled) {
            // Moving specular highlight sweeping across the letters.
            BasicText(
                text = text,
                modifier = Modifier.clearAndSetSemantics {},
                style = labelStyle.copy(brush = glintBrush),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

private data class ButtonMotion(
    val gradientPhase: Float,
    val glintPhase: Float,
    val glowPulse: Float,
)

@Composable
private fun rememberButtonMotion(enabled: Boolean): ButtonMotion {
    // Disabled buttons do not run any infinite animations.
    if (!enabled) return ButtonMotion(gradientPhase = 0f, glintPhase = 0f, glowPulse = 0f)

    val transition = rememberInfiniteTransition(label = "bknoid_button")

    val gradientPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = GradientFlowDurationMs,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "gradient_phase",
    )
    val glintPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = GlintCycleDurationMs
                0f at 0
                0f at 650
                1f at 2_500 using FastOutSlowInEasing
                1f at GlintCycleDurationMs
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "glint_phase",
    )
    val glowPulse by transition.animateFloat(
        initialValue = 0.24f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = GlowPulseDurationMs,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_pulse",
    )

    return ButtonMotion(
        gradientPhase = gradientPhase,
        glintPhase = glintPhase,
        glowPulse = glowPulse,
    )
}

/**
 * A few low-alpha rings just outside the border stand in for a soft glow on
 * every supported Android version (unlike RenderEffect blur, which needs 12+).
 */
private fun DrawScope.drawGlowHalo(alpha: Float) {
    val cornerRadius = ButtonCornerRadius.toPx()
    val strokeWidth = 1.6.dp.toPx()
    for (ring in 1..3) {
        val spread = ring * 1.1.dp.toPx()
        drawRoundRect(
            color = ElectricBlue.copy(alpha = (alpha / ring).coerceIn(0f, 1f)),
            topLeft = Offset(-spread, -spread),
            size = Size(size.width + spread * 2f, size.height + spread * 2f),
            cornerRadius = CornerRadius(cornerRadius + spread, cornerRadius + spread),
            style = Stroke(width = strokeWidth),
        )
    }
}

/** Diagonal white/ice-blue highlight band sliding across the button face. */
private fun DrawScope.drawSurfaceSheen(position: Float) {
    if (position <= 0f || position >= 1f) return

    val bandWidth = (size.width * SurfaceSheenBandFactor).coerceAtLeast(1f)
    val travel = size.width + bandWidth * 2.6f
    val bandCenter = -bandWidth * 1.3f + travel * position
    val bandStart = bandCenter - bandWidth / 2f

    val sheenBrush = Brush.horizontalGradient(
        colors = SurfaceSheenColors,
        startX = bandStart,
        endX = bandStart + bandWidth,
    )
    rotate(degrees = SurfaceSheenAngleDegrees) {
        drawRect(
            brush = sheenBrush,
            topLeft = Offset(0f, -size.height),
            size = Size(size.width, size.height * 3f),
        )
    }
}

@Preview(
    name = "BKNoid button — enabled and disabled",
    widthDp = 360,
    heightDp = 180,
    showBackground = true,
    backgroundColor = 0xFF000000,
)
@Composable
private fun BKNoidButtonPreview() {
    BKNoidTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PureBlack)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
            BKNoidButton(
                text = "Start",
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                enabled = true,
            )
            BKNoidButton(
                text = "Load",
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                enabled = false,
            )
        }
    }
}
