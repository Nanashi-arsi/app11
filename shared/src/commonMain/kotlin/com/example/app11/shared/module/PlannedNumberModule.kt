package com.example.app11.shared.module

/**
 * Заглушка номер-модуля: место в каталоге есть, реализации и настроек ещё нет.
 *
 * Номера 0, 1, 3, 5, 8, 10, 20 не реализуются — только контракт [NumberModule]
 * и запись в [ModuleCatalog]. Включить заглушку нельзя: [ModuleRegistry.setEnabled]
 * вернёт [ModuleUpdateResult.NotImplemented].
 */
data class PlannedNumberModule(override val number: Int) : NumberModule {

    init {
        require(number in NumberModule.ALL_NUMBERS) { "Unknown module number: $number" }
        require(number != Module11.number) { "Module 11 is implemented by Module11" }
        require(number != Module7.number) { "Module 7 is implemented by Module7" }
    }

    override val title: LocalizedText = LocalizedText(number.toString(), number.toString())

    override val description: LocalizedText = LocalizedText(
        en = "Planned module: the framework is not implemented yet",
        ru = "Планируемый модуль: фреймворк ещё не реализован"
    )

    override val status: ModuleStatus = ModuleStatus.PLANNED
    override val defaultEnabled: Boolean = false
    override val settings: List<SettingDescriptor<*>> = emptyList()
}
