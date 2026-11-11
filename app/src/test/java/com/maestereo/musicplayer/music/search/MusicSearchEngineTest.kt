package com.maestereo.musicplayer.music.search

import com.maestereo.musicplayer.music.model.MusicTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicSearchEngineTest {
    private val searchEngine = MusicSearchEngine()

    @Test
    fun searchMatchesAccentsCaseAndPunctuation() {
        val track = track(title = "Beyoncé's Halo", filename = "Beyonce - Halo.mp3")

        assertEquals(listOf(track), searchEngine.search(listOf(track), "BEYONCE HALO"))
    }

    @Test
    fun searchFindsTracksThroughEveryFolderSegment() {
        val track = track(
            title = "Far Horizons",
            filename = "Far Horizons.flac",
            relativeFolderPath = "Music/Soundtracks/Video Games/Skyrim",
        )

        assertEquals(listOf(track), searchEngine.search(listOf(track), "video games"))
        assertEquals(listOf(track), searchEngine.search(listOf(track), "skyrim"))
    }

    @Test
    fun searchFindsUntaggedTracksThroughFilenameAndFolder() {
        val track = track(
            title = "The Last Stand",
            filename = "The Last Stand.flac",
            relativeFolderPath = "Music/Metal/Sabaton",
        )

        assertEquals(listOf(track), searchEngine.search(listOf(track), "sabaton"))
        assertEquals(listOf(track), searchEngine.search(listOf(track), "last stand"))
    }

    @Test
    fun searchRanksTitleMatchesBeforeFolderMatchesAndReturnsNoFabricatedResults() {
        val titleMatch = track(mediaId = 1L, title = "Rock Anthem", filename = "anthem.mp3")
        val folderMatch = track(
            mediaId = 2L,
            title = "Unrelated",
            filename = "unrelated.mp3",
            relativeFolderPath = "Music/Rock",
        )

        assertEquals(listOf(titleMatch, folderMatch), searchEngine.search(listOf(folderMatch, titleMatch), "rock"))
        assertTrue(searchEngine.search(listOf(titleMatch, folderMatch), "jazz").isEmpty())
    }

    @Test
    fun emptySearchPreservesLibraryOrder() {
        val firstTrack = track(mediaId = 1L, title = "Zulu", filename = "Zulu.mp3")
        val secondTrack = track(mediaId = 2L, title = "Alpha", filename = "Alpha.mp3")

        assertEquals(
            listOf(firstTrack, secondTrack),
            searchEngine.search(listOf(firstTrack, secondTrack), ""),
        )
    }

    private fun track(
        mediaId: Long = 1L,
        title: String,
        filename: String,
        relativeFolderPath: String = "Music",
    ) = MusicTrack(
        mediaId = mediaId,
        contentUri = "content://media/external/audio/media/$mediaId",
        title = title,
        artist = null,
        album = null,
        genre = null,
        durationMillis = 1L,
        filename = filename,
        relativeFolderPath = relativeFolderPath,
    )
}
