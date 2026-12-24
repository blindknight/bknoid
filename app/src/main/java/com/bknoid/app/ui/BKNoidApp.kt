package com.bknoid.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bknoid.app.ui.splash.BKNoidSplashScreen

/**
 * Root of the application UI.
 *
 * For now it only shows the BKNoid title screen with the wordmark and the
 * (currently disabled) main menu buttons. Replace or route from here when
 * real screens are added.
 */
@Composable
fun BKNoidApp(modifier: Modifier = Modifier) {
    BKNoidSplashScreen(modifier = modifier)
}
