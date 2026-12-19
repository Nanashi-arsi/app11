package com.example.app11.shared.domain.model

/** Язык интерфейса. Всего два: английский (по умолчанию) и русский. */
enum class Lang(val code: String) {
    EN("en"),
    RU("ru");

    /** Выбор строки: t("Settings", "Настройки"). */
    fun t(en: String, ru: String): String = if (this == Lang.RU) ru else en

    /** Название языка для кнопки переключения. */
    val displayName: String get() = if (this == Lang.RU) "РУССКИЙ" else "ENGLISH"

    /** Следующий язык по кругу (их два). */
    fun next(): Lang = if (this == Lang.RU) Lang.EN else Lang.RU
}

fun TaskType.localizedTitle(lang: Lang): String = when (this) {
    TaskType.EASY -> lang.t("Easy", "Лёгкий")
    TaskType.MEDIUM -> lang.t("Medium", "Средний")
    TaskType.HARD -> lang.t("Hard", "Сложный")
}

fun Branch.localizedTitle(lang: Lang): String = when (this) {
    Branch.SPORT -> lang.t("Sport", "Спорт")
    Branch.STUDY -> lang.t("Study", "Учёба")
    Branch.HOBBY -> lang.t("Hobby", "Хобби")
    Branch.BOOKS -> lang.t("Books", "Книги")
}

fun AchievementDef.localizedTitle(lang: Lang): String = lang.t(titleEn, title)

fun AchievementDef.localizedDescription(lang: Lang): String = lang.t(descriptionEn, description)
