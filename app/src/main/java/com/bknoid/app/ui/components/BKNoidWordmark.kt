package com.bknoid.app.ui.components

import android.graphics.LinearGradient
import android.graphics.Shader
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.bknoid.app.R
import com.bknoid.app.ui.theme.ElectricBlue
import com.bknoid.app.ui.theme.FlowingGradientBrush
import com.bknoid.app.ui.theme.OrbitronFamily

private const val LetterSpacingRatio = 0.035f

private const val GradientFlowDurationMs = 5_200
private const val GlintCycleDurationMs = 3_900
private const val GlowPulseDurationMs = 2_300
internal const val SheenBandWidthFactor = 0.34f

/**
 * The BKNoid wordmark: Orbitron Black letters filled with a flowing blue and
 * silver metallic gradient, a moving specular sheen and a soft blue glow.
 *
 * The wordmark is a logo, so callers size it in density-independent units
 * (compensated for font scale) and pass the matching glow radius.
 */
@Composable
fun BKNoidWordmark(
    fontSize: TextUnit,
    glowRadius: Dp,
    modifier: Modifier = Modifier,
) {
    val wordmark = stringResource(R.string.app_name)
    val transition = rememberInfiniteTransition(label = "bknoid_wordmark")

    // Slowly slides the blue/silver gradient across the letters. The gradient
    // tiles seamlessly, so the jump from 1 back to 0 is invisible.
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

    // A narrow white-silver glint sweeps left to right, then rests off-screen
    // before the next pass.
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

    val gradientBrush = remember(gradientPhase) {
        FlowingGradientBrush(phase = gradientPhase)
    }
    val glintBrush = remember(glintPhase) {
        SpecularSweepBrush(position = glintPhase)
    }

    val baseStyle = TextStyle(
        fontFamily = OrbitronFamily,
        fontWeight = FontWeight.Black,
        fontSize = fontSize,
        lineHeight = (fontSize.value * 1.16f).sp,
        letterSpacing = (fontSize.value * LetterSpacingRatio).sp,
        color = Color.Unspecified,
    )
    val glowStyle = baseStyle.copy(color = ElectricBlue)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        // Soft blue halo behind the word. RenderEffect blur is applied on
        // Android 12+; older versions simply draw the crisp blue underlay.
        BasicText(
            text = wordmark,
            modifier = Modifier
                .blur(radius = glowRadius, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                .alpha(glowPulse)
                .clearAndSetSemantics {},
            style = glowStyle,
            maxLines = 1,
            softWrap = false,
        )

        // Base metallic gradient (blue and silver).
        BasicText(
            text = wordmark,
            style = baseStyle.copy(brush = gradientBrush),
            maxLines = 1,
            softWrap = false,
        )

        // Moving specular sheen on top of the gradient.
        BasicText(
            text = wordmark,
            modifier = Modifier.clearAndSetSemantics {},
            style = baseStyle.copy(brush = glintBrush),
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** A soft white/silver highlight band sweeping across a metallic surface. */
internal class SpecularSweepBrush(
    private val position: Float,
    private val bandWidthFactor: Float = SheenBandWidthFactor,
) : ShaderBrush() {

    override fun createShader(size: Size): Shader {
        val textWidth = size.width.coerceAtLeast(1f)
        val bandWidth = (textWidth * bandWidthFactor).coerceAtLeast(1f)
        val bandCenter = textWidth * (-0.25f + 1.5f * position)
        val bandStart = bandCenter - bandWidth / 2f

        return LinearGradient(
            bandStart,
            0f,
            bandStart + bandWidth,
            0f,
            SheenColorInts,
            SheenStops,
            Shader.TileMode.CLAMP,
        )
    }
}

private val SheenColors = listOf(
    Color.Transparent,
    Color(0x4DFFFFFF),
    Color(0xE6FFFFFF),
    Color(0xFFFFFFFF),
    Color(0xE6DDEEFF),
    Color(0x4DFFFFFF),
    Color.Transparent,
)

private val SheenColorInts = SheenColors.map { it.toArgb() }.toIntArray()

private val SheenStops = floatArrayOf(0f, 0.24f, 0.42f, 0.5f, 0.58f, 0.76f, 1f)
