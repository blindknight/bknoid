package com.bknoid.app.ui.theme

import android.graphics.LinearGradient
import android.graphics.Shader
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.toArgb

/**
 * Blue and silver palette of the BKNoid wordmark. Interactive controls reuse
 * it so enabled controls share the look of the splash screen.
 */
internal val MetallicColors = listOf(
    Color(0xFF8CA0B8), // steel silver
    Color(0xFFD4DFEC), // silver
    Color(0xFFFAFCFF), // bright silver
    Color(0xFF9BD9FF), // ice blue
    Color(0xFF3E9BFF), // electric blue
    Color(0xFF1E63DB), // cobalt blue
    Color(0xFF6D8FBA), // blue steel
    Color(0xFFCBD8E8), // pale silver
    Color(0xFFF1F6FC), // bright silver
    Color(0xFF8CA0B8), // loop back to steel silver
)

internal val MetallicStops = floatArrayOf(
    0f, 0.11f, 0.22f, 0.33f, 0.44f, 0.56f, 0.67f, 0.79f, 0.90f, 1f,
)

/** Width of one full palette cycle, in text widths. */
internal const val MetallicLoopFactor = 1.55f

internal val MetallicColorInts = MetallicColors.map { it.toArgb() }.toIntArray()

/** Converts a color to its luminance-matched gray and optionally dims it. */
internal fun Color.toGrayscale(dim: Float = 1f): Color {
    val luminance = (0.2126f * red + 0.7152f * green + 0.0722f * blue).coerceIn(0f, 1f)
    val value = (luminance * dim).coerceIn(0f, 1f)
    return Color(value, value, value, alpha)
}

internal fun grayscaleColorInts(colors: List<Color>, dim: Float): IntArray =
    colors.map { it.toGrayscale(dim).toArgb() }.toIntArray()

/**
 * Horizontally tiling gradient whose phase loops 0..1. At phase 1 the pattern
 * is shifted by exactly one period, so restarting the animation is seamless.
 */
internal class FlowingGradientBrush(
    private val phase: Float,
    private val colors: IntArray = MetallicColorInts,
    private val stops: FloatArray = MetallicStops,
    private val loopFactor: Float = MetallicLoopFactor,
) : ShaderBrush() {

    override fun createShader(size: Size): Shader {
        val textWidth = size.width.coerceAtLeast(1f)
        val period = textWidth * loopFactor
        val shift = phase * period

        // The gradient spans one period ending at `shift`; REPEAT carries the
        // pattern across the whole width in both directions.
        return LinearGradient(
            shift - period,
            0f,
            shift,
            0f,
            colors,
            stops,
            Shader.TileMode.REPEAT,
        )
    }
}
