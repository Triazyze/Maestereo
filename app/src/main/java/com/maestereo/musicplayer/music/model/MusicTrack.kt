package com.maestereo.musicplayer.music.model

data class MusicTrack(
    val mediaId: Long,
    val contentUri: String,
    val title: String,
    val artist: String?,
    val album: String?,
    val genre: String?,
    val durationMillis: Long,
    val filename: String,
    val relativeFolderPath: String,
) {
    val folderSegments: List<String>
        get() = relativeFolderPath
            .split('/')
            .map(String::trim)
            .filter(String::isNotEmpty)

    val parentFolder: String?
        get() = folderSegments.lastOrNull()
}
