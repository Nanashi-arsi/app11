package com.example.app11.shared.module

/**
 * Модуль 7 — «7 почему»: рефлексия над проблемой (домен, база и кейсы;
 * UI появится позже). Первый реализованный номер-модуль после «11».
 */
object Module7 : NumberModule {
    override val number: Int = 7
    override val title = LocalizedText("7 почему", "7 whys")
    override val description = LocalizedText(
        "Задай вопрос, ответь на него семь раз подряд и сделай вывод — так видно настоящая причина проблемы.",
        "Ask a question, answer it seven times in a row and draw a conclusion — that's how the real cause of a problem shows itself."
    )
    override val status: ModuleStatus = ModuleStatus.AVAILABLE
    override val defaultEnabled: Boolean = true
    override val settings: List<SettingDescriptor<*>> = emptyList()
}
