package com.maestereo.musicplayer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.maestereo.musicplayer.ui.library.LibraryScreen
import com.maestereo.musicplayer.ui.library.LibraryUiState
import com.maestereo.musicplayer.ui.library.LibraryViewModel
import com.maestereo.musicplayer.ui.player.PlayerScreen
import com.maestereo.musicplayer.ui.theme.MaestereoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaestereoTheme {
                Surface {
                    MaestereoApp()
                }
            }
        }
    }
}

@Composable
private fun MaestereoApp() {
    val context = LocalContext.current
    val applicationContext = remember(context) { context.applicationContext }
    val viewModelFactory = remember(applicationContext) { LibraryViewModel.Factory(applicationContext) }
    val viewModel: LibraryViewModel = viewModel(factory = viewModelFactory)
    val uiState by viewModel.uiState.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val activeSearchUiState by viewModel.activeSearchUiState.collectAsState()
    val playbackUiState by viewModel.playbackUiState.collectAsState()
    var hasAudioPermission by remember { mutableStateOf(context.hasAudioPermission()) }
    var hasMicrophonePermission by remember { mutableStateOf(context.hasMicrophonePermission()) }
    var isPlayerScreenVisible by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasAudioPermission = granted
        if (!granted) viewModel.onPermissionDenied()
    }
    val microphonePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasMicrophonePermission = granted
        if (granted) viewModel.startVoiceSearch() else viewModel.onMicrophonePermissionDenied()
    }

    LaunchedEffect(hasAudioPermission) {
        if (hasAudioPermission) {
            viewModel.loadLibrary()
        } else {
            viewModel.onPermissionDenied()
        }
    }

    BackHandler(enabled = isPlayerScreenVisible) {
        isPlayerScreenVisible = false
    }

    val loadedState = uiState as? LibraryUiState.Loaded
    if (isPlayerScreenVisible && loadedState != null) {
        PlayerScreen(
            tracks = loadedState.tracks,
            playbackUiState = playbackUiState,
            onNavigateBack = { isPlayerScreenVisible = false },
            onTogglePlayPause = viewModel::togglePlayPause,
            onSkipToPrevious = viewModel::skipToPrevious,
            onSkipToNext = viewModel::skipToNext,
            onSeekTo = viewModel::seekTo,
            onToggleShuffle = viewModel::toggleShuffle,
            onCycleRepeatMode = viewModel::cycleRepeatMode,
        )
    } else {
        LibraryScreen(
            uiState = uiState,
            playlists = playlists,
            activeSearchUiState = activeSearchUiState,
            playbackUiState = playbackUiState,
            onRequestPermission = { permissionLauncher.launch(audioPermission()) },
            onRefresh = viewModel::refreshLibrary,
            onSearchQueryChange = viewModel::updateSearchQuery,
            onActiveSearchQueryChange = viewModel::updateActiveSearchQuery,
            onActiveSearchSubmit = viewModel::submitActiveSearch,
            onStartVoiceSearch = {
                if (hasMicrophonePermission) {
                    viewModel.startVoiceSearch()
                } else {
                    microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            onCancelVoiceSearch = viewModel::cancelVoiceSearch,
            onOpenPlayer = { isPlayerScreenVisible = true },
            onPlayTrack = viewModel::playTrack,
            onPlayRandom = viewModel::playRandomTrack,
            onPlayPlaylistTrack = viewModel::playPlaylistTrack,
            onTogglePlayPause = viewModel::togglePlayPause,
            onCreatePlaylist = viewModel::createPlaylist,
            onRenamePlaylist = viewModel::renamePlaylist,
            onDeletePlaylist = viewModel::deletePlaylist,
            onAddTracksToPlaylist = viewModel::addTracksToPlaylist,
            onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist,
        )
    }
}

private fun Context.hasAudioPermission(): Boolean =
    checkSelfPermission(audioPermission()) == PackageManager.PERMISSION_GRANTED

private fun Context.hasMicrophonePermission(): Boolean =
    checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

private fun audioPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
