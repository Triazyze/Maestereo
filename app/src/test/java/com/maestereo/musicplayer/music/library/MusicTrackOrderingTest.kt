package com.maestereo.musicplayer.music.library

import com.maestereo.musicplayer.music.model.MusicTrack
import org.junit.Assert.assertEquals
import org.junit.Test

class MusicTrackOrderingTest {
    @Test
    fun quotedTitlesSortWithTheirLetterInsteadOfBeforeTheLibrary() {
        val quotedTurnAway = track(mediaId = 1L, title = "'Turn Away'")
        val apple = track(mediaId = 2L, title = "Apple")
        val turnAround = track(mediaId = 3L, title = "Turn Around")

        assertEquals(
            listOf(apple, turnAround, quotedTurnAway),
            listOf(quotedTurnAway, apple, turnAround).sortedWith(musicTrackComparator),
        )
    }

    private fun track(mediaId: Long, title: String) = MusicTrack(
        mediaId = mediaId,
        contentUri = "content://media/external/audio/media/$mediaId",
        title = title,
        artist = null,
        album = null,
        genre = null,
        durationMillis = 1L,
        filename = "$title.mp3",
        relativeFolderPath = "Music",
    )
}
