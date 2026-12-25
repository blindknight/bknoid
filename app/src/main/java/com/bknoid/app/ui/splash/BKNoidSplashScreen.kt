package com.bknoid.app.ui.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bknoid.app.localization.EnglishStrings
import com.bknoid.app.localization.LocalAppStrings
import com.bknoid.app.localization.RussianStrings
import com.bknoid.app.ui.components.BKNoidButton
import com.bknoid.app.ui.components.BKNoidWordmark
import com.bknoid.app.ui.theme.BKNoidTheme
import com.bknoid.app.ui.theme.PureBlack

object BKNoidSplashTestTags {
    const val WORDMARK = "bknoid_splash_wordmark"
}

private data class MenuEntry(
    val text: String,
    val enabled: Boolean,
    val onClick: () -> Unit,
)

private const val HorizontalPaddingDp = 24f
private const val VerticalPaddingDp = 20f
private const val ButtonColumnMaxWidthDp = 340f
private const val FontSizeRatio = 0.21f
private const val MinFontSizeDp = 40f
private const val MaxFontSizeDp = 88f
private const val GlowRadiusRatio = 0.36f

private const val CompactHeightThresholdDp = 620f
private const val RegularLogoSpacingDp = 36f
private const val CompactLogoSpacingDp = 22f
private const val RegularButtonHeightDp = 56f
private const val CompactButtonHeightDp = 48f
private const val RegularButtonSpacingDp = 12f
private const val CompactButtonSpacingDp = 8f
private const val RegularLabelFontSizeDp = 18f
private const val CompactLabelFontSizeDp = 15f

/**
 * Fullscreen title screen: the animated BKNoid wordmark above the main menu.
 *
 * Start calls [onStart] and Quit calls [onQuit]; Load, Save, Options and
 * Records stay disabled until their screens are implemented.
 */
@Composable
fun BKNoidSplashScreen(
    modifier: Modifier = Modifier,
    onStart: () -> Unit = {},
    onQuit: () -> Unit = {},
) {
    val strings = LocalAppStrings.current
    val menuEntries = listOf(
        MenuEntry(strings.menuStart, enabled = true, onClick = onStart),
        MenuEntry(strings.menuLoad, enabled = false, onClick = {}),
        MenuEntry(strings.menuSave, enabled = false, onClick = {}),
        MenuEntry(strings.menuOptions, enabled = false, onClick = {}),
        MenuEntry(strings.menuRecords, enabled = false, onClick = {}),
        MenuEntry(strings.menuQuit, enabled = true, onClick = onQuit),
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val compact = maxHeight < CompactHeightThresholdDp.dp
        val availableWidthDp = (maxWidth.value - HorizontalPaddingDp * 2f)
            .takeIf { it.isFinite() }
            ?: 312f
        // The wordmark is a logo, so it scales with screen width instead of
        // the system font scale and always stays on one line.
        val fontSizeDp = (availableWidthDp.coerceAtLeast(1f) * FontSizeRatio)
            .coerceIn(MinFontSizeDp, MaxFontSizeDp)
            .dp
        val labelFontSizeDp = if (compact) CompactLabelFontSizeDp else RegularLabelFontSizeDp
        val buttonHeight = (if (compact) CompactButtonHeightDp else RegularButtonHeightDp).dp
        val buttonSpacing = (if (compact) CompactButtonSpacingDp else RegularButtonSpacingDp).dp
        val logoSpacing = (if (compact) CompactLogoSpacingDp else RegularLogoSpacingDp).dp

        val density = LocalDensity.current
        val fontSize = with(density) { fontSizeDp.toSp() }
        val labelFontSize = with(density) { labelFontSizeDp.dp.toSp() }

        // The inner column is at least as tall as the viewport so the content
        // stays centered on normal screens and becomes scrollable on very
        // short ones (e.g. split-screen or small legacy displays).
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(
                    horizontal = HorizontalPaddingDp.dp,
                    vertical = VerticalPaddingDp.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            BKNoidWordmark(
                fontSize = fontSize,
                glowRadius = fontSizeDp * GlowRadiusRatio,
                modifier = Modifier.testTag(BKNoidSplashTestTags.WORDMARK),
            )

            Spacer(Modifier.height(logoSpacing))

            Column(
                modifier = Modifier
                    .widthIn(max = ButtonColumnMaxWidthDp.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(buttonSpacing),
            ) {
                menuEntries.forEach { entry ->
                    BKNoidButton(
                        text = entry.text,
                        onClick = entry.onClick,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = entry.enabled,
                        fontSize = labelFontSize,
                        height = buttonHeight,
                    )
                }
            }
        }
    }
}

@Preview(
    name = "BKNoid title screen — English",
    widthDp = 360,
    heightDp = 800,
    showBackground = true,
    backgroundColor = 0xFF000000,
)
@Composable
private fun BKNoidSplashScreenEnPreview() {
    BKNoidTheme {
        CompositionLocalProvider(LocalAppStrings provides EnglishStrings) {
            BKNoidSplashScreen()
        }
    }
}

@Preview(
    name = "BKNoid title screen — Russian",
    widthDp = 360,
    heightDp = 800,
    showBackground = true,
    backgroundColor = 0xFF000000,
)
@Composable
private fun BKNoidSplashScreenRuPreview() {
    BKNoidTheme {
        CompositionLocalProvider(LocalAppStrings provides RussianStrings) {
            BKNoidSplashScreen()
        }
    }
}
