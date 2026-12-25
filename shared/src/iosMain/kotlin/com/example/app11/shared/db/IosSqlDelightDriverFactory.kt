package com.example.app11.shared.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver

/**
 * Конфигурация шифрования базы на iOS.
 *
 * По умолчанию [allowUnencryptedFallback] равен `false`, чтобы конфигурация с заданным ключом
 * не откатывалась тихо к незашифрованному SQLite.
 *
 * Для включения SQLCipher на macOS:
 * 1. Подключить SQLCipher-сборку SQLite/SQLiter (CocoaPods `SQLCipher` или SPM) и OpenSSL.
 * 2. Заменить [NativeSqliteDriver] ниже на драйвер с `PRAGMA key` / `sqlite3_key`.
 * 3. Передавать 32-байтный hex-ключ из iOS Keychain (`KeychainHelper.swift`) в [key].
 */
data class EncryptionConfig(
    val key: String? = null,
    val allowUnencryptedFallback: Boolean = false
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

    /**
     * Создаёт драйвер. Если [EncryptionConfig.isEnabled] истинно, но SQLCipher ещё не слинкован,
     * выбрасывает [IllegalStateException], если только явно не включён
     * [EncryptionConfig.allowUnencryptedFallback].
     */
    override fun createDriver(): SqlDriver {
        if (encryptionConfig.isEnabled && !encryptionConfig.allowUnencryptedFallback) {
            throw IllegalStateException(
                "iOS SQLCipher driver is not linked yet. Link SQLCipher/OpenSSL in Xcode " +
                    "or explicitly set allowUnencryptedFallback = true for local development."
            )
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

    /** Признак того, что текущий запуск работает через явный откат без шифрования. */
    val isUsingUnencryptedFallback: Boolean
        get() = !encryptionConfig.isEnabled || encryptionConfig.allowUnencryptedFallback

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
