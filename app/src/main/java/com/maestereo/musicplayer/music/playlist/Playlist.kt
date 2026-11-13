package com.maestereo.musicplayer.music.playlist

data class Playlist(
    val id: String,
    val name: String,
    val trackMediaIds: List<Long>,
)
