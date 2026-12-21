package com.example.app11.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.app11.data.Album
import com.example.app11.data.AlbumCard
import com.example.app11.data.CardLink
import com.example.app11.data.Glyph
import com.example.app11.i18n.LocalLang
import com.example.app11.ui.theme.AppShapes
import com.example.app11.ui.theme.AppSpacing
import com.example.app11.ui.theme.FabShape
import com.example.app11.ui.theme.LocalAppColors
import com.example.app11.ui.theme.blend
import com.example.app11.viewmodel.AlbumViewModel
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

private const val CARD_W_DP = 160f
private const val CARD_H_DP = 80f
private const val GRID_STEP_DP = 24f
private const val MIN_SCALE = 0.25f
private const val MAX_SCALE = 3f
private const val LEGACY_NEUTRAL_LINK = 0xFF888888L
private const val NEUTRAL_LINK = 0xFF657181L
private val Sq = AppShapes.small

private enum class GridMode { DOTS, LINES }

/** Спокойная палитра связей для тёмного полотна. */
private val LinkPalette = listOf(
    NEUTRAL_LINK,
    0xFF4CA374L,
    0xFFC7A44EL,
    0xFFC86468L,
    0xFF5D92C9L,
    0xFF9373C7L
)

/** Вход на экран: либо список планов/досок, либо открытая доска. */
@Composable
fun AlbumsScreen(vm: AlbumViewModel, header: (@Composable () -> Unit)? = null) {
    val albums by vm.albums.collectAsState()
    val openId by vm.openAlbumId.collectAsState()
    val cards by vm.cards.collectAsState()
    val links by vm.links.collectAsState()
    val open = albums.find { it.id == openId }

    // Кнопка «Назад» на телефоне закрывает доску
    BackHandler(enabled = open != null) { vm.closeAlbum() }

    if (open == null) {
        AlbumList(
            albums = albums,
            header = header,
            onOpen = { vm.openAlbum(it) },
            onCreate = { vm.createAlbum(it) },
            onDelete = { vm.deleteAlbum(it) }
        )
    } else {
        AlbumField(open, cards, links, vm)
    }
}

/** Три точки: контекстное меню доски (20dp). */
@Composable
fun MenuDotsIcon(
    tint: Color,
    sizeDp: Dp = 20.dp,
    contentDescription: String? = null
) {
    val iconModifier = if (contentDescription == null) Modifier.size(sizeDp)
    else Modifier.size(sizeDp).semantics { this.contentDescription = contentDescription }
    Canvas(iconModifier) {
        val u = size.minDimension / 24f
        val r = 2f * u
        drawCircle(tint, r, Offset(12f * u, 6f * u))
        drawCircle(tint, r, Offset(12f * u, 12f * u))
        drawCircle(tint, r, Offset(12f * u, 18f * u))
    }
}

// ======================= СПИСОК ДОСОК =======================
@Composable
private fun AlbumList(
    albums: List<Album>,
    header: (@Composable () -> Unit)?,
    onOpen: (Long) -> Unit,
    onCreate: (String) -> Unit,
    onDelete: (Album) -> Unit
) {
    val lang = LocalLang.current
    var showCreate by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Album?>(null) }

    if (showCreate) {
        TextInputDialog(
            title = lang.t("New board", "Новая доска"),
            label = lang.t("name", "название"),
            button = lang.t("Create", "Создать"),
            onConfirm = { onCreate(it); showCreate = false },
            onDismiss = { showCreate = false }
        )
    }
    toDelete?.let { a ->
        ConfirmDialog(
            lang.t("Delete board?", "Удалить доску?"),
            lang.t(
                "\"${a.title}\": all cards and links will be deleted.",
                "«${a.title}»: все карточки и связи будут удалены."
            ),
            onYes = { onDelete(a); toDelete = null }, onNo = { toDelete = null }
        )
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Text("${lang.t("Plans", "Планы")}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp))
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                header?.let { item { it() } }
                if (albums.isEmpty()) {
                    item {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            EmptyStateIllustration(EmptyStateKind.NO_BOARDS, sizeDp = 68.dp)
                            Text(
                                lang.t("No boards yet", "Досок пока нет"),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                lang.t("Create a space for your ideas.", "Создай пространство для своих идей."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                itemsIndexed(albums, key = { _, a -> a.id }) { index, a ->
                    var menuOpen by remember(a.id) { mutableStateOf(false) }
                    Column {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, Sq)
                                .border(1.dp, MaterialTheme.colorScheme.outline, Sq)
                                .clickable { onOpen(a.id) }
                                .padding(start = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            GlyphIcon(Glyph.GRID, sizeDp = 22.dp,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${a.title}", Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Box {
                                IconButton(onClick = { menuOpen = true }) {
                                    MenuDotsIcon(
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        contentDescription = lang.t("Board menu", "Меню доски")
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(lang.t("Delete", "Удалить")) },
                                        onClick = { menuOpen = false; toDelete = a }
                                    )
                                }
                            }
                        }
                        if (index < albums.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showCreate = true },
            shape = FabShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 3.dp, pressedElevation = 4.dp
            ),
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 20.dp)
        ) { GlyphIcon(Glyph.PLUS, sizeDp = 24.dp, tint = MaterialTheme.colorScheme.onPrimary) }
    }
}

// ======================= ВНУТРИ АЛЬБОМА =======================
/**
 * Как устроено бесконечное поле:
 *  - у каждой карточки есть «мировые» координаты (x, y), они лежат в БД;
 *  - на экране карточка находится в точке:  экран = мир * scale + offset;
 *  - щипок двумя пальцами меняет scale, перетаскивание пустого места меняет offset.
 */
@Composable
private fun AlbumField(album: Album, cards: List<AlbumCard>, links: List<CardLink>, vm: AlbumViewModel) {
    val lang = LocalLang.current
    val colors = LocalAppColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    var scale by remember(album.id) { mutableFloatStateOf(1f) }
    var offset by remember(album.id) { mutableStateOf(Offset.Zero) }
    var viewSize by remember(album.id) { mutableStateOf(IntSize.Zero) }
    var didAutoFit by remember(album.id) { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(true) }
    var gridMode by remember { mutableStateOf(GridMode.DOTS) }
    var showBoardMenu by remember { mutableStateOf(false) }
    var confirmDeleteBoard by remember { mutableStateOf(false) }
    var linkFrom by remember(album.id) { mutableStateOf<Long?>(null) }
    var selectedCardId by remember(album.id) { mutableStateOf<Long?>(null) }
    var editCardId by remember(album.id) { mutableStateOf<Long?>(null) }
    var menuCardId by remember(album.id) { mutableStateOf<Long?>(null) }
    var linkMenuId by remember(album.id) { mutableStateOf<Long?>(null) }
    var deleteCard by remember(album.id) { mutableStateOf<AlbumCard?>(null) }
    var showAdd by remember { mutableStateOf(false) }

    // Позиции карточек, которые сейчас тащат (в БД пишем только при отпускании пальца)
    val live = remember(album.id) { mutableStateMapOf<Long, Offset>() }

    // Актуальные списки и состояние камеры для долгоживущих обработчиков жестов
    val cardsNow by rememberUpdatedState(cards)
    val linksNow by rememberUpdatedState(links)
    val scaleNow by rememberUpdatedState(scale)
    val offsetNow by rememberUpdatedState(offset)

    val density = LocalDensity.current.density
    val cardWpx = CARD_W_DP * density
    val cardHpx = CARD_H_DP * density
    val half = Offset(cardWpx / 2f, cardHpx / 2f)

    // Цвета полотна, поднятые из темы до входа в Canvas
    val canvasBg = colors.canvasBackground
    val dotColor = colors.canvasDot
    val lineColor = colors.canvasLine
    val lineMajorColor = colors.canvasLineMajor
    val cardBg = colors.canvasCard
    val cardBorder = colors.canvasCardBorder
    val defaultLinkColor = colors.canvasLink

    fun posOf(c: AlbumCard): Offset = live[c.id] ?: Offset(c.x, c.y)
    fun centerOnScreen(c: AlbumCard, s: Float = scale, o: Offset = offset): Offset =
        (posOf(c) + half) * s + o

    fun zoomAtCenter(factor: Float) {
        if (viewSize.width <= 0 || viewSize.height <= 0) return
        val center = Offset(viewSize.width / 2f, viewSize.height / 2f)
        val newScale = (scale * factor).coerceIn(MIN_SCALE, MAX_SCALE)
        offset = (offset - center) * (newScale / scale) + center
        scale = newScale
    }

    fun resetZoom() {
        val center = Offset(viewSize.width / 2f, viewSize.height / 2f)
        val newScale = 1f
        offset = (offset - center) * (newScale / scale) + center
        scale = newScale
    }

    fun fitToView() {
        if (viewSize.width <= 0 || viewSize.height <= 0) return
        if (cards.isEmpty()) {
            scale = 1f
            offset = Offset.Zero
            return
        }
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        cards.forEach { c ->
            val p = posOf(c)
            if (p.x < minX) minX = p.x
            if (p.y < minY) minY = p.y
            if (p.x + cardWpx > maxX) maxX = p.x + cardWpx
            if (p.y + cardHpx > maxY) maxY = p.y + cardHpx
        }
        val contentW = (maxX - minX).coerceAtLeast(cardWpx)
        val contentH = (maxY - minY).coerceAtLeast(cardHpx)
        val marginPx = 40f * density
        val availW = (viewSize.width - marginPx * 2f).coerceAtLeast(cardWpx * 0.5f)
        val availH = (viewSize.height - marginPx * 2f).coerceAtLeast(cardHpx * 0.5f)
        val fitScale = min(availW / contentW, availH / contentH).coerceIn(MIN_SCALE, 1.25f)
        val cx = (minX + maxX) / 2f
        val cy = (minY + maxY) / 2f
        scale = fitScale
        offset = Offset(viewSize.width / 2f - cx * fitScale, viewSize.height / 2f - cy * fitScale)
    }

    // Автоматический fit-on-open при первом показе непустой доски
    LaunchedEffect(album.id, viewSize, cards.isNotEmpty()) {
        if (!didAutoFit && viewSize.width > 0 && viewSize.height > 0 && cards.isNotEmpty()) {
            fitToView()
            didAutoFit = true
        }
    }

    // Разводим параллельные связи между одной парой карточек, чтобы линии не сливались
    fun linkCurveIndex(list: List<CardLink>): Map<Long, Float> {
        val grouped = list.groupBy { l ->
            if (l.fromId <= l.toId) l.fromId to l.toId else l.toId to l.fromId
        }
        val offsets = mutableMapOf<Long, Float>()
        grouped.values.forEach { group ->
            if (group.size == 1) {
                offsets[group[0].id] = 0f
            } else {
                val mid = (group.size - 1) / 2f
                group.forEachIndexed { idx, l -> offsets[l.id] = idx - mid }
            }
        }
        return offsets
    }

    // ---------- Диалоги ----------
    if (showAdd) {
        TextInputDialog(
            title = lang.t("New card", "Новая карточка"),
            label = lang.t("title", "название"),
            button = lang.t("Create", "Создать"),
            onConfirm = { text ->
                val wx = (viewSize.width / 2f - offset.x) / scale - cardWpx / 2f
                val wy = (viewSize.height / 2f - offset.y) / scale - cardHpx / 2f
                vm.addCard(album.id, text, wx, wy)
                showAdd = false
            },
            onDismiss = { showAdd = false }
        )
    }

    if (confirmDeleteBoard) {
        ConfirmDialog(
            title = lang.t("Delete board?", "Удалить доску?"),
            text = lang.t(
                "\"${album.title}\": all cards and links will be deleted.",
                "«${album.title}»: все карточки и связи будут удалены."
            ),
            onYes = {
                confirmDeleteBoard = false
                vm.deleteAlbum(album)
            },
            onNo = { confirmDeleteBoard = false }
        )
    }

    deleteCard?.let { c ->
        ConfirmDialog(
            lang.t("Delete card?", "Удалить карточку?"), c.text,
            onYes = {
                if (selectedCardId == c.id) selectedCardId = null
                vm.deleteCard(c)
                deleteCard = null
            },
            onNo = { deleteCard = null }
        )
    }

    val menuCard = cards.find { it.id == menuCardId }
    if (menuCard != null) {
        ConsoleDialog(
            title = menuCard.text,
            onDismiss = { menuCardId = null },
            footer = { TextButton(onClick = { menuCardId = null }) { Text(lang.t("Close", "Закрыть")) } }
        ) {
            TextButton(onClick = { editCardId = menuCard.id; menuCardId = null }) {
                Text(lang.t("Edit", "Изменить"))
            }
            TextButton(onClick = { linkFrom = menuCard.id; selectedCardId = menuCard.id; menuCardId = null }) {
                Text(lang.t("Connect", "Связать"))
            }
            TextButton(
                onClick = { deleteCard = menuCard; menuCardId = null },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text(lang.t("Delete", "Удалить"), color = MaterialTheme.colorScheme.error) }
        }
    }

    val editing = cards.find { it.id == editCardId }
    if (editing != null) {
        CardEditDialog(
            card = editing, allCards = cards, links = links,
            onSave = { vm.saveCard(it); editCardId = null },
            onDelete = { deleteCard = editing; editCardId = null },
            onStartLink = { linkFrom = editing.id; selectedCardId = editing.id; editCardId = null },
            onDeleteLink = { vm.deleteLink(it) },
            onDismiss = { editCardId = null }
        )
    }

    val menuLink = links.find { it.id == linkMenuId }
    if (menuLink != null) {
        val currentLinkHex = normalizeLinkHex(menuLink.color)
        ConsoleDialog(
            title = lang.t("Edit connection", "Изменить связь"),
            onDismiss = { linkMenuId = null },
            padding = AppSpacing.xl,
            footer = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { vm.deleteLink(menuLink); linkMenuId = null },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text(lang.t("Delete connection", "Удалить связь")) }
                    TextButton(
                        onClick = { linkMenuId = null },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                    ) { Text(lang.t("Done", "Готово")) }
                }
            }
        ) {
            Text(
                lang.t("Color", "Цвет"),
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                LinkPalette.forEach { c ->
                    val isSelected = c == currentLinkHex
                    val swatchColor = if (c == NEUTRAL_LINK) defaultLinkColor else Color(c)
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .then(
                                if (isSelected) {
                                    Modifier.border(2.dp, primaryColor, CircleShape)
                                } else Modifier
                            )
                            .clickable { vm.setLinkColor(menuLink.id, c) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 24.dp else 28.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .then(
                                    if (!isSelected) {
                                        Modifier.border(1.dp, colors.outlineSubtle, CircleShape)
                                    } else Modifier
                                )
                        )
                    }
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().background(canvasBg)) {
        // ---------- Верхняя панель (56dp, без текста «Назад») ----------
        Surface(
            color = colors.surface,
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = AppSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { vm.closeAlbum() }) {
                    GlyphIcon(
                        Glyph.BACK,
                        sizeDp = 24.dp,
                        tint = colors.onSurface,
                        contentDescription = lang.t("Back", "Назад")
                    )
                }
                Text(
                    text = album.title,
                    modifier = Modifier.weight(1f).padding(horizontal = AppSpacing.xs),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = { showGrid = !showGrid }) {
                    GlyphIcon(
                        Glyph.GRID,
                        sizeDp = 24.dp,
                        tint = if (showGrid) primaryColor else colors.textSecondary,
                        contentDescription = if (showGrid) {
                            lang.t("Hide grid", "Скрыть сетку")
                        } else {
                            lang.t("Show grid", "Показать сетку")
                        }
                    )
                }
                Box {
                    IconButton(onClick = { showBoardMenu = true }) {
                        MenuDotsIcon(
                            tint = colors.textSecondary,
                            sizeDp = 20.dp,
                            contentDescription = lang.t("Board menu", "Меню доски")
                        )
                    }
                    DropdownMenu(
                        expanded = showBoardMenu,
                        onDismissRequest = { showBoardMenu = false },
                        containerColor = colors.dialogSurface
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (gridMode == GridMode.DOTS) {
                                        lang.t("Use linear grid", "Линейная сетка")
                                    } else {
                                        lang.t("Use dotted grid", "Точечная сетка")
                                    }
                                )
                            },
                            onClick = {
                                showBoardMenu = false
                                gridMode = if (gridMode == GridMode.DOTS) GridMode.LINES else GridMode.DOTS
                                showGrid = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(lang.t("Fit to view", "Вписать в экран")) },
                            onClick = {
                                showBoardMenu = false
                                fitToView()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(lang.t("New card", "Новая карточка")) },
                            onClick = {
                                showBoardMenu = false
                                showAdd = true
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    lang.t("Delete board", "Удалить доску"),
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                showBoardMenu = false
                                confirmDeleteBoard = true
                            }
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = colors.outlineSubtle, thickness = 1.dp)

        if (linkFrom != null) {
            Row(
                Modifier.fillMaxWidth().background(colors.surfaceVariant).padding(horizontal = AppSpacing.lg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    lang.t("Tap another card to connect", "Нажмите на другую карточку для связи"),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurface
                )
                TextButton(onClick = { linkFrom = null }) { Text(lang.t("Cancel", "Отмена")) }
            }
        }

        // ---------- Полотно ----------
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(canvasBg)
                .clipToBounds()
                .onSizeChanged { viewSize = it }
                .pointerInput(album.id) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val newScale = (scaleNow * zoom).coerceIn(MIN_SCALE, MAX_SCALE)
                        offset = (offsetNow - centroid) * (newScale / scaleNow) + centroid + pan
                        scale = newScale
                    }
                }
                .pointerInput(album.id) {
                    detectTapGestures { tap ->
                        val curCards = cardsNow
                        val curLinks = linksNow
                        val curScale = scaleNow
                        val curOffset = offsetNow
                        val byId = curCards.associateBy { it.id }
                        val curves = linkCurveIndex(curLinks)
                        val hitPx = 28f * density
                        val hit = curLinks.firstOrNull { l ->
                            val a = byId[l.fromId]
                            val b = byId[l.toId]
                            if (a == null || b == null) return@firstOrNull false
                            val p0 = centerOnScreen(a, curScale, curOffset)
                            val p3 = centerOnScreen(b, curScale, curOffset)
                            val (c1, c2) = linkControlPoints(p0, p3, curves[l.id] ?: 0f, curScale, density)
                            distanceToCubic(tap, p0, c1, c2, p3) <= hitPx
                        }
                        if (hit != null) {
                            linkMenuId = hit.id
                        } else {
                            selectedCardId = null
                        }
                    }
                }
        ) {
            // Слой 1: сетка и связи (все цвета заранее подняты из темы)
            Canvas(Modifier.fillMaxSize()) {
                if (showGrid) {
                    val baseStep = GRID_STEP_DP * density * scale
                    if (gridMode == GridMode.DOTS) {
                        val step = if (baseStep < 10f * density) baseStep * 2f else baseStep
                        if (step >= 6f * density) {
                            val dotRadius = (0.9f * density).coerceIn(1.2f, 2.2f)
                            val startX = ((offset.x % step) + step) % step
                            val startY = ((offset.y % step) + step) % step
                            var x = startX
                            while (x < size.width) {
                                var y = startY
                                while (y < size.height) {
                                    drawCircle(
                                        color = dotColor,
                                        radius = dotRadius,
                                        center = Offset(x, y)
                                    )
                                    y += step
                                }
                                x += step
                            }
                        }
                    } else {
                        val step = if (baseStep < 10f * density) baseStep * 2f else baseStep
                        if (step >= 6f * density) {
                            val strokeW = (0.75f * density).coerceAtMost(1f * density)
                            val xOriginIdx = kotlin.math.floor(-offset.x / step).toInt()
                            var ix = xOriginIdx
                            while (true) {
                                val x = ix * step + offset.x
                                if (x > size.width + step) break
                                if (x >= -1f) {
                                    val major = ((ix % 4) + 4) % 4 == 0
                                    drawLine(
                                        color = if (major) lineMajorColor else lineColor,
                                        start = Offset(x, 0f),
                                        end = Offset(x, size.height),
                                        strokeWidth = strokeW
                                    )
                                }
                                ix++
                            }
                            val yOriginIdx = kotlin.math.floor(-offset.y / step).toInt()
                            var iy = yOriginIdx
                            while (true) {
                                val y = iy * step + offset.y
                                if (y > size.height + step) break
                                if (y >= -1f) {
                                    val major = ((iy % 4) + 4) % 4 == 0
                                    drawLine(
                                        color = if (major) lineMajorColor else lineColor,
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = strokeW
                                    )
                                }
                                iy++
                            }
                        }
                    }
                }

                val byId = cards.associateBy { it.id }
                val curves = linkCurveIndex(links)
                val linkStrokePx = (2f * density * scale.coerceIn(0.65f, 1.2f))
                val stroke = Stroke(width = linkStrokePx, cap = StrokeCap.Round)
                links.forEach { l ->
                    val a = byId[l.fromId] ?: return@forEach
                    val b = byId[l.toId] ?: return@forEach
                    val p0 = centerOnScreen(a)
                    val p3 = centerOnScreen(b)
                    val (c1, c2) = linkControlPoints(p0, p3, curves[l.id] ?: 0f, scale, density)
                    val path = Path().apply {
                        moveTo(p0.x, p0.y)
                        cubicTo(c1.x, c1.y, c2.x, c2.y, p3.x, p3.y)
                    }
                    drawPath(
                        path = path,
                        color = resolveLinkColor(l.color, defaultLinkColor, canvasBg),
                        style = stroke
                    )
                }
            }

            if (cards.isEmpty()) {
                EmptyStateBlock(
                    kind = EmptyStateKind.NO_BOARDS,
                    title = lang.t("No cards yet", "Карточек пока нет"),
                    subtitle = lang.t("Tap + to add your first card.", "Нажмите +, чтобы добавить первую карточку."),
                    modifier = Modifier.align(Alignment.Center).padding(AppSpacing.xl)
                )
            }

            // Слой 2: карточки
            cards.forEach { card ->
                key(card.id) {
                    val screenPos = posOf(card) * scale + offset
                    CardBox(
                        card = card,
                        screenX = screenPos.x,
                        screenY = screenPos.y,
                        scale = scale,
                        selected = card.id == linkFrom || card.id == selectedCardId,
                        containerColor = cardBg,
                        borderColor = cardBorder,
                        selectedBorderColor = primaryColor,
                        titleColor = colors.onSurface,
                        descriptionColor = colors.textSecondary,
                        onTap = {
                            val from = linkFrom
                            if (from != null) {
                                if (from != card.id) vm.addLink(album.id, from, card.id)
                                linkFrom = null
                                selectedCardId = card.id
                            } else {
                                selectedCardId = card.id
                                editCardId = card.id
                            }
                        },
                        onLongPress = {
                            selectedCardId = card.id
                            menuCardId = card.id
                        },
                        onDrag = { d -> live[card.id] = posOf(card) + d },
                        onDragEnd = { live[card.id]?.let { vm.moveCard(card.id, it.x, it.y) } }
                    )
                }
            }

            // Плавающий контрол масштаба (слева, не пересекается с FAB)
            Surface(
                shape = AppShapes.medium,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outlineSubtle),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = AppSpacing.lg, bottom = 20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(40.dp).padding(horizontal = AppSpacing.xs)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(AppShapes.extraSmall)
                            .clickable(enabled = scale > MIN_SCALE + 0.01f) { zoomAtCenter(0.8f) }
                            .semantics { contentDescription = lang.t("Zoom out", "Уменьшить масштаб") },
                        contentAlignment = Alignment.Center
                    ) {
                        GlyphIcon(
                            Glyph.MINUS,
                            sizeDp = 16.dp,
                            tint = if (scale > MIN_SCALE + 0.01f) colors.onSurface else colors.disabledContent
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(AppShapes.extraSmall)
                            .clickable { resetZoom() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .semantics { contentDescription = lang.t("Reset zoom to 100%", "Сбросить масштаб до 100%") },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${(scale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = colors.onSurface,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(AppShapes.extraSmall)
                            .clickable(enabled = scale < MAX_SCALE - 0.01f) { zoomAtCenter(1.25f) }
                            .semantics { contentDescription = lang.t("Zoom in", "Увеличить масштаб") },
                        contentAlignment = Alignment.Center
                    ) {
                        GlyphIcon(
                            Glyph.PLUS,
                            sizeDp = 16.dp,
                            tint = if (scale < MAX_SCALE - 0.01f) colors.onSurface else colors.disabledContent
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(18.dp)
                            .background(colors.outlineSubtle)
                    )
                    Box(
                        modifier = Modifier
                            .clip(AppShapes.extraSmall)
                            .clickable { fitToView() }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lang.t("Fit", "Весь"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = primaryColor,
                            maxLines = 1
                        )
                    }
                }
            }

            FloatingActionButton(
                onClick = { showAdd = true },
                shape = FabShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 3.dp, pressedElevation = 4.dp
                ),
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 20.dp)
            ) {
                GlyphIcon(
                    Glyph.PLUS,
                    sizeDp = 24.dp,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    contentDescription = lang.t("New card", "Новая карточка")
                )
            }
        }
    }
}

/** Одна карточка: адаптация текста по масштабу, тап, долгое нажатие и перетаскивание. */
@Composable
private fun CardBox(
    card: AlbumCard,
    screenX: Float,
    screenY: Float,
    scale: Float,
    selected: Boolean,
    containerColor: Color,
    borderColor: Color,
    selectedBorderColor: Color,
    titleColor: Color,
    descriptionColor: Color,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    val tap by rememberUpdatedState(onTap)
    val long by rememberUpdatedState(onLongPress)
    val drag by rememberUpdatedState(onDrag)
    val dragEnd by rememberUpdatedState(onDragEnd)

    val showDescription = scale >= 0.72f && card.description.isNotBlank()
    val simplifiedBlock = scale < 0.45f

    Card(
        modifier = Modifier
            .offset { IntOffset(screenX.roundToInt(), screenY.roundToInt()) }
            .graphicsLayer { scaleX = scale; scaleY = scale; transformOrigin = TransformOrigin(0f, 0f) }
            .widthIn(min = 144.dp)
            .heightIn(min = 80.dp)
            .size(CARD_W_DP.dp, CARD_H_DP.dp)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { tap() }, onLongPress = { long() })
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { dragEnd() },
                    onDragCancel = { dragEnd() },
                    onDrag = { change, amount -> change.consume(); drag(amount) }
                )
            },
        shape = Sq,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) selectedBorderColor else borderColor
        )
    ) {
        if (simplifiedBlock) {
            // При сильном отдалении показываем чистые линии вместо нечитаемо мелкого текста
            Column(
                modifier = Modifier.fillMaxSize().padding(AppSpacing.md),
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(0.78f)
                        .height(10.dp)
                        .background(titleColor.copy(alpha = 0.55f), AppShapes.extraSmall)
                )
                if (card.description.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .fillMaxWidth(0.52f)
                            .height(7.dp)
                            .background(descriptionColor.copy(alpha = 0.35f), AppShapes.extraSmall)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(AppSpacing.md),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
            ) {
                Text(
                    text = card.text,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 19.sp
                    ),
                    color = titleColor,
                    maxLines = if (showDescription) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (showDescription) {
                    Text(
                        text = card.description,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            lineHeight = 17.sp
                        ),
                        color = descriptionColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** Окно карточки: название, описание, список связей, удаление. */
@Composable
private fun CardEditDialog(
    card: AlbumCard, allCards: List<AlbumCard>, links: List<CardLink>,
    onSave: (AlbumCard) -> Unit, onDelete: () -> Unit, onStartLink: () -> Unit,
    onDeleteLink: (CardLink) -> Unit, onDismiss: () -> Unit
) {
    val lang = LocalLang.current
    var text by remember(card.id) { mutableStateOf(card.text) }
    var desc by remember(card.id) { mutableStateOf(card.description) }
    val mine = links.filter { it.fromId == card.id || it.toId == card.id }

    ConsoleDialog(
        title = lang.t("Card", "Карточка"),
        onDismiss = onDismiss,
        footer = {
            TextButton(onClick = onDismiss) { Text(lang.t("Close", "Закрыть")) }
            TextButton(
                onClick = { onSave(card.copy(text = text.trim(), description = desc)) },
                enabled = text.isNotBlank()
            ) { Text(lang.t("Save", "Сохранить")) }
        }
    ) {
        OutlinedTextField(
            shape = AppShapes.medium,
            value = text, onValueChange = { text = it }, label = { Text(lang.t("title", "название")) },
            modifier = Modifier.fillMaxWidth(),
            isError = text.isNotEmpty() && text.isBlank(),
            supportingText = if (text.isNotEmpty() && text.isBlank()) {
                { Text(lang.t("name is required", "нужно название")) }
            } else null,
            colors = OutlinedTextFieldDefaults.colors(
                errorTextColor = MaterialTheme.colorScheme.onSurface,
                errorLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        OutlinedTextField(
            shape = AppShapes.medium,
            value = desc, onValueChange = { desc = it }, label = { Text(lang.t("description", "описание")) },
            minLines = 3
        )
        if (mine.isNotEmpty()) {
            Text(lang.t("Links:", "Связи:"), style = MaterialTheme.typography.labelLarge)
            mine.forEach { l ->
                val otherId = if (l.fromId == card.id) l.toId else l.fromId
                val other = allCards.find { it.id == otherId }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("<-> ${other?.text ?: "?"}", Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    IconButton(onClick = { onDeleteLink(l) }) {
                        GlyphIcon(
                            Glyph.TRASH, sizeDp = 20.dp,
                            contentDescription = lang.t("delete link", "удалить связь")
                        )
                    }
                }
            }
        }
        Row {
            TextButton(onClick = onStartLink) { Text(lang.t("Connect", "Связать")) }
            TextButton(onClick = onDelete) { Text(lang.t("Delete", "Удалить"), color = ErrorRed) }
        }
    }
}

@Composable
private fun TextInputDialog(
    title: String, label: String, button: String,
    onConfirm: (String) -> Unit, onDismiss: () -> Unit
) {
    val lang = LocalLang.current
    var text by remember { mutableStateOf("") }
    ConsoleDialog(
        title = title,
        onDismiss = onDismiss,
        footer = {
            TextButton(onClick = onDismiss) { Text(lang.t("Cancel", "Отмена")) }
            TextButton(onClick = { onConfirm(text.trim()) }, enabled = text.isNotBlank()) {
                Text(button)
            }
        }
    ) {
        OutlinedTextField(
            shape = AppShapes.medium,
            value = text, onValueChange = { text = it }, singleLine = true,
            label = { Text(label) }, modifier = Modifier.fillMaxWidth(),
            isError = text.isNotEmpty() && text.isBlank(),
            supportingText = if (text.isNotEmpty() && text.isBlank()) {
                { Text(lang.t("required", "обязательно")) }
            } else null,
            colors = OutlinedTextFieldDefaults.colors(
                errorTextColor = MaterialTheme.colorScheme.onSurface,
                errorLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
    }
}

/** Приводит старый нейтральный цвет связи к актуальному значению палитры. */
private fun normalizeLinkHex(raw: Long): Long =
    if (raw == LEGACY_NEUTRAL_LINK) NEUTRAL_LINK else raw

/** Отображаемый цвет связи: нейтральный из темы, цветные слегка приглушены. */
private fun resolveLinkColor(raw: Long, defaultColor: Color, canvasBg: Color): Color {
    val hex = normalizeLinkHex(raw)
    return if (hex == NEUTRAL_LINK) defaultColor else blend(Color(hex), canvasBg, 0.16f)
}

/** Контрольные точки плавной кривой Безье между двумя карточками. */
private fun linkControlPoints(
    p0: Offset,
    p3: Offset,
    curveIndex: Float,
    scale: Float,
    density: Float
): Pair<Offset, Offset> {
    val dx = p3.x - p0.x
    val dy = p3.y - p0.y
    val dist = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
    val nx = -dy / dist
    val ny = dx / dist
    val baseBend = if (abs(curveIndex) > 0.01f) {
        curveIndex * 42f * density * scale.coerceAtLeast(0.5f)
    } else if (abs(dx) > 4f && abs(dy) > 4f) {
        // Лёгкий естественный изгиб для сложных диагональных структур
        val sign = if (dy >= 0f) 1f else -1f
        sign * (dist * 0.08f).coerceAtMost(28f * density * scale.coerceAtLeast(0.5f))
    } else 0f
    val c1 = Offset(p0.x + dx * 0.33f + nx * baseBend, p0.y + dy * 0.33f + ny * baseBend)
    val c2 = Offset(p0.x + dx * 0.67f + nx * baseBend, p0.y + dy * 0.67f + ny * baseBend)
    return c1 to c2
}

private fun cubicPoint(t: Float, p0: Offset, c1: Offset, c2: Offset, p3: Offset): Offset {
    val u = 1f - t
    val tt = t * t
    val uu = u * u
    val uuu = uu * u
    val ttt = tt * t
    return Offset(
        x = uuu * p0.x + 3f * uu * t * c1.x + 3f * u * tt * c2.x + ttt * p3.x,
        y = uuu * p0.y + 3f * uu * t * c1.y + 3f * u * tt * c2.y + ttt * p3.y
    )
}

/** Расстояние от точки касания до кубической кривой связи (дискретизация на 12 сегментов). */
private fun distanceToCubic(p: Offset, p0: Offset, c1: Offset, c2: Offset, p3: Offset): Float {
    var best = Float.POSITIVE_INFINITY
    var prev = p0
    val steps = 12
    for (i in 1..steps) {
        val next = cubicPoint(i.toFloat() / steps, p0, c1, c2, p3)
        val d = distanceToSegment(p, prev, next)
        if (d < best) best = d
        prev = next
    }
    return best
}

/** Расстояние от точки касания до отрезка (так определяем, что тапнули по линии). */
private fun distanceToSegment(p: Offset, a: Offset, b: Offset): Float {
    val ab = b - a
    val len2 = ab.x * ab.x + ab.y * ab.y
    if (len2 == 0f) return (p - a).getDistance()
    val t = (((p.x - a.x) * ab.x + (p.y - a.y) * ab.y) / len2).coerceIn(0f, 1f)
    return (p - (a + ab * t)).getDistance()
}
