package com.example.app11.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app11.shared.domain.model.Album
import com.example.app11.shared.domain.model.AlbumCard
import com.example.app11.shared.domain.model.CardLink
import com.example.app11.shared.domain.repository.AlbumRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * Альбомы и карточки. Репозиторий — общий из :shared (SQLDelight), приходит из Koin.
 * Методы репозитория синхронные, поэтому вызовы остаются в viewModelScope ради
 * единообразия и чтобы не блокировать кадр на медленном диске.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AlbumViewModel(private val repo: AlbumRepository) : ViewModel() {

    val albums: StateFlow<List<Album>> =
        repo.observeAlbums().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Какой альбом открыт (null = показываем список альбомов)
    private val _openAlbumId = MutableStateFlow<Long?>(null)
    val openAlbumId: StateFlow<Long?> = _openAlbumId

    // Карточки и связи открытого альбома. При смене альбома подписка переключается сама.
    val cards: StateFlow<List<AlbumCard>> = _openAlbumId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.observeCards(id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val links: StateFlow<List<CardLink>> = _openAlbumId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.observeLinks(id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun openAlbum(id: Long) { _openAlbumId.value = id }
    fun closeAlbum() { _openAlbumId.value = null }

    fun createAlbum(title: String) { viewModelScope.launch { repo.createAlbum(title) } }

    fun deleteAlbum(a: Album) {
        viewModelScope.launch {
            if (_openAlbumId.value == a.id) _openAlbumId.value = null
            repo.deleteAlbum(a)
        }
    }

    fun addCard(albumId: Long, text: String, x: Float, y: Float) {
        viewModelScope.launch { repo.addCard(albumId, text, x, y) }
    }

    // Позицию пишем в БД один раз, когда палец отпущен (во время движения UI хранит её сам)
    fun moveCard(id: Long, x: Float, y: Float) { viewModelScope.launch { repo.moveCard(id, x, y) } }
    fun saveCard(c: AlbumCard) { viewModelScope.launch { repo.saveCard(c) } }
    fun deleteCard(c: AlbumCard) { viewModelScope.launch { repo.deleteCard(c) } }

    fun addLink(albumId: Long, a: Long, b: Long) { viewModelScope.launch { repo.addLink(albumId, a, b) } }
    fun deleteLink(l: CardLink) { viewModelScope.launch { repo.deleteLink(l) } }
    fun setLinkColor(id: Long, color: Long) { viewModelScope.launch { repo.setLinkColor(id, color) } }
}
