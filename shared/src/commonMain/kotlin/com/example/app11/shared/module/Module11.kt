package com.example.app11.shared.module

/**
 * Модуль 11 — ежедневник с игровым слоем (текущее приложение).
 *
 * Схема настроек повторяет реальные пользовательские настройки приложения:
 * язык интерфейса и ежедневное напоминание (вкл/выкл, час, минута).
 * Темы и прогресс — данные игры в БД, а не настройки платформы;
 * папка Obsidian — платформенное разрешение (SAF / UIDocumentPicker).
 *
 * Значения схемы хранит [ModuleRegistry] (на Android — SharedPreferences "app11_modules").
 * Существующие экраны пока пишут язык/напоминание в "app11_settings"; перевод их
 * на реестр — при подключении schema-driven экрана настроек.
 */
object Module11 : NumberModule {

    override val number: Int = 11

    override val title: LocalizedText = LocalizedText(
        en = "11 · Daily tracker",
        ru = "11 · Ежедневник"
    )

    override val description: LocalizedText = LocalizedText(
        en = "Daily tasks, challenges, tree and albums with a game layer",
        ru = "Ежедневные задачи, челленджи, дерево и альбомы с игровым слоем"
    )

    override val status: ModuleStatus = ModuleStatus.AVAILABLE
    override val defaultEnabled: Boolean = true

    /** Язык интерфейса: значения совпадают с [com.example.app11.shared.domain.model.Lang.code]. */
    val language = ChoiceSetting(
        key = "language",
        title = LocalizedText("Language", "Язык"),
        description = LocalizedText("Interface language", "Язык интерфейса"),
        options = listOf(
            SettingOption("en", LocalizedText("English", "English")),
            SettingOption("ru", LocalizedText("Русский", "Русский"))
        ),
        defaultValue = "en"
    )

    /** Ежедневное напоминание. */
    val dailyReminder = ToggleSetting(
        key = "daily_reminder",
        title = LocalizedText("Daily reminder", "Ежедневное напоминание"),
        description = LocalizedText(
            "One notification a day at the chosen time",
            "Одно уведомление в день в выбранное время"
        ),
        defaultValue = false
    )

    /** Час напоминания (0–23). */
    val reminderHour = NumberSetting(
        key = "reminder_hour",
        title = LocalizedText("Reminder hour", "Час напоминания"),
        description = LocalizedText("Hour of the day, 0–23", "Час дня, 0–23"),
        range = 0..23,
        defaultValue = 20
    )

    /** Минута напоминания (0–59). */
    val reminderMinute = NumberSetting(
        key = "reminder_minute",
        title = LocalizedText("Reminder minute", "Минута напоминания"),
        description = LocalizedText("Minute of the hour, 0–59", "Минута часа, 0–59"),
        range = 0..59,
        defaultValue = 0
    )

    override val settings: List<SettingDescriptor<*>> =
        listOf(language, dailyReminder, reminderHour, reminderMinute)
}
