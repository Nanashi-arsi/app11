package com.example.app11.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.app11.GameRules
import com.example.app11.data.Appearance
import com.example.app11.data.Glyph
import com.example.app11.i18n.Lang
import com.example.app11.i18n.LocalLang
import com.example.app11.i18n.avatarFrameShapeLabel
import com.example.app11.i18n.avatarFrameStyleLabel
import com.example.app11.i18n.avatarGlowLabel
import com.example.app11.i18n.avatarOutfitTypeLabel
import com.example.app11.i18n.avatarTitleLabel
import com.example.app11.i18n.avatarTitleRequirement
import com.example.app11.ui.theme.AppShapes
import com.example.app11.ui.theme.AppSpacing
import com.example.app11.ui.theme.LocalAppColors
import kotlin.math.abs
import kotlin.math.roundToInt

private fun glowSwatch(id: String): Color = when (id) {
    "amber" -> Color(0xFFFFB000)
    "green" -> Color(0xFF4CAF50)
    "purple" -> Color(0xFFB46BFF)
    "none" -> Color(0xFF6B7280)
    else -> Color(0xFF7DD3FC)
}

private val SkinPalette = listOf(0xFFFFDBB4, 0xFFF1C27D, 0xFFE0AC69, 0xFFC68642, 0xFF8D5524, 0xFF5C3A21)
private val HairPalette = listOf(0xFF2B1B17, 0xFF6B4423, 0xFFE6C068, 0xFF9E9E9E)
private val OutfitPalette = listOf(0xFF3B6EA5, 0xFF2EAD5B, 0xFFE5484D, 0xFF374151)

/** Расширенная палитра свободного выбора цвета волос и одежды (24 оттенка). */
private val FreeColorPalette = listOf(
    0xFF1F242D, 0xFF4A5568, 0xFF94A3B8, 0xFFE2E8F0, 0xFF2B1B17, 0xFF6B4423,
    0xFFA47148, 0xFFE6C068, 0xFFF59E0B, 0xFFEA580C, 0xFFDC2626, 0xFF991B1B,
    0xFFEC4899, 0xFFBE185D, 0xFFA855F7, 0xFF6366F1, 0xFF3B82F6, 0xFF0284C7,
    0xFF06B6D4, 0xFF0D9488, 0xFF16A34A, 0xFF65A30D, 0xFF84CC16, 0xFFFDE68A
)

private val HairStylesEn = listOf(
    "Short", "Long", "Bob", "Curly", "Buzz",
    "Ponytail", "Bun", "Wavy", "Pixie", "Mohawk"
)
private val HairStylesRu = listOf(
    "Короткие", "Длинные", "Каре", "Кудри", "Ёжик",
    "Хвост", "Пучок", "Волны", "Пикси", "Ирокез"
)
private val EyeStylesEn = listOf("Normal", "Happy", "Calm", "Wink", "Surprised")
private val EyeStylesRu = listOf("Обычные", "Весёлые", "Спокойные", "Подмиг", "Удивление")
private val MouthStylesEn = listOf("Smile", "Neutral", "Smirk", "Open")
private val MouthStylesRu = listOf("Улыбка", "Нейтральный", "Ухмылка", "Открыт")
private val AccessoriesEn = listOf(
    "None", "Glasses", "Headphones", "Cap", "Earrings", "Mask", "Scarf", "Hat"
)
private val AccessoriesRu = listOf(
    "Нет", "Очки", "Наушники", "Кепка", "Серьги", "Маска", "Шарф", "Шляпа"
)

private val AvatarGroupKeys = listOf(
    "gender", "skin", "hair_color", "hair_style", "outfit_type", "outfit_color",
    "eyes", "mouth", "accessory", "frame_shape", "frame_style", "glow_color", "titles"
)

/** Локальное хранение свёрнутых групп редактора аватара без миграции БД (по умолчанию все раскрыты). */
private object AvatarGroupPrefs {
    private const val PREFS = "app11_avatar_groups"
    private const val PREFIX = "collapsed_"

    fun loadCollapsed(ctx: Context): Set<String> {
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return AvatarGroupKeys.filter { prefs.getBoolean(PREFIX + it, false) }.toSet()
    }

    fun setCollapsed(ctx: Context, key: String, collapsed: Boolean) {
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(PREFIX + key, collapsed)
            .apply()
    }
}

/**
 * Полноэкранный редактор внешности: закреплённый превью, четыре вкладки,
 * прокрутка только параметров выбранной вкладки. Закрытие без «Сохранить»
 * отбрасывает правки.
 */
@Composable
fun AvatarEditScreen(
    initial: Appearance,
    firstRun: Boolean,
    level: Int = 1,
    rebirths: Int = 0,
    onSave: (Appearance) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalLang.current
    val ctx = LocalContext.current
    val colors = LocalAppColors.current
    var collapsedGroups by remember(ctx) { mutableStateOf(AvatarGroupPrefs.loadCollapsed(ctx)) }
    val toggleGroup: (String) -> Unit = { key ->
        val nextCollapsed = key !in collapsedGroups
        collapsedGroups = if (nextCollapsed) collapsedGroups + key else collapsedGroups - key
        AvatarGroupPrefs.setCollapsed(ctx, key, nextCollapsed)
    }
    var gender by remember(initial) { mutableStateOf(initial.gender) }
    var skin by remember(initial) { mutableStateOf(initial.skinColor) }
    var hair by remember(initial) { mutableStateOf(initial.hairColor) }
    var hairStyle by remember(initial) {
        mutableIntStateOf(if (initial.hairStyle in HairStylesEn.indices) initial.hairStyle else 0)
    }
    var eyeStyle by remember(initial) {
        mutableIntStateOf(if (initial.eyeStyle in EyeStylesEn.indices) initial.eyeStyle else 0)
    }
    var mouthStyle by remember(initial) {
        mutableIntStateOf(if (initial.mouthStyle in MouthStylesEn.indices) initial.mouthStyle else 0)
    }
    var accessory by remember(initial) {
        mutableIntStateOf(if (initial.accessory in AccessoriesEn.indices) initial.accessory else 0)
    }
    var outfit by remember(initial) { mutableStateOf(initial.outfitColor) }
    var outfitType by remember(initial) { mutableStateOf(GameRules.normalizeOutfitType(initial.outfitType)) }
    var frameShape by remember(initial) { mutableStateOf(initial.avatarFrameShape) }
    var frameStyle by remember(initial) { mutableStateOf(initial.avatarFrameStyle) }
    var glowColor by remember(initial) { mutableStateOf(initial.avatarGlowColor) }
    var titleId by remember(initial) { mutableStateOf(initial.avatarTitleId) }
    var nickname by remember(initial) { mutableStateOf(initial.nickname) }
    val starColor = initial.avatarStarColor
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var pickingHairColor by remember { mutableStateOf(false) }
    var pickingOutfitColor by remember { mutableStateOf(false) }

    val preview = Appearance(
        gender = gender, skinColor = skin, hairColor = hair, hairStyle = hairStyle,
        eyeStyle = eyeStyle, mouthStyle = mouthStyle, accessory = accessory,
        outfitColor = outfit, outfitType = outfitType,
        avatarFrameShape = frameShape, avatarFrameStyle = frameStyle,
        avatarGlowColor = glowColor, avatarTitleId = titleId,
        avatarStarColor = starColor,
        nickname = GameRules.normalizeNickname(nickname)
    )
    val changed = preview != initial
    val requestClose = {
        if (changed) confirmDiscard = true else onDismiss()
    }

    // На первом запуске закрыть нельзя: нужно выбрать внешность
    BackHandler(enabled = !firstRun) { requestClose() }
    if (confirmDiscard) {
        ConfirmDialog(
            lang.t("Discard changes?", "Отменить изменения?"),
            lang.t("Your edits will be lost", "Внесённые изменения будут потеряны"),
            onYes = { confirmDiscard = false; onDismiss() },
            onNo = { confirmDiscard = false }
        )
    }
    if (pickingHairColor) {
        ColorPickerDialog(
            title = lang.t("Hair color", "Цвет волос"),
            initialArgb = hair,
            fallbackArgb = GameRules.HAIR_COLOR_DEFAULT,
            compareArgb = skin,
            compareWarning = lang.t(
                "Very close to skin tone — may blend visually.",
                "Очень близко к цвету кожи — может сливаться."
            ),
            onApply = { hair = it; pickingHairColor = false },
            onDismiss = { pickingHairColor = false }
        )
    }
    if (pickingOutfitColor) {
        ColorPickerDialog(
            title = lang.t("Outfit color", "Цвет одежды"),
            initialArgb = outfit,
            fallbackArgb = GameRules.OUTFIT_COLOR_DEFAULT,
            compareArgb = 0xFF1A1F28L,
            compareWarning = lang.t(
                "Very close to dark background — may blend visually.",
                "Очень близко к тёмному фону — может сливаться."
            ),
            onApply = { outfit = it; pickingOutfitColor = false },
            onDismiss = { pickingOutfitColor = false }
        )
    }

    CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // На коротких экранах превью ужимается, чтобы параметры оставались доступны
        val previewSize = if (maxHeight < 600.dp) 88.dp else 120.dp
        // Плитки фиксированной ширины; колонок столько, сколько помещается в 20dp поля
        val columns = (
            (maxWidth - AppSpacing.gap20 * 2 + AppSpacing.sm) / (72.dp + AppSpacing.sm)
            ).toInt().coerceIn(3, 5)

        Column(Modifier.fillMaxSize()) {
            // Верхняя панель: закрыть, заголовок, сохранить
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (firstRun) {
                    Spacer(Modifier.size(48.dp))
                } else {
                    IconButton(onClick = { requestClose() }) {
                        GlyphIcon(
                            Glyph.CLOSE, sizeDp = 24.dp,
                            tint = colors.onSurface,
                            contentDescription = lang.t("Close", "Закрыть")
                        )
                    }
                }
                Text(
                    if (firstRun) lang.t("Create character", "Создание персонажа")
                    else lang.t("Edit character", "Редактировать персонажа"),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                TextButton(onClick = { onSave(preview) }) {
                    Text(lang.t("Save", "Сохранить"))
                }
            }

            // Закреплённое превью: обновляется сразу при любой правке
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AvatarView(
                    gender = preview.gender, skinColor = preview.skinColor,
                    hairColor = preview.hairColor, hairStyle = preview.hairStyle,
                    eyeStyle = preview.eyeStyle, mouthStyle = preview.mouthStyle,
                    accessory = preview.accessory, outfitColor = preview.outfitColor,
                    outfitType = preview.outfitType,
                    frameShape = preview.avatarFrameShape, frameStyle = preview.avatarFrameStyle,
                    glowColor = preview.avatarGlowColor, starColor = preview.avatarStarColor,
                    modifier = Modifier.size(previewSize)
                )
                Text(
                    text = preview.nickname,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AvatarTitle(preview.avatarTitleId)
            }

            EditorTabs(tab) { tab = it }

            // Параметры выбранной вкладки — прокручивается только они
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(AppSpacing.gap20),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xl)
            ) {
                val hairNames = if (lang == Lang.RU) HairStylesRu else HairStylesEn
                val eyeNames = if (lang == Lang.RU) EyeStylesRu else EyeStylesEn
                val mouthNames = if (lang == Lang.RU) MouthStylesRu else MouthStylesEn
                val accessoryNames = if (lang == Lang.RU) AccessoriesRu else AccessoriesEn

                when (tab) {
                    0 -> {
                        EditorGroup(
                            groupKey = "nickname",
                            header = lang.t("Nickname", "Никнейм"),
                            summary = GameRules.normalizeNickname(nickname),
                            collapsed = "nickname" in collapsedGroups,
                            onToggle = { toggleGroup("nickname") }
                        ) {
                            OutlinedTextField(
                                value = nickname,
                                onValueChange = { raw ->
                                    if (raw.length <= GameRules.NICKNAME_MAX_LENGTH) nickname = raw
                                },
                                label = { Text(lang.t("Display name", "Отображаемое имя")) },
                                placeholder = { Text(GameRules.NICKNAME_DEFAULT) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        val genderLabel = if (gender == "female") {
                            lang.t("Female", "Женский")
                        } else {
                            lang.t("Male", "Мужской")
                        }
                        EditorGroup(
                            groupKey = "gender",
                            header = lang.t("Gender", "Пол"),
                            summary = genderLabel,
                            collapsed = "gender" in collapsedGroups,
                            onToggle = { toggleGroup("gender") }
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                                listOf(
                                    "male" to lang.t("Male", "Мужской"),
                                    "female" to lang.t("Female", "Женский")
                                ).forEach { (g, name) ->
                                    val sel = gender == g
                                    Box(
                                        Modifier
                                            .clip(AppShapes.medium)
                                            .background(
                                                if (sel) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                else MaterialTheme.colorScheme.surface,
                                                AppShapes.medium
                                            )
                                            .border(
                                                1.dp,
                                                if (sel) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outline,
                                                AppShapes.medium
                                            )
                                            .clickable { gender = g }
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            name,
                                            color = if (sel) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                        EditorGroup(
                            groupKey = "skin",
                            header = lang.t("Skin", "Кожа"),
                            summary = "${SkinPalette.size}",
                            collapsed = "skin" in collapsedGroups,
                            onToggle = { toggleGroup("skin") }
                        ) {
                            ColorRow(
                                colors = SkinPalette,
                                selected = skin,
                                onPick = { skin = it }
                            )
                        }
                        EditorGroup(
                            groupKey = "hair_color",
                            header = lang.t("Hair color", "Цвет волос"),
                            summary = GameRules.formatHexColor(hair),
                            collapsed = "hair_color" in collapsedGroups,
                            onToggle = { toggleGroup("hair_color") }
                        ) {
                            ColorRow(
                                colors = HairPalette,
                                selected = hair,
                                onPick = { hair = it },
                                onPickCustom = { pickingHairColor = true }
                            )
                        }
                        EditorGroup(
                            groupKey = "hair_style",
                            header = lang.t("Hair style", "Причёска"),
                            summary = "${hairNames.getOrElse(hairStyle) { hairNames[0] }} · ${hairNames.size}",
                            collapsed = "hair_style" in collapsedGroups,
                            onToggle = { toggleGroup("hair_style") }
                        ) {
                            TileGrid(
                                count = hairNames.size, selected = hairStyle, columns = columns,
                                label = { hairNames[it] }, onPick = { hairStyle = it }
                            ) { i -> OptionAvatar(preview, hairStyle = i) }
                        }
                        val outfitTypeIdx = GameRules.OUTFIT_TYPES.indexOf(outfitType).coerceAtLeast(0)
                        EditorGroup(
                            groupKey = "outfit_type",
                            header = lang.t("Outfit type", "Тип одежды"),
                            summary = "${avatarOutfitTypeLabel(outfitType, lang)} · ${GameRules.OUTFIT_TYPES.size}",
                            collapsed = "outfit_type" in collapsedGroups,
                            onToggle = { toggleGroup("outfit_type") }
                        ) {
                            TileGrid(
                                count = GameRules.OUTFIT_TYPES.size,
                                selected = outfitTypeIdx,
                                columns = columns,
                                label = { avatarOutfitTypeLabel(GameRules.OUTFIT_TYPES[it], lang) },
                                onPick = { outfitType = GameRules.OUTFIT_TYPES[it] }
                            ) { i -> OptionAvatar(preview, outfitType = GameRules.OUTFIT_TYPES[i]) }
                        }
                        EditorGroup(
                            groupKey = "outfit_color",
                            header = lang.t("Outfit color", "Цвет одежды"),
                            summary = GameRules.formatHexColor(outfit),
                            collapsed = "outfit_color" in collapsedGroups,
                            onToggle = { toggleGroup("outfit_color") }
                        ) {
                            ColorRow(
                                colors = OutfitPalette,
                                selected = outfit,
                                onPick = { outfit = it },
                                onPickCustom = { pickingOutfitColor = true }
                            )
                        }
                    }

                    1 -> {
                        EditorGroup(
                            groupKey = "eyes",
                            header = lang.t("Eyes", "Глаза"),
                            summary = "${eyeNames.getOrElse(eyeStyle) { eyeNames[0] }} · ${eyeNames.size}",
                            collapsed = "eyes" in collapsedGroups,
                            onToggle = { toggleGroup("eyes") }
                        ) {
                            TileGrid(
                                count = eyeNames.size, selected = eyeStyle, columns = columns,
                                label = { eyeNames[it] }, onPick = { eyeStyle = it }
                            ) { i -> OptionAvatar(preview, eyeStyle = i) }
                        }
                        EditorGroup(
                            groupKey = "mouth",
                            header = lang.t("Mouth", "Рот"),
                            summary = "${mouthNames.getOrElse(mouthStyle) { mouthNames[0] }} · ${mouthNames.size}",
                            collapsed = "mouth" in collapsedGroups,
                            onToggle = { toggleGroup("mouth") }
                        ) {
                            TileGrid(
                                count = mouthNames.size, selected = mouthStyle, columns = columns,
                                label = { mouthNames[it] }, onPick = { mouthStyle = it }
                            ) { i -> OptionAvatar(preview, mouthStyle = i) }
                        }
                    }

                    2 -> {
                        EditorGroup(
                            groupKey = "accessory",
                            header = lang.t("Accessory", "Аксессуар"),
                            summary = "${accessoryNames.getOrElse(accessory) { accessoryNames[0] }} · ${accessoryNames.size}",
                            collapsed = "accessory" in collapsedGroups,
                            onToggle = { toggleGroup("accessory") }
                        ) {
                            TileGrid(
                                count = accessoryNames.size, selected = accessory, columns = columns,
                                label = { accessoryNames[it] }, onPick = { accessory = it }
                            ) { i -> OptionAvatar(preview, accessory = i) }
                        }
                        val shapeIdx = GameRules.FRAME_SHAPES.indexOf(frameShape).coerceAtLeast(0)
                        EditorGroup(
                            groupKey = "frame_shape",
                            header = lang.t("Frame shape", "Форма рамки"),
                            summary = "${avatarFrameShapeLabel(frameShape, lang)} · ${GameRules.FRAME_SHAPES.size}",
                            collapsed = "frame_shape" in collapsedGroups,
                            onToggle = { toggleGroup("frame_shape") }
                        ) {
                            TileGrid(
                                count = GameRules.FRAME_SHAPES.size, selected = shapeIdx, columns = columns,
                                label = { avatarFrameShapeLabel(GameRules.FRAME_SHAPES[it], lang) },
                                onPick = { frameShape = GameRules.FRAME_SHAPES[it] }
                            ) { i ->
                                FrameShapePreview(
                                    GameRules.FRAME_SHAPES[i], selected = i == shapeIdx,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                        val styleIdx = GameRules.FRAME_STYLES.indexOf(frameStyle).coerceAtLeast(0)
                        EditorGroup(
                            groupKey = "frame_style",
                            header = lang.t("Frame style", "Стиль рамки"),
                            summary = "${avatarFrameStyleLabel(frameStyle, lang)} · ${GameRules.FRAME_STYLES.size}",
                            collapsed = "frame_style" in collapsedGroups,
                            onToggle = { toggleGroup("frame_style") }
                        ) {
                            TileGrid(
                                count = GameRules.FRAME_STYLES.size, selected = styleIdx, columns = columns,
                                label = { avatarFrameStyleLabel(GameRules.FRAME_STYLES[it], lang) },
                                onPick = { frameStyle = GameRules.FRAME_STYLES[it] }
                            ) { i ->
                                FrameStylePreview(
                                    GameRules.FRAME_STYLES[i], selected = i == styleIdx,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                        val glowIdx = GameRules.GLOW_COLORS.indexOf(glowColor).coerceAtLeast(0)
                        EditorGroup(
                            groupKey = "glow_color",
                            header = lang.t("Glow color", "Цвет свечения"),
                            summary = "${avatarGlowLabel(glowColor, lang)} · ${GameRules.GLOW_COLORS.size}",
                            collapsed = "glow_color" in collapsedGroups,
                            onToggle = { toggleGroup("glow_color") }
                        ) {
                            TileGrid(
                                count = GameRules.GLOW_COLORS.size, selected = glowIdx, columns = columns,
                                label = { avatarGlowLabel(GameRules.GLOW_COLORS[it], lang) },
                                onPick = { glowColor = GameRules.GLOW_COLORS[it] }
                            ) { i ->
                                Box(
                                    Modifier
                                        .size(36.dp)
                                        .background(glowSwatch(GameRules.GLOW_COLORS[i]), CircleShape)
                                )
                            }
                        }
                    }

                    else -> {
                        EditorGroup(
                            groupKey = "titles",
                            header = lang.t("Title", "Титул"),
                            summary = "${avatarTitleLabel(titleId, lang)} · ${GameRules.AVATAR_TITLES.size}",
                            collapsed = "titles" in collapsedGroups,
                            onToggle = { toggleGroup("titles") }
                        ) {
                            // Прогресс — только для ближайшего закрытого титула (правила открытия не меняются)
                            val nearestLocked = GameRules.AVATAR_TITLES.firstOrNull {
                                !GameRules.avatarTitleUnlocked(it, level, rebirths)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                                GameRules.AVATAR_TITLES.forEach { id ->
                                    val unlocked = GameRules.avatarTitleUnlocked(id, level, rebirths)
                                    val sel = id == titleId
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 64.dp)
                                            .clip(AppShapes.medium)
                                            .background(
                                                if (sel) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                else Color.Transparent,
                                                AppShapes.medium
                                            )
                                            .border(
                                                1.dp,
                                                if (sel) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outline,
                                                AppShapes.medium
                                            )
                                            .then(if (unlocked) Modifier.clickable { titleId = id } else Modifier)
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        if (!unlocked) {
                                            GlyphIcon(
                                                Glyph.LOCK, sizeDp = 16.dp,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        Column(
                                            Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                avatarTitleLabel(id, lang),
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                                color = if (unlocked) MaterialTheme.colorScheme.onSurface
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                avatarTitleRequirement(id, lang),
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (id == nearestLocked) {
                                                GradientProgress(
                                                    fraction = titleProgress(id, level, rebirths),
                                                    modifier = Modifier.fillMaxWidth(),
                                                    height = 4.dp
                                                )
                                            }
                                        }
                                        if (sel) {
                                            Spacer(Modifier.width(8.dp))
                                            GlyphIcon(
                                                Glyph.CHECK, sizeDp = 20.dp,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

/** Строка вкладок редактора: подчёркивание активной, как на экране прокачки. */
@Composable
private fun EditorTabs(selected: Int, onSelect: (Int) -> Unit) {
    val lang = LocalLang.current
    val colors = LocalAppColors.current
    val titles = listOf(
        lang.t("Appearance", "Оформление"),
        lang.t("Face", "Лицо"),
        lang.t("Style", "Стиль"),
        lang.t("Titles", "Титулы")
    )
    SecondaryTabRow(
        selectedTabIndex = selected,
        containerColor = MaterialTheme.colorScheme.background,
        indicator = { }, divider = { }
    ) {
        titles.forEachIndexed { i, title ->
            Tab(
                selected = selected == i,
                onClick = { onSelect(i) },
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = colors.textSecondary,
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            title,
                            color = if (selected == i) MaterialTheme.colorScheme.primary
                            else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(
                                    if (selected == i) MaterialTheme.colorScheme.primary
                                    else Color.Transparent,
                                    CircleShape
                                )
                        )
                    }
                }
            )
        }
    }
}

/** Сворачиваемая группа параметров с заголовком, сводкой выбора/счётчиком и шевроном. */
@Composable
private fun EditorGroup(
    groupKey: String,
    header: String,
    summary: String,
    collapsed: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalAppColors.current
    val chevronColor = colors.textSecondary
    val rotation by animateFloatAsState(
        targetValue = if (collapsed) -90f else 0f,
        label = "avatar_chevron_$groupKey"
    )
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(AppShapes.small)
                .background(colors.surface)
                .clickable(onClick = onToggle)
                .padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            Text(
                header,
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (summary.isNotEmpty()) {
                Text(
                    summary,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Canvas(modifier = Modifier.size(16.dp)) {
                val w = size.width
                val h = size.height
                rotate(degrees = rotation) {
                    val path = Path().apply {
                        moveTo(w * 0.22f, h * 0.36f)
                        lineTo(w * 0.50f, h * 0.66f)
                        lineTo(w * 0.78f, h * 0.36f)
                    }
                    drawPath(
                        path = path,
                        color = chevronColor,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }
        AnimatedVisibility(visible = !collapsed) {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
                content()
            }
        }
    }
}

/** Сетка плиток-превью с фиксированной шириной и центрированными рядами. */
@Composable
private fun TileGrid(
    count: Int,
    selected: Int,
    columns: Int,
    label: (Int) -> String,
    onPick: (Int) -> Unit,
    thumbnail: @Composable (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
        (0 until count).toList().chunked(columns).forEach { rowItems ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm, Alignment.CenterHorizontally)
            ) {
                rowItems.forEach { i ->
                    PreviewTile(
                        label = label(i),
                        selected = i == selected,
                        onClick = { onPick(i) },
                        thumbnail = { thumbnail(i) }
                    )
                }
            }
        }
    }
}

/**
 * Плитка варианта: превью 44dp, подпись 12sp, контейнер 72×80 с радиусом 14,
 * выбранный — фон primary 12%, остальные — обычная поверхность.
 */
@Composable
private fun PreviewTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    thumbnail: @Composable () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Column(
        Modifier
            .width(72.dp)
            .height(80.dp)
            .clip(AppShapes.medium)
            .background(
                if (selected) primary.copy(alpha = 0.12f)
                else MaterialTheme.colorScheme.surface,
                AppShapes.medium
            )
            .border(
                1.dp,
                if (selected) primary else MaterialTheme.colorScheme.outline,
                AppShapes.medium
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(Modifier.size(44.dp).clipToBounds(), contentAlignment = Alignment.Center) { thumbnail() }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (selected) primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

/** Мини-атавар с текущими цветами и кандидатской опцией — живое превью. */
@Composable
private fun OptionAvatar(
    p: Appearance,
    hairStyle: Int = p.hairStyle,
    eyeStyle: Int = p.eyeStyle,
    mouthStyle: Int = p.mouthStyle,
    accessory: Int = p.accessory,
    outfitType: String = p.outfitType
) {
    AvatarView(
        gender = p.gender, skinColor = p.skinColor, hairColor = p.hairColor,
        hairStyle = hairStyle, eyeStyle = eyeStyle, mouthStyle = mouthStyle,
        accessory = accessory, outfitColor = p.outfitColor,
        outfitType = outfitType,
        frameShape = p.avatarFrameShape, frameStyle = p.avatarFrameStyle,
        glowColor = "none", starColor = "white",
        modifier = Modifier.size(44.dp)
    )
}

/**
 * Ряд цветовых образцов: кружок 32dp, зона касания 48dp, у выбранного —
 * кольцо 2dp с зазором 3dp и галочка; при наличии onPickCustom — кнопка палитры.
 */
@Composable
private fun ColorRow(
    colors: List<Long>,
    selected: Long,
    onPick: (Long) -> Unit,
    onPickCustom: (() -> Unit)? = null
) {
    val lang = LocalLang.current
    val appColors = LocalAppColors.current
    val isCustomSelected = onPickCustom != null && colors.none {
        GameRules.normalizeAvatarColor(it, it) == GameRules.normalizeAvatarColor(selected, selected)
    }
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        colors.forEach { c ->
            val color = Color(c)
            val isSel = GameRules.normalizeAvatarColor(c, c) == GameRules.normalizeAvatarColor(selected, selected)
            Box(
                Modifier
                    .size(48.dp)
                    .clickable { onPick(c) },
                contentAlignment = Alignment.Center
            ) {
                if (isSel) {
                    // Кольцо 2dp на кружке 42dp: внутри зазор 3dp до образца 32dp
                    Box(
                        Modifier
                            .size(42.dp)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Swatch(color, selected = true) }
                } else {
                    Swatch(color, selected = false)
                }
            }
        }
        if (onPickCustom != null) {
            Box(
                Modifier
                    .size(48.dp)
                    .clickable { onPickCustom() }
                    .semantics { contentDescription = lang.t("Custom color", "Свой цвет") },
                contentAlignment = Alignment.Center
            ) {
                if (isCustomSelected) {
                    Box(
                        Modifier
                            .size(42.dp)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Swatch(Color(GameRules.normalizeAvatarColor(selected, selected)), selected = true) }
                } else {
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(appColors.surfaceVariant)
                            .border(1.dp, appColors.outline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        GlyphIcon(Glyph.PLUS, sizeDp = 16.dp, tint = appColors.onSurface)
                    }
                }
            }
        }
    }
}

/** Диалог свободного выбора цвета: сетка оттенков, RGB-ползунки и ввод hex. */
@Composable
private fun ColorPickerDialog(
    title: String,
    initialArgb: Long,
    fallbackArgb: Long,
    compareArgb: Long,
    compareWarning: String,
    onApply: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalLang.current
    val appColors = LocalAppColors.current
    val startArgb = GameRules.normalizeAvatarColor(initialArgb, fallbackArgb)
    var currentArgb by remember(initialArgb) { mutableStateOf(startArgb) }
    var hexInput by remember(initialArgb) { mutableStateOf(GameRules.formatHexColor(startArgb)) }
    val parsedHex = GameRules.parseHexColor(hexInput)
    val hexInvalid = hexInput.isNotBlank() && parsedHex == null

    val curColor = Color(currentArgb)
    val red = ((currentArgb shr 16) and 0xFFL).toFloat()
    val green = ((currentArgb shr 8) and 0xFFL).toFloat()
    val blue = (currentArgb and 0xFFL).toFloat()

    val lowContrast = abs(swatchLuminance(curColor) - swatchLuminance(Color(compareArgb))) < 0.08f

    fun updateRgb(r: Int, g: Int, b: Int) {
        val next = 0xFF000000L or ((r and 0xFF).toLong() shl 16) or ((g and 0xFF).toLong() shl 8) or (b and 0xFF).toLong()
        currentArgb = next
        hexInput = GameRules.formatHexColor(next)
    }

    ConsoleDialog(
        title = title,
        onDismiss = onDismiss,
        padding = AppSpacing.xl,
        footer = {
            TextButton(onClick = onDismiss) {
                Text(lang.t("Cancel", "Отмена"), color = appColors.textSecondary)
            }
            TextButton(
                onClick = {
                    val finalArgb = GameRules.normalizeAvatarColor(parsedHex ?: currentArgb, fallbackArgb)
                    onApply(finalArgb)
                },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(lang.t("Apply", "Применить"))
            }
        }
    ) {
        // Живой образец и текущий hex-код
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(AppShapes.small)
                    .background(curColor)
                    .border(1.dp, appColors.outlineSubtle, AppShapes.small)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    GameRules.formatHexColor(currentArgb),
                    style = MaterialTheme.typography.titleMedium,
                    color = appColors.onSurface
                )
                if (lowContrast) {
                    Text(
                        compareWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textSecondary
                    )
                }
            }
        }

        // Сетка 6x4 готовых оттенков
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
            FreeColorPalette.chunked(6).forEach { rowColors ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm, Alignment.CenterHorizontally)
                ) {
                    rowColors.forEach { swatchArgb ->
                        val isSel = GameRules.normalizeAvatarColor(swatchArgb, swatchArgb) == currentArgb
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .then(
                                    if (isSel) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    else Modifier
                                )
                                .clickable {
                                    currentArgb = swatchArgb
                                    hexInput = GameRules.formatHexColor(swatchArgb)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                Modifier
                                    .size(if (isSel) 26.dp else 30.dp)
                                    .clip(CircleShape)
                                    .background(Color(swatchArgb))
                                    .border(1.dp, appColors.outlineSubtle, CircleShape)
                            )
                        }
                    }
                }
            }
        }

        // Ввод hex-кода
        OutlinedTextField(
            value = hexInput,
            onValueChange = { raw ->
                val filtered = raw.take(9)
                hexInput = filtered
                GameRules.parseHexColor(filtered)?.let { currentArgb = it }
            },
            label = { Text(lang.t("Hex color", "Код цвета")) },
            singleLine = true,
            shape = AppShapes.medium,
            isError = hexInvalid,
            supportingText = if (hexInvalid) {
                { Text(lang.t("Use #RRGGBB format", "Формат #RRGGBB")) }
            } else null,
            modifier = Modifier.fillMaxWidth()
        )

        // Точная настройка по каналам RGB
        RgbSliderRow("R", red) { updateRgb(it, green.roundToInt(), blue.roundToInt()) }
        RgbSliderRow("G", green) { updateRgb(red.roundToInt(), it, blue.roundToInt()) }
        RgbSliderRow("B", blue) { updateRgb(red.roundToInt(), green.roundToInt(), it) }
    }
}

@Composable
private fun RgbSliderRow(label: String, value: Float, onChange: (Int) -> Unit) {
    val appColors = LocalAppColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = appColors.textSecondary,
            modifier = Modifier.width(18.dp)
        )
        Slider(
            value = value,
            onValueChange = { onChange(it.roundToInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f)
        )
        Text(
            "${value.roundToInt()}",
            style = MaterialTheme.typography.labelMedium,
            color = appColors.textSecondary,
            modifier = Modifier.width(28.dp)
        )
    }
}

/** Кружок образца 32dp: нейтральный контур для очень тёмных и светлых цветов, галочка у выбранного. */
@Composable
private fun Swatch(color: Color, selected: Boolean) {
    val outline = swatchOutline(color, LocalAppColors.current.textTertiary)
    Box(
        Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(color)
            .then(
                if (outline != null) Modifier.border(1.dp, outline, CircleShape)
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            val ink = if (swatchLuminance(color) > 0.6f) Color(0xFF1B1B1B) else Color.White
            GlyphIcon(Glyph.CHECK, sizeDp = 16.dp, tint = ink)
        }
    }
}

/** Контур нужен, чтобы очень тёмный или очень светлый образец не сливался с фоном. */
private fun swatchOutline(color: Color, outlineColor: Color): Color? {
    val lum = swatchLuminance(color)
    return if (lum < 0.25f || lum > 0.8f) outlineColor else null
}

private fun swatchLuminance(color: Color): Float =
    0.299f * color.red + 0.587f * color.green + 0.114f * color.blue

/** Доля прогресса до закрытого титула — только для показа, правила открытия не меняются. */
private fun titleProgress(id: String, level: Int, rebirths: Int): Float = when (id) {
    "seeker" -> level / 5f
    "master" -> maxOf(level / 10f, rebirths / 1f)
    "legend" -> maxOf(level / 20f, rebirths / 3f)
    else -> 0f
}.coerceIn(0f, 1f)
