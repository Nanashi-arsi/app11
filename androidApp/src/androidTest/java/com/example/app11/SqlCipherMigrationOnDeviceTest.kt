package com.example.app11

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.example.app11.data.DbKeyProvider
import com.example.app11.shared.data.SqlDelightAchievementRepository
import com.example.app11.shared.data.SqlDelightAlbumRepository
import com.example.app11.shared.data.SqlDelightChallengeRepository
import com.example.app11.shared.data.SqlDelightDayRepository
import com.example.app11.shared.data.SqlDelightProfileRepository
import com.example.app11.shared.data.SqlDelightTaskRepository
import com.example.app11.shared.data.SqlDelightTreeRepository
import com.example.app11.shared.db.APP11_DB_NAME
import com.example.app11.shared.db.AndroidSqlDelightDriverFactory
import com.example.app11.shared.db.App11Database
import com.example.app11.shared.db.createApp11Database
import com.example.app11.shared.domain.model.Appearance
import com.example.app11.shared.domain.model.Branch
import com.example.app11.shared.domain.model.TaskType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Ручная/инструментальная проверка миграции на РЕАЛЬНОЙ зашифрованной SQLCipher базе.
 *
 * Работает на устройстве/эмуляторе: создаёт файл app11.db настоящим SQLCipher
 * (тем же паролем из DbKeyProvider, что использует приложение), со схемой Room v5
 * (или v1) и данными, после чего открывает его ровно тем же путём, что и приложение:
 * `AndroidSqlDelightDriverFactory(ctx, APP11_DB_NAME, SupportOpenHelperFactory(pass))`.
 *
 * Проверяется:
 *  - файл действительно зашифрован (нет заголовка plaintext SQLite);
 *  - существующая база v5 открывается миграцией 5→12 (5.sqm..11.sqm), все данные целы;
 *  - старая база v1 мигрирует 1→12 через .sqm, данные целы, новые колонки/таблицы есть;
 *  - свежая база создаётся сразу как v12.
 *
 * Запуск: .\gradlew.bat :androidApp:connectedDebugAndroidTest --console=plain
 * (или на устройстве: adb shell am instrument -w -e class com.example.app11.SqlCipherMigrationOnDeviceTest \
 *   com.example.app11.test/androidx.test.runner.AndroidJUnitRunner)
 */
@RunWith(AndroidJUnit4::class)
class SqlCipherMigrationOnDeviceTest {

    private lateinit var ctx: Context
    private lateinit var passphrase: ByteArray
    private lateinit var factory: AndroidSqlDelightDriverFactory
    private var driver: SqlDriver? = null

    private val dbFile: File get() = ctx.getDatabasePath(APP11_DB_NAME)

    @Before
    fun setUp() {
        ctx = InstrumentationRegistry.getInstrumentation().targetContext
        deleteLegacyFiles()
        System.loadLibrary("sqlcipher")
        passphrase = DbKeyProvider.getPassphrase(ctx)
        factory = AndroidSqlDelightDriverFactory(
            context = ctx,
            databaseName = APP11_DB_NAME,
            factory = SupportOpenHelperFactory(passphrase)
        )
    }

    @After
    fun tearDown() {
        runCatching { driver?.close() }
        runCatching { factory.close() }
        closeAndDelete()
    }

    @Test
    fun encryptedRoomV5OpensMigratingToV12AndKeepsAllData() {
        createEncryptedLegacyDb(roomV5Ddl + roomV5Data + "PRAGMA user_version = 5")
        assertFileEncrypted()

        driver = factory.createDriver()
        val db = createApp11Database(driver!!)

        assertEquals(12L, userVersion())
        assertTrue(tableExists("day_event"))
        assertTrue(indexExists("index_day_event_date"))
        assertTrue(tableExists("quest"))
        assertTrue(indexExists("index_quest_completed"))
        assertAllRoomV5DataIntact(db)
    }

    @Test
    fun encryptedRoomV1MigratesToV12AndKeepsData() {
        createEncryptedLegacyDb(roomV1Ddl + roomV1Data + "PRAGMA user_version = 1")
        assertFileEncrypted()

        driver = factory.createDriver()
        val db = createApp11Database(driver!!)

        assertEquals(12L, userVersion())
        val profile = SqlDelightProfileRepository(db)
        val tasks = SqlDelightTaskRepository(db)

        val p = profile.getProgress()
        assertNotNull(p)
        assertEquals(4, p!!.level)
        assertEquals(80L, p.currentXp)
        assertEquals(900L, p.totalXp)
        assertEquals(9, p.totalDailiesDone)
        assertEquals("2026-12-18", p.lastResetDate)
        assertEquals("DEFAULT", p.activeTheme)
        assertEquals("INTJ", p.mbtiType)
        assertEquals(2, p.streakDays)
        assertTrue(p.avatarChosen)
        assertEquals("male", p.gender)
        assertEquals(4294103165L, p.skinColor)
        // 2.sqm: новые колонки внешности получили дефолты
        assertEquals(0, p.hairStyle)
        assertEquals(0, p.eyeStyle)
        assertEquals(0, p.mouthStyle)
        assertEquals(0, p.accessory)
        assertEquals(4282085029L, p.outfitColor)

        // 3.sqm: у старого дейлика появилось пустое описание
        val t = tasks.getTask(1L)
        assertNotNull(t)
        assertEquals("Зарядка", t!!.title)
        assertEquals("", t.note)
        assertEquals(TaskType.EASY, t.type)
        assertEquals(Branch.SPORT, t.branch)
        assertEquals(3, t.difficulty)
        assertEquals(15, t.minutes)
        assertEquals(20, t.xpBase)
        assertEquals("2026-12-15", t.startDate)
        assertTrue(t.isDone)

        // 4.sqm: таблица архива и индексы созданы
        assertTrue(tableExists("unfinished_task"))
        assertTrue(indexExists("index_daily_task_startDate"))
        assertTrue(indexExists("index_unfinished_task_missedDate"))
        // 5.sqm: таблица сессий рефлексии «7 почему» создана
        assertTrue(tableExists("seven_why_session"))
        // 9.sqm: таблица событий дня и индекс созданы
        assertTrue(tableExists("day_event"))
        assertTrue(indexExists("index_day_event_date"))
        // Остальные таблицы не пострадали
        assertEquals("Курс", SqlDelightChallengeRepository(db).getActiveChallenge()?.title)
        assertEquals(1, SqlDelightAchievementRepository(db).countAchievements())
        val tree = SqlDelightTreeRepository(db)
        assertEquals(3, tree.getBranch("SPORT")?.tasksDone)
        assertEquals(4, tree.totalBranchTasks())
        val days = SqlDelightDayRepository(db)
        assertEquals(1, days.countDayLogs())
        assertEquals(false, days.getDayLog("2026-12-17")?.isClosed)
        assertTrue(days.getDayEvents("2026-12-17").isEmpty())
        val albums = SqlDelightAlbumRepository(db)
        assertEquals("Старый альбом", albums.observeAlbums().let { firstValue(it) }?.single()?.title)
        assertEquals(listOf("A", "B"), firstValue(albums.observeCards(1L))!!.map { it.text })
        assertEquals(1, firstValue(albums.observeLinks(1L))!!.size)

        // 10.sqm: никнейм по умолчанию
        assertEquals("Novice", profile.getProgress()?.nickname)

        // В мигрированную базу можно писать новые поля
        profile.setAppearance(Appearance(gender = "female", hairStyle = 2, outfitColor = 0xFF112233, nickname = "Alex"))
        val after = profile.getProgress()!!
        assertEquals("female", after.gender)
        assertEquals(2, after.hairStyle)
        assertEquals(0xFF112233, after.outfitColor)
        assertEquals("Alex", after.nickname)
        assertEquals(900L, after.totalXp)
    }

    @Test
    fun freshEncryptedDatabaseIsCreatedAsV12() {
        driver = factory.createDriver()
        val db = createApp11Database(driver!!)

        assertEquals(12L, userVersion())
        listOf(
            "user_progress", "daily_task", "challenge", "achievement", "tree_branch",
            "day_log", "day_event", "album", "album_card", "card_link", "unfinished_task", "seven_why_session", "quest"
        ).forEach { assertTrue("нет таблицы $it", tableExists(it)) }
        assertTrue(indexExists("index_day_event_date"))
        assertTrue(indexExists("index_quest_completed"))
        assertNull(SqlDelightProfileRepository(db).getProgress())
        assertTrue(dbFile.exists())
        assertFileEncrypted()
    }

    // ============================ Данные и проверки ============================

    private fun assertAllRoomV5DataIntact(db: App11Database) {
        val profile = SqlDelightProfileRepository(db)
        val tasks = SqlDelightTaskRepository(db)

        val p = profile.getProgress()
        assertNotNull(p)
        assertEquals(7, p!!.level)
        assertEquals(250L, p.currentXp)
        assertEquals(4200L, p.totalXp)
        assertEquals(1, p.rebirths)
        assertEquals(9, p.maxLevelEver)
        assertEquals(42, p.totalDailiesDone)
        assertEquals(2, p.challengesDone)
        assertEquals("2026-12-18", p.lastResetDate)
        assertEquals("2026-12-17", p.lastCompletionDate)
        assertEquals("2026-12-10", p.lastPerfectDate)
        assertEquals(3, p.perfectDays)
        assertEquals(5, p.streakDays)
        assertEquals(11, p.bestStreak)
        assertEquals("MATRIX", p.activeTheme)
        assertEquals("ENFP", p.mbtiType)
        assertEquals(1999999999999L, p.buffExpiryTime)
        assertTrue(p.errorPending)
        assertTrue(p.avatarChosen)
        assertEquals("female", p.gender)
        assertEquals(4294119282L, p.skinColor)
        assertEquals(4285211171L, p.hairColor)
        assertEquals(3, p.hairStyle)
        assertEquals(2, p.eyeStyle)
        assertEquals(4, p.mouthStyle)
        assertEquals(1, p.accessory)
        assertEquals(4282085029L, p.outfitColor)

        assertEquals(2, tasks.countTasks())
        val run = tasks.getTask(1L)
        assertNotNull(run)
        assertEquals("Бег", run!!.title)
        assertEquals("30 минут", run.note)
        assertEquals(TaskType.MEDIUM, run.type)
        assertEquals(Branch.SPORT, run.branch)
        assertEquals(45, run.xpBase)
        assertFalse(run.isDone)
        val read = tasks.getTask(2L)
        assertNotNull(read)
        assertEquals("Чтение", read!!.title)
        assertTrue(read.isDone)
        assertEquals(1, tasks.getVisibleTasks("2026-12-17").size)
        assertEquals(2, tasks.getVisibleTasks("2026-12-18").size)

        val unfinished = firstValue(tasks.observeUnfinished())
        assertEquals(1, unfinished?.size)
        assertEquals("Старая задача", unfinished!!.single().title)
        assertEquals("заметка", unfinished.single().note)
        assertEquals("2026-12-16", unfinished.single().missedDate)

        val challenge = SqlDelightChallengeRepository(db).getActiveChallenge()
        assertNotNull(challenge)
        assertEquals("Спринт", challenge!!.title)
        assertEquals(30, challenge.durationDays)
        assertEquals(4, challenge.daysDone)
        assertEquals(600, challenge.rewardXp)
        assertEquals(
            setOf("FIRST_DAILY", "LVL_5"),
            SqlDelightAchievementRepository(db).getAchievementIds().toSet()
        )
        val tree = SqlDelightTreeRepository(db)
        assertEquals(
            listOf(10, 20, 30, 40),
            listOf("SPORT", "STUDY", "HOBBY", "BOOKS").map { tree.getBranch(it)!!.tasksDone }
        )
        assertEquals(100, tree.totalBranchTasks())
        val days = SqlDelightDayRepository(db)
        assertEquals(2, days.countDayLogs())
        assertEquals(1, days.getDayLog("2026-12-17")?.done)
        assertEquals(false, days.getDayLog("2026-12-17")?.isClosed)
        assertEquals(2, days.getDayLog("2026-12-18")?.total)
        assertEquals(false, days.getDayLog("2026-12-18")?.isClosed)
        assertTrue(days.getDayEvents("2026-12-17").isEmpty())

        val albums = SqlDelightAlbumRepository(db)
        val album = firstValue(albums.observeAlbums())!!.single()
        assertEquals("Идеи", album.title)
        assertEquals(1766000000000L, album.createdAt)
        val cards = firstValue(albums.observeCards(album.id))!!
        assertEquals(listOf("Карточка 1", "Карточка 2"), cards.map { it.text })
        assertEquals(10.5f, cards[0].x)
        assertEquals(-20.25f, cards[0].y)
        val link = firstValue(albums.observeLinks(album.id))!!.single()
        assertEquals(cards[0].id to cards[1].id, link.fromId to link.toId)
        assertEquals(4287137928L, link.color)
    }

    private fun <T> firstValue(flow: Flow<T>): T? = runBlocking { flow.firstOrNull() }


    private fun userVersion(): Long? = driver!!.executeQuery(
        identifier = null,
        sql = "PRAGMA user_version",
        mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) else null) },
        parameters = 0
    ).value

    private fun tableExists(table: String): Boolean =
        exists("SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = '$table'")

    private fun indexExists(index: String): Boolean =
        exists("SELECT COUNT(*) FROM sqlite_master WHERE type = 'index' AND name = '$index'")

    private fun exists(sql: String): Boolean =
        driver!!.executeQuery(
            identifier = null,
            sql = sql,
            mapper = { cursor -> QueryResult.Value(if (cursor.next().value) (cursor.getLong(0) ?: 0L) > 0 else false) },
            parameters = 0
        ).value

    // ============================ SQLCipher-файл ============================

    private fun createEncryptedLegacyDb(sql: List<String>) {
        dbFile.parentFile?.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(dbFile, passphrase, null, null)
        try {
            sql.forEach { db.execSQL(it) }
        } finally {
            db.close()
        }
    }

    private fun assertFileEncrypted() {
        assertTrue("файл базы не создан", dbFile.exists())
        val header = ByteArray(16)
        dbFile.inputStream().use { it.read(header) }
        val text = String(header, Charsets.US_ASCII)
        assertFalse("база не зашифрована (заголовок SQLite)", text.startsWith("SQLite format 3"))
    }

    private fun deleteLegacyFiles() {
        listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
            File(dbFile.path + suffix).delete()
        }
    }

    private fun closeAndDelete() {
        deleteLegacyFiles()
    }

    // ============================ Room v5 (app/schemas/.../5.json) ============================

    private val roomV5Ddl = listOf(
        "CREATE TABLE IF NOT EXISTS `user_progress` (`id` INTEGER NOT NULL, `level` INTEGER NOT NULL, `currentXp` INTEGER NOT NULL, `totalXp` INTEGER NOT NULL, `rebirths` INTEGER NOT NULL, `maxLevelEver` INTEGER NOT NULL, `totalDailiesDone` INTEGER NOT NULL, `challengesDone` INTEGER NOT NULL, `lastResetDate` TEXT, `lastCompletionDate` TEXT, `lastPerfectDate` TEXT, `perfectDays` INTEGER NOT NULL, `streakDays` INTEGER NOT NULL, `bestStreak` INTEGER NOT NULL, `activeTheme` TEXT NOT NULL, `mbtiType` TEXT NOT NULL, `buffExpiryTime` INTEGER NOT NULL, `errorPending` INTEGER NOT NULL, `avatarChosen` INTEGER NOT NULL, `gender` TEXT NOT NULL, `skinColor` INTEGER NOT NULL, `hairColor` INTEGER NOT NULL, `hairStyle` INTEGER NOT NULL DEFAULT 0, `eyeStyle` INTEGER NOT NULL DEFAULT 0, `mouthStyle` INTEGER NOT NULL DEFAULT 0, `accessory` INTEGER NOT NULL DEFAULT 0, `outfitColor` INTEGER NOT NULL DEFAULT 4282085029, PRIMARY KEY(`id`))",
        "CREATE TABLE IF NOT EXISTS `daily_task` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `note` TEXT NOT NULL, `type` TEXT NOT NULL, `branch` TEXT NOT NULL, `difficulty` INTEGER NOT NULL, `minutes` INTEGER NOT NULL, `xpBase` INTEGER NOT NULL, `startDate` TEXT NOT NULL, `isDone` INTEGER NOT NULL)",
        "CREATE INDEX IF NOT EXISTS `index_daily_task_startDate` ON `daily_task` (`startDate`)",
        "CREATE TABLE IF NOT EXISTS `challenge` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `branch` TEXT NOT NULL, `durationDays` INTEGER NOT NULL, `daysDone` INTEGER NOT NULL, `startDate` TEXT NOT NULL, `lastCheckDate` TEXT, `rewardXp` INTEGER NOT NULL, `isCompleted` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `achievement` (`id` TEXT NOT NULL, `unlockedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        "CREATE TABLE IF NOT EXISTS `tree_branch` (`branchId` TEXT NOT NULL, `tasksDone` INTEGER NOT NULL, PRIMARY KEY(`branchId`))",
        "CREATE TABLE IF NOT EXISTS `day_log` (`date` TEXT NOT NULL, `total` INTEGER NOT NULL, `done` INTEGER NOT NULL, PRIMARY KEY(`date`))",
        "CREATE TABLE IF NOT EXISTS `album` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `album_card` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `albumId` INTEGER NOT NULL, `text` TEXT NOT NULL, `description` TEXT NOT NULL, `x` REAL NOT NULL, `y` REAL NOT NULL, FOREIGN KEY(`albumId`) REFERENCES `album`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE INDEX IF NOT EXISTS `index_album_card_albumId` ON `album_card` (`albumId`)",
        "CREATE TABLE IF NOT EXISTS `card_link` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `albumId` INTEGER NOT NULL, `fromId` INTEGER NOT NULL, `toId` INTEGER NOT NULL, `color` INTEGER NOT NULL, FOREIGN KEY(`albumId`) REFERENCES `album`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`fromId`) REFERENCES `album_card`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`toId`) REFERENCES `album_card`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE INDEX IF NOT EXISTS `index_card_link_albumId` ON `card_link` (`albumId`)",
        "CREATE INDEX IF NOT EXISTS `index_card_link_fromId` ON `card_link` (`fromId`)",
        "CREATE INDEX IF NOT EXISTS `index_card_link_toId` ON `card_link` (`toId`)",
        "CREATE TABLE IF NOT EXISTS `unfinished_task` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `note` TEXT NOT NULL, `type` TEXT NOT NULL, `branch` TEXT NOT NULL, `difficulty` INTEGER NOT NULL, `minutes` INTEGER NOT NULL, `missedDate` TEXT NOT NULL)",
        "CREATE INDEX IF NOT EXISTS `index_unfinished_task_missedDate` ON `unfinished_task` (`missedDate`)",
        "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
        "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '35fde7990a801f5cae29fa9089fa538d')"
    )

    private val roomV5Data = listOf(
        "INSERT INTO user_progress (id, level, currentXp, totalXp, rebirths, maxLevelEver, totalDailiesDone, challengesDone, lastResetDate, lastCompletionDate, lastPerfectDate, perfectDays, streakDays, bestStreak, activeTheme, mbtiType, buffExpiryTime, errorPending, avatarChosen, gender, skinColor, hairColor, hairStyle, eyeStyle, mouthStyle, accessory, outfitColor) " +
            "VALUES (1, 7, 250, 4200, 1, 9, 42, 2, '2026-12-18', '2026-12-17', '2026-12-10', 3, 5, 11, 'MATRIX', 'ENFP', 1999999999999, 1, 1, 'female', 4294119282, 4285211171, 3, 2, 4, 1, 4282085029)",
        "INSERT INTO daily_task (id, title, note, type, branch, difficulty, minutes, xpBase, startDate, isDone) VALUES (1, 'Бег', '30 минут', 'MEDIUM', 'SPORT', 5, 30, 45, '2026-12-17', 0)",
        "INSERT INTO daily_task (id, title, note, type, branch, difficulty, minutes, xpBase, startDate, isDone) VALUES (2, 'Чтение', '', 'EASY', 'BOOKS', 2, 15, 15, '2026-12-18', 1)",
        "INSERT INTO challenge (id, title, branch, durationDays, daysDone, startDate, lastCheckDate, rewardXp, isCompleted) VALUES (1, 'Спринт', 'SPORT', 30, 4, '2026-12-01', '2026-12-17', 600, 0)",
        "INSERT INTO achievement (id, unlockedAt) VALUES ('FIRST_DAILY', 1000), ('LVL_5', 2000)",
        "INSERT INTO tree_branch (branchId, tasksDone) VALUES ('SPORT', 10), ('STUDY', 20), ('HOBBY', 30), ('BOOKS', 40)",
        "INSERT INTO day_log (date, total, done) VALUES ('2026-12-17', 3, 1), ('2026-12-18', 2, 1)",
        "INSERT INTO album (id, title, createdAt) VALUES (1, 'Идеи', 1766000000000)",
        "INSERT INTO album_card (id, albumId, text, description, x, y) VALUES (1, 1, 'Карточка 1', 'Описание', 10.5, -20.25), (2, 1, 'Карточка 2', '', 100.0, 200.0)",
        "INSERT INTO card_link (id, albumId, fromId, toId, color) VALUES (1, 1, 1, 2, 4287137928)",
        "INSERT INTO unfinished_task (id, title, note, type, branch, difficulty, minutes, missedDate) VALUES (1, 'Старая задача', 'заметка', 'HARD', 'STUDY', 8, 60, '2026-12-16')"
    )

    // ============================ Room v1 (app/schemas/.../1.json) ============================

    private val roomV1Ddl = listOf(
        "CREATE TABLE IF NOT EXISTS `user_progress` (`id` INTEGER NOT NULL, `level` INTEGER NOT NULL, `currentXp` INTEGER NOT NULL, `totalXp` INTEGER NOT NULL, `rebirths` INTEGER NOT NULL, `maxLevelEver` INTEGER NOT NULL, `totalDailiesDone` INTEGER NOT NULL, `challengesDone` INTEGER NOT NULL, `lastResetDate` TEXT, `lastCompletionDate` TEXT, `lastPerfectDate` TEXT, `perfectDays` INTEGER NOT NULL, `streakDays` INTEGER NOT NULL, `bestStreak` INTEGER NOT NULL, `activeTheme` TEXT NOT NULL, `mbtiType` TEXT NOT NULL, `buffExpiryTime` INTEGER NOT NULL, `errorPending` INTEGER NOT NULL, `avatarChosen` INTEGER NOT NULL, `gender` TEXT NOT NULL, `skinColor` INTEGER NOT NULL, `hairColor` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        "CREATE TABLE IF NOT EXISTS `daily_task` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `type` TEXT NOT NULL, `branch` TEXT NOT NULL, `difficulty` INTEGER NOT NULL, `minutes` INTEGER NOT NULL, `xpBase` INTEGER NOT NULL, `startDate` TEXT NOT NULL, `isDone` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `challenge` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `branch` TEXT NOT NULL, `durationDays` INTEGER NOT NULL, `daysDone` INTEGER NOT NULL, `startDate` TEXT NOT NULL, `lastCheckDate` TEXT, `rewardXp` INTEGER NOT NULL, `isCompleted` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `achievement` (`id` TEXT NOT NULL, `unlockedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        "CREATE TABLE IF NOT EXISTS `tree_branch` (`branchId` TEXT NOT NULL, `tasksDone` INTEGER NOT NULL, PRIMARY KEY(`branchId`))",
        "CREATE TABLE IF NOT EXISTS `day_log` (`date` TEXT NOT NULL, `total` INTEGER NOT NULL, `done` INTEGER NOT NULL, PRIMARY KEY(`date`))",
        "CREATE TABLE IF NOT EXISTS `album` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)",
        "CREATE TABLE IF NOT EXISTS `album_card` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `albumId` INTEGER NOT NULL, `text` TEXT NOT NULL, `description` TEXT NOT NULL, `x` REAL NOT NULL, `y` REAL NOT NULL, FOREIGN KEY(`albumId`) REFERENCES `album`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE INDEX IF NOT EXISTS `index_album_card_albumId` ON `album_card` (`albumId`)",
        "CREATE TABLE IF NOT EXISTS `card_link` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `albumId` INTEGER NOT NULL, `fromId` INTEGER NOT NULL, `toId` INTEGER NOT NULL, `color` INTEGER NOT NULL, FOREIGN KEY(`albumId`) REFERENCES `album`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`fromId`) REFERENCES `album_card`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`toId`) REFERENCES `album_card`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE INDEX IF NOT EXISTS `index_card_link_albumId` ON `card_link` (`albumId`)",
        "CREATE INDEX IF NOT EXISTS `index_card_link_fromId` ON `card_link` (`fromId`)",
        "CREATE INDEX IF NOT EXISTS `index_card_link_toId` ON `card_link` (`toId`)",
        "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
        "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'c1098009ae7c8f553a087962f4427701')"
    )

    private val roomV1Data = listOf(
        "INSERT INTO user_progress (id, level, currentXp, totalXp, rebirths, maxLevelEver, totalDailiesDone, challengesDone, lastResetDate, lastCompletionDate, lastPerfectDate, perfectDays, streakDays, bestStreak, activeTheme, mbtiType, buffExpiryTime, errorPending, avatarChosen, gender, skinColor, hairColor) " +
            "VALUES (1, 4, 80, 900, 0, 4, 9, 0, '2026-12-18', '2026-12-17', NULL, 0, 2, 2, 'DEFAULT', 'INTJ', 0, 0, 1, 'male', 4294103165, 4285211171)",
        "INSERT INTO daily_task (id, title, type, branch, difficulty, minutes, xpBase, startDate, isDone) VALUES (1, 'Зарядка', 'EASY', 'SPORT', 3, 15, 20, '2026-12-15', 1)",
        "INSERT INTO challenge (id, title, branch, durationDays, daysDone, startDate, lastCheckDate, rewardXp, isCompleted) VALUES (1, 'Курс', 'STUDY', 30, 2, '2026-12-10', '2026-12-12', 600, 0)",
        "INSERT INTO achievement (id, unlockedAt) VALUES ('FIRST_DAILY', 1000)",
        "INSERT INTO tree_branch (branchId, tasksDone) VALUES ('SPORT', 3), ('STUDY', 1), ('HOBBY', 0), ('BOOKS', 0)",
        "INSERT INTO day_log (date, total, done) VALUES ('2026-12-17', 1, 1)",
        "INSERT INTO album (id, title, createdAt) VALUES (1, 'Старый альбом', 1700000000000)",
        "INSERT INTO album_card (id, albumId, text, description, x, y) VALUES (1, 1, 'A', '', 1.0, 2.0), (2, 1, 'B', '', 3.0, 4.0)",
        "INSERT INTO card_link (id, albumId, fromId, toId, color) VALUES (1, 1, 1, 2, 4287137928)"
    )
}
