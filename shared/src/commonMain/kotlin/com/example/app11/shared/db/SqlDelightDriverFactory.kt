package com.example.app11.shared.db

import app.cash.sqldelight.db.SqlDriver

/** Имя файла базы данных приложения (совпадает с базой app11.db на Android). */
const val APP11_DB_NAME: String = "app11.db"

/**
 * Платформенный драйвер SQLDelight.
 *  - androidMain: [AndroidSqlDelightDriverFactory] — AndroidSqliteDriver + SQLCipher;
 *  - iosMain: [IosSqlDelightDriverFactory] — NativeSqliteDriver (SQLiter, системный SQLite).
 */
interface SqlDelightDriverFactory {
    /** Создать новый драйвер базы данных. */
    fun createDriver(): SqlDriver
}
