package com.example.app11.shared.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver

/**
 * Конфигурация шифрования базы на iOS.
 *
 * TODO (iOS SQLCipher): стандартный NativeSqliteDriver (SQLiter) использует системный
 * незашифрованный SQLite. Для шифрования, аналогичного SQLCipher на Android, на macOS
 * необходимо подключить SQLCipher-сборку SQLiter/OpenSSL (например, через CocoaPods/SPM
 * с PRAGMA key) и передать ключ из Keychain в [key].
 */
data class EncryptionConfig(
    val key: String? = null
) {
    val isEnabled: Boolean get() = !key.isNullOrEmpty()
}

/**
 * iOS-фабрика драйвера SQLDelight поверх NativeSqliteDriver (SQLiter).
 *
 * Схема та же [App11Database.Schema] версии 9 (1.sqm..8.sqm повторяют миграции),
 * поэтому существующая база v9 открывается без миграций, а старые версии обновляются.
 *
 * Файл базы SQLiter хранит в `Application Support/databases/<databaseName>`
 * (см. DatabaseFileContext в sqliter-driver); каталог создаётся автоматически.
 *
 * [onConfiguration] включает `foreignKeyConstraints`: в Android-фабрике это делает
 * `setForeignKeyConstraintsEnabled(true)`, а без этого не срабатывает
 * `ON DELETE CASCADE` у album_card/card_link. По умолчанию у SQLiter FK выключены.
 */
class IosSqlDelightDriverFactory(
    private val databaseName: String = APP11_DB_NAME,
    private val encryptionConfig: EncryptionConfig = EncryptionConfig()
) : SqlDelightDriverFactory {

    override fun createDriver(): SqlDriver {
        if (encryptionConfig.isEnabled) {
            // TODO (iOS SQLCipher): применить encryptionConfig.key через SQLCipher-драйвер
            // после подключения SQLCipher/OpenSSL на macOS.
        }
        return NativeSqliteDriver(
            schema = App11Database.Schema,
            name = databaseName,
            onConfiguration = { config ->
                config.copy(
                    extendedConfig = config.extendedConfig.copy(
                        foreignKeyConstraints = true
                    )
                )
            }
        )
    }

    /** Проверяет, что база реально открывается и отвечает на запрос. */
    fun verifyOpen(driver: SqlDriver) {
        driver.executeQuery(
            identifier = null,
            sql = "SELECT 1",
            mapper = { cursor ->
                QueryResult.Value(cursor.next().value)
            },
            parameters = 0
        )
    }
}
