package com.maestereo.musicplayer.ui.library

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.maestereo.musicplayer.music.library.MusicScanner
import com.maestereo.musicplayer.music.model.MusicTrack
import com.maestereo.musicplayer.music.playback.PlaybackController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LibraryViewModel(
    applicationContext: Context,
) : ViewModel() {
    private val scanner = MusicScanner(applicationContext.contentResolver)
    private val playbackController = PlaybackController(applicationContext)
    private val mutableUiState = MutableStateFlow<LibraryUiState>(LibraryUiState.PermissionRequired)

    val uiState = mutableUiState.asStateFlow()
    val playbackUiState = playbackController.uiState

    fun loadLibrary() {
        viewModelScope.launch {
            mutableUiState.value = LibraryUiState.Loading
            mutableUiState.value = try {
                val tracks = scanner.scan()
                if (tracks.isEmpty()) LibraryUiState.Empty else LibraryUiState.Loaded(tracks)
            } catch (_: SecurityException) {
                LibraryUiState.PermissionRequired
            } catch (_: Exception) {
                LibraryUiState.Error
            }
        }
    }

    fun onPermissionDenied() {
        mutableUiState.value = LibraryUiState.PermissionRequired
    }

    fun playTrack(tracks: List<MusicTrack>, startIndex: Int) {
        playbackController.play(tracks, startIndex)
    }

    override fun onCleared() {
        playbackController.release()
        super.onCleared()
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
}

sealed interface LibraryUiState {
    data object PermissionRequired : LibraryUiState
    data object Loading : LibraryUiState
    data object Empty : LibraryUiState
    data object Error : LibraryUiState
    data class Loaded(val tracks: List<MusicTrack>) : LibraryUiState
}
