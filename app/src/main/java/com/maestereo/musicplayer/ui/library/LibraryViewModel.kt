package com.maestereo.musicplayer.ui.library

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.maestereo.musicplayer.music.library.MusicLibraryCache
import com.maestereo.musicplayer.music.library.MusicScanner
import com.maestereo.musicplayer.music.model.MusicTrack
import com.maestereo.musicplayer.music.playback.PlaybackController
import com.maestereo.musicplayer.music.playlist.Playlist
import com.maestereo.musicplayer.music.playlist.PlaylistStore
import com.maestereo.musicplayer.music.search.MusicSearchEngine
import com.maestereo.musicplayer.music.voice.VoiceRecognitionState
import com.maestereo.musicplayer.music.voice.VoiceSearchRecognizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

class LibraryViewModel(
    applicationContext: Context,
) : ViewModel() {
    private val scanner = MusicScanner(applicationContext.contentResolver)
    private val libraryCache = MusicLibraryCache(applicationContext)
    private val playbackController = PlaybackController(applicationContext)
    private val playlistStore = PlaylistStore(applicationContext)
    private val searchEngine = MusicSearchEngine()
    private val mutableUiState = MutableStateFlow<LibraryUiState>(LibraryUiState.Loading)
    private val mutablePlaylists = MutableStateFlow(playlistStore.load())
    private val mutableActiveSearchUiState = MutableStateFlow(ActiveSearchUiState())
    private val voiceSearchRecognizer = VoiceSearchRecognizer(
        context = applicationContext,
        onStateChange = ::updateVoiceRecognitionState,
        onResult = ::handleVoiceTranscript,
    )
    private var searchIndex: MusicSearchEngine.MusicSearchIndex? = null
    private var libraryJob: Job? = null
    private var searchJob: Job? = null
    private var resumePlaybackAfterVoiceSearch = false

    val uiState = mutableUiState.asStateFlow()
    val playlists = mutablePlaylists.asStateFlow()
    val activeSearchUiState = mutableActiveSearchUiState.asStateFlow()
    val playbackUiState = playbackController.uiState

    init {
        viewModelScope.launch {
            while (isActive) {
                playbackController.refreshProgress()
                delay(PROGRESS_UPDATE_INTERVAL_MILLIS)
            }
        }
    }

    fun loadLibrary() {
        if (libraryJob?.isActive == true) return
        libraryJob = viewModelScope.launch {
            mutableUiState.value = LibraryUiState.Loading
            mutableUiState.value = try {
                if (libraryCache.hasCachedLibrary()) {
                    libraryState(libraryCache.loadTracks())
                } else {
                    scanAndCacheLibrary()
                }
            } catch (_: SecurityException) {
                LibraryUiState.PermissionRequired
            } catch (_: Exception) {
                LibraryUiState.Error
            }
        }
    }

    fun refreshLibrary() {
        if (libraryJob?.isActive == true) return
        libraryJob = viewModelScope.launch {
            val loadedState = mutableUiState.value as? LibraryUiState.Loaded
            if (loadedState == null) {
                mutableUiState.value = LibraryUiState.Loading
            } else {
                mutableUiState.value = loadedState.copy(isRefreshing = true)
            }
            mutableUiState.value = try {
                scanAndCacheLibrary()
            } catch (_: SecurityException) {
                loadedState?.copy(isRefreshing = false) ?: LibraryUiState.PermissionRequired
            } catch (_: Exception) {
                loadedState?.copy(isRefreshing = false) ?: LibraryUiState.Error
            }
        }
    }

    fun onPermissionDenied() {
        mutableUiState.value = LibraryUiState.PermissionRequired
    }

    fun updateSearchQuery(query: String) {
        val loadedState = mutableUiState.value as? LibraryUiState.Loaded ?: return
        mutableUiState.value = loadedState.copy(searchQuery = query)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MILLIS)
            val results = withContext(Dispatchers.Default) {
                searchIndex?.search(query).orEmpty()
            }
            val currentState = mutableUiState.value as? LibraryUiState.Loaded ?: return@launch
            if (currentState.searchQuery == query) {
                mutableUiState.value = currentState.copy(searchResults = results)
            }
        }
    }

    fun updateActiveSearchQuery(query: String) {
        mutableActiveSearchUiState.value = ActiveSearchUiState(query = query)
    }

    fun submitActiveSearch() {
        val query = mutableActiveSearchUiState.value.query
        if (query.isBlank() || mutableActiveSearchUiState.value.isSubmitting) return

        mutableActiveSearchUiState.value = ActiveSearchUiState(
            query = query,
            isSubmitting = true,
        )
        viewModelScope.launch {
            val rankedMatches = withContext(Dispatchers.Default) {
                val directMatches = searchIndex?.rankedMatches(query).orEmpty()
                if (directMatches.isNotEmpty()) directMatches else searchIndex?.fuzzyMatches(query).orEmpty()
            }
            val currentState = mutableActiveSearchUiState.value
            if (currentState.query != query) return@launch

            val bestMatch = rankedMatches.firstOrNull()
            val suggestions = rankedMatches.take(MAXIMUM_ACTIVE_SEARCH_SUGGESTIONS)
            val libraryTracks = (mutableUiState.value as? LibraryUiState.Loaded)?.tracks.orEmpty()
            val randomTrack = libraryTracks.randomOrNull()
            if (bestMatch == null || bestMatch.score < MINIMUM_ACTIVE_SEARCH_SCORE) {
                randomTrack?.let { track ->
                    playTrackFromLibrary(libraryTracks, track)
                }
                mutableActiveSearchUiState.value = ActiveSearchUiState(
                    query = query,
                    suggestions = suggestions,
                    isRandomFallback = randomTrack != null,
                )
            } else {
                val topMatches = rankedMatches.takeWhile {
                    it.rankingScore == bestMatch.rankingScore
                }
                playTrackFromLibrary(libraryTracks, topMatches.random().track)
                mutableActiveSearchUiState.value = ActiveSearchUiState(
                    query = query,
                    suggestions = suggestions,
                )
            }
        }
    }

    fun startVoiceSearch() {
        if (mutableUiState.value !is LibraryUiState.Loaded) return
        if (mutableActiveSearchUiState.value.voiceRecognitionState == VoiceRecognitionState.Listening) {
            cancelVoiceSearch()
            return
        }

        resumePlaybackAfterVoiceSearch = playbackUiState.value.isPlaying
        if (resumePlaybackAfterVoiceSearch) playbackController.pause()
        voiceSearchRecognizer.start()
    }

    fun cancelVoiceSearch() {
        voiceSearchRecognizer.cancel()
        resumePlaybackIfNeeded()
    }

    fun onMicrophonePermissionDenied() {
        mutableActiveSearchUiState.value = mutableActiveSearchUiState.value.copy(
            voiceRecognitionState = VoiceRecognitionState.PermissionDenied,
        )
    }

    fun playTrack(tracks: List<MusicTrack>, startIndex: Int) {
        playbackController.play(tracks, startIndex)
    }

    fun playRandomTrack(tracks: List<MusicTrack>) {
        if (tracks.isNotEmpty()) {
            playbackController.play(tracks, Random.nextInt(tracks.size))
        }
    }

    fun playPlaylistTrack(
        playlistId: String,
        tracks: List<MusicTrack>,
        startIndex: Int,
    ) {
        playbackController.play(tracks, startIndex, playlistId)
    }

    fun togglePlayPause() = playbackController.togglePlayPause()

    fun skipToPrevious() = playbackController.skipToPrevious()

    fun skipToNext() = playbackController.skipToNext()

    fun seekTo(positionMillis: Long) = playbackController.seekTo(positionMillis)

    fun toggleShuffle() = playbackController.toggleShuffle()

    fun cycleRepeatMode() = playbackController.cycleRepeatMode()

    fun createPlaylist(name: String) {
        if (name.isNotBlank()) {
            playlistStore.create(name)
            mutablePlaylists.value = playlistStore.load()
        }
    }

    fun renamePlaylist(playlistId: String, name: String) {
        if (name.isNotBlank()) {
            mutablePlaylists.value = playlistStore.rename(playlistId, name)
        }
    }

    fun deletePlaylist(playlistId: String) {
        mutablePlaylists.value = playlistStore.delete(playlistId)
    }

    fun addTracksToPlaylist(playlistId: String, trackMediaIds: Collection<Long>) {
        if (trackMediaIds.isNotEmpty()) {
            mutablePlaylists.value = playlistStore.addTracks(playlistId, trackMediaIds)
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackMediaId: Long) {
        mutablePlaylists.value = playlistStore.removeTrack(playlistId, trackMediaId)
    }

    override fun onCleared() {
        libraryJob?.cancel()
        searchJob?.cancel()
        voiceSearchRecognizer.release()
        playbackController.release()
        super.onCleared()
    }

    private suspend fun scanAndCacheLibrary(): LibraryUiState {
        val tracks = scanner.scan()
        libraryCache.replaceTracks(tracks)
        return libraryState(tracks)
    }

    private suspend fun libraryState(tracks: List<MusicTrack>): LibraryUiState =
        if (tracks.isEmpty()) {
            searchIndex = null
            LibraryUiState.Empty
        } else {
            searchIndex = withContext(Dispatchers.Default) { searchEngine.createIndex(tracks) }
            LibraryUiState.Loaded(tracks)
        }

    private fun playTrackFromLibrary(libraryTracks: List<MusicTrack>, track: MusicTrack) {
        val startIndex = libraryTracks.indexOfFirst { it.mediaId == track.mediaId }
        if (startIndex >= 0) playbackController.play(libraryTracks, startIndex)
    }

    private fun updateVoiceRecognitionState(state: VoiceRecognitionState) {
        mutableActiveSearchUiState.value = mutableActiveSearchUiState.value.copy(
            voiceRecognitionState = state,
        )
        if (
            state == VoiceRecognitionState.Unavailable ||
            state == VoiceRecognitionState.NoSpeech ||
            state == VoiceRecognitionState.Error
        ) {
            resumePlaybackIfNeeded()
        }
    }

    private fun handleVoiceTranscript(transcript: String) {
        resumePlaybackAfterVoiceSearch = false
        mutableActiveSearchUiState.value = mutableActiveSearchUiState.value.copy(
            query = transcript,
            voiceRecognitionState = VoiceRecognitionState.Idle,
            isRandomFallback = false,
        )
        submitActiveSearch()
    }

    private fun resumePlaybackIfNeeded() {
        if (resumePlaybackAfterVoiceSearch) playbackController.resume()
        resumePlaybackAfterVoiceSearch = false
    }

    class Factory(
        private val applicationContext: Context,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(LibraryViewModel::class.java)) {
                return LibraryViewModel(applicationContext) as T
            }
            throw IllegalArgumentException("Unsupported ViewModel class: ${modelClass.name}")
        }
    }

    private companion object {
        const val PROGRESS_UPDATE_INTERVAL_MILLIS = 500L
        const val SEARCH_DEBOUNCE_MILLIS = 200L
        const val MINIMUM_ACTIVE_SEARCH_SCORE = 50
        const val MAXIMUM_ACTIVE_SEARCH_SUGGESTIONS = 3
    }
}

sealed interface LibraryUiState {
    data object PermissionRequired : LibraryUiState
    data object Loading : LibraryUiState
    data object Empty : LibraryUiState
    data object Error : LibraryUiState
    data class Loaded(
        val tracks: List<MusicTrack>,
        val searchQuery: String = "",
        val searchResults: List<MusicTrack> = tracks,
        val isRefreshing: Boolean = false,
    ) : LibraryUiState
}

data class ActiveSearchUiState(
    val query: String = "",
    val isSubmitting: Boolean = false,
    val suggestions: List<MusicSearchEngine.SearchResult> = emptyList(),
    val isRandomFallback: Boolean = false,
    val voiceRecognitionState: VoiceRecognitionState = VoiceRecognitionState.Idle,
)
