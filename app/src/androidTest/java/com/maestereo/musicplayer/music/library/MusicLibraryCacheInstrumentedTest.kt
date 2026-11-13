package com.maestereo.musicplayer.music.library

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.maestereo.musicplayer.music.model.MusicTrack
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MusicLibraryCacheInstrumentedTest {
    private lateinit var database: MusicLibraryDatabase
    private lateinit var cache: MusicLibraryCache

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            MusicLibraryDatabase::class.java,
        ).build()
        cache = MusicLibraryCache(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun replaceTracksPersistsTheLibraryAndRemovesStaleTracks() = runBlocking {
        val removedTrack = track(mediaId = 1L, title = "Zulu")
        val retainedTrack = track(mediaId = 2L, title = "Alpha")

        assertFalse(cache.hasCachedLibrary())

        cache.replaceTracks(listOf(removedTrack, retainedTrack))

        assertTrue(cache.hasCachedLibrary())
        assertEquals(listOf(retainedTrack, removedTrack), cache.loadTracks())

        cache.replaceTracks(listOf(retainedTrack))

        assertEquals(listOf(retainedTrack), cache.loadTracks())
    }

    @Test
    fun emptyLibraryIsRememberedAfterItsFirstScan() = runBlocking {
        cache.replaceTracks(emptyList())

        assertTrue(cache.hasCachedLibrary())
        assertTrue(cache.loadTracks().isEmpty())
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
