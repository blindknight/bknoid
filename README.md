# BKNoid

Заготовка Android-приложения на Kotlin с полноэкранным титульным экраном **BKNoid** и главным меню.

<p align="center">
  <img src="docs/splash-preview.png" alt="Титульный экран BKNoid: сине-серебряное слово, пять неактивных серых кнопок и активная кнопка Quit на чёрном фоне" width="320">
</p>

## Что уже есть

- Полноэкранный вертикальный режим: ориентация `portrait` закреплена в манифесте, системные панели скрыты в иммерсивном режиме (`WindowInsetsControllerCompat`) и возвращаются только свайпом от края.
- Заставка-логотип на чёрном фоне: слово **BKNoid** шрифтом Orbitron Black, по буквам непрерывно переливается градиент из голубых и серебряных оттенков, поверх пробегает серебристый блик, сзади пульсирует мягкое голубое свечение.
- Главное меню под логотипом: кнопки **Start**, **Load**, **Save**, **Options**, **Records**, **Quit**. Сейчас активна только **Quit** — нажатие закрывает приложение и убирает его из списка недавних задач; остальные кнопки отключены (`enabled = false`) до появления соответствующих экранов.
- Оформление кнопок повторяет стиль заставки: в активном состоянии — тёмная сине-чёрная поверхность, переливающаяся сине-серебряная рамка и надпись, пробегающий блик и мягкое голубое свечение; в отключённом — приглушённые оттенки серого без анимации.
- Компактный режим для невысоких экранов и прокрутка, если содержимое не помещается целиком.
- Локализация английского и русского текстов в `localization/`: все кнопки меню переведены (`Старт`, `Загрузить`, `Сохранить`, `Настройки`, `Рекорды`, `Выход`). Язык берётся из настроек пользователя, а пока их нет — из системной локали Android: для русского (`ru`) и белорусского (`be`) выбирается русский, для остальных — английский.
- Адаптивная иконка запуска (чёрный фон, голубые и серебряные орбиты) и нативный splash-экран Android 12+ в тон заставке.
- Каркас на Jetpack Compose: тема, точка входа `BKNoidApp`, UI-тесты титульного экрана.

<p align="center">
  <img src="docs/menu-enabled-preview.png" alt="Пример активного состояния кнопок меню BKNoid: сине-серебряные градиенты, рамки и свечение" width="320">
</p>

## Стек

- Kotlin 2.0.21
- Jetpack Compose (BOM 2024.12.01), Material 3
- Android Gradle Plugin 8.7.3, Gradle 8.9
- `minSdk` 26 (Android 8.0), `targetSdk` / `compileSdk` 35

## Сборка и запуск

Откройте папку в Android Studio (Ladybug или новее) и запустите конфигурацию `app` на устройстве/эмуляторе. Либо из терминала:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat installDebug
```

Для сборки нужен JDK 17+ и установленный Android SDK с платформой API 35.

## Структура

```text
app/src/main/
├── AndroidManifest.xml                       # portrait, тема запуска
├── java/com/bknoid/app/
│   ├── MainActivity.kt                       # edge-to-edge, иммерсивный режим
│   ├── localization/
│   │   ├── AppLanguage.kt                    # языки и выбор по системной локали
│   │   ├── AppStrings.kt                     # каталог текстов и переводы
│   │   ├── Localization.kt                   # выбор языка: настройки или система
│   │   └── LocalizationCompose.kt            # LocalAppStrings и rememberAppStrings
│   └── ui/
│       ├── BKNoidApp.kt                      # корневой composable приложения
│       ├── components/
│       │   ├── BKNoidButton.kt               # кнопка меню (активное и неактивное состояние)
│       │   └── BKNoidWordmark.kt             # логотип BKNoid и его анимации
│       ├── splash/BKNoidSplashScreen.kt      # титульный экран: логотип и меню
│       └── theme/                            # цвета, металлическая палитра, типографика, тема
└── res/
    ├── font/orbitron_black.ttf               # шрифт логотипа и кнопок
    ├── drawable/                             # иконка (обычная и монохромная)
    ├── mipmap-anydpi/                        # адаптивная иконка запуска
    └── values/                               # строки, цвета, темы
```

## Куда добавлять код

- Реальные экраны и навигация — в `BKNoidApp` (`ui/BKNoidApp.kt`).
- Подключение действий кнопок меню — в `BKNoidSplashScreen` (`ui/splash/BKNoidSplashScreen.kt`). `Quit` вызывает `onQuit`, который в `MainActivity` завершает задачу через `finishAndRemoveTask()`; остальные кнопки пока отключены.
- Внешний вид кнопок и логотипа — в `ui/components/BKNoidButton.kt` и `ui/components/BKNoidWordmark.kt`.
- Палитра и общие кисти градиентов — в `ui/theme/Metallic.kt` и `ui/theme/Color.kt`.
- Новые тексты интерфейса — поле в `AppStrings` и значения в `EnglishStrings` и `RussianStrings` (`localization/AppStrings.kt`); компилятор подскажет, если перевод забыт.
- Новый язык — элемент `AppLanguage`, перевод `AppStrings`, ветка в `stringsFor` и при необходимости правило в `AppLanguage.forSystemLocale`.
- Настройки языка пользователя — реализовать `LanguageSettings` и передать его в `BKNoidApp` вместо заглушки `SystemLanguageSettings` (`localization/Localization.kt`).
- После появления рабочего экрана заставку можно показывать только при холодном старте или заменить навигацией.

## Лицензии

Шрифт Orbitron распространяется по SIL Open Font License 1.1 — текст лицензии в `licenses/OFL-Orbitron.txt`.
