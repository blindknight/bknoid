package com.bknoid.app.localization

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale

/**
 * Texts for the current app language.
 *
 * `BKNoidApp` provides the resolved catalog at runtime. The default keeps
 * isolated previews and Compose tests working without an explicit provider.
 */
val LocalAppStrings = staticCompositionLocalOf { EnglishStrings }

/**
 * Resolves [AppStrings] from Android's current locale and the optional user
 * [settings]. The result is recalculated when either of them changes.
 */
@Composable
fun rememberAppStrings(
    settings: LanguageSettings = SystemLanguageSettings,
): AppStrings {
    val locales = LocalConfiguration.current.locales
    val systemLocale = if (locales.isEmpty) Locale.getDefault() else locales[0]
    val preferredLanguage = settings.preferredLanguage()
    return remember(systemLocale, preferredLanguage) {
        Localization(
            settings = settings,
            systemLocale = systemLocale,
        ).strings()
    }
}
