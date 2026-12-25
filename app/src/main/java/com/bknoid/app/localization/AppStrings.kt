package com.bknoid.app.localization

/**
 * Every user-visible text in the app.
 *
 * To add a new text, add a property here and fill it in for every language
 * below: the compiler will flag translations that are missing a value.
 */
data class AppStrings(
    val menuStart: String,
    val menuLoad: String,
    val menuSave: String,
    val menuOptions: String,
    val menuRecords: String,
    val menuQuit: String,
    val hudLevel: String,
    val hudLives: String,
    val hudScores: String,
    val gameFieldDescription: String,
    val gameFieldReturnAction: String,
)

val EnglishStrings = AppStrings(
    menuStart = "Start",
    menuLoad = "Load",
    menuSave = "Save",
    menuOptions = "Options",
    menuRecords = "Records",
    menuQuit = "Quit",
    hudLevel = "Level",
    hudLives = "Lives",
    hudScores = "Scores",
    gameFieldDescription = "Playfield",
    gameFieldReturnAction = "Return to menu",
)

val RussianStrings = AppStrings(
    menuStart = "Старт",
    menuLoad = "Загрузить",
    menuSave = "Сохранить",
    menuOptions = "Настройки",
    menuRecords = "Рекорды",
    menuQuit = "Выход",
    hudLevel = "Уровень",
    hudLives = "Жизни",
    hudScores = "Очки",
    gameFieldDescription = "Игровое поле",
    gameFieldReturnAction = "Вернуться в меню",
)

/**
 * Returns the text catalog for [language].
 *
 * To add a language, add an [AppLanguage] entry, an [AppStrings] translation
 * and a branch here; the exhaustive `when` makes sure none is forgotten.
 */
fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.ENGLISH -> EnglishStrings
    AppLanguage.RUSSIAN -> RussianStrings
}
