package com.example.app11.shared.module

import com.example.app11.shared.domain.model.Lang

/** Строка интерфейса на двух языках приложения (EN/RU), как и в остальных моделях shared. */
data class LocalizedText(val en: String, val ru: String) {
    init {
        require(en.isNotBlank()) { "en text must not be blank" }
        require(ru.isNotBlank()) { "ru text must not be blank" }
    }

    /** Текст для выбранного языка интерфейса. */
    fun resolve(lang: Lang): String = lang.t(en, ru)
}
