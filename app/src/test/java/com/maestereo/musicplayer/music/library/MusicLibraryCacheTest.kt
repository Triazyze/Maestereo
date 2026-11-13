package com.maestereo.musicplayer.music.library

import com.maestereo.musicplayer.music.model.MusicTrack
import org.junit.Assert.assertEquals
import org.junit.Test

class MusicLibraryCacheTest {
    @Test
    fun cachedTrackRoundTripPreservesSearchAndPlaybackMetadata() {
        val track = MusicTrack(
            mediaId = 42L,
            contentUri = "content://media/external/audio/media/42",
            title = "Horizon",
            artist = "Artist",
            album = "Album",
            genre = "Ambient",
            durationMillis = 245_000L,
            filename = "Horizon.flac",
            relativeFolderPath = "Music/Ambient/Artist",
        )

        assertEquals(track, track.toCachedTrack().toMusicTrack())
    }
}
