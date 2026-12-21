package com.example.app11.i18n

import androidx.compose.runtime.compositionLocalOf
import com.example.app11.data.AchievementDef
import com.example.app11.data.Branch
import com.example.app11.data.TaskType
import com.example.app11.shared.module.Module11
import com.example.app11.shared.module.ModuleRegistry

/** Язык интерфейса — общий доменный enum из :shared (typealias для старых импортов i18n.Lang). */
typealias Lang = com.example.app11.shared.domain.model.Lang

/**
 * Текущий язык из настроек модуля 11 ([ModuleRegistry], ключ "language").
 * Старый формат "app11_settings" больше не используется для записи: значения переехали
 * в schema-driven хранилище модульной платформы ("app11_modules").
 */
fun ModuleRegistry.language(): Lang = Lang.entries.firstOrNull { lang ->
    lang.code == value(Module11.number, Module11.language)
} ?: Lang.EN

/** Текущий язык для Compose. По умолчанию английский (как в тестах и по умолчанию в приложении). */
val LocalLang = compositionLocalOf { Lang.EN }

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

/** Подписи настроек аватара (id — из списков GameRules). */
fun avatarFrameShapeLabel(shape: String, lang: Lang): String = when (shape) {
    "rounded_square" -> lang.t("Rounded", "Скруглённый")
    "hexagon" -> lang.t("Hexagon", "Гексагон")
    "capsule" -> lang.t("Capsule", "Капсула")
    else -> lang.t("Circle", "Круг")
}

fun avatarFrameStyleLabel(style: String, lang: Lang): String = when (style) {
    "double" -> lang.t("Double", "Двойная")
    "gradient" -> lang.t("Gradient", "Градиент")
    "level" -> lang.t("Level", "Уровень")
    else -> lang.t("Thin", "Тонкая")
}

fun avatarGlowLabel(glow: String, lang: Lang): String = when (glow) {
    "amber" -> lang.t("Amber", "Янтарный")
    "green" -> lang.t("Green", "Зелёный")
    "purple" -> lang.t("Purple", "Фиолетовый")
    "none" -> lang.t("None", "Нет")
    else -> lang.t("Primary", "Основной")
}

fun avatarStarColorLabel(id: String, lang: Lang): String = when (id) {
    "gold" -> lang.t("Gold", "Золотой")
    "cyan" -> lang.t("Cyan", "Бирюзовый")
    "orange" -> lang.t("Orange", "Оранжевый")
    "purple" -> lang.t("Purple", "Фиолетовый")
    "green" -> lang.t("Green", "Зелёный")
    "red" -> lang.t("Red", "Красный")
    else -> lang.t("White", "Белый")
}

fun avatarOutfitTypeLabel(id: String, lang: Lang): String = when (id) {
    "hoodie" -> lang.t("Hoodie", "Худи")
    "tank" -> lang.t("Tank top", "Майка")
    "shirt" -> lang.t("Shirt", "Рубашка")
    "sweater" -> lang.t("Sweater", "Свитер")
    else -> lang.t("T-shirt", "Футболка")
}

fun avatarTitleLabel(titleId: String, lang: Lang): String = when (titleId) {
    "seeker" -> lang.t("Seeker", "Искатель")
    "master" -> lang.t("Master", "Мастер")
    "legend" -> lang.t("Legend", "Легенда")
    else -> lang.t("Novice", "Новичок")
}

/** Условие открытия титула — для заблокированных строк в редакторе. */
fun avatarTitleRequirement(titleId: String, lang: Lang): String = when (titleId) {
    "seeker" -> lang.t("Reach level 5", "Достигни 5 уровня")
    "master" -> lang.t("Level 10 or 1 rebirth", "Уровень 10 или 1 перерождение")
    "legend" -> lang.t("Level 20 or 3 rebirths", "Уровень 20 или 3 перерождения")
    else -> lang.t("Available from the start", "Доступно с самого начала")
}
