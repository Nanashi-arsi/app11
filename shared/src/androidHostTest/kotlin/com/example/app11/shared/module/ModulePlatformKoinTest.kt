package com.example.app11.shared.module

import com.example.app11.shared.di.sharedModule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.koin.dsl.koinApplication
import org.koin.dsl.module

/** DI-граф sharedModule собирает каталог и реестр с платформенным хранилищем. */
class ModulePlatformKoinTest {

    @Test
    fun sharedModule_resolvesRegistryWithPlatformStore() {
        val store = InMemoryModuleStateStore()
        val app = koinApplication {
            modules(
                sharedModule(),
                module { single<ModuleStateStore> { store } }
            )
        }
        try {
            val catalog = app.koin.get<ModuleCatalog>()
            val registry = app.koin.get<ModuleRegistry>()
            assertNotNull(catalog.find(11))
            assertTrue(registry.isEnabled(11))

            assertEquals(ModuleUpdateResult.Ok, registry.setEnabled(11, false))
            assertFalse(registry.isEnabled(11))
            assertEquals(ModuleUpdateResult.Ok, registry.setValue(11, Module11.language, "ru"))
            assertEquals("ru", registry.value(11, Module11.language))
            assertTrue(store.enabledState.containsKey(11))
        } finally {
            app.close()
        }
    }
}
