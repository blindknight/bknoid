package com.bknoid.app.ui.game

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bknoid.app.R
import com.bknoid.app.localization.EnglishStrings
import com.bknoid.app.localization.LocalAppStrings
import com.bknoid.app.localization.RussianStrings
import com.bknoid.app.ui.theme.BKNoidTheme
import com.bknoid.app.ui.theme.CobaltBlue
import com.bknoid.app.ui.theme.ElectricBlue
import com.bknoid.app.ui.theme.FlowingGradientBrush
import com.bknoid.app.ui.theme.IceBlue
import com.bknoid.app.ui.theme.OrbitronFamily
import com.bknoid.app.ui.theme.PureBlack
import com.bknoid.app.ui.theme.Silver
import com.bknoid.app.ui.theme.SilverLight
import com.bknoid.app.ui.theme.SilverSteel

object BKNoidGameTestTags {
    const val HUD = "bknoid_game_hud"
    const val PLAYFIELD = "bknoid_game_playfield"
}

private const val DefaultLevel = 1
private const val DefaultLives = 3
private const val DefaultScores = 0

// Open-bottomed "upside-down glass": rounded top and straight vertical walls.
// The lower edge has no wall and no rounding, so the paddle will sit at the
// open mouth of the glass.
private val PlayfieldTopCornerRadius = 12.dp
private val PlayfieldShape = RoundedCornerShape(
    topStart = PlayfieldTopCornerRadius,
    topEnd = PlayfieldTopCornerRadius,
    bottomStart = 0.dp,
    bottomEnd = 0.dp,
)

private val ScreenHorizontalPadding = 16.dp
private val HudHeight = 76.dp
private val HudTopPadding = 4.dp
private val PlayfieldTopSpacing = 8.dp
private val PlayfieldBottomPadding = 16.dp
private val FieldBorderWidth = 1.5.dp
private val HudLabelGlowRadius = 7.dp

// Same cadence as the wordmark and buttons so the HUD belongs to the title screen.
private const val GradientFlowDurationMs = 5_200
private const val GlowPulseDurationMs = 2_300

private val HudLabelFontSize = 11.dp
private val HudLabelLineHeight = 13.dp
private val HudLabelLetterSpacing = 1.2.dp
private val HudValueFontSize = 21.dp
private val HudValueLineHeight = 24.dp
private val HudValueLetterSpacing = 1.dp

private val HudBaseStyle = TextStyle(
    fontFamily = OrbitronFamily,
    fontWeight = FontWeight.Black,
    textAlign = TextAlign.Center,
    color = Color.Unspecified,
)

private val HudDividerBrush = Brush.verticalGradient(
    colors = listOf(
        Color.Transparent,
        SilverSteel.copy(alpha = 0.55f),
        ElectricBlue.copy(alpha = 0.65f),
        Color.Transparent,
    ),
)

private val HudBottomRuleBrush = Brush.horizontalGradient(
    0f to Color.Transparent,
    0.18f to SilverSteel.copy(alpha = 0.35f),
    0.5f to IceBlue.copy(alpha = 0.7f),
    0.82f to SilverSteel.copy(alpha = 0.35f),
    1f to Color.Transparent,
)

private val PlayfieldFallbackColor = Color(0xFF02050B)

// The photograph is already dark; the scrims tone it down further and pull it
// towards the blue-silver palette so future game objects stand out clearly.
private val PlayfieldDimBrush = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.32f),
    0.48f to Color(0xFF030B1A).copy(alpha = 0.22f),
    1f to Color.Black.copy(alpha = 0.46f),
)

private val PlayfieldTintBrush = Brush.linearGradient(
    0f to CobaltBlue.copy(alpha = 0.20f),
    0.5f to Color(0xFF071326).copy(alpha = 0.08f),
    1f to ElectricBlue.copy(alpha = 0.14f),
)

private val PlayfieldSheenBrush = Brush.linearGradient(
    0f to IceBlue.copy(alpha = 0.07f),
    0.3f to SilverLight.copy(alpha = 0.025f),
    0.52f to Color.Transparent,
    1f to Color.Transparent,
)

private val PlayfieldFrameBrush = Brush.linearGradient(
    0f to SilverSteel,
    0.18f to SilverLight,
    0.36f to ElectricBlue,
    0.55f to Color(0xFF192F4D),
    0.72f to IceBlue,
    0.88f to Silver,
    1f to CobaltBlue,
)

/**
 * Arcade playfield draft: a black HUD with Level / Lives / Scores on top and a
 * large open-bottomed playfield with vertical walls filled with a dimmed
 * starry sky photo below.
 *
 * Bricks, the ball and the paddle are intentionally not drawn yet. Any tap on
 * the playfield calls [onExit] so the caller can return to the title screen;
 * the HUD is not clickable. [level], [lives] and [scores] are placeholder
 * values ready to be wired to real game state later.
 */
@Composable
fun BKNoidGameScreen(
    modifier: Modifier = Modifier,
    onExit: () -> Unit = {},
    level: Int = DefaultLevel,
    lives: Int = DefaultLives,
    scores: Int = DefaultScores,
) {
    val strings = LocalAppStrings.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = ScreenHorizontalPadding),
    ) {
        GameHud(
            levelLabel = strings.hudLevel,
            livesLabel = strings.hudLives,
            scoresLabel = strings.hudScores,
            level = level,
            lives = lives,
            scores = scores,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(HudBottomRuleBrush),
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = PlayfieldTopSpacing, bottom = PlayfieldBottomPadding),
        ) {
            GamePlayfield(
                fieldDescription = strings.gameFieldDescription,
                returnActionDescription = strings.gameFieldReturnAction,
                onExit = onExit,
            )
        }
    }
}

@Composable
private fun GameHud(
    levelLabel: String,
    livesLabel: String,
    scoresLabel: String,
    level: Int,
    lives: Int,
    scores: Int,
    modifier: Modifier = Modifier,
) {
    // Animation state lives inside the HUD so only the HUD, not the starfield
    // playfield, recomposes on every animation frame.
    val motion = rememberHudMotion()
    val metallicBrush = remember(motion.gradientPhase) {
        FlowingGradientBrush(phase = motion.gradientPhase)
    }

    // The HUD is part of the game canvas: like the wordmark, its type is sized
    // in dp rather than system font scale so all three counters always fit.
    val density = LocalDensity.current
    val labelStyle = with(density) {
        HudBaseStyle.copy(
            fontSize = HudLabelFontSize.toSp(),
            lineHeight = HudLabelLineHeight.toSp(),
            letterSpacing = HudLabelLetterSpacing.toSp(),
        )
    }
    val valueStyle = with(density) {
        HudBaseStyle.copy(
            fontSize = HudValueFontSize.toSp(),
            lineHeight = HudValueLineHeight.toSp(),
            letterSpacing = HudValueLetterSpacing.toSp(),
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(HudHeight)
            .padding(top = HudTopPadding)
            .testTag(BKNoidGameTestTags.HUD),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HudItem(
            label = levelLabel,
            value = formatHudNumber(level, digits = 2),
            labelStyle = labelStyle,
            valueStyle = valueStyle,
            brush = metallicBrush,
            glowPulse = motion.glowPulse,
            modifier = Modifier.weight(1f),
        )
        HudDivider()
        HudItem(
            label = livesLabel,
            value = formatHudNumber(lives, digits = 2),
            labelStyle = labelStyle,
            valueStyle = valueStyle,
            brush = metallicBrush,
            glowPulse = motion.glowPulse,
            modifier = Modifier.weight(1f),
        )
        HudDivider()
        HudItem(
            label = scoresLabel,
            value = formatHudNumber(scores, digits = 6),
            labelStyle = labelStyle,
            valueStyle = valueStyle,
            brush = metallicBrush,
            glowPulse = motion.glowPulse,
            modifier = Modifier.weight(1f),
        )
    }
}

private data class HudMotion(
    val gradientPhase: Float,
    val glowPulse: Float,
)

@Composable
private fun rememberHudMotion(): HudMotion {
    val transition = rememberInfiniteTransition(label = "bknoid_hud")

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
        label = "hud_gradient_phase",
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
        label = "hud_glow_pulse",
    )

    return HudMotion(
        gradientPhase = gradientPhase,
        glowPulse = glowPulse,
    )
}

private fun formatHudNumber(value: Int, digits: Int): String =
    value.coerceAtLeast(0).toString().padStart(digits, '0')

@Composable
private fun HudItem(
    label: String,
    value: String,
    labelStyle: TextStyle,
    valueStyle: TextStyle,
    brush: Brush,
    glowPulse: Float,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            // Soft blue halo behind the caption, matching the button labels.
            BasicText(
                text = label,
                modifier = Modifier
                    .blur(radius = HudLabelGlowRadius, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                    .alpha(glowPulse * 0.75f)
                    .clearAndSetSemantics {},
                style = labelStyle.copy(color = ElectricBlue),
                maxLines = 1,
                softWrap = false,
            )
            BasicText(
                text = label,
                style = labelStyle.copy(brush = brush),
                maxLines = 1,
                softWrap = false,
            )
        }
        BasicText(
            text = value,
            style = valueStyle.copy(brush = brush),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun HudDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(32.dp)
            .background(HudDividerBrush),
    )
}

@Composable
private fun GamePlayfield(
    fieldDescription: String,
    returnActionDescription: String,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind { drawPlayfieldAura() },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag(BKNoidGameTestTags.PLAYFIELD)
                .clip(PlayfieldShape)
                .background(PlayfieldFallbackColor)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = returnActionDescription,
                    onClick = onExit,
                )
                .semantics { contentDescription = fieldDescription },
        ) {
            Image(
                painter = painterResource(R.drawable.game_starfield),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PlayfieldDimBrush),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PlayfieldTintBrush),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PlayfieldSheenBrush),
            )

            // Metallic outline of the "upside-down glass": top and side walls
            // only, the bottom mouth stays open.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind { drawPlayfieldFrame() },
            )
        }
    }
}

/**
 * Path of the open glass outline: starts at the bottom-left mouth, runs up the
 * left wall, around the rounded top and down the right wall to the bottom-right
 * mouth. There is intentionally no segment along the bottom.
 */
private fun DrawScope.createOpenGlassPath(inset: Float): Path {
    val corner = (PlayfieldTopCornerRadius.toPx() - inset).coerceAtLeast(0f)
    val left = inset
    val top = inset
    val right = size.width - inset
    val bottom = size.height
    return Path().apply {
        moveTo(left, bottom)
        lineTo(left, top + corner)
        quadraticTo(left, top, left + corner, top)
        lineTo(right - corner, top)
        quadraticTo(right, top, right, top + corner)
        lineTo(right, bottom)
    }
}

private fun DrawScope.drawPlayfieldFrame() {
    val strokeWidth = FieldBorderWidth.toPx()
    drawPath(
        path = createOpenGlassPath(inset = strokeWidth / 2f),
        brush = PlayfieldFrameBrush,
        style = Stroke(width = strokeWidth),
    )
}

private fun DrawScope.drawPlayfieldAura() {
    val path = createOpenGlassPath(inset = 0f)
    drawPath(
        path = path,
        color = ElectricBlue.copy(alpha = 0.10f),
        style = Stroke(width = 9.dp.toPx()),
    )
    drawPath(
        path = path,
        color = IceBlue.copy(alpha = 0.10f),
        style = Stroke(width = 4.5.dp.toPx()),
    )
    drawPath(
        path = path,
        color = ElectricBlue.copy(alpha = 0.16f),
        style = Stroke(width = 2.dp.toPx()),
    )
}

@Preview(
    name = "BKNoid game screen — English",
    widthDp = 360,
    heightDp = 800,
    showBackground = true,
    backgroundColor = 0xFF000000,
)
@Composable
private fun BKNoidGameScreenEnPreview() {
    BKNoidTheme {
        CompositionLocalProvider(LocalAppStrings provides EnglishStrings) {
            BKNoidGameScreen()
        }
    }
}

@Preview(
    name = "BKNoid game screen — Russian",
    widthDp = 360,
    heightDp = 800,
    showBackground = true,
    backgroundColor = 0xFF000000,
)
@Composable
private fun BKNoidGameScreenRuPreview() {
    BKNoidTheme {
        CompositionLocalProvider(LocalAppStrings provides RussianStrings) {
            BKNoidGameScreen()
        }
    }
}
