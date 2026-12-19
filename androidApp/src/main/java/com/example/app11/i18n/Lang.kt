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
