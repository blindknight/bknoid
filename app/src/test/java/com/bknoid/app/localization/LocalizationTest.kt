package com.bknoid.app.localization

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LocalizationTest {

    @Test
    fun russianAndBelarusianSystemLocalesResolveToRussian() {
        listOf("ru", "ru-RU", "ru-BY", "be", "be-BY").forEach { tag ->
            val localization = Localization(systemLocale = Locale.forLanguageTag(tag))

            assertEquals("locale $tag", AppLanguage.RUSSIAN, localization.resolveLanguage())
            assertEquals(RussianStrings, localization.strings())
        }
    }

    @Test
    fun otherSystemLocalesResolveToEnglish() {
        listOf("en", "en-US", "en-GB", "de-DE", "uk-UA", "pl", "").forEach { tag ->
            val localization = Localization(systemLocale = Locale.forLanguageTag(tag))

            assertEquals("locale $tag", AppLanguage.ENGLISH, localization.resolveLanguage())
            assertEquals(EnglishStrings, localization.strings())
        }
    }

    @Test
    fun userLanguageSettingOverridesSystemLocale() {
        val englishOnRussianSystem = Localization(
            settings = LanguageSettings { AppLanguage.ENGLISH },
            systemLocale = Locale.forLanguageTag("ru-RU"),
        )
        assertEquals(AppLanguage.ENGLISH, englishOnRussianSystem.resolveLanguage())
        assertEquals(EnglishStrings, englishOnRussianSystem.strings())

        val russianOnEnglishSystem = Localization(
            settings = LanguageSettings { AppLanguage.RUSSIAN },
            systemLocale = Locale.US,
        )
        assertEquals(AppLanguage.RUSSIAN, russianOnEnglishSystem.resolveLanguage())
        assertEquals(RussianStrings, russianOnEnglishSystem.strings())
    }

    @Test
    fun systemLanguageSettingsPlaceholderFollowsSystemLocale() {
        assertEquals(null, SystemLanguageSettings.preferredLanguage())

        val onBelarusian = Localization(
            settings = SystemLanguageSettings,
            systemLocale = Locale.forLanguageTag("be-BY"),
        )
        assertEquals(RussianStrings, onBelarusian.strings())

        val onEnglish = Localization(
            settings = SystemLanguageSettings,
            systemLocale = Locale.US,
        )
        assertEquals(EnglishStrings, onEnglish.strings())
    }

    @Test
    fun russianStringsTranslateEveryText() {
        val expected = AppStrings(
            menuStart = "Старт",
            menuLoad = "Загрузить",
            menuSave = "Сохранить",
            menuOptions = "Настройки",
            menuRecords = "Рекорды",
            menuQuit = "Выход",
            hudLevel = "Уровень",
            hudLives = "Жизни",
            hudSpeed = "Скорость",
            hudScores = "Очки",
            gameFieldDescription = "Игровое поле",
            gameFieldLaunchAction = "Запустить шарик",
        )
        assertEquals(expected, RussianStrings)
    }

    @Test
    fun englishStringsUseRequestedHudLabels() {
        assertEquals("Level", EnglishStrings.hudLevel)
        assertEquals("Lives", EnglishStrings.hudLives)
        assertEquals("Speed", EnglishStrings.hudSpeed)
        assertEquals("Scores", EnglishStrings.hudScores)
    }

    @Test
    fun everyLanguageHasNonBlankStrings() {
        AppLanguage.entries.forEach { language ->
            val strings = stringsFor(language)
            val texts = listOf(
                strings.menuStart,
                strings.menuLoad,
                strings.menuSave,
                strings.menuOptions,
                strings.menuRecords,
                strings.menuQuit,
                strings.hudLevel,
                strings.hudLives,
                strings.hudSpeed,
                strings.hudScores,
                strings.gameFieldDescription,
                strings.gameFieldLaunchAction,
            )
            assertFalse("Empty text for $language", texts.any { it.isBlank() })
        }
    }
}
