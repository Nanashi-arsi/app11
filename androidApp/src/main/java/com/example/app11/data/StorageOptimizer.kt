package com.example.app11.data

import android.content.Context
import com.example.app11.i18n.Lang
import com.example.app11.shared.db.APP11_DB_NAME
import com.example.app11.shared.db.AndroidSqlDelightDriverFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.util.zip.GZIPOutputStream

/**
 * Экономим место на телефоне тремя способами:
 * 1) VACUUM — «утрамбовывает» файл базы после удалений;
 * 2) GZIP-архив базы (хранятся три последние). Это архив для экономии места,
 *    а НЕ полноценная резервная копия: он лежит в папке самого приложения
 *    и зашифрован тем же ключом;
 * 3) очистка временных файлов из кэша.
 *
 * Работает через тот же SQLCipher-хелпер (AndroidSqlDelightDriverFactory), что и SQLDelight:
 * база уже расшифрована, а PRAGMA/VACUUM выполняются на исходном файле app11.db.
 */
class StorageOptimizer(
    private val context: Context,
    private val driverFactory: AndroidSqlDelightDriverFactory
) {

    suspend fun run(lang: Lang = Lang.EN): String = withContext(Dispatchers.IO) {
        val dbFile = context.getDatabasePath(APP11_DB_NAME)
        val before = dbFile.length()

        // 1) Переносим журнал в основной файл и сжимаем базу
        driverFactory.checkpoint()
        driverFactory.vacuum()
        val after = dbFile.length()

        // 2) Архив базы в формате .gz
        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val gz = File(dir, "backup_${LocalDate.now()}.db.gz")
        GZIPOutputStream(gz.outputStream()).use { out ->
            dbFile.inputStream().use { it.copyTo(out) }
        }
        // Оставляем только 3 последних архива
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(3)?.forEach { it.delete() }

        // 3) Чистим кэш
        context.cacheDir.walkTopDown().filter { it.isFile }.forEach { it.delete() }

        if (lang == Lang.RU) "[CLEANUP]: БД ${before / 1024} KB -> ${after / 1024} KB, архив ${gz.length() / 1024} KB"
        else "[CLEANUP]: DB ${before / 1024} KB -> ${after / 1024} KB, archive ${gz.length() / 1024} KB"
    }
}
