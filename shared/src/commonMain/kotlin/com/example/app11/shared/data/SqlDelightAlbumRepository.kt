package com.example.app11.shared.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.example.app11.shared.db.Album as AlbumRow
import com.example.app11.shared.db.Album_card as AlbumCardRow
import com.example.app11.shared.db.App11Database
import com.example.app11.shared.db.Card_link as CardLinkRow
import com.example.app11.shared.domain.model.Album
import com.example.app11.shared.domain.model.AlbumCard
import com.example.app11.shared.domain.model.CardLink
import com.example.app11.shared.domain.repository.AlbumRepository
import com.example.app11.shared.domain.time.nowMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Альбомы, карточки и связи (album, album_card, card_link) поверх SQLDelight. */
class SqlDelightAlbumRepository(private val db: App11Database) : AlbumRepository {

    private val albums = db.albumQueries
    private val cards = db.album_cardQueries
    private val links = db.card_linkQueries

    override fun observeAlbums(): Flow<List<Album>> =
        albums.selectAllOrdered().asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { it.toDomain() } }

    override fun observeCards(albumId: Long): Flow<List<AlbumCard>> =
        cards.selectByAlbum(albumId).asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { it.toDomain() } }

    override fun observeLinks(albumId: Long): Flow<List<CardLink>> =
        links.selectByAlbum(albumId).asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { it.toDomain() } }

    override fun createAlbum(title: String) = db.transaction {
        albums.insert(
            title = title.trim().ifBlank { "NEW_ALBUM" },
            createdAt = nowMillis()
        )
    }

    override fun deleteAlbum(a: Album) = db.transaction {
        albums.deleteById(a.id)          // карточки и связи удаляются каскадом (PRAGMA foreign_keys = ON)
    }

    override fun addCard(albumId: Long, text: String, x: Float, y: Float) = db.transaction {
        cards.insert(
            albumId = albumId,
            text = text.trim().ifBlank { "idea" },
            description = "",
            x = x.toDouble(),
            y = y.toDouble()
        )
    }

    override fun moveCard(id: Long, x: Float, y: Float) = db.transaction {
        cards.moveCard(x = x.toDouble(), y = y.toDouble(), id = id)
    }

    override fun saveCard(c: AlbumCard) = db.transaction {
        cards.updateById(
            albumId = c.albumId,
            text = c.text,
            description = c.description,
            x = c.x.toDouble(),
            y = c.y.toDouble(),
            id = c.id
        )
    }

    override fun deleteCard(c: AlbumCard) = db.transaction {
        cards.deleteById(c.id)
    }

    override fun addLink(albumId: Long, a: Long, b: Long) = db.transaction {
        if (a == b) return@transaction
        if (links.countBetween(a, b, b, a).executeAsOne() > 0) return@transaction
        links.insert(albumId = albumId, fromId = a, toId = b, color = 0xFF888888)
    }

    override fun deleteLink(l: CardLink) = db.transaction {
        links.deleteById(l.id)
    }

    override fun setLinkColor(id: Long, color: Long) = db.transaction {
        links.setColor(color = color, id = id)
    }
}

private fun AlbumRow.toDomain(): Album = Album(
    id = id,
    title = title,
    createdAt = createdAt
)

private fun AlbumCardRow.toDomain(): AlbumCard = AlbumCard(
    id = id,
    albumId = albumId,
    text = text,
    description = description,
    x = x.toFloat(),
    y = y.toFloat()
)

private fun CardLinkRow.toDomain(): CardLink = CardLink(
    id = id,
    albumId = albumId,
    fromId = fromId,
    toId = toId,
    color = color
)
