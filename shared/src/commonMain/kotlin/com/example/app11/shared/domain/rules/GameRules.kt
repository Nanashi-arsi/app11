package com.example.app11.shared.domain.rules

import com.example.app11.shared.domain.model.TaskType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * ВСЯ «ИГРОВАЯ МАТЕМАТИКА» ПРИЛОЖЕНИЯ «11» — ТОЛЬКО В ЭТОМ ФАЙЛЕ.
 * Чистый Kotlin (commonMain): ни Android, ни java.*, ни платформенных API.
 * Формулы проверяются тестами в commonTest.
 *
 * Хочешь изменить баланс — меняй числа в начале файла, больше нигде.
 */
object GameRules {

    // ======================= НАСТРОЙКИ (меняй цифры здесь) =======================
    const val BASE_XP = 100.0                // базовый опыт для формулы уровней
    const val LEVEL_POWER = 1.5              // степень роста сложности уровней

    // --- Постоянные баффы (навсегда) ---
    const val REBIRTH_BONUS = 0.1            // +0.1 к множителю за каждое перерождение
    const val ACHIEVEMENT_BONUS_EACH = 0.01  // +1% к множителю за каждую ачивку

    // --- Временный бафф после перерождения ---
    const val REBIRTH_BUFF_BONUS = 0.2       // +20% к опыту
    const val REBIRTH_BUFF_DAYS = 7          // на 7 дней

    // --- Серия дней подряд ---
    const val STREAK_BONUS_PER_DAY = 0.01    // +1% к опыту за каждый день серии
    const val STREAK_BONUS_MAX = 0.20        // но не больше +20%

    // --- Перерождение ---
    const val FIRST_REBIRTH_LEVEL = 10       // с какого уровня доступно первое перерождение
    const val REBIRTH_LEVEL_STEP = 5         // каждое следующее — на 5 уровней дальше
    const val MAX_REBIRTH_LEVEL = 50         // потолок

    // --- Дейлики и челленджи ---
    const val XP_PER_DIFFICULTY = 5.0        // опыт за 1 балл сложности
    const val XP_LEVEL_BONUS = 0.02          // дейлики дороже на 2% за каждый уровень
    const val XP_ROUNDING = 5                // награду округляем до кратного 5
    const val CHALLENGE_MIN_DAYS = 30        // минимум для «невозможного дейлика»
    const val CHALLENGE_XP_PER_DAY = 20      // награда = дни × 20
    const val DAILY_APPEARS_NEXT_DAY = true  // true: новый дейлик появляется только завтра

    // --- Идеальный день ---
    const val PERFECT_DAY_BONUS_XP = 100     // базовая награда (потом тоже умножается на баффы)
    const val PERFECT_DAY_MIN_TASKS = 3      // «идеальный день» только если задач на день не меньше 3
                                             // (иначе его можно получить одной лёгкой задачей)

    // --- Рефлексия «7 почему» (модуль 7) ---
    const val REFLECTION_XP = 70             // за завершённую сессию (7 × 10)

    // --- Темы оформления ---
    const val THEME_DEFAULT = "DEFAULT"
    const val THEME_MATRIX = "MATRIX"
    const val THEME_AMBER = "AMBER"
    const val THEME_OCEAN = "OCEAN"
    const val THEME_SUNSET = "SUNSET"
    const val THEME_MONO = "MONO"
    const val THEME_FOREST = "FOREST"
    const val THEME_SUPER = "SUPER"

    // --- Дерево (толщина и яркость веток) ---
    const val BRANCH_MIN_WIDTH = 3f          // толщина пустой ветки (в dp)
    const val BRANCH_MAX_WIDTH = 16f         // максимальная толщина
    const val BRANCH_WIDTH_PER_TASK = 0.6f   // +0.6 dp за каждую выполненную задачу
    const val BRANCH_MIN_ALPHA = 0.25f       // яркость пустой ветки
    const val BRANCH_ALPHA_PER_TASK = 0.04f  // +4% яркости за задачу

    // ======================= ФОРМУЛА 1: опыт для уровня =======================
    // requiredXp = BASE_XP * level^1.5
    // Пример: уровень 1 → 100, 2 → 283, 4 → 800, 10 → 3162
    fun requiredXp(level: Int): Long =
        (BASE_XP * level.toDouble().pow(LEVEL_POWER)).roundToLong()

    // ======================= ФОРМУЛА 2: постоянный множитель =======================
    // множитель = 1.0 + 0.1 * перерождения + 0.01 * ачивки
    // Пример: 2 перерождения и 3 ачивки → 1.0 + 0.2 + 0.03 = 1.23
    fun passiveMultiplier(rebirths: Int, achievementsCount: Int): Double =
        1.0 + REBIRTH_BONUS * rebirths + ACHIEVEMENT_BONUS_EACH * achievementsCount

    // ======================= ФОРМУЛА 3: временный бафф =======================
    // buffExpiryTime — время окончания в миллисекундах (0 = баффа нет).
    // Если время вышло, бафф «сгорает» и множитель снова равен 1.0.
    fun isBuffActive(buffExpiryTime: Long, now: Long): Boolean = now < buffExpiryTime

    fun tempMultiplier(buffExpiryTime: Long, now: Long): Double =
        if (isBuffActive(buffExpiryTime, now)) 1.0 + REBIRTH_BUFF_BONUS else 1.0

    /** Когда закончится бафф, полученный при перерождении прямо сейчас. */
    fun buffExpiryAfterRebirth(now: Long): Long =
        now + REBIRTH_BUFF_DAYS * 24L * 60 * 60 * 1000

    /** Сколько миллисекунд осталось у баффа (0, если уже сгорел). */
    fun buffRemainingMillis(buffExpiryTime: Long, now: Long): Long =
        (buffExpiryTime - now).coerceAtLeast(0L)

    // ======================= ФОРМУЛА 4: серия дней подряд =======================
    /** Сколько дней прошло с последнего выполнения (null: выполнений ещё не было). */
    fun daysSince(lastIso: String?, todayIso: String): Long? =
        lastIso?.let { LocalDate.parse(it).daysUntil(LocalDate.parse(todayIso)).toLong() }

    /** Новая длина серии в момент выполнения дейлика. */
    fun nextStreak(streak: Int, daysSinceLast: Long?): Int = when {
        daysSinceLast == null -> 1                 // самое первое выполнение
        daysSinceLast <= 0L -> maxOf(streak, 1)    // сегодня уже выполняли
        daysSinceLast == 1L -> streak + 1          // вчера выполняли: серия растёт
        else -> 1                                  // был пропуск: начинаем заново
    }

    /** Серия, которую показываем: если пропущен день, она уже «сгорела». */
    fun activeStreak(streak: Int, daysSinceLast: Long?): Int =
        if (daysSinceLast != null && daysSinceLast <= 1L) streak else 0

    /** Серия под угрозой: вчера выполняли, а сегодня ещё нет. */
    fun streakAtRisk(streak: Int, daysSinceLast: Long?): Boolean =
        streak > 0 && daysSinceLast == 1L

    /** Множитель серии. Пример: 5 дней → 1.05, 30 дней → 1.20 (максимум). */
    fun streakMultiplier(streak: Int): Double =
        1.0 + min(STREAK_BONUS_PER_DAY * streak, STREAK_BONUS_MAX)

    // ======================= ФОРМУЛА 5: ИТОГОВЫЙ ОПЫТ =======================
    // итог = baseXp * постоянный * временный * множитель серии
    // Пример: 50 * 1.23 * 1.2 * 1.05 = 77.49 → 77 XP
    fun finalXp(
        baseXp: Int, rebirths: Int, achievementsCount: Int,
        buffExpiryTime: Long, now: Long, streakDays: Int = 0
    ): Long {
        val total = baseXp *
                passiveMultiplier(rebirths, achievementsCount) *
                tempMultiplier(buffExpiryTime, now) *
                streakMultiplier(streakDays)
        return total.roundToLong()
    }

    // ======================= ФОРМУЛА 6: перерождение =======================
    // Пример: 1-е → уровень 10, 2-е → 15, 3-е → 20 ... (максимум 50)
    fun rebirthLevel(rebirths: Int): Int =
        min(FIRST_REBIRTH_LEVEL + REBIRTH_LEVEL_STEP * rebirths, MAX_REBIRTH_LEVEL)

    /** Доля пути до перерождения от 0 до 1. Пример: уровень 5 из 10 → 0.5 */
    fun rebirthProgress(level: Int, rebirths: Int): Float =
        (level.toFloat() / rebirthLevel(rebirths)).coerceIn(0f, 1f)

    // ======================= ФОРМУЛА 7: опыт за дейлик по анкете =======================
    // raw = 5 * сложность * (0.5 + минуты/60) * коэффициент_типа * (1 + 0.02 * уровень)
    // потом ограничиваем диапазоном типа и округляем до кратного 5.
    // Пример: СРЕДНИЙ, сложность 5, 30 мин, уровень 1: 5*5 * 1.0 * 1.0 * 1.02 = 25.5 → 25 XP
    private fun typeFactor(type: TaskType): Double = when (type) {
        TaskType.EASY -> 0.8
        TaskType.MEDIUM -> 1.0
        TaskType.HARD -> 1.3
    }

    private fun typeRange(type: TaskType): IntRange = when (type) {
        TaskType.EASY -> 5..40
        TaskType.MEDIUM -> 20..90
        TaskType.HARD -> 60..200
    }

    fun dailyXp(type: TaskType, difficulty: Int, minutes: Int, playerLevel: Int): Int {
        val d = difficulty.coerceIn(1, 10)
        val timeFactor = 0.5 + min(minutes, 120) / 60.0      // от 0.5 до 2.5
        val levelFactor = 1.0 + XP_LEVEL_BONUS * playerLevel
        val raw = XP_PER_DIFFICULTY * d * timeFactor * typeFactor(type) * levelFactor
        val range = typeRange(type)
        val clamped = raw.coerceIn(range.first.toDouble(), range.last.toDouble())
        return (clamped / XP_ROUNDING).roundToInt() * XP_ROUNDING
    }

    // ======================= ФОРМУЛА 8: «невозможный дейлик» =======================
    // Пример: 30 дней → 600 XP
    fun challengeReward(days: Int): Int = days * CHALLENGE_XP_PER_DAY

    // ======================= ИДЕАЛЬНЫЙ ДЕНЬ =======================
    /** Идеальный день: задач на сегодня не меньше минимума и все они выполнены. */
    fun isPerfectDay(visibleCount: Int, allDone: Boolean): Boolean =
        visibleCount >= PERFECT_DAY_MIN_TASKS && allDone

    // ======================= КАЛЕНДАРЬ =======================
    /** Состояние дня для календаря. */
    enum class DayStatus { NONE, PENDING, MISSED, PARTIAL, FULL }

    /**
     * Пример: 3 из 3 → FULL (зелёный), 1 из 3 → PARTIAL (жёлтый),
     * 0 из 3 в прошлом → MISSED (красный), 0 из 3 сегодня → PENDING (день ещё идёт).
     */
    fun dayStatus(total: Int, done: Int, isToday: Boolean): DayStatus = when {
        total <= 0 -> DayStatus.NONE
        done >= total -> DayStatus.FULL
        done > 0 -> DayStatus.PARTIAL
        isToday -> DayStatus.PENDING
        else -> DayStatus.MISSED
    }

    // ======================= Добавление опыта и повышение уровней =======================
    data class XpResult(val level: Int, val currentXp: Long, val levelsGained: Int)

    /** Пока опыта хватает на следующий уровень, повышаем уровень (можно сразу несколько). */
    fun addXp(level: Int, currentXp: Long, gained: Long): XpResult {
        var lvl = level
        var xp = currentXp + gained
        var up = 0
        while (xp >= requiredXp(lvl)) {
            xp -= requiredXp(lvl)
            lvl++
            up++
        }
        return XpResult(lvl, xp, up)
    }

    // ======================= ТЕМЫ: сколько «идеальных дней» нужно =======================
    // DEFAULT — всегда открыта, MATRIX — за 1 идеальный день, AMBER — за 3,
    // OCEAN / SUNSET / MONO / FOREST — сразу (0 дней).
    fun themeUnlockDays(themeId: String): Int = when (themeId) {
        THEME_MATRIX -> 1
        THEME_AMBER -> 3
        else -> 0
    }

    fun isThemeUnlocked(themeId: String, perfectDays: Int, challengesDone: Int = 0): Boolean =
        when (themeId) {
            THEME_SUPER -> challengesDone >= 1
            else -> perfectDays >= themeUnlockDays(themeId)
        }

    // ======================= АВАТАР: РАМКА, СВЕЧЕНИЕ, ТИТУЛ =======================
    // Идентификаторы валидны только из этих списков: неизвестные значения
    // при чтении и записи заменяются дефолтными (см. normalize*).
    val FRAME_SHAPES = listOf("circle", "rounded_square", "hexagon", "capsule")
    const val FRAME_SHAPE_DEFAULT = "circle"
    val FRAME_STYLES = listOf("thin", "double", "gradient", "level")
    const val FRAME_STYLE_DEFAULT = "thin"
    val GLOW_COLORS = listOf("primary", "amber", "green", "purple", "none")
    const val GLOW_COLOR_DEFAULT = "primary"
    val AVATAR_TITLES = listOf("novice", "seeker", "master", "legend")
    const val AVATAR_TITLE_DEFAULT = "novice"
    // Цвет звезды аватара — отдельный от темы интерфейса акцент (id -> ARGB-хекс)
    val STAR_COLORS = listOf("white", "gold", "cyan", "orange", "purple", "green", "red")
    const val STAR_COLOR_DEFAULT = "white"
    val STAR_COLOR_HEX = mapOf(
        "white" to 0xFFF2F1E9L,   // Pearl
        "gold" to 0xFFF1CA78L,    // Gold
        "cyan" to 0xFF83DCE9L,    // Ice
        "orange" to 0xFFF3A36CL,  // Peach
        "purple" to 0xFFBB9BEAL,  // Lavender
        "green" to 0xFF78C9A0L,   // Mint
        "red" to 0xFFE88089L      // Rose
    )

    fun normalizeFrameShape(id: String): String =
        id.takeIf { it in FRAME_SHAPES } ?: FRAME_SHAPE_DEFAULT

    fun normalizeFrameStyle(id: String): String =
        id.takeIf { it in FRAME_STYLES } ?: FRAME_STYLE_DEFAULT

    fun normalizeGlowColor(id: String): String =
        id.takeIf { it in GLOW_COLORS } ?: GLOW_COLOR_DEFAULT

    fun normalizeAvatarTitle(id: String): String =
        id.takeIf { it in AVATAR_TITLES } ?: AVATAR_TITLE_DEFAULT

    fun normalizeStarColor(id: String): String =
        id.takeIf { it in STAR_COLORS } ?: STAR_COLOR_DEFAULT

    /** ARGB-хекс цвета звезды: неизвестный id всегда превращается в дефолтный. */
    fun starColorHex(id: String): Long =
        STAR_COLOR_HEX[normalizeStarColor(id)] ?: STAR_COLOR_HEX.getValue(STAR_COLOR_DEFAULT)

    // Тип одежды аватара и произвольные цвета волос/одежды
    val OUTFIT_TYPES = listOf(
        "tshirt", "hoodie", "tank", "shirt", "sweater",
        "jacket", "suit", "dress", "sport"
    )
    const val OUTFIT_TYPE_DEFAULT = "tshirt"
    const val HAIR_COLOR_DEFAULT = 0xFF6B4423L
    const val OUTFIT_COLOR_DEFAULT = 0xFF3B6EA5L

    fun normalizeOutfitType(id: String): String =
        id.takeIf { it in OUTFIT_TYPES } ?: OUTFIT_TYPE_DEFAULT

    const val NICKNAME_DEFAULT = "Novice"
    const val NICKNAME_MAX_LENGTH = 24

    /** Очищает никнейм: trim, схлопывание пробелов, лимит длины; пустая строка -> дефолт. */
    fun normalizeNickname(raw: String): String =
        raw.trim().replace(Regex("\\s+"), " ").take(NICKNAME_MAX_LENGTH).trim().ifBlank { NICKNAME_DEFAULT }

    /** Нормализует цвет аватара до непрозрачного ARGB; 0 или выход за диапазон -> fallback. */
    fun normalizeAvatarColor(argb: Long, fallback: Long): Long {
        if (argb <= 0L || argb > 0xFFFFFFFFL) return fallback
        return 0xFF000000L or (argb and 0x00FFFFFFL)
    }

    /** Разбирает #RRGGBB, RRGGBB или #AARRGGBB в непрозрачный ARGB Long; иначе null. */
    fun parseHexColor(raw: String): Long? {
        val hex = raw.trim().removePrefix("#")
        val rgb = when (hex.length) {
            6 -> hex
            8 -> hex.substring(2)
            else -> return null
        }
        if (rgb.any { it !in '0'..'9' && it !in 'a'..'f' && it !in 'A'..'F' }) return null
        val value = rgb.toLongOrNull(16) ?: return null
        return 0xFF000000L or value
    }

    /** Форматирует ARGB Long как "#RRGGBB" в верхнем регистре. */
    fun formatHexColor(argb: Long): String {
        val rgb = (argb and 0x00FFFFFFL).toString(16).uppercase().padStart(6, '0')
        return "#$rgb"
    }

    // ======================= ФЛАГИ ДОПОЛНИТЕЛЬНЫХ МЕХАНИК =======================
    // По умолчанию выключены: при false формулы XP, уровней и перерождений не меняются.
    const val FEATURE_COMBO_DEFAULT = false
    const val FEATURE_PRESTIGE_DEFAULT = false

    fun comboTier(doneToday: Int, enabled: Boolean): Int {
        if (!enabled) return 0
        return when {
            doneToday >= 8 -> 3
            doneToday >= 5 -> 2
            doneToday >= 3 -> 1
            else -> 0
        }
    }

    fun comboBonusMultiplier(doneToday: Int, enabled: Boolean): Double = when (comboTier(doneToday, enabled)) {
        1 -> 1.05
        2 -> 1.10
        3 -> 1.15
        else -> 1.0
    }

    fun comboBonusPercent(doneToday: Int, enabled: Boolean): Int =
        ((comboBonusMultiplier(doneToday, enabled) - 1.0) * 100.0).roundToInt()

    data class PrestigeNode(val id: String, val requiredRebirths: Int, val bonusPercent: Int)

    val PRESTIGE_NODES = listOf(
        PrestigeNode("focus", requiredRebirths = 1, bonusPercent = 3),
        PrestigeNode("momentum", requiredRebirths = 2, bonusPercent = 5),
        PrestigeNode("mastery", requiredRebirths = 3, bonusPercent = 7)
    )

    fun prestigeUnlockedNodes(rebirths: Int, enabled: Boolean): List<PrestigeNode> {
        if (!enabled) return emptyList()
        return PRESTIGE_NODES.filter { rebirths >= it.requiredRebirths }
    }

    fun prestigeBonusPercent(rebirths: Int, enabled: Boolean): Int =
        prestigeUnlockedNodes(rebirths, enabled).sumOf { it.bonusPercent }

    fun prestigePassiveMultiplier(rebirths: Int, enabled: Boolean): Double =
        1.0 + prestigeBonusPercent(rebirths, enabled) / 100.0

    /** Применяет опциональные бонусы только если соответствующий флаг включён. */
    fun applyOptionalBonuses(
        xp: Long,
        doneToday: Int,
        rebirths: Int,
        comboEnabled: Boolean,
        prestigeEnabled: Boolean
    ): Long {
        if (!comboEnabled && !prestigeEnabled) return xp
        val mult = comboBonusMultiplier(doneToday, comboEnabled) *
            prestigePassiveMultiplier(rebirths, prestigeEnabled)
        return (xp * mult).roundToLong()
    }

    // ===================== Квесты / цепочки (3–7 дней) =====================

    const val QUEST_MIN_DAYS = 3
    const val QUEST_MAX_DAYS = 7
    const val QUEST_MIN_TARGET = 1
    const val QUEST_MAX_TARGET = 10
    const val QUEST_STEP_XP = 15L

    fun normalizeQuestLength(days: Int): Int =
        days.coerceIn(QUEST_MIN_DAYS, QUEST_MAX_DAYS)

    fun normalizeQuestTarget(target: Int): Int =
        target.coerceIn(QUEST_MIN_TARGET, QUEST_MAX_TARGET)

    /** Аддитивная награда XP за завершение квеста (существующие формулы не меняет). */
    fun questRewardXp(lengthDays: Int, targetPerDay: Int): Long {
        val len = normalizeQuestLength(lengthDays)
        val target = normalizeQuestTarget(targetPerDay)
        return len * 30L + (target - 1) * 15L
    }

    /**
     * Открытие титулов (правило намеренно простое): novice — всегда;
     * seeker — уровень 5; master — уровень 10 или 1 перерождение;
     * legend — уровень 20 или 3 перерождения. Неизвестный титул не открывается.
     */
    fun avatarTitleUnlocked(titleId: String, level: Int, rebirths: Int): Boolean =
        when (titleId) {
            "novice" -> true
            "seeker" -> level >= 5
            "master" -> level >= 10 || rebirths >= 1
            "legend" -> level >= 20 || rebirths >= 3
            else -> false
        }

    // ======================= ДЕРЕВО: толщина и яркость ветки =======================
    // Пример: 0 задач → 3 dp, 10 задач → 9 dp, 30 задач → 16 dp (максимум)
    fun branchWidth(tasksDone: Int): Float =
        (BRANCH_MIN_WIDTH + BRANCH_WIDTH_PER_TASK * tasksDone).coerceAtMost(BRANCH_MAX_WIDTH)

    // Пример: 0 задач → 0.25, 10 задач → 0.65, 19+ задач → 1.0 (максимум)
    fun branchAlpha(tasksDone: Int): Float =
        (BRANCH_MIN_ALPHA + BRANCH_ALPHA_PER_TASK * tasksDone).coerceAtMost(1f)

    // ======================= Вспомогательное для отображения =======================
    /** Множитель → проценты для надписи. Пример: 1.23 → 23, 1.2 → 20 */
    fun bonusPercent(multiplier: Double): Int = ((multiplier - 1.0) * 100).roundToInt()

    /** Доля заполнения XP-бара от 0 до 1. Пример: 300 из 1000 → 0.3 */
    fun xpFraction(currentXp: Long, level: Int): Float =
        (currentXp.toFloat() / requiredXp(level)).coerceIn(0f, 1f)
}
