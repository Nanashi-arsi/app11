package com.example.app11.shared.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.app11.shared.data.SqlDelightAchievementRepository
import com.example.app11.shared.data.SqlDelightAlbumRepository
import com.example.app11.shared.data.SqlDelightChallengeRepository
import com.example.app11.shared.data.SqlDelightDayRepository
import com.example.app11.shared.data.SqlDelightProfileRepository
import com.example.app11.shared.data.SqlDelightSevenWhyRepository
import com.example.app11.shared.data.SqlDelightTaskRepository
import com.example.app11.shared.data.SqlDelightTreeRepository
import com.example.app11.shared.domain.model.Appearance
import com.example.app11.shared.domain.model.Branch
import com.example.app11.shared.domain.model.TaskType
import com.example.app11.shared.domain.model.toAppearance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import java.sql.DriverManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Тест миграции базы Room v5 → SQLDelight v12 БЕЗ ПОТЕРИ ДАННЫХ.
 *
 * На Windows-JVM нет нативной библиотеки SQLCipher, поэтому файл базы создаётся
 * в plaintext обычным sqlite-jdbc, но со СХЕМОЙ Room (DDL и identity_hash взяты
 * из app/schemas/5.json и 1.json) и с тем же PRAGMA user_version, что и у реальной
 * зашифрованной базы. Дальше файл открывается ровно тем же кодовым путём SQLDelight,
 * что и на Android: `App11Database.Schema` (version = 12) + миграции 1.sqm..11.sqm.
 *
 * На Android вместо JdbcSqliteDriver используется AndroidSqliteDriver + SQLCipher
 * SupportOpenHelperFactory, но логика версий та же: SupportSQLiteOpenHelper сравнивает
 * PRAGMA user_version с version схемы (12): при равных версиях onUpgrade не вызывается,
 * при разных — применяются недостающие .sqm (для файла v5 это 5.sqm..11.sqm).
 */
class MigrationFromRoomTest {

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
        // Room всегда создаёт служебную таблицу с identity_hash схемы (5.json: 35fde7990a801f5cae29fa9089fa538d)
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
        // Даже если Room оставил «висячую» запись в архиве — она должна сохраниться
        "INSERT INTO unfinished_task (id, title, note, type, branch, difficulty, minutes, missedDate) VALUES (1, 'Старая задача', 'заметка', 'HARD', 'STUDY', 8, 60, '2026-12-16')",
        "PRAGMA user_version = 5"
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
        // 1.json: identityHash = c1098009ae7c8f553a087962f4427701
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
        "INSERT INTO card_link (id, albumId, fromId, toId, color) VALUES (1, 1, 1, 2, 4287137928)",
        "PRAGMA user_version = 1"
    )

    // ============================ Тесты ============================

    @Test
    fun roomV5DatabaseOpensWithSqlDelightMigratingToV12AndKeepsAllData() = runBlocking {
        val file = newDbFile("room_v5")
        createLegacyDb(file, roomV5Ddl + roomV5Data)

        // Открываем так же, как AndroidSqliteDriver.Callback: схема v12, user_version в файле = 5.
        // Драйвер применяет 5.sqm..11.sqm, данные старых таблиц не трогают.
        val driver = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(url = url(file), schema = App11Database.Schema)
        try {
            assertEquals(12L, userVersion(driver), "user_version должен подняться до 12")
            assertEquals(12, App11Database.Schema.version)

            val db = createApp11Database(driver)
            assertTrue(tableExists(driver, "seven_why_session"))
            assertEquals(0, SqlDelightSevenWhyRepository(db).list().size)
            assertTrue(columnExists(driver, "day_log", "isClosed"))
            assertTrue(tableExists(driver, "day_event"))
            assertTrue(indexExists(driver, "index_day_event_date"))
            assertRoomV5DataIntact(db)
        } finally {
            driver.close()
            file.delete()
        }
    }

    @Test
    fun roomV5DataSurvivesMigrationToV12WithoutRecreatingTables() {
        // Дополнительная страховка: открытие файла v5 к схеме v12 вызывает только
        // migrate (5.sqm..11.sqm), а не schema.create — таблицы не пересоздаются, данные целы.
        val file = newDbFile("room_v5_raw")
        createLegacyDb(file, roomV5Ddl + roomV5Data)
        val driver = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(url = url(file), schema = App11Database.Schema)
        try {
            val db = createApp11Database(driver)
            assertEquals(1, SqlDelightProfileRepository(db).getProgress()?.let { 1 } ?: 0)
            assertEquals(2, SqlDelightTaskRepository(db).countTasks())
        } finally {
            driver.close()
            file.delete()
        }
    }

    @Test
    fun roomV1DatabaseMigratesToV12KeepsDataAndAddsNewColumnsAndArchive() = runBlocking {
        val file = newDbFile("room_v1")
        createLegacyDb(file, roomV1Ddl + roomV1Data)

        val driver = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(url = url(file), schema = App11Database.Schema)
        try {
            assertEquals(12L, userVersion(driver), "миграция должна поднять user_version до 12")

            val db = createApp11Database(driver)
            val profileRepo = SqlDelightProfileRepository(db)
            val taskRepo = SqlDelightTaskRepository(db)

            // Старые данные игрока целы
            val p = profileRepo.getProgress()
            assertNotNull(p)
            assertEquals(4, p.level)
            assertEquals(80L, p.currentXp)
            assertEquals(900L, p.totalXp)
            assertEquals(9, p.totalDailiesDone)
            assertEquals("2026-12-18", p.lastResetDate)
            assertEquals("2026-12-17", p.lastCompletionDate)
            assertEquals("DEFAULT", p.activeTheme)
            assertEquals("INTJ", p.mbtiType)
            assertEquals(2, p.streakDays)
            assertTrue(p.avatarChosen)
            assertEquals("male", p.gender)
            assertEquals(4294103165L, p.skinColor)
            assertEquals(4285211171L, p.hairColor)

            // 2.sqm: новые колонки внешности получили дефолты
            assertEquals(0, p.hairStyle)
            assertEquals(0, p.eyeStyle)
            assertEquals(0, p.mouthStyle)
            assertEquals(0, p.accessory)
            assertEquals(4282085029L, p.outfitColor)

            // 6.sqm: колонки аватара получили дефолтные значения
            assertEquals("circle", p.avatarFrameShape)
            assertEquals("thin", p.avatarFrameStyle)
            assertEquals("primary", p.avatarGlowColor)
            assertEquals("novice", p.avatarTitleId)

            // 7.sqm: цвет звезды получил дефолтное значение
            assertEquals("white", p.avatarStarColor)

            // 8.sqm: тип одежды получил дефолтное значение
            assertEquals("tshirt", p.outfitType)

            // 3.sqm: у старого дейлика появилось пустое описание, остальные поля целы
            val t = taskRepo.getTask(1L)
            assertNotNull(t)
            assertEquals("Зарядка", t.title)
            assertEquals("", t.note)
            assertEquals(TaskType.EASY, t.type)
            assertEquals(Branch.SPORT, t.branch)
            assertEquals(3, t.difficulty)
            assertEquals(15, t.minutes)
            assertEquals(20, t.xpBase)
            assertEquals("2026-12-15", t.startDate)
            assertTrue(t.isDone)

            // 4.sqm: таблица архива и индексы 1.sqm/4.sqm созданы
            assertTrue(indexExists(driver, "index_daily_task_startDate"))
            assertTrue(indexExists(driver, "index_unfinished_task_missedDate"))
            assertTrue(tableExists(driver, "unfinished_task"))
            assertTrue(taskRepo.observeUnfinished().first().isEmpty())

            // 5.sqm: таблица сессий рефлексии «7 почему» создана, старые таблицы целы
            assertTrue(tableExists(driver, "seven_why_session"))
            assertEquals(0, SqlDelightSevenWhyRepository(db).list().size)

            // 9.sqm: блокировка дня и таблица событий календаря
            assertTrue(columnExists(driver, "day_log", "isClosed"))
            assertTrue(tableExists(driver, "day_event"))
            assertTrue(indexExists(driver, "index_day_event_date"))

            // Остальные таблицы не пострадали
            val challenges = SqlDelightChallengeRepository(db)
            assertEquals("Курс", challenges.getActiveChallenge()?.title)
            assertEquals(2, challenges.getActiveChallenge()?.daysDone)
            assertEquals(1, SqlDelightAchievementRepository(db).countAchievements())
            val tree = SqlDelightTreeRepository(db)
            assertEquals(3, tree.getBranch("SPORT")?.tasksDone)
            assertEquals(4, tree.totalBranchTasks())
            val days = SqlDelightDayRepository(db)
            assertEquals(1, days.countDayLogs())
            assertEquals(false, days.getDayLog("2026-12-17")?.isClosed)
            assertTrue(days.getDayEvents("2026-12-17").isEmpty())
            val albums = SqlDelightAlbumRepository(db)
            assertEquals("Старый альбом", albums.observeAlbums().first().single().title)
            val cards = albums.observeCards(1L).first()
            assertEquals(listOf("A", "B"), cards.map { it.text })
            assertEquals(1, albums.observeLinks(1L).first().size)
            assertFalse(columnExists(driver, "album_card", "nonexistent"))
            assertTrue(columnExists(driver, "user_progress", "hairStyle"))
            assertTrue(columnExists(driver, "daily_task", "note"))

            // После миграции можно писать в новые колонки и таблицы
            profileRepo.setAppearance(Appearance(gender = "female", hairStyle = 2, outfitColor = 0xFF112233))
            val after = profileRepo.getProgress()!!
            assertTrue(after.avatarChosen)
            assertEquals("female", after.gender)
            assertEquals(2, after.hairStyle)
            assertEquals(0xFF112233, after.outfitColor)
            assertEquals(900L, after.totalXp)

            taskRepo.deleteTask(t)
            assertNull(taskRepo.getTask(1L))
            assertEquals(0, taskRepo.countTasks())
        } finally {
            driver.close()
            file.delete()
        }
    }

    @Test
    fun sqlDelightV6DatabaseMigratesToV12KeepsDataAndAddsAvatarColumns() = runBlocking {
        // Файл в схеме v6 (user_progress без колонок аватара, day_log без isClosed) + user_version = 6:
        // открытие схемой v12 применяет 6.sqm..11.sqm — строки целы, колонки получают дефолты.
        val file = newDbFile("sql_v6")
        createLegacyDb(
            file,
            listOf(
                "CREATE TABLE user_progress (id INTEGER NOT NULL PRIMARY KEY, level INTEGER NOT NULL, currentXp INTEGER NOT NULL, totalXp INTEGER NOT NULL, rebirths INTEGER NOT NULL, maxLevelEver INTEGER NOT NULL, totalDailiesDone INTEGER NOT NULL, challengesDone INTEGER NOT NULL, lastResetDate TEXT, lastCompletionDate TEXT, lastPerfectDate TEXT, perfectDays INTEGER NOT NULL, streakDays INTEGER NOT NULL, bestStreak INTEGER NOT NULL, activeTheme TEXT NOT NULL, mbtiType TEXT NOT NULL, buffExpiryTime INTEGER NOT NULL, errorPending INTEGER NOT NULL, avatarChosen INTEGER NOT NULL, gender TEXT NOT NULL, skinColor INTEGER NOT NULL, hairColor INTEGER NOT NULL, hairStyle INTEGER NOT NULL DEFAULT 0, eyeStyle INTEGER NOT NULL DEFAULT 0, mouthStyle INTEGER NOT NULL DEFAULT 0, accessory INTEGER NOT NULL DEFAULT 0, outfitColor INTEGER NOT NULL DEFAULT 4282085029)",
                "INSERT INTO user_progress (id, level, currentXp, totalXp, rebirths, maxLevelEver, totalDailiesDone, challengesDone, lastResetDate, lastCompletionDate, lastPerfectDate, perfectDays, streakDays, bestStreak, activeTheme, mbtiType, buffExpiryTime, errorPending, avatarChosen, gender, skinColor, hairColor, hairStyle, eyeStyle, mouthStyle, accessory, outfitColor) VALUES (1, 7, 250, 4200, 1, 9, 42, 2, '2026-12-18', '2026-12-17', '2026-12-10', 3, 5, 11, 'MATRIX', 'ENFP', 1999999999999, 1, 1, 'female', 4294119282, 4285211171, 3, 2, 4, 1, 4282085029)",
                "CREATE TABLE day_log (date TEXT NOT NULL PRIMARY KEY, total INTEGER NOT NULL, done INTEGER NOT NULL)",
                "INSERT INTO day_log (date, total, done) VALUES ('2026-12-17', 3, 1)",
                "PRAGMA user_version = 6"
            )
        )
        val driver = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(url = url(file), schema = App11Database.Schema)
        try {
            assertEquals(12L, userVersion(driver), "user_version должен подняться до 12")
            val db = createApp11Database(driver)
            val repo = SqlDelightProfileRepository(db)
            val days = SqlDelightDayRepository(db)

            // 9.sqm: блокировка дня по умолчанию 0, таблица событий создана
            assertTrue(columnExists(driver, "day_log", "isClosed"))
            assertTrue(tableExists(driver, "day_event"))
            assertTrue(indexExists(driver, "index_day_event_date"))
            assertEquals(false, days.getDayLog("2026-12-17")?.isClosed)
            assertEquals(1, days.getDayLog("2026-12-17")?.done)

            // Старые данные целы
            val p = repo.getProgress()
            assertNotNull(p)
            assertEquals(7, p.level)
            assertEquals(4200L, p.totalXp)
            assertEquals("MATRIX", p.activeTheme)
            assertEquals("female", p.gender)
            assertEquals(4282085029L, p.outfitColor)

            // Новые колонки получили дефолтные значения
            assertEquals("circle", p.avatarFrameShape)
            assertEquals("thin", p.avatarFrameStyle)
            assertEquals("primary", p.avatarGlowColor)
            assertEquals("novice", p.avatarTitleId)
            assertEquals("white", p.avatarStarColor)
            assertEquals("tshirt", p.outfitType)

            // Round-trip новых полей (master открыт при 1 перерождении)
            repo.setAppearance(
                p.toAppearance().copy(
                    avatarFrameShape = "hexagon", avatarFrameStyle = "gradient",
                    avatarGlowColor = "purple", avatarTitleId = "master"
                )
            )
            val q = repo.getProgress()!!
            assertEquals("hexagon", q.avatarFrameShape)
            assertEquals("gradient", q.avatarFrameStyle)
            assertEquals("purple", q.avatarGlowColor)
            assertEquals("master", q.avatarTitleId)

            // Неизвестные id заменяются дефолтами при сохранении
            repo.setAppearance(q.toAppearance().copy(avatarFrameShape = "star", avatarGlowColor = "neon"))
            val r = repo.getProgress()!!
            assertEquals("circle", r.avatarFrameShape)
            assertEquals("primary", r.avatarGlowColor)

            // Закрытый титул (legend: уровень 20 или 3 перерождения) не сохраняется
            repo.setAppearance(r.toAppearance().copy(avatarTitleId = "legend"))
            assertEquals("master", repo.getProgress()!!.avatarTitleId)
        } finally {
            driver.close()
            file.delete()
        }
    }

    @Test
    fun sqlDelightV7DatabaseMigratesToV12KeepingDataAndAddsStarColor() = runBlocking {
        // Файл в схеме v7 (user_progress с колонками аватара, без avatarStarColor, day_log без isClosed) + user_version = 7:
        // открытие схемой v12 применяет 7.sqm..11.sqm — строки целы, колонки получают дефолты.
        val file = newDbFile("sql_v7")
        createLegacyDb(
            file,
            listOf(
                "CREATE TABLE user_progress (id INTEGER NOT NULL PRIMARY KEY, level INTEGER NOT NULL, currentXp INTEGER NOT NULL, totalXp INTEGER NOT NULL, rebirths INTEGER NOT NULL, maxLevelEver INTEGER NOT NULL, totalDailiesDone INTEGER NOT NULL, challengesDone INTEGER NOT NULL, lastResetDate TEXT, lastCompletionDate TEXT, lastPerfectDate TEXT, perfectDays INTEGER NOT NULL, streakDays INTEGER NOT NULL, bestStreak INTEGER NOT NULL, activeTheme TEXT NOT NULL, mbtiType TEXT NOT NULL, buffExpiryTime INTEGER NOT NULL, errorPending INTEGER NOT NULL, avatarChosen INTEGER NOT NULL, gender TEXT NOT NULL, skinColor INTEGER NOT NULL, hairColor INTEGER NOT NULL, hairStyle INTEGER NOT NULL DEFAULT 0, eyeStyle INTEGER NOT NULL DEFAULT 0, mouthStyle INTEGER NOT NULL DEFAULT 0, accessory INTEGER NOT NULL DEFAULT 0, outfitColor INTEGER NOT NULL DEFAULT 4282085029, avatarFrameShape TEXT NOT NULL DEFAULT 'circle', avatarFrameStyle TEXT NOT NULL DEFAULT 'thin', avatarGlowColor TEXT NOT NULL DEFAULT 'primary', avatarTitleId TEXT NOT NULL DEFAULT 'novice')",
                "INSERT INTO user_progress (id, level, currentXp, totalXp, rebirths, maxLevelEver, totalDailiesDone, challengesDone, lastResetDate, lastCompletionDate, lastPerfectDate, perfectDays, streakDays, bestStreak, activeTheme, mbtiType, buffExpiryTime, errorPending, avatarChosen, gender, skinColor, hairColor, hairStyle, eyeStyle, mouthStyle, accessory, outfitColor, avatarFrameShape, avatarFrameStyle, avatarGlowColor, avatarTitleId) VALUES (1, 7, 250, 4200, 1, 9, 42, 2, '2026-12-18', '2026-12-17', '2026-12-10', 3, 5, 11, 'MATRIX', 'ENFP', 1999999999999, 1, 1, 'female', 4294119282, 4285211171, 3, 2, 4, 1, 4282085029, 'hexagon', 'gradient', 'purple', 'master')",
                "CREATE TABLE day_log (date TEXT NOT NULL PRIMARY KEY, total INTEGER NOT NULL, done INTEGER NOT NULL)",
                "INSERT INTO day_log (date, total, done) VALUES ('2026-12-17', 3, 1)",
                "PRAGMA user_version = 7"
            )
        )
        val driver = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(url = url(file), schema = App11Database.Schema)
        try {
            assertEquals(12L, userVersion(driver), "user_version должен подняться до 12")
            val db = createApp11Database(driver)
            val repo = SqlDelightProfileRepository(db)
            val days = SqlDelightDayRepository(db)

            // 9.sqm: блокировка дня по умолчанию 0, таблица событий создана
            assertTrue(columnExists(driver, "day_log", "isClosed"))
            assertTrue(tableExists(driver, "day_event"))
            assertTrue(indexExists(driver, "index_day_event_date"))
            assertEquals(false, days.getDayLog("2026-12-17")?.isClosed)
            assertEquals(1, days.getDayLog("2026-12-17")?.done)

            // Старые данные целы, включая выбранную внешность
            val p = repo.getProgress()
            assertNotNull(p)
            assertEquals(7, p.level)
            assertEquals(4200L, p.totalXp)
            assertEquals("MATRIX", p.activeTheme)
            assertEquals("female", p.gender)
            assertEquals("hexagon", p.avatarFrameShape)
            assertEquals("gradient", p.avatarFrameStyle)
            assertEquals("purple", p.avatarGlowColor)
            assertEquals("master", p.avatarTitleId)

            // 7.sqm: новая колонка получила дефолт, старые данные не тронуты
            assertEquals("white", p.avatarStarColor)

            // 8.sqm: тип одежды получил дефолтное значение
            assertEquals("tshirt", p.outfitType)

            // Round-trip нового поля после миграции
            repo.setAvatarStarColor("gold")
            assertEquals("gold", repo.getProgress()!!.avatarStarColor)
            repo.setAvatarStarColor("neon")
            assertEquals("white", repo.getProgress()!!.avatarStarColor)
        } finally {
            driver.close()
            file.delete()
        }
    }

    @Test
    fun sqlDelightV9DatabaseMigratesToV12AddingDayLockEventsAndNickname() = runBlocking {
        // Файл в полной схеме v9 (все таблицы v9: user_progress без nickname, day_log без isClosed, нет day_event) + user_version = 9:
        // открытие схемой v12 применяет 9.sqm и 10.sqm — существующие строки day_log сохраняются с isClosed = false,
        // а существующая строка user_progress сохраняется с nickname = 'Novice'.
        val file = newDbFile("sql_v9")
        createLegacyDb(
            file,
            roomV5Ddl + listOf(
                "CREATE TABLE IF NOT EXISTS seven_why_session (id TEXT NOT NULL PRIMARY KEY, question TEXT NOT NULL, answers TEXT NOT NULL, conclusion TEXT, created_at TEXT NOT NULL)",
                "ALTER TABLE user_progress ADD COLUMN avatarFrameShape TEXT NOT NULL DEFAULT 'circle'",
                "ALTER TABLE user_progress ADD COLUMN avatarFrameStyle TEXT NOT NULL DEFAULT 'thin'",
                "ALTER TABLE user_progress ADD COLUMN avatarGlowColor TEXT NOT NULL DEFAULT 'primary'",
                "ALTER TABLE user_progress ADD COLUMN avatarTitleId TEXT NOT NULL DEFAULT 'novice'",
                "ALTER TABLE user_progress ADD COLUMN avatarStarColor TEXT NOT NULL DEFAULT 'white'",
                "ALTER TABLE user_progress ADD COLUMN outfitType TEXT NOT NULL DEFAULT 'tshirt'",
                "INSERT INTO user_progress (id, level, currentXp, totalXp, rebirths, maxLevelEver, totalDailiesDone, challengesDone, lastResetDate, lastCompletionDate, lastPerfectDate, perfectDays, streakDays, bestStreak, activeTheme, mbtiType, buffExpiryTime, errorPending, avatarChosen, gender, skinColor, hairColor, hairStyle, eyeStyle, mouthStyle, accessory, outfitColor, avatarFrameShape, avatarFrameStyle, avatarGlowColor, avatarTitleId, avatarStarColor, outfitType) " +
                    "VALUES (1, 7, 250, 4200, 1, 9, 42, 2, '2026-12-18', '2026-12-17', '2026-12-10', 3, 5, 11, 'MATRIX', 'ENFP', 1999999999999, 1, 1, 'female', 4294119282, 4285211171, 3, 2, 4, 1, 4282085029, 'hexagon', 'gradient', 'purple', 'master', 'gold', 'hoodie')",
                "INSERT INTO day_log (date, total, done) VALUES ('2026-12-17', 3, 2), ('2026-12-18', 1, 0)",
                "PRAGMA user_version = 9"
            )
        )
        val driver = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(url = url(file), schema = App11Database.Schema)
        try {
            assertEquals(12L, userVersion(driver), "user_version должен подняться до 12")
            assertEquals(12, App11Database.Schema.version)
            assertTrue(columnExists(driver, "day_log", "isClosed"))
            assertTrue(tableExists(driver, "day_event"))
            assertTrue(indexExists(driver, "index_day_event_date"))
            assertTrue(columnExists(driver, "user_progress", "nickname"))

            val db = createApp11Database(driver)
            val days = SqlDelightDayRepository(db)
            assertEquals(2, days.countDayLogs())
            assertEquals(2, days.getDayLog("2026-12-17")?.done)
            assertEquals(false, days.getDayLog("2026-12-17")?.isClosed)
            assertEquals(1, days.getDayLog("2026-12-18")?.total)
            assertEquals(false, days.getDayLog("2026-12-18")?.isClosed)
            assertTrue(days.getDayEvents("2026-12-17").isEmpty())

            val p = SqlDelightProfileRepository(db).getProgress()
            assertNotNull(p)
            assertEquals(7, p.level)
            assertEquals(4200L, p.totalXp)
            assertEquals("gold", p.avatarStarColor)
            assertEquals("hoodie", p.outfitType)
            assertEquals("Novice", p.nickname)
        } finally {
            driver.close()
            file.delete()
        }
    }

    @Test
    fun sqlDelightV10DatabaseMigratesToV12AddingNickname() = runBlocking {
        // Файл в схеме v10 (user_progress без nickname) + user_version = 10:
        // открытие схемой v12 применяет 10.sqm — существующая строка сохраняется с nickname = 'Novice'.
        val file = newDbFile("sql_v10")
        createLegacyDb(
            file,
            listOf(
                """CREATE TABLE user_progress (
                    id INTEGER NOT NULL PRIMARY KEY, level INTEGER NOT NULL, currentXp INTEGER NOT NULL,
                    totalXp INTEGER NOT NULL, rebirths INTEGER NOT NULL, maxLevelEver INTEGER NOT NULL,
                    totalDailiesDone INTEGER NOT NULL, challengesDone INTEGER NOT NULL,
                    lastResetDate TEXT, lastCompletionDate TEXT, lastPerfectDate TEXT,
                    perfectDays INTEGER NOT NULL, streakDays INTEGER NOT NULL, bestStreak INTEGER NOT NULL,
                    activeTheme TEXT NOT NULL, mbtiType TEXT NOT NULL, buffExpiryTime INTEGER NOT NULL,
                    errorPending INTEGER NOT NULL, avatarChosen INTEGER NOT NULL,
                    gender TEXT NOT NULL, skinColor INTEGER NOT NULL, hairColor INTEGER NOT NULL,
                    hairStyle INTEGER NOT NULL, eyeStyle INTEGER NOT NULL, mouthStyle INTEGER NOT NULL,
                    accessory INTEGER NOT NULL, outfitColor INTEGER NOT NULL,
                    avatarFrameShape TEXT NOT NULL DEFAULT 'circle', avatarFrameStyle TEXT NOT NULL DEFAULT 'thin',
                    avatarGlowColor TEXT NOT NULL DEFAULT 'primary', avatarTitleId TEXT NOT NULL DEFAULT 'novice',
                    avatarStarColor TEXT NOT NULL DEFAULT 'white', outfitType TEXT NOT NULL DEFAULT 'tshirt'
                )""",
                """INSERT INTO user_progress (
                    id, level, currentXp, totalXp, rebirths, maxLevelEver, totalDailiesDone, challengesDone,
                    lastResetDate, lastCompletionDate, lastPerfectDate, perfectDays, streakDays, bestStreak,
                    activeTheme, mbtiType, buffExpiryTime, errorPending, avatarChosen,
                    gender, skinColor, hairColor, hairStyle, eyeStyle, mouthStyle, accessory, outfitColor
                ) VALUES (1, 5, 42, 500, 1, 10, 20, 2, '2026-12-20', '2026-12-20', NULL, 1, 3, 7, 'obsidian', 'INTJ', 0, 0, 1, 'male', 0, 0, 0, 0, 0, 0, 0)""",
                "PRAGMA user_version = 10"
            )
        )
        val driver = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(url = url(file), schema = App11Database.Schema)
        try {
            assertEquals(12L, userVersion(driver), "user_version должен подняться до 12")
            assertEquals(12, App11Database.Schema.version)
            assertTrue(columnExists(driver, "user_progress", "nickname"))

            val db = createApp11Database(driver)
            val repo = SqlDelightProfileRepository(db)
            val p = repo.getProgress()
            assertNotNull(p)
            assertEquals(5, p.level)
            assertEquals(500L, p.totalXp)
            assertEquals("Novice", p.nickname)
            repo.setAppearance(p.toAppearance().copy(nickname = "  Sky   Runner  "))
            assertEquals("Sky Runner", repo.getProgress()?.nickname)
        } finally {
            driver.close()
            file.delete()
        }
    }

    @Test
    fun sqlDelightV11DatabaseMigratesToV12AddingQuestTable() = runBlocking {
        val file = newDbFile("sql_v11")
        createLegacyDb(
            file,
            roomV5Ddl + listOf(
                "CREATE TABLE IF NOT EXISTS seven_why_session (id TEXT NOT NULL PRIMARY KEY, question TEXT NOT NULL, answers TEXT NOT NULL, conclusion TEXT, created_at TEXT NOT NULL)",
                "ALTER TABLE user_progress ADD COLUMN avatarFrameShape TEXT NOT NULL DEFAULT 'circle'",
                "ALTER TABLE user_progress ADD COLUMN avatarFrameStyle TEXT NOT NULL DEFAULT 'thin'",
                "ALTER TABLE user_progress ADD COLUMN avatarGlowColor TEXT NOT NULL DEFAULT 'primary'",
                "ALTER TABLE user_progress ADD COLUMN avatarTitleId TEXT NOT NULL DEFAULT 'novice'",
                "ALTER TABLE user_progress ADD COLUMN avatarStarColor TEXT NOT NULL DEFAULT 'white'",
                "ALTER TABLE user_progress ADD COLUMN outfitType TEXT NOT NULL DEFAULT 'tshirt'",
                "ALTER TABLE user_progress ADD COLUMN nickname TEXT NOT NULL DEFAULT 'Novice'",
                "ALTER TABLE day_log ADD COLUMN isClosed INTEGER NOT NULL DEFAULT 0",
                "CREATE TABLE IF NOT EXISTS day_event (id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, date TEXT NOT NULL, title TEXT NOT NULL, description TEXT NOT NULL DEFAULT '', time TEXT, icon TEXT NOT NULL DEFAULT 'CALENDAR', category TEXT NOT NULL DEFAULT 'GENERAL', createdAt INTEGER NOT NULL)",
                "CREATE INDEX IF NOT EXISTS index_day_event_date ON day_event(date)",
                "PRAGMA user_version = 11"
            )
        )
        val driver = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(url = url(file), schema = App11Database.Schema)
        try {
            assertEquals(12L, userVersion(driver), "user_version должен подняться до 12")
            assertEquals(12, App11Database.Schema.version)
            assertTrue(tableExists(driver, "quest"))
            assertTrue(indexExists(driver, "index_quest_completed"))
        } finally {
            driver.close()
            file.delete()
        }
    }

    @Test
    fun freshDatabaseIsCreatedAsV12WithAllThirteenTables() = runBlocking {
        val file = newDbFile("fresh")
        val driver = app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(url = url(file), schema = App11Database.Schema)
        try {
            assertEquals(12L, userVersion(driver))
            assertEquals(12, App11Database.Schema.version)
            listOf(
                "user_progress", "daily_task", "challenge", "achievement", "tree_branch",
                "day_log", "day_event", "album", "album_card", "card_link", "unfinished_task", "seven_why_session", "quest"
            ).forEach { assertTrue(tableExists(driver, it), "нет таблицы $it") }
            assertTrue(columnExists(driver, "day_log", "isClosed"))
            assertTrue(indexExists(driver, "index_day_event_date"))
            assertTrue(columnExists(driver, "user_progress", "nickname"))
            assertTrue(indexExists(driver, "index_quest_completed"))

            val db = createApp11Database(driver)
            assertNull(SqlDelightProfileRepository(db).getProgress())
            assertEquals(0, SqlDelightTaskRepository(db).countTasks())
            assertTrue(SqlDelightProfileRepository(db).observeProgress().first() == null)
        } finally {
            driver.close()
            file.delete()
        }
    }

    // ============================ Проверка данных Room v5 ============================

    private suspend fun assertRoomV5DataIntact(db: App11Database) {
        val profileRepo = SqlDelightProfileRepository(db)
        val taskRepo = SqlDelightTaskRepository(db)

        val p = profileRepo.getProgress()
        assertNotNull(p)
        assertEquals(7, p.level)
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

        // 6.sqm: колонки аватара получили дефолтные значения
        assertEquals("circle", p.avatarFrameShape)
        assertEquals("thin", p.avatarFrameStyle)
        assertEquals("primary", p.avatarGlowColor)
        assertEquals("novice", p.avatarTitleId)

        // 7.sqm: цвет звезды получил дефолтное значение
        assertEquals("white", p.avatarStarColor)
        // 8.sqm: тип одежды получил дефолтное значение
        assertEquals("tshirt", p.outfitType)
        assertEquals(p, profileRepo.observeProgress().first())

        // Дейлики и заметки
        assertEquals(2, taskRepo.countTasks())
        val run = taskRepo.getTask(1L)
        assertNotNull(run)
        assertEquals("Бег", run.title)
        assertEquals("30 минут", run.note)
        assertEquals(TaskType.MEDIUM, run.type)
        assertEquals(Branch.SPORT, run.branch)
        assertEquals(45, run.xpBase)
        assertFalse(run.isDone)
        val read = taskRepo.getTask(2L)
        assertNotNull(read)
        assertEquals("Чтение", read.title)
        assertTrue(read.isDone)
        assertEquals(1, taskRepo.getVisibleTasks("2026-12-17").size)
        assertEquals(2, taskRepo.getVisibleTasks("2026-12-18").size)

        // Архив невыполненных
        val unfinished = taskRepo.observeUnfinished().first()
        assertEquals(1, unfinished.size)
        assertEquals("Старая задача", unfinished.single().title)
        assertEquals("заметка", unfinished.single().note)
        assertEquals("2026-12-16", unfinished.single().missedDate)

        // Челлендж, ачивки, дерево, календарь
        val ch = SqlDelightChallengeRepository(db).getActiveChallenge()
        assertNotNull(ch)
        assertEquals("Спринт", ch.title)
        assertEquals(30, ch.durationDays)
        assertEquals(4, ch.daysDone)
        assertEquals(600, ch.rewardXp)
        assertEquals(setOf("FIRST_DAILY", "LVL_5"), SqlDelightAchievementRepository(db).getAchievementIds().toSet())
        val tree = SqlDelightTreeRepository(db)
        assertEquals(listOf(10, 20, 30, 40), listOf("SPORT", "STUDY", "HOBBY", "BOOKS").map { tree.getBranch(it)!!.tasksDone })
        assertEquals(100, tree.totalBranchTasks())
        val days = SqlDelightDayRepository(db)
        assertEquals(2, days.countDayLogs())
        assertEquals(1, days.getDayLog("2026-12-17")?.done)
        assertEquals(false, days.getDayLog("2026-12-17")?.isClosed)
        assertEquals(2, days.getDayLog("2026-12-18")?.total)
        assertEquals(false, days.getDayLog("2026-12-18")?.isClosed)
        assertTrue(days.getDayEvents("2026-12-17").isEmpty())

        // Альбомы, карточки, связи
        val albums = SqlDelightAlbumRepository(db)
        val album = albums.observeAlbums().first().single()
        assertEquals("Идеи", album.title)
        assertEquals(1766000000000L, album.createdAt)
        val cards = albums.observeCards(album.id).first()
        assertEquals(listOf("Карточка 1", "Карточка 2"), cards.map { it.text })
        assertEquals(10.5f, cards[0].x)
        assertEquals(-20.25f, cards[0].y)
        val link = albums.observeLinks(album.id).first().single()
        assertEquals(cards[0].id to cards[1].id, link.fromId to link.toId)
        assertEquals(4287137928L, link.color)
    }

    // ============================ Вспомогательное ============================

    private fun newDbFile(prefix: String): File {
        val dir = File(System.getProperty("java.io.tmpdir"), "app11_migration_test").apply { mkdirs() }
        return File(dir, "${prefix}_${System.nanoTime()}.db")
    }

    private fun url(file: File) = "jdbc:sqlite:${file.absolutePath.replace('\\', '/')}"

    private fun createLegacyDb(file: File, sql: List<String>) {
        DriverManager.getConnection(url(file)).use { conn ->
            conn.createStatement().use { st ->
                sql.forEach { st.execute(it) }
            }
        }
    }

    private fun userVersion(driver: SqlDriver): Long =
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA user_version",
            mapper = { cursor ->
                QueryResult.Value(if (cursor.next().value) cursor.getLong(0) else null)
            },
            parameters = 0
        ).value ?: 0L

    private fun tableExists(driver: SqlDriver, table: String): Boolean =
        queryLong(
            driver,
            "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = '$table'"
        ) > 0

    private fun indexExists(driver: SqlDriver, index: String): Boolean =
        queryLong(
            driver,
            "SELECT COUNT(*) FROM sqlite_master WHERE type = 'index' AND name = '$index'"
        ) > 0

    private fun columnExists(driver: SqlDriver, table: String, column: String): Boolean =
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA table_info(`$table`)",
            mapper = { cursor ->
                var found = false
                while (cursor.next().value) {
                    if (cursor.getString(1) == column) found = true
                }
                QueryResult.Value(found)
            },
            parameters = 0
        ).value

    private fun queryLong(driver: SqlDriver, sql: String): Long =
        driver.executeQuery(
            identifier = null,
            sql = sql,
            mapper = { cursor ->
                QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L)
            },
            parameters = 0
        ).value
}
