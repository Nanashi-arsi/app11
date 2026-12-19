package com.example.app11.shared.db

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver

/**
 * iOS-фабрика драйвера SQLDelight поверх NativeSqliteDriver (SQLiter).
 *
 * Схема та же [App11Database.Schema] версии 5 (1.sqm..4.sqm повторяют Room-миграции),
 * поэтому существующая база v5 открывается без миграций, а старые v1..v4 обновляются.
 *
 * Файл базы SQLiter хранит в `Application Support/databases/<databaseName>`
 * (см. DatabaseFileContext в sqliter-driver); каталог создаётся автоматически.
 *
 * [onConfiguration] включает `foreignKeyConstraints`: в Android-фабрике это делает
 * `setForeignKeyConstraintsEnabled(true)`, а без этого не срабатывает
 * `ON DELETE CASCADE` у album_card/card_link. По умолчанию у SQLiter FK выключены.
 *
 * ВАЖНО: NativeSqliteDriver использует системный SQLite (файл не зашифрован).
 * Если на iOS нужна зашифрованная база, как SQLCipher на Android, потребуется
 * отдельно подключить SQLCipher-сборку SQLiter/OpenSSL (EncryptionConfig.key)
 * или заменить драйвер; схема и репозитории при этом не меняются.
 */
class IosSqlDelightDriverFactory(
    private val databaseName: String = APP11_DB_NAME
) : SqlDelightDriverFactory {

    override fun createDriver(): SqlDriver =
        NativeSqliteDriver(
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
