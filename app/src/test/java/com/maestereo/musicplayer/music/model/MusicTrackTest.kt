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

    @Test
    fun folderSegmentsIgnoresBlankPathSegments() {
        val track = MusicTrack(
            mediaId = 2L,
            contentUri = "content://media/external/audio/media/2",
            title = "Track",
            artist = null,
            album = null,
            genre = null,
            durationMillis = 1L,
            filename = "Track.mp3",
            relativeFolderPath = " /Music//Ambient/  / ",
        )

        assertEquals(listOf("Music", "Ambient"), track.folderSegments)
        assertEquals("Ambient", track.parentFolder)
    }
}
