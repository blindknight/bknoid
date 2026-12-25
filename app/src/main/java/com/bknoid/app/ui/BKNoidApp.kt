package com.bknoid.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.bknoid.app.localization.LanguageSettings
import com.bknoid.app.localization.LocalAppStrings
import com.bknoid.app.localization.SystemLanguageSettings
import com.bknoid.app.localization.rememberAppStrings
import com.bknoid.app.ui.splash.BKNoidSplashScreen

/**
 * Root of the application UI.
 *
 * Resolves the localized texts for the current language and provides them to
 * the screen tree. Replace or route from here when real screens are added.
 */
@Composable
fun BKNoidApp(
    onQuit: () -> Unit,
    modifier: Modifier = Modifier,
    languageSettings: LanguageSettings = SystemLanguageSettings,
) {
    val strings = rememberAppStrings(languageSettings)
    CompositionLocalProvider(LocalAppStrings provides strings) {
        BKNoidSplashScreen(
            modifier = modifier,
            onQuit = onQuit,
        )
    }
}
