package com.maestereo.musicplayer.music.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MusicTrackTest {
    @Test
    fun folderSegmentsIncludesEveryFolderInRelativePath() {
        val track = MusicTrack(
            mediaId = 1L,
            contentUri = "content://media/external/audio/media/1",
            title = "Far Horizons",
            artist = null,
            album = null,
            genre = null,
            durationMillis = 1L,
            filename = "Far Horizons.flac",
            relativeFolderPath = "Music/Soundtracks/Video Games/Skyrim/",
        )

        assertEquals(
            listOf("Music", "Soundtracks", "Video Games", "Skyrim"),
            track.folderSegments,
        )
        assertEquals("Skyrim", track.parentFolder)
    }
}
