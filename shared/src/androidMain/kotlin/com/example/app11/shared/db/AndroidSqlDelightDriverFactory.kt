package com.example.app11.shared.db

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

/**
 * Android-фабрика драйвера SQLDelight.
 *
 * Версия схемы SQLDelight — 5 (1.sqm..4.sqm повторяют Room MIGRATION_1_2..4_5),
 * ровно как у Room AppDatabase.VERSION = 5. Поэтому:
 *  - существующая зашифрованная app11.db (PRAGMA user_version = 5) открывается
 *    без onUpgrade/onDowngrade — таблицы и строки не трогаются;
 *  - старые Room-базы v1..v4 обновляются теми же SQL-миграциями;
 *  - новая база создаётся сразу по схеме v5.
 *
 * @param databaseName имя файла базы (по умолчанию app11.db).
 * @param factory открыватель SQLite-хелпера. На Android сюда передаётся
 *   SQLCipher `SupportOpenHelperFactory`, чтобы читать зашифрованную базу app11.db;
 *   по умолчанию используется стандартный FrameworkSQLiteOpenHelperFactory.
 */
class AndroidSqlDelightDriverFactory(
    context: Context,
    private val databaseName: String = APP11_DB_NAME,
    private val factory: SupportSQLiteOpenHelper.Factory? = null
) : SqlDelightDriverFactory {

    private val appContext: Context = context.applicationContext

    @Volatile
    private var openHelper: SupportSQLiteOpenHelper? = null

    override fun createDriver(): SqlDriver {
        val callback = object : AndroidSqliteDriver.Callback(App11Database.Schema) {
            override fun onConfigure(db: SupportSQLiteDatabase) {
                super.onConfigure(db)
                // Каскадное удаление карточек/связей альбома (ON DELETE CASCADE) работает только с включёнными FK
                db.setForeignKeyConstraintsEnabled(true)
            }
        }
        val config = SupportSQLiteOpenHelper.Configuration.builder(appContext)
            .name(databaseName)
            .callback(callback)
            .build()
        val helper = (factory ?: FrameworkSQLiteOpenHelperFactory()).create(config)
        openHelper = helper
        return AndroidSqliteDriver(helper)
    }

    /**
     * Открывает базу (расшифровка/создание/миграции) и выполняет простой запрос,
     * чтобы ошибки (неверный ключ, повреждённый файл) проявились сразу.
     * Вызывать после [createDriver] (драйвер создаётся лениво при первом обращении из Koin).
     */
    fun verifyOpen() {
        val db = openHelper?.writableDatabase ?: error("Драйвер базы ещё не создан")
        db.query("SELECT 1").use { it.moveToFirst() }
    }

    /**
     * Служебные команды обслуживания (PRAGMA wal_checkpoint, VACUUM) через тот же
     * SupportSQLiteOpenHelper, что и SQLDelight. База уже расшифрована SQLCipher.
     */
    fun checkpoint() {
        val db = openHelper?.writableDatabase ?: return
        db.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
    }

    fun vacuum() {
        openHelper?.writableDatabase?.execSQL("VACUUM")
    }

    /** Закрывает хелпер (нужно перед сбросом данных: удалить файл базы на Windows/Android). */
    fun close() {
        openHelper?.close()
        openHelper = null
    }
}
