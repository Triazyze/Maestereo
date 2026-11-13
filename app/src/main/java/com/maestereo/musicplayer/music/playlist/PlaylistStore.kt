package com.maestereo.musicplayer.music.playlist

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class PlaylistStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun load(): List<Playlist> = runCatching {
        val storedPlaylists = JSONArray(preferences.getString(PLAYLISTS_KEY, "[]"))
        buildList {
            for (index in 0 until storedPlaylists.length()) {
                storedPlaylists.optJSONObject(index)?.toPlaylist()?.let(::add)
            }
        }
    }.getOrDefault(emptyList())

    fun create(name: String): Playlist {
        val playlist = Playlist(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            trackMediaIds = emptyList(),
        )
        save(load() + playlist)
        return playlist
    }

    fun rename(playlistId: String, name: String): List<Playlist> = update { playlists ->
        playlists.map { playlist ->
            if (playlist.id == playlistId) playlist.copy(name = name.trim()) else playlist
        }
    }

    fun delete(playlistId: String): List<Playlist> = update { playlists ->
        playlists.filterNot { it.id == playlistId }
    }

    fun addTracks(playlistId: String, trackMediaIds: Collection<Long>): List<Playlist> = update { playlists ->
        playlists.map { playlist ->
            if (playlist.id == playlistId) {
                playlist.copy(trackMediaIds = (playlist.trackMediaIds + trackMediaIds).distinct())
            } else {
                playlist
            }
        }
    }

    fun removeTrack(playlistId: String, trackMediaId: Long): List<Playlist> = update { playlists ->
        playlists.map { playlist ->
            if (playlist.id == playlistId) {
                playlist.copy(trackMediaIds = playlist.trackMediaIds.filterNot { it == trackMediaId })
            } else {
                playlist
            }
        }
    }

    private fun update(transform: (List<Playlist>) -> List<Playlist>): List<Playlist> {
        val playlists = transform(load())
        save(playlists)
        return playlists
    }

    private fun save(playlists: List<Playlist>) {
        val storedPlaylists = JSONArray()
        playlists.forEach { playlist ->
            storedPlaylists.put(
                JSONObject()
                    .put("id", playlist.id)
                    .put("name", playlist.name)
                    .put("trackMediaIds", JSONArray(playlist.trackMediaIds)),
            )
        }
        preferences.edit().putString(PLAYLISTS_KEY, storedPlaylists.toString()).apply()
    }

    private fun JSONObject.toPlaylist(): Playlist? {
        val id = optString("id").takeIf(String::isNotBlank) ?: return null
        val name = optString("name").trim().takeIf(String::isNotEmpty) ?: return null
        val trackMediaIds = optJSONArray("trackMediaIds")?.let { mediaIds ->
            buildList {
                for (index in 0 until mediaIds.length()) {
                    add(mediaIds.optLong(index))
                }
            }
        }.orEmpty()
        return Playlist(id = id, name = name, trackMediaIds = trackMediaIds)
    }

    private companion object {
        const val PREFERENCES_NAME = "playlists"
        const val PLAYLISTS_KEY = "stored_playlists"
    }
}
