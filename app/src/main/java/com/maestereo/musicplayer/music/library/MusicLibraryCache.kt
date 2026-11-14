package com.maestereo.musicplayer.music.library

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.withTransaction
import com.maestereo.musicplayer.music.model.MusicTrack

class MusicLibraryCache internal constructor(
    private val database: MusicLibraryDatabase,
) {
    constructor(context: Context) : this(
        Room.databaseBuilder(
            context.applicationContext,
            MusicLibraryDatabase::class.java,
            DATABASE_NAME,
        ).build(),
    )

    suspend fun hasCachedLibrary(): Boolean =
        database.cacheDao().hasCachedTracks() || database.cacheDao().hasCompletedScan()

    suspend fun loadTracks(): List<MusicTrack> =
        database.cacheDao().getTracks()
            .map(CachedMusicTrack::toMusicTrack)
            .sortedWith(musicTrackComparator)

    suspend fun replaceTracks(tracks: List<MusicTrack>) {
        database.withTransaction {
            database.cacheDao().replaceTracks(tracks.map(MusicTrack::toCachedTrack))
            database.cacheDao().markScanComplete()
        }
    }

    private companion object {
        const val DATABASE_NAME = "music-library.db"
    }
}

@Database(
    entities = [CachedMusicTrack::class, LibraryCacheState::class],
    version = 1,
    exportSchema = false,
)
internal abstract class MusicLibraryDatabase : RoomDatabase() {
    abstract fun cacheDao(): MusicLibraryCacheDao
}

@Dao
internal interface MusicLibraryCacheDao {
    @Query("SELECT EXISTS(SELECT 1 FROM cached_music_tracks)")
    suspend fun hasCachedTracks(): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM library_cache_state WHERE id = 0)")
    suspend fun hasCompletedScan(): Boolean

    @Query("SELECT * FROM cached_music_tracks ORDER BY title COLLATE NOCASE, mediaId")
    suspend fun getTracks(): List<CachedMusicTrack>

    @Transaction
    suspend fun replaceTracks(tracks: List<CachedMusicTrack>) {
        clearTracks()
        insertTracks(tracks)
    }

    @Query("DELETE FROM cached_music_tracks")
    suspend fun clearTracks()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<CachedMusicTrack>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCacheState(state: LibraryCacheState)

    suspend fun markScanComplete() {
        insertCacheState(LibraryCacheState())
    }
}

@Entity(tableName = "cached_music_tracks")
internal data class CachedMusicTrack(
    @PrimaryKey val mediaId: Long,
    val contentUri: String,
    val title: String,
    val artist: String?,
    val album: String?,
    val genre: String?,
    val durationMillis: Long,
    val filename: String,
    val relativeFolderPath: String,
)

@Entity(tableName = "library_cache_state")
internal data class LibraryCacheState(
    @PrimaryKey val id: Int = 0,
)

internal fun MusicTrack.toCachedTrack(): CachedMusicTrack = CachedMusicTrack(
    mediaId = mediaId,
    contentUri = contentUri,
    title = title,
    artist = artist,
    album = album,
    genre = genre,
    durationMillis = durationMillis,
    filename = filename,
    relativeFolderPath = relativeFolderPath,
)

internal fun CachedMusicTrack.toMusicTrack(): MusicTrack = MusicTrack(
    mediaId = mediaId,
    contentUri = contentUri,
    title = title,
    artist = artist,
    album = album,
    genre = genre,
    durationMillis = durationMillis,
    filename = filename,
    relativeFolderPath = relativeFolderPath,
)
