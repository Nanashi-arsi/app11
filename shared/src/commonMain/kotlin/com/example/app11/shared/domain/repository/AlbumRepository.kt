package com.example.app11.shared.domain.repository

import com.example.app11.shared.domain.model.Album
import com.example.app11.shared.domain.model.AlbumCard
import com.example.app11.shared.domain.model.CardLink
import kotlinx.coroutines.flow.Flow

/** Операции с альбомами (album, album_card, card_link). Своей математики тут нет. */
interface AlbumRepository {

    fun observeAlbums(): Flow<List<Album>>

    fun observeCards(albumId: Long): Flow<List<AlbumCard>>

    fun observeLinks(albumId: Long): Flow<List<CardLink>>

    fun createAlbum(title: String)

    fun deleteAlbum(a: Album)                 // карточки и связи удаляются каскадом

    fun addCard(albumId: Long, text: String, x: Float, y: Float)

    fun moveCard(id: Long, x: Float, y: Float)

    fun saveCard(c: AlbumCard)

    fun deleteCard(c: AlbumCard)

    /** Соединить две карточки. Саму с собой и дубликаты не соединяем. */
    fun addLink(albumId: Long, a: Long, b: Long)

    fun deleteLink(l: CardLink)

    fun setLinkColor(id: Long, color: Long)
}
