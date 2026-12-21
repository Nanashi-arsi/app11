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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.StrokeCap
import androidx.compose.ui.graphics.drawscope.StrokeJoin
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
import com.example.app11.data.Album
import com.example.app11.data.AlbumCard
import com.example.app11.data.CardLink
import com.example.app11.data.Glyph
import com.example.app11.i18n.LocalLang
import com.example.app11.ui.theme.AppColors
import com.example.app11.ui.theme.AppShapes
import com.example.app11.ui.theme.FabShape
import com.example.app11.viewmodel.AlbumViewModel
import kotlin.math.roundToInt

private const val CARD_W_DP = 160f
private const val CARD_H_DP = 80f
private const val GRID_STEP_DP = 50f
private val Sq = AppShapes.small

/** Цвета, из которых можно выбрать цвет линии. */
private val LinkPalette = listOf(0xFF888888, 0xFF2EAD5B, 0xFFE8B100, 0xFFE5484D, 0xFF54A0FF, 0xFFB46BFF)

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
private fun MenuDotsIcon(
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

/** Пустое состояние списка досок: маленькая нарисованная доска с карточками. */
@Composable
private fun BoardIllustration(modifier: Modifier = Modifier) {
    val frame = MaterialTheme.colorScheme.onSurfaceVariant
    val card = MaterialTheme.colorScheme.outline
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            frame, Offset(3f * u, 4.5f * u), Size(18f * u, 15f * u),
            CornerRadius(2.5f * u), style = stroke
        )
        drawRoundRect(
            card, Offset(6f * u, 8f * u), Size(5.5f * u, 4f * u), CornerRadius(1f * u)
        )
        drawRoundRect(
            card, Offset(13f * u, 8f * u), Size(5f * u, 4f * u), CornerRadius(1f * u)
        )
        drawLine(
            card, Offset(6.5f * u, 15.5f * u), Offset(17.5f * u, 15.5f * u),
            1.5f * u, StrokeCap.Round
        )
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
                            BoardIllustration(Modifier.size(64.dp))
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
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var showGrid by remember { mutableStateOf(true) }
    var linkFrom by remember { mutableStateOf<Long?>(null) }    // режим «соединить»
    var editCardId by remember { mutableStateOf<Long?>(null) }  // окно редактирования
    var menuCardId by remember { mutableStateOf<Long?>(null) }  // меню по долгому нажатию
    var linkMenuId by remember { mutableStateOf<Long?>(null) }  // меню линии
    var deleteCard by remember { mutableStateOf<AlbumCard?>(null) }
    var showAdd by remember { mutableStateOf(false) }

    // Позиции карточек, которые сейчас тащат (в БД пишем только при отпускании пальца)
    val live = remember(album.id) { mutableStateMapOf<Long, Offset>() }

    // Актуальные списки для долгоживущих обработчиков жестов
    val cardsNow by rememberUpdatedState(cards)
    val linksNow by rememberUpdatedState(links)

    val density = LocalDensity.current.density
    val cardWpx = CARD_W_DP * density
    val cardHpx = CARD_H_DP * density
    val half = Offset(cardWpx / 2f, cardHpx / 2f)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    fun posOf(c: AlbumCard): Offset = live[c.id] ?: Offset(c.x, c.y)
    /** Центр карточки на экране (нужен для линий и для тапа по линии). */
    fun centerOnScreen(c: AlbumCard): Offset = (posOf(c) + half) * scale + offset

    // ---------- Диалоги ----------
    if (showAdd) {
        TextInputDialog(
            title = lang.t("New card", "Новая карточка"),
            label = lang.t("text", "текст"),
            button = lang.t("Create", "Создать"),
            onConfirm = { text ->
                // Ставим карточку в центр видимой области
                val wx = (viewSize.width / 2f - offset.x) / scale - cardWpx / 2f
                val wy = (viewSize.height / 2f - offset.y) / scale - cardHpx / 2f
                vm.addCard(album.id, text, wx, wy)
                showAdd = false
            },
            onDismiss = { showAdd = false }
        )
    }

    deleteCard?.let { c ->
        ConfirmDialog(
            lang.t("Delete card?", "Удалить карточку?"), c.text,
            onYes = { vm.deleteCard(c); deleteCard = null }, onNo = { deleteCard = null }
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
            TextButton(onClick = { linkFrom = menuCard.id; menuCardId = null }) {
                Text(lang.t("Connect", "Связать"))
            }
            TextButton(
                onClick = { deleteCard = menuCard; menuCardId = null },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text(lang.t("Delete", "Удалить"), color = ErrorRed) }
        }
    }

    val editing = cards.find { it.id == editCardId }
    if (editing != null) {
        CardEditDialog(
            card = editing, allCards = cards, links = links,
            onSave = { vm.saveCard(it); editCardId = null },
            onDelete = { deleteCard = editing; editCardId = null },
            onStartLink = { linkFrom = editing.id; editCardId = null },
            onDeleteLink = { vm.deleteLink(it) },
            onDismiss = { editCardId = null }
        )
    }

    val menuLink = links.find { it.id == linkMenuId }
    if (menuLink != null) {
        ConsoleDialog(
            title = lang.t("Link", "Связь"),
            onDismiss = { linkMenuId = null },
            footer = {
                TextButton(
                    onClick = { vm.deleteLink(menuLink); linkMenuId = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(lang.t("Delete link", "Удалить связь")) }
                TextButton(onClick = { linkMenuId = null }) { Text(lang.t("OK", "ОК")) }
            }
        ) {
            Text(lang.t("color:", "цвет:"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LinkPalette.forEach { c ->
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).background(Color(c))
                            .border(if (c == menuLink.color) 3.dp else 1.dp,
                                if (c == menuLink.color) MaterialTheme.colorScheme.primary else AppColors.TextTertiary,
                                CircleShape)
                            .clickable { vm.setLinkColor(menuLink.id, c) }
                    )
                }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        // ---------- Верхняя панель ----------
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { vm.closeAlbum() }) {
                GlyphIcon(Glyph.BACK, sizeDp = 24.dp)
                Text(lang.t("Back", "Назад"))
            }
            Text(album.title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            TextButton(onClick = { showGrid = !showGrid }) {
                GlyphIcon(Glyph.GRID, sizeDp = 24.dp)
                Text(
                    if (showGrid) lang.t("Grid: on", "Сетка: вкл")
                    else lang.t("Grid: off", "Сетка: выкл")
                )
            }
        }
        if (linkFrom != null) {
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    lang.t("Tap the second card to connect", "Нажми на вторую карточку, чтобы связать"),
                    Modifier.weight(1f), style = MaterialTheme.typography.bodySmall
                )
                TextButton(onClick = { linkFrom = null }) { Text(lang.t("Cancel", "Отмена")) }
            }
        }

        // ---------- Само поле ----------
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .onSizeChanged { viewSize = it }
                // Жест 1: один палец по пустому месту = сдвиг, два пальца = зум
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val newScale = (scale * zoom).coerceIn(0.3f, 3f)
                        // Зум вокруг точки между пальцами: она остаётся на месте
                        offset = (offset - centroid) * (newScale / scale) + centroid + pan
                        scale = newScale
                    }
                }
                // Жест 2: тап по линии открывает её меню (карточки забирают свои тапы сами)
                .pointerInput(Unit) {
                    detectTapGestures { tap ->
                        val byId = cardsNow.associateBy { it.id }
                        val hit = linksNow.firstOrNull { l ->
                            val a = byId[l.fromId]
                            val b = byId[l.toId]
                            a != null && b != null &&
                                    distanceToSegment(tap, centerOnScreen(a), centerOnScreen(b)) < 24f * density
                        }
                        if (hit != null) linkMenuId = hit.id
                    }
                }
        ) {
            // Слой 1: сетка и линии-связи (рисуем в координатах экрана)
            Canvas(Modifier.fillMaxSize()) {
                if (showGrid) {
                    val step = GRID_STEP_DP * density * scale
                    if (step > 12f) {
                        var x = ((offset.x % step) + step) % step
                        while (x < size.width) {
                            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height))
                            x += step
                        }
                        var y = ((offset.y % step) + step) % step
                        while (y < size.height) {
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y))
                            y += step
                        }
                    }
                }
                val byId = cards.associateBy { it.id }
                links.forEach { l ->
                    val a = byId[l.fromId] ?: return@forEach
                    val b = byId[l.toId] ?: return@forEach
                    drawLine(
                        color = Color(l.color),
                        start = centerOnScreen(a), end = centerOnScreen(b),
                        strokeWidth = 4f * density * scale.coerceAtLeast(0.6f)
                    )
                }
            }

            if (cards.isEmpty()) {
                Text(
                    lang.t("No cards yet — tap + to add one", "Карточек пока нет — нажми +, чтобы добавить"),
                    Modifier.align(Alignment.Center).padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Слой 2: карточки
            cards.forEach { card ->
                key(card.id) {
                    val screenPos = posOf(card) * scale + offset
                    CardBox(
                        card = card,
                        screenX = screenPos.x, screenY = screenPos.y, scale = scale,
                        highlighted = card.id == linkFrom,
                        onTap = {
                            val from = linkFrom
                            if (from != null) {                      // режим «соединить»
                                if (from != card.id) vm.addLink(album.id, from, card.id)
                                linkFrom = null
                            } else {
                                editCardId = card.id                 // обычный тап: описание и правка
                            }
                        },
                        onLongPress = { menuCardId = card.id },      // долгое нажатие: меню
                        onDrag = { d -> live[card.id] = posOf(card) + d },
                        onDragEnd = { live[card.id]?.let { vm.moveCard(card.id, it.x, it.y) } }
                    )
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
            ) { GlyphIcon(Glyph.PLUS, sizeDp = 24.dp, tint = MaterialTheme.colorScheme.onPrimary) }
        }
    }
}

/** Одна карточка: тап, долгое нажатие и перетаскивание. */
@Composable
private fun CardBox(
    card: AlbumCard,
    screenX: Float, screenY: Float, scale: Float,
    highlighted: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    // pointerInput живёт долго, а функции меняются: берём всегда свежие версии
    val tap by rememberUpdatedState(onTap)
    val long by rememberUpdatedState(onLongPress)
    val drag by rememberUpdatedState(onDrag)
    val dragEnd by rememberUpdatedState(onDragEnd)

    Card(
        modifier = Modifier
            .offset { IntOffset(screenX.roundToInt(), screenY.roundToInt()) }
            .graphicsLayer { scaleX = scale; scaleY = scale; transformOrigin = TransformOrigin(0f, 0f) }
            .size(CARD_W_DP.dp, CARD_H_DP.dp)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { tap() }, onLongPress = { long() })
            }
            .pointerInput(Unit) {
                // Внутри graphicsLayer координаты уже «мировые», на scale делить не нужно
                detectDragGestures(
                    onDragEnd = { dragEnd() },
                    onDragCancel = { dragEnd() },
                    onDrag = { change, amount -> change.consume(); drag(amount) }
                )
            },
        shape = Sq,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(
            if (highlighted) 3.dp else 2.dp,
            if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(Modifier.padding(8.dp)) {
            Text(card.text, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (card.description.isNotBlank()) {
                Text(card.description, style = MaterialTheme.typography.bodySmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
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

/** Расстояние от точки касания до отрезка (так определяем, что тапнули по линии). */
private fun distanceToSegment(p: Offset, a: Offset, b: Offset): Float {
    val ab = b - a
    val len2 = ab.x * ab.x + ab.y * ab.y
    if (len2 == 0f) return (p - a).getDistance()
    val t = (((p.x - a.x) * ab.x + (p.y - a.y) * ab.y) / len2).coerceIn(0f, 1f)
    return (p - (a + ab * t)).getDistance()
}
