package com.example.app11.shared.db

import android.content.Context
import android.util.Log
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

/**
 * Android-фабрика драйвера SQLDelight.
 *
 * Версия схемы SQLDelight — 9 (1.sqm..8.sqm).
 *  - существующая зашифрованная app11.db открывается без потери данных;
 *  - старые базы v1..v8 обновляются через 1.sqm..8.sqm;
 *  - новая база создаётся сразу по схеме v9.
 */
class AndroidSqlDelightDriverFactory(
    context: Context,
    private val databaseName: String = APP11_DB_NAME,
    private val factory: SupportSQLiteOpenHelper.Factory? = null
) : SqlDelightDriverFactory {

    private val appContext: Context = context.applicationContext

    @Volatile
    private var openHelper: SupportSQLiteOpenHelper? = null

    @Volatile
    var lastOpenError: String? = null
        private set

    override fun createDriver(): SqlDriver {
        val callback = object : AndroidSqliteDriver.Callback(App11Database.Schema) {
            override fun onConfigure(db: SupportSQLiteDatabase) {
                super.onConfigure(db)
                // Каскадное удаление карточек/связей альбома (ON DELETE CASCADE) работает только с включёнными FK
                db.setForeignKeyConstraintsEnabled(true)
            }

            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                applyRuntimePragmas(db)
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                try {
                    super.onUpgrade(db, oldVersion, newVersion)
                } catch (e: Throwable) {
                    Log.e(
                        TAG,
                        "Migration $oldVersion -> $newVersion failed: ${e.javaClass.simpleName}: ${e.message}",
                        e
                    )
                    val isDuplicateOutfit = e.message?.contains("duplicate column", ignoreCase = true) == true &&
                        e.message?.contains("outfitType", ignoreCase = true) == true
                    if (isDuplicateOutfit || (oldVersion == 8 && newVersion == 9)) {
                        ensureOutfitTypeColumn(db)
                        if (hasTable(db, "user_progress") && !hasColumn(db, "user_progress", "outfitType")) {
                            throw e
                        }
                        Log.w(TAG, "Recovered 8 -> 9 migration safely via idempotent outfitType check")
                    } else {
                        throw e
                    }
                }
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
     * Открывает базу (расшифровка/создание/миграции) и проверяет ключевую таблицу.
     * Не удаляет и не перезаписывает данные; логирует точную причину любой ошибки.
     */
    fun verifyOpen() {
        lastOpenError = null
        try {
            val db = openHelper?.writableDatabase ?: error("Database driver is not initialized")
            db.query("SELECT 1").use { it.moveToFirst() }
            if (hasTable(db, "user_progress")) {
                // Безопасное восстановление, если колонка outfitType отсутствовала после сбоя.
                ensureOutfitTypeColumn(db)
                db.query("SELECT outfitType FROM user_progress LIMIT 1").use { it.moveToFirst() }
            }
        } catch (e: Throwable) {
            val detail = "${e.javaClass.simpleName}: ${e.message ?: "unknown error"}"
            lastOpenError = detail
            Log.e(TAG, "verifyOpen failed: $detail", e)
            throw e
        }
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

    /** Закрывает хелпер (нужно перед сбросом или повторной попыткой открытия). */
    fun close() {
        openHelper?.close()
        openHelper = null
    }

    private fun applyRuntimePragmas(db: SupportSQLiteDatabase) {
        runCatching {
            db.query("PRAGMA busy_timeout = 5000").use { it.moveToFirst() }
        }.onFailure { Log.w(TAG, "PRAGMA busy_timeout failed: ${it.message}") }

        runCatching {
            db.query("PRAGMA synchronous = FULL").use { it.moveToFirst() }
        }.onFailure { Log.w(TAG, "PRAGMA synchronous failed: ${it.message}") }

        runCatching {
            val journalMode = db.query("PRAGMA journal_mode").use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
            if (journalMode.equals("wal", ignoreCase = true)) {
                db.query("PRAGMA wal_checkpoint(PASSIVE)").use { it.moveToFirst() }
            }
        }.onFailure { Log.w(TAG, "WAL check failed: ${it.message}") }
    }

    private fun hasTable(db: SupportSQLiteDatabase, table: String): Boolean =
        db.query(
            "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ? LIMIT 1",
            arrayOf(table)
        ).use { it.moveToFirst() }

    private fun hasColumn(db: SupportSQLiteDatabase, table: String, column: String): Boolean =
        db.query("PRAGMA table_info($table)").use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                if (nameIdx >= 0 && cursor.getString(nameIdx) == column) {
                    return true
                }
            }
            false
        }

    private fun ensureOutfitTypeColumn(db: SupportSQLiteDatabase) {
        if (!hasTable(db, "user_progress")) return
        if (hasColumn(db, "user_progress", "outfitType")) return
        db.beginTransaction()
        try {
            db.execSQL("ALTER TABLE user_progress ADD COLUMN outfitType TEXT NOT NULL DEFAULT 'tshirt'")
            db.setTransactionSuccessful()
            Log.w(TAG, "Added missing user_progress.outfitType column safely")
        } finally {
            db.endTransaction()
        }
    }

    private companion object {
        const val TAG = "App11Db"
    }
}
