package com.bknoid.app.localization

import java.util.Locale

/**
 * Source of the user's explicit language choice.
 *
 * A future settings screen will provide a real implementation backed by
 * persisted user preferences; until then [SystemLanguageSettings] is used.
 */
fun interface LanguageSettings {
    /**
     * Language explicitly selected by the user, or `null` to follow the
     * Android system language.
     */
    fun preferredLanguage(): AppLanguage?
}

/**
 * Placeholder settings: the user has not chosen a language yet, so the app
 * follows the system locale. Replace it with a real settings-backed
 * implementation once language settings exist.
 */
object SystemLanguageSettings : LanguageSettings {
    override fun preferredLanguage(): AppLanguage? = null
}

/**
 * Resolves which texts the app should display.
 *
 * An explicit user choice from [settings] has priority; if there is none,
 * [systemLocale] is mapped by [AppLanguage.forSystemLocale].
 */
class Localization(
    private val settings: LanguageSettings = SystemLanguageSettings,
    private val systemLocale: Locale = Locale.getDefault(),
) {
    fun resolveLanguage(): AppLanguage =
        settings.preferredLanguage() ?: AppLanguage.forSystemLocale(systemLocale)

    fun strings(): AppStrings = stringsFor(resolveLanguage())
}
