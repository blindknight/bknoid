package com.bknoid.app.localization

import java.util.Locale

/**
 * Languages supported by the in-app text catalog.
 *
 * [code] is a stable language tag that can be persisted when user-facing
 * language settings are added.
 */
enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    RUSSIAN("ru"),
    ;

    companion object {
        private val RussianSystemLanguages = setOf("ru", "be")

        /**
         * Maps an Android system locale to an app language: Russian and
         * Belarusian systems get Russian, everything else gets English.
         */
        fun forSystemLocale(locale: Locale): AppLanguage =
            if (locale.language.lowercase(Locale.ROOT) in RussianSystemLanguages) {
                RUSSIAN
            } else {
                ENGLISH
            }
    }
}
