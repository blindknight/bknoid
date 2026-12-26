package com.bknoid.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.bknoid.app.localization.LanguageSettings
import com.bknoid.app.localization.LocalAppStrings
import com.bknoid.app.localization.SystemLanguageSettings
import com.bknoid.app.localization.rememberAppStrings
import com.bknoid.app.ui.game.BKNoidGameScreen
import com.bknoid.app.ui.splash.BKNoidSplashScreen

private enum class BKNoidScreen {
    SPLASH,
    GAME,
}

/**
 * Root of the application UI.
 *
 * Resolves the localized texts for the current language, provides them to the
 * screen tree and switches between the title screen and the game screen.
 * Start opens the game screen; pressing Back while on it, or losing the last
 * life (the game screen calls [BKNoidGameScreen]'s onExit), returns to the
 * title screen.
 */
@Composable
fun BKNoidApp(
    onQuit: () -> Unit,
    modifier: Modifier = Modifier,
    languageSettings: LanguageSettings = SystemLanguageSettings,
) {
    val strings = rememberAppStrings(languageSettings)
    var screen by rememberSaveable { mutableStateOf(BKNoidScreen.SPLASH) }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        when (screen) {
            BKNoidScreen.SPLASH -> BKNoidSplashScreen(
                modifier = modifier,
                onStart = { screen = BKNoidScreen.GAME },
                onQuit = onQuit,
            )

            BKNoidScreen.GAME -> {
                BackHandler { screen = BKNoidScreen.SPLASH }
                BKNoidGameScreen(
                    modifier = modifier,
                    onExit = { screen = BKNoidScreen.SPLASH },
                )
            }
        }
    }
}
