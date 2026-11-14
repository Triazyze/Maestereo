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
    fun searchRemovesPunctuationWithoutSplittingWords() {
        val abbreviatedTitle = track(
            mediaId = 1L,
            title = "U.N. Owen Was Her",
            filename = "U.N. Owen Was Her.mp3",
        )
        val symbolWithinWord = track(
            mediaId = 2L,
            title = "Ces@r",
            filename = "Ces@r.mp3",
        )
        val commaSeparatedWords = track(
            mediaId = 3L,
            title = "Morte,Umbre",
            filename = "Morte,Umbre.mp3",
        )

        assertEquals(listOf(abbreviatedTitle), searchEngine.search(listOf(abbreviatedTitle), "un owen"))
        assertEquals(listOf(symbolWithinWord), searchEngine.search(listOf(symbolWithinWord), "cesr"))
        assertEquals(listOf(commaSeparatedWords), searchEngine.search(listOf(commaSeparatedWords), "morte umbre"))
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

    @Test
    fun searchRequiresEveryQueryTokenToMatch() {
        val metalTrack = track(mediaId = 1L, title = "The Last Stand", filename = "The Last Stand.flac")
        val ambientTrack = track(mediaId = 2L, title = "Ambient Rock", filename = "Ambient Rock.mp3")

        assertEquals(emptyList<MusicTrack>(), searchEngine.search(listOf(metalTrack, ambientTrack), "last rock"))
    }

    @Test
    fun searchMatchesArtistAlbumAndGenre() {
        val artistTrack = track(
            mediaId = 1L,
            title = "Track One",
            filename = "Track One.mp3",
            artist = "Sabaton",
        )
        val albumTrack = track(
            mediaId = 2L,
            title = "Track Two",
            filename = "Track Two.mp3",
            album = "The Last Stand",
        )
        val genreTrack = track(
            mediaId = 3L,
            title = "Track Three",
            filename = "Track Three.mp3",
            genre = "Power Metal",
        )

        assertEquals(listOf(artistTrack), searchEngine.search(listOf(artistTrack), "sabaton"))
        assertEquals(listOf(albumTrack), searchEngine.search(listOf(albumTrack), "last stand"))
        assertEquals(listOf(genreTrack), searchEngine.search(listOf(genreTrack), "power metal"))
    }

    @Test
    fun searchUsesMediaIdAsStableTieBreaker() {
        val laterTrack = track(mediaId = 2L, title = "Same", filename = "Same Two.mp3")
        val firstTrack = track(mediaId = 1L, title = "Same", filename = "Same One.mp3")

        assertEquals(
            listOf(firstTrack, laterTrack),
            searchEngine.search(listOf(laterTrack, firstTrack), "same"),
        )
    }

    @Test
    fun rankedMatchesGiveEqualArtistMatchesTheSameTopScore() {
        val firstTrack = track(
            mediaId = 1L,
            title = "One",
            filename = "One.mp3",
            artist = "Metallica",
        )
        val secondTrack = track(
            mediaId = 2L,
            title = "Fade to Black",
            filename = "Fade to Black.mp3",
            artist = "Metallica",
        )

        val matches = searchEngine.createIndex(listOf(firstTrack, secondTrack)).rankedMatches("metallica")

        assertEquals(2, matches.size)
        assertEquals(matches[0].rankingScore, matches[1].rankingScore)
        assertTrue(matches[0].score >= 50)
    }

    @Test
    fun fuzzyMatchesHandleTyposAndMissingSpaces() {
        val track = track(
            title = "The Last Stand",
            filename = "The Last Stand.mp3",
            artist = "Sabaton",
        )
        val index = searchEngine.createIndex(listOf(track))

        assertEquals(track, index.fuzzyMatches("thelaststand").first().track)
        assertEquals(track, index.fuzzyMatches("sabatno").first().track)
        assertTrue(index.fuzzyMatches("sabatno").first().score >= 50)
    }

    private fun track(
        mediaId: Long = 1L,
        title: String,
        filename: String,
        relativeFolderPath: String = "Music",
        artist: String? = null,
        album: String? = null,
        genre: String? = null,
    ) = MusicTrack(
        mediaId = mediaId,
        contentUri = "content://media/external/audio/media/$mediaId",
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        durationMillis = 1L,
        filename = filename,
        relativeFolderPath = relativeFolderPath,
    )
}
