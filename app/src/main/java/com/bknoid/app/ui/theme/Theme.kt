package com.bknoid.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BKNoidColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = PureBlack,
    secondary = Silver,
    onSecondary = PureBlack,
    background = PureBlack,
    onBackground = Silver,
    surface = PureBlack,
    onSurface = SilverLight,
)

@Composable
fun BKNoidTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BKNoidColorScheme,
        typography = BKNoidTypography,
        content = content,
    )
}
