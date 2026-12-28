package com.example.app11.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.app11.reminder.SmartNotificationScheduler
import com.example.app11.reminder.SmartNotificationSettings
import com.example.app11.shared.db.App11Database
import com.example.app11.shared.domain.rules.GameRules
import com.example.app11.shared.module.Module11
import com.example.app11.shared.module.ModuleRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.koin.core.context.GlobalContext

/**
 * Портативный экспорт/импорт логических данных в JSON (без ключей шифрования и секретов).
 * Импорт выполняется в одной транзакции SQLDelight: при любой ошибке база откатывается целиком.
 */
object DataBackupManager {
    private const val TAG = "App11Backup"
    private const val APP_ID = "app11"
    private const val FORMAT_VERSION = 1
    private const val FEATURE_PREFS = "app11_features"
    private const val KEY_COMBO_ENABLED = "feature_combo_enabled"
    private const val KEY_PRESTIGE_ENABLED = "feature_prestige_enabled"

    sealed class BackupResult {
        data class Exported(val bytes: Int) : BackupResult()
        data class Imported(val summaryEn: String, val summaryRu: String) : BackupResult()
        data class Failed(val errorEn: String, val errorRu: String) : BackupResult()
    }

    fun exportToUri(ctx: Context, uri: Uri): BackupResult = try {
        val json = buildBackupJson(ctx)
        val bytes = json.toByteArray(Charsets.UTF_8)
        val stream = ctx.contentResolver.openOutputStream(uri)
            ?: return BackupResult.Failed(
                "Could not open destination file.",
                "Не удалось открыть файл для записи."
            )
        stream.use { it.write(bytes) }
        BackupResult.Exported(bytes.size)
    } catch (e: Throwable) {
        Log.e(TAG, "Export failed: ${e.javaClass.simpleName}: ${e.message}", e)
        BackupResult.Failed(
            "Export failed: ${e.message ?: e.javaClass.simpleName}",
            "Ошибка экспорта: ${e.message ?: e.javaClass.simpleName}"
        )
    }

    fun importFromUri(ctx: Context, uri: Uri): BackupResult = try {
        val stream = ctx.contentResolver.openInputStream(uri)
            ?: return BackupResult.Failed(
                "Could not open selected file.",
                "Не удалось открыть выбранный файл."
            )
        val raw = stream.use { it.readBytes().toString(Charsets.UTF_8) }
        restoreBackupJson(ctx, raw)
    } catch (e: Throwable) {
        Log.e(TAG, "Import failed: ${e.javaClass.simpleName}: ${e.message}", e)
        BackupResult.Failed(
            "Import failed: ${e.message ?: e.javaClass.simpleName}",
            "Ошибка импорта: ${e.message ?: e.javaClass.simpleName}"
        )
    }

    private fun buildBackupJson(ctx: Context): String {
        val koin = GlobalContext.get()
        val db = koin.get<App11Database>()
        val registry = koin.get<ModuleRegistry>()
        val root = JSONObject()
        root.put("app", APP_ID)
        root.put("formatVersion", FORMAT_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        db.user_progressQueries.selectById().executeAsOneOrNull()?.let { p ->
            root.put("profile", JSONObject().apply {
                put("id", p.id)
                put("level", p.level)
                put("currentXp", p.currentXp)
                put("totalXp", p.totalXp)
                put("rebirths", p.rebirths)
                put("maxLevelEver", p.maxLevelEver)
                put("totalDailiesDone", p.totalDailiesDone)
                put("challengesDone", p.challengesDone)
                put("lastResetDate", p.lastResetDate ?: JSONObject.NULL)
                put("lastCompletionDate", p.lastCompletionDate ?: JSONObject.NULL)
                put("lastPerfectDate", p.lastPerfectDate ?: JSONObject.NULL)
                put("perfectDays", p.perfectDays)
                put("streakDays", p.streakDays)
                put("bestStreak", p.bestStreak)
                put("activeTheme", p.activeTheme)
                put("mbtiType", p.mbtiType)
                put("buffExpiryTime", p.buffExpiryTime)
                put("errorPending", p.errorPending)
                put("avatarChosen", p.avatarChosen)
                put("gender", p.gender)
                put("skinColor", p.skinColor)
                put("hairColor", p.hairColor)
                put("hairStyle", p.hairStyle)
                put("eyeStyle", p.eyeStyle)
                put("mouthStyle", p.mouthStyle)
                put("accessory", p.accessory)
                put("outfitColor", p.outfitColor)
                put("avatarFrameShape", p.avatarFrameShape)
                put("avatarFrameStyle", p.avatarFrameStyle)
                put("avatarGlowColor", p.avatarGlowColor)
                put("avatarTitleId", p.avatarTitleId)
                put("avatarStarColor", p.avatarStarColor)
                put("outfitType", p.outfitType)
                put("nickname", p.nickname)
            })
        }

        val tasksArr = JSONArray()
        db.daily_taskQueries.selectAll().executeAsList().forEach { t ->
            tasksArr.put(JSONObject().apply {
                put("title", t.title)
                put("note", t.note)
                put("type", t.type)
                put("branch", t.branch)
                put("difficulty", t.difficulty)
                put("minutes", t.minutes)
                put("xpBase", t.xpBase)
                put("startDate", t.startDate)
                put("isDone", t.isDone)
            })
        }
        root.put("tasks", tasksArr)

        val unfinishedArr = JSONArray()
        db.unfinished_taskQueries.selectAllOrdered().executeAsList().forEach { u ->
            unfinishedArr.put(JSONObject().apply {
                put("title", u.title)
                put("note", u.note)
                put("type", u.type)
                put("branch", u.branch)
                put("difficulty", u.difficulty)
                put("minutes", u.minutes)
                put("missedDate", u.missedDate)
            })
        }
        root.put("unfinishedTasks", unfinishedArr)

        val challengesArr = JSONArray()
        db.challengeQueries.selectAll().executeAsList().forEach { c ->
            challengesArr.put(JSONObject().apply {
                put("title", c.title)
                put("branch", c.branch)
                put("durationDays", c.durationDays)
                put("daysDone", c.daysDone)
                put("startDate", c.startDate)
                put("lastCheckDate", c.lastCheckDate ?: JSONObject.NULL)
                put("rewardXp", c.rewardXp)
                put("isCompleted", c.isCompleted)
            })
        }
        root.put("challenges", challengesArr)

        val achArr = JSONArray()
        db.achievementQueries.selectAll().executeAsList().forEach { a ->
            achArr.put(JSONObject().apply {
                put("id", a.id)
                put("unlockedAt", a.unlockedAt)
            })
        }
        root.put("achievements", achArr)

        val branchesArr = JSONArray()
        db.tree_branchQueries.selectAll().executeAsList().forEach { b ->
            branchesArr.put(JSONObject().apply {
                put("branchId", b.branchId)
                put("tasksDone", b.tasksDone)
            })
        }
        root.put("branches", branchesArr)

        val logsArr = JSONArray()
        db.day_logQueries.selectAll().executeAsList().forEach { d ->
            logsArr.put(JSONObject().apply {
                put("date", d.date)
                put("total", d.total)
                put("done", d.done)
                put("isClosed", d.isClosed)
            })
        }
        root.put("dayLogs", logsArr)

        val eventsArr = JSONArray()
        db.day_eventQueries.selectAll().executeAsList().forEach { e ->
            eventsArr.put(JSONObject().apply {
                put("date", e.date)
                put("title", e.title)
                put("description", e.description)
                put("time", e.time ?: JSONObject.NULL)
                put("icon", e.icon)
                put("category", e.category)
                put("createdAt", e.createdAt)
            })
        }
        root.put("dayEvents", eventsArr)

        val albumsArr = JSONArray()
        db.albumQueries.selectAllOrdered().executeAsList().forEach { alb ->
            val cards = db.album_cardQueries.selectByAlbum(alb.id).executeAsList()
            val cardIndex = cards.mapIndexed { idx, c -> c.id to idx }.toMap()
            val cardsArr = JSONArray()
            cards.forEach { c ->
                cardsArr.put(JSONObject().apply {
                    put("text", c.text)
                    put("description", c.description)
                    put("x", c.x)
                    put("y", c.y)
                })
            }
            val linksArr = JSONArray()
            db.card_linkQueries.selectByAlbum(alb.id).executeAsList().forEach { l ->
                val fromIdx = cardIndex[l.fromId]
                val toIdx = cardIndex[l.toId]
                if (fromIdx != null && toIdx != null) {
                    linksArr.put(JSONObject().apply {
                        put("fromIndex", fromIdx)
                        put("toIndex", toIdx)
                        put("color", l.color)
                    })
                }
            }
            albumsArr.put(JSONObject().apply {
                put("title", alb.title)
                put("createdAt", alb.createdAt)
                put("cards", cardsArr)
                put("links", linksArr)
            })
        }
        root.put("albums", albumsArr)

        val sevenWhyArr = JSONArray()
        db.seven_why_sessionQueries.selectAll().executeAsList().forEach { s ->
            sevenWhyArr.put(JSONObject().apply {
                put("id", s.id)
                put("question", s.question)
                put("answers", s.answers)
                put("conclusion", s.conclusion ?: JSONObject.NULL)
                put("created_at", s.created_at)
            })
        }
        root.put("sevenWhySessions", sevenWhyArr)

        val questsArr = JSONArray()
        db.questQueries.selectAll().executeAsList().forEach { q ->
            questsArr.put(JSONObject().apply {
                put("id", q.id)
                put("title", q.title)
                put("description", q.description)
                put("lengthDays", q.lengthDays)
                put("targetPerDay", q.targetPerDay)
                put("startDate", q.startDate)
                put("daysCompleted", q.daysCompleted)
                put("lastProgressDate", q.lastProgressDate ?: JSONObject.NULL)
                put("completed", q.completed)
                put("failed", q.failed)
                put("rewardXp", q.rewardXp)
                put("createdAt", q.createdAt)
            })
        }
        root.put("quests", questsArr)

        val featPrefs = ctx.applicationContext.getSharedPreferences(FEATURE_PREFS, Context.MODE_PRIVATE)
        val smart = SmartNotificationSettings.load(ctx)
        root.put("preferences", JSONObject().apply {
            put("language", registry.value(Module11.number, Module11.language))
            put("comboEnabled", featPrefs.getBoolean(KEY_COMBO_ENABLED, GameRules.FEATURE_COMBO_DEFAULT))
            put("prestigeEnabled", featPrefs.getBoolean(KEY_PRESTIGE_ENABLED, GameRules.FEATURE_PRESTIGE_DEFAULT))
            put("smartStreakAtRisk", smart.streakAtRisk)
            put("smartPerfectDayClose", smart.perfectDayClose)
            put("smartChallengeCheckIn", smart.challengeCheckIn)
        })

        return root.toString(2)
    }

    private fun restoreBackupJson(ctx: Context, raw: String): BackupResult {
        val root = JSONObject(raw)
        if (root.optString("app") != APP_ID) {
            return BackupResult.Failed(
                "Unsupported backup file.",
                "Неподдерживаемый файл резервной копии."
            )
        }
        val version = root.optInt("formatVersion", -1)
        if (version != FORMAT_VERSION) {
            return BackupResult.Failed(
                "Unsupported backup version ($version).",
                "Неподдерживаемая версия копии ($version)."
            )
        }
        val profile = root.optJSONObject("profile")
            ?: return BackupResult.Failed(
                "Backup file is missing profile data.",
                "В файле резервной копии отсутствует профиль."
            )

        val koin = GlobalContext.get()
        val db = koin.get<App11Database>()
        val registry = koin.get<ModuleRegistry>()
        var importedTasks = 0
        var importedAlbums = 0

        db.transaction {
            // Очищаем таблицы перед восстановлением (в рамках единой транзакции с откатом при сбое).
            db.daily_taskQueries.selectAll().executeAsList().forEach {
                db.daily_taskQueries.deleteById(it.id)
            }
            db.unfinished_taskQueries.clearAll()
            db.challengeQueries.selectAll().executeAsList().forEach {
                db.challengeQueries.deleteById(it.id)
            }
            db.albumQueries.selectAllOrdered().executeAsList().forEach {
                db.albumQueries.deleteById(it.id)
            }
            db.seven_why_sessionQueries.selectAll().executeAsList().forEach {
                db.seven_why_sessionQueries.deleteById(it.id)
            }
            db.day_eventQueries.selectAll().executeAsList().forEach {
                db.day_eventQueries.deleteById(it.id)
            }

            db.user_progressQueries.upsert(
                id = 1L,
                level = profile.optLong("level", 1L).coerceAtLeast(1L),
                currentXp = profile.optLong("currentXp", 0L).coerceAtLeast(0L),
                totalXp = profile.optLong("totalXp", 0L).coerceAtLeast(0L),
                rebirths = profile.optLong("rebirths", 0L).coerceAtLeast(0L),
                maxLevelEver = profile.optLong("maxLevelEver", 1L).coerceAtLeast(1L),
                totalDailiesDone = profile.optLong("totalDailiesDone", 0L).coerceAtLeast(0L),
                challengesDone = profile.optLong("challengesDone", 0L).coerceAtLeast(0L),
                lastResetDate = profile.nullableString("lastResetDate"),
                lastCompletionDate = profile.nullableString("lastCompletionDate"),
                lastPerfectDate = profile.nullableString("lastPerfectDate"),
                perfectDays = profile.optLong("perfectDays", 0L).coerceAtLeast(0L),
                streakDays = profile.optLong("streakDays", 0L).coerceAtLeast(0L),
                bestStreak = profile.optLong("bestStreak", 0L).coerceAtLeast(0L),
                activeTheme = profile.optString("activeTheme", GameRules.THEME_DEFAULT),
                mbtiType = profile.optString("mbtiType", "INTJ"),
                buffExpiryTime = profile.optLong("buffExpiryTime", 0L),
                errorPending = profile.optBoolean("errorPending", false),
                avatarChosen = profile.optBoolean("avatarChosen", false),
                gender = profile.optString("gender", "male"),
                skinColor = profile.optLong("skinColor", 0xFFFFDBB4L),
                hairColor = GameRules.normalizeAvatarColor(profile.optLong("hairColor", GameRules.HAIR_COLOR_DEFAULT), GameRules.HAIR_COLOR_DEFAULT),
                hairStyle = profile.optLong("hairStyle", 0L),
                eyeStyle = profile.optLong("eyeStyle", 0L),
                mouthStyle = profile.optLong("mouthStyle", 0L),
                accessory = profile.optLong("accessory", 0L),
                outfitColor = GameRules.normalizeAvatarColor(profile.optLong("outfitColor", GameRules.OUTFIT_COLOR_DEFAULT), GameRules.OUTFIT_COLOR_DEFAULT),
                avatarFrameShape = profile.optString("avatarFrameShape", GameRules.FRAME_SHAPE_DEFAULT),
                avatarFrameStyle = profile.optString("avatarFrameStyle", GameRules.FRAME_STYLE_DEFAULT),
                avatarGlowColor = profile.optString("avatarGlowColor", GameRules.GLOW_COLOR_DEFAULT),
                avatarTitleId = profile.optString("avatarTitleId", GameRules.AVATAR_TITLE_DEFAULT),
                avatarStarColor = profile.optString("avatarStarColor", "white"),
                outfitType = GameRules.normalizeOutfitType(profile.optString("outfitType", GameRules.OUTFIT_TYPE_DEFAULT)),
                nickname = GameRules.normalizeNickname(profile.optString("nickname", GameRules.NICKNAME_DEFAULT))
            )

            root.optJSONArray("tasks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val t = arr.getJSONObject(i)
                    db.daily_taskQueries.insert(
                        title = t.getString("title"),
                        note = t.optString("note", ""),
                        type = t.getString("type"),
                        branch = t.getString("branch"),
                        difficulty = t.getLong("difficulty"),
                        minutes = t.getLong("minutes"),
                        xpBase = t.getLong("xpBase"),
                        startDate = t.getString("startDate"),
                        isDone = t.optBoolean("isDone", false)
                    )
                    importedTasks++
                }
            }

            root.optJSONArray("unfinishedTasks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val u = arr.getJSONObject(i)
                    db.unfinished_taskQueries.insert(
                        title = u.getString("title"),
                        note = u.optString("note", ""),
                        type = u.getString("type"),
                        branch = u.getString("branch"),
                        difficulty = u.getLong("difficulty"),
                        minutes = u.getLong("minutes"),
                        missedDate = u.getString("missedDate")
                    )
                }
            }

            root.optJSONArray("challenges")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val c = arr.getJSONObject(i)
                    db.challengeQueries.insert(
                        title = c.getString("title"),
                        branch = c.getString("branch"),
                        durationDays = c.getLong("durationDays"),
                        daysDone = c.getLong("daysDone"),
                        startDate = c.getString("startDate"),
                        lastCheckDate = c.nullableString("lastCheckDate"),
                        rewardXp = c.getLong("rewardXp"),
                        isCompleted = c.optBoolean("isCompleted", false)
                    )
                }
            }

            root.optJSONArray("achievements")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val a = arr.getJSONObject(i)
                    db.achievementQueries.insertIgnore(
                        id = a.getString("id"),
                        unlockedAt = a.getLong("unlockedAt")
                    )
                }
            }

            root.optJSONArray("branches")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val b = arr.getJSONObject(i)
                    db.tree_branchQueries.upsert(
                        branchId = b.getString("branchId"),
                        tasksDone = b.getLong("tasksDone")
                    )
                }
            }

            root.optJSONArray("dayLogs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val d = arr.getJSONObject(i)
                    db.day_logQueries.upsert(
                        date = d.getString("date"),
                        total = d.getLong("total"),
                        done = d.getLong("done"),
                        isClosed = d.optBoolean("isClosed", false)
                    )
                }
            }

            root.optJSONArray("dayEvents")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val e = arr.getJSONObject(i)
                    db.day_eventQueries.insert(
                        date = e.getString("date"),
                        title = e.getString("title"),
                        description = e.optString("description", ""),
                        time = e.nullableString("time"),
                        icon = e.optString("icon", "CALENDAR"),
                        category = e.optString("category", "GENERAL"),
                        createdAt = e.optLong("createdAt", 0L)
                    )
                }
            }

            root.optJSONArray("albums")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val alb = arr.getJSONObject(i)
                    db.albumQueries.insert(
                        title = alb.getString("title"),
                        createdAt = alb.getLong("createdAt")
                    )
                    val albumId = db.albumQueries.lastInsertId().executeAsOne()
                    val cardIds = mutableListOf<Long>()
                    alb.optJSONArray("cards")?.let { cards ->
                        for (j in 0 until cards.length()) {
                            val c = cards.getJSONObject(j)
                            db.album_cardQueries.insert(
                                albumId = albumId,
                                text = c.getString("text"),
                                description = c.optString("description", ""),
                                x = c.optDouble("x", 0.0),
                                y = c.optDouble("y", 0.0)
                            )
                            cardIds.add(db.album_cardQueries.lastInsertId().executeAsOne())
                        }
                    }
                    alb.optJSONArray("links")?.let { links ->
                        for (j in 0 until links.length()) {
                            val l = links.getJSONObject(j)
                            val from = cardIds.getOrNull(l.optInt("fromIndex", -1))
                            val to = cardIds.getOrNull(l.optInt("toIndex", -1))
                            if (from != null && to != null && from != to) {
                                db.card_linkQueries.insert(
                                    albumId = albumId,
                                    fromId = from,
                                    toId = to,
                                    color = l.optLong("color", 0xFF888888L)
                                )
                            }
                        }
                    }
                    importedAlbums++
                }
            }

            root.optJSONArray("sevenWhySessions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val s = arr.getJSONObject(i)
                    db.seven_why_sessionQueries.insert(
                        id = s.getString("id"),
                        question = s.getString("question"),
                        answers = s.getString("answers"),
                        conclusion = s.nullableString("conclusion"),
                        created_at = s.getString("created_at")
                    )
                }
            }
            root.optJSONArray("quests")?.let { arr ->
                db.questQueries.selectAll().executeAsList().forEach { db.questQueries.deleteById(it.id) }
                for (i in 0 until arr.length()) {
                    val q = arr.getJSONObject(i)
                    db.questQueries.insert(
                        title = q.getString("title"),
                        description = q.optString("description", ""),
                        lengthDays = GameRules.normalizeQuestLength(q.optInt("lengthDays", GameRules.QUEST_MIN_DAYS)).toLong(),
                        targetPerDay = GameRules.normalizeQuestTarget(q.optInt("targetPerDay", GameRules.QUEST_MIN_TARGET)).toLong(),
                        startDate = q.optString("startDate", ""),
                        daysCompleted = q.optLong("daysCompleted", 0L),
                        lastProgressDate = q.nullableString("lastProgressDate"),
                        completed = q.optBoolean("completed", false),
                        failed = q.optBoolean("failed", false),
                        rewardXp = q.optLong("rewardXp", 90L),
                        createdAt = q.optLong("createdAt", 0L)
                    )
                }
            }
        }

        // Настройки восстанавливаем только после успешного коммита БД.
        root.optJSONObject("preferences")?.let { prefs ->
            prefs.optString("language").takeIf { it.isNotBlank() }?.let { langCode ->
                registry.setValue(Module11.number, Module11.language, langCode)
            }
            val featPrefs = ctx.applicationContext.getSharedPreferences(FEATURE_PREFS, Context.MODE_PRIVATE)
            featPrefs.edit()
                .putBoolean(KEY_COMBO_ENABLED, prefs.optBoolean("comboEnabled", false))
                .putBoolean(KEY_PRESTIGE_ENABLED, prefs.optBoolean("prestigeEnabled", false))
                .apply()
            SmartNotificationSettings.setFlag(ctx, SmartNotificationSettings.KEY_STREAK_AT_RISK, prefs.optBoolean("smartStreakAtRisk", false))
            SmartNotificationSettings.setFlag(ctx, SmartNotificationSettings.KEY_PERFECT_DAY_CLOSE, prefs.optBoolean("smartPerfectDayClose", false))
            SmartNotificationSettings.setFlag(ctx, SmartNotificationSettings.KEY_CHALLENGE_CHECK_IN, prefs.optBoolean("smartChallengeCheckIn", false))
            SmartNotificationScheduler.sync(ctx)
        }

        return BackupResult.Imported(
            summaryEn = "Data restored ($importedTasks tasks, $importedAlbums albums).",
            summaryRu = "Данные восстановлены (задач: $importedTasks, альбомов: $importedAlbums)."
        )
    }

    private fun JSONObject.nullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotBlank() }
}
