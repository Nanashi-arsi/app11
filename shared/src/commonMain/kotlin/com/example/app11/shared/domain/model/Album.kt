package com.example.app11.shared.domain.model

/** Альбом — отдельное бесконечное поле с карточками. */
data class Album(
    val id: Long = 0,
    val title: String,
    val createdAt: Long
)

/** Карточка-рамочка. x и y — координаты на бесконечном поле. */
data class AlbumCard(
    val id: Long = 0,
    val albumId: Long,
    val text: String,                      // короткий текст на карточке
    val description: String = "",          // подробное описание
    val x: Float,
    val y: Float
)

/** Линия-связь между двумя карточками. */
data class CardLink(
    val id: Long = 0,
    val albumId: Long,
    val fromId: Long,
    val toId: Long,
    val color: Long = 0xFF888888           // цвет линии (можно менять)
)
