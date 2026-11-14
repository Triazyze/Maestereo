package com.maestereo.musicplayer.music.library

import android.content.ContentResolver
import android.content.ContentUris
import android.provider.MediaStore
import com.maestereo.musicplayer.music.model.MusicTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MusicScanner(
    private val contentResolver: ContentResolver,
) {
    suspend fun scan(): List<MusicTrack> = withContext(Dispatchers.IO) {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.RELATIVE_PATH,
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        contentResolver.query(
            collection,
            projection,
            selection,
            null,
            sortOrder,
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val filenameColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val relativePathColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)

            buildList {
                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idColumn)
                    val filename = cursor.getString(filenameColumn).orEmpty()
                    add(
                        MusicTrack(
                            mediaId = mediaId,
                            contentUri = ContentUris.withAppendedId(collection, mediaId).toString(),
                            title = displayTitle(cursor.getString(titleColumn), filename),
                            artist = metadataValue(cursor.getString(artistColumn)),
                            album = metadataValue(cursor.getString(albumColumn)),
                            genre = null,
                            durationMillis = cursor.getLong(durationColumn),
                            filename = filename,
                            relativeFolderPath = cursor.getString(relativePathColumn).orEmpty().trim('/'),
                        ),
                    )
                }
            }.sortedWith(musicTrackComparator)
        }.orEmpty()
    }

    private fun displayTitle(rawTitle: String?, filename: String): String =
        metadataValue(rawTitle) ?: filename.substringBeforeLast('.', filename)

    private fun metadataValue(value: String?): String? =
        value?.trim()?.takeIf { it.isNotEmpty() && it != UNKNOWN_MEDIA_VALUE }

    private companion object {
        const val UNKNOWN_MEDIA_VALUE = "<unknown>"
    }
}
