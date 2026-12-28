package com.example.app11.shared.domain.model

/** Тип дейлика: от него зависит цвет рамки (в UI) и коэффициенты (в GameRules). */
enum class TaskType(val title: String) {
    EASY("Лёгкий"),     // зелёная рамка
    MEDIUM("Средний"),  // жёлтая рамка
    HARD("Сложный")     // красная рамка
}

/** Ветви дерева «Духовное состояние». Каждая задача относится к одной ветви. */
enum class Branch(val title: String, val glyph: Glyph) {
    SPORT("Спорт", Glyph.SPORT),
    STUDY("Учёба", Glyph.STUDY),
    HOBBY("Хобби", Glyph.HOBBY),
    BOOKS("Книги", Glyph.BOOKS)
}

/**
 * Внешность персонажа одним объектом. Так её удобно передавать из окна
 * редактирования в ViewModel и репозиторий, не таща восемь аргументов.
 */
data class Appearance(
    val gender: String = "male",
    val skinColor: Long = 0xFFF1C27D,
    val hairColor: Long = 0xFF6B4423,
    val hairStyle: Int = 0,        // 0 SHORT, 1 LONG, 2 BOB, 3 CURLY, 4 BUZZ
    val eyeStyle: Int = 0,         // 0 NORMAL, 1 HAPPY, 2 CALM, 3 WINK, 4 SURPRISED
    val mouthStyle: Int = 0,       // 0 SMILE, 1 NEUTRAL, 2 SMIRK, 3 OPEN
    val accessory: Int = 0,        // 0 NONE, 1 GLASSES, 2 HEADPHONES, 3 CAP, 4 EARRINGS, 5 MASK
    val outfitColor: Long = 0xFF3B6EA5,
    val outfitType: String = "tshirt",         // tshirt / hoodie / tank / shirt / sweater
    // Персонализация аватара: рамка, свечение и титул (id — из списков GameRules)
    val avatarFrameShape: String = "circle",   // circle / rounded_square / hexagon / capsule
    val avatarFrameStyle: String = "thin",     // thin / double / gradient / level
    val avatarGlowColor: String = "primary",   // primary / amber / green / purple / none
    val avatarTitleId: String = "novice",      // novice / seeker / master / legend
    val avatarStarColor: String = "white",     // white / gold / cyan / orange / purple / green / red
    val nickname: String = "Novice"
)

/** Превращает сохранённого игрока в объект внешности. */
fun UserProgress.toAppearance(): Appearance = Appearance(
    gender = gender,
    skinColor = skinColor,
    hairColor = hairColor,
    hairStyle = hairStyle,
    eyeStyle = eyeStyle,
    mouthStyle = mouthStyle,
    accessory = accessory,
    outfitColor = outfitColor,
    outfitType = outfitType,
    avatarFrameShape = avatarFrameShape,
    avatarFrameStyle = avatarFrameStyle,
    avatarGlowColor = avatarGlowColor,
    avatarTitleId = avatarTitleId,
    avatarStarColor = avatarStarColor,
    nickname = nickname
)

/** Прогресс игрока. В таблице всегда ОДНА строка (id = 1). */
data class UserProgress(
    val id: Int = 1,
    val level: Int = 1,
    val currentXp: Long = 0,            // опыт внутри текущего уровня
    val totalXp: Long = 0,              // весь заработанный опыт
    val rebirths: Int = 0,              // количество перерождений
    val maxLevelEver: Int = 1,          // рекорд уровня (для ачивок)
    val totalDailiesDone: Int = 0,      // всего выполнено дейликов
    val challengesDone: Int = 0,        // пройдено челленджей
    val lastResetDate: String? = null,  // дата последнего «нового дня», "2026-10-23"
    val lastCompletionDate: String? = null, // дата, когда последний раз выполнили дейлик
    val lastPerfectDate: String? = null,    // дата последнего идеального дня
    val perfectDays: Int = 0,           // сколько «идеальных дней» было всего
    val streakDays: Int = 0,            // текущая серия дней подряд
    val bestStreak: Int = 0,            // рекорд серии (для ачивок)
    val activeTheme: String = "DEFAULT",// выбранная тема: DEFAULT / MATRIX / AMBER
    val mbtiType: String = "INTJ",      // тип личности для дерева
    val buffExpiryTime: Long = 0,       // когда сгорит временный бафф (мс), 0 = баффа нет
    val errorPending: Boolean = false,  // показать красный диалог «системная ошибка»?
    val avatarChosen: Boolean = false,  // выбрал ли игрок внешность
    val gender: String = "male",        // "male" или "female"
    val skinColor: Long = 0xFFF1C27D,   // цвет в формате ARGB
    val hairColor: Long = 0xFF6B4423,
    val hairStyle: Int = 0,
    val eyeStyle: Int = 0,
    val mouthStyle: Int = 0,
    val accessory: Int = 0,
    val outfitColor: Long = 0xFF3B6EA5,
    val avatarFrameShape: String = "circle",   // рамка: circle / rounded_square / hexagon / capsule
    val avatarFrameStyle: String = "thin",     // стиль рамки: thin / double / gradient / level
    val avatarGlowColor: String = "primary",   // свечение: primary / amber / green / purple / none
    val avatarTitleId: String = "novice",      // титул: novice / seeker / master / legend
    val avatarStarColor: String = "white",     // звезда: white / gold / cyan / orange / purple / green / red
    val outfitType: String = "tshirt",         // одежда: tshirt / hoodie / tank / shirt / sweater
    val nickname: String = "Novice"            // отображаемое имя персонажа
)

/**
 * Одна строка = один дейлик.
 * Индекс по startDate ускоряет выборку «видимых сегодня» задач и подсчёт задач к дате.
 */
data class DailyTask(
    val id: Long = 0,
    val title: String,
    val note: String = "",              // описание/заметка к дейлику (необязательно)
    val type: TaskType,                 // лёгкий / средний / сложный
    val branch: Branch,                 // к какой ветви дерева относится
    val difficulty: Int,                // сложность 1..10 из анкеты
    val minutes: Int,                   // время на выполнение
    val xpBase: Int,                    // опыт ДО баффов
    val startDate: String,              // с какой даты дейлик виден
    val isDone: Boolean = false         // выполнен сегодня?
)

/** «Невозможный дейлик» — испытание на 30+ дней. */
data class Challenge(
    val id: Long = 0,
    val title: String,
    val branch: Branch,
    val durationDays: Int,              // сколько всего дней
    val daysDone: Int = 0,              // сколько дней уже отмечено
    val startDate: String,
    val lastCheckDate: String? = null,  // когда отмечали последний раз (раз в день)
    val rewardXp: Int,                  // награда за завершение (до баффов)
    val isCompleted: Boolean = false
)

/** Ежедневный квест / цепочка длиной 3–7 дней с аддитивной наградой XP. */
data class Quest(
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val lengthDays: Int = 3,
    val targetPerDay: Int = 1,
    val startDate: String,
    val daysCompleted: Int = 0,
    val lastProgressDate: String? = null,
    val completed: Boolean = false,
    val failed: Boolean = false,
    val rewardXp: Long = 90L,
    val createdAt: Long = 0L
)

/** Факт получения ачивки. Название и описание лежат в AchievementCatalog. */
data class Achievement(
    val id: String,                     // ключ ачивки, например "LVL_10"
    val unlockedAt: Long                // время получения (мс)
)

/** Сколько задач выполнено в каждой ветви дерева. Всегда 4 строки. */
data class TreeBranch(
    val branchId: String,               // Branch.name, например "SPORT"
    val tasksDone: Int = 0
)

/** История дня для календаря: сколько было задач, сколько выполнено и закрыт ли день. */
data class DayLog(
    val date: String,                   // "2026-12-10"
    val total: Int,                     // сколько задач было в этот день
    val done: Int,                      // сколько выполнено
    val isClosed: Boolean = false       // день закрыт (защита событий от правки/удаления)
)

/** Категория события дня в календаре. */
enum class DayEventCategory(val titleEn: String, val titleRu: String) {
    GENERAL("General", "Общее"),
    WORK("Work", "Работа"),
    HEALTH("Health", "Здоровье"),
    STUDY("Study", "Учёба"),
    PERSONAL("Personal", "Личное");

    fun localizedTitle(lang: Lang): String = lang.t(titleEn, titleRu)
}

/** Событие внутри выбранного дня в календаре. */
data class DayEvent(
    val id: Long = 0,
    val date: String,
    val title: String,
    val description: String = "",
    val time: String? = null,
    val icon: Glyph = Glyph.CALENDAR,
    val category: DayEventCategory = DayEventCategory.GENERAL,
    val createdAt: Long = 0
)

/**
 * Невыполненный вовремя дейлик (архив для кнопки «Невыполненные» на вкладке «Планы»).
 * Запись создаётся при смене дня для каждой задачи, которая была видна вчера,
 * но так и осталась без галочки. Это снимок названия/описания/параметров на тот момент.
 */
data class UnfinishedTask(
    val id: Long = 0,
    val title: String,
    val note: String = "",
    val type: TaskType,
    val branch: Branch,
    val difficulty: Int,
    val minutes: Int,
    val missedDate: String              // день, в который задача не была выполнена ("2026-12-16")
)
