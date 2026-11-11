package com.maestereo.musicplayer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.Player
import com.maestereo.musicplayer.music.model.MusicTrack
import com.maestereo.musicplayer.music.playback.PlaybackUiState
import com.maestereo.musicplayer.ui.library.LibraryUiState
import com.maestereo.musicplayer.ui.library.LibraryViewModel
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
    val playbackUiState by viewModel.playbackUiState.collectAsState()
    var hasAudioPermission by remember { mutableStateOf(context.hasAudioPermission()) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasAudioPermission = granted
        if (!granted) viewModel.onPermissionDenied()
    }

    LaunchedEffect(hasAudioPermission) {
        if (hasAudioPermission) viewModel.loadLibrary()
    }

    LibraryScreen(
        uiState = uiState,
        playbackUiState = playbackUiState,
        onRequestPermission = { permissionLauncher.launch(audioPermission()) },
        onRefresh = viewModel::loadLibrary,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onPlayTrack = viewModel::playTrack,
        onTogglePlayPause = viewModel::togglePlayPause,
        onSkipToPrevious = viewModel::skipToPrevious,
        onSkipToNext = viewModel::skipToNext,
        onSeekTo = viewModel::seekTo,
        onToggleShuffle = viewModel::toggleShuffle,
        onCycleRepeatMode = viewModel::cycleRepeatMode,
    )
}

@Composable
private fun LibraryScreen(
    uiState: LibraryUiState,
    playbackUiState: PlaybackUiState,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onPlayTrack: (List<MusicTrack>, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipToPrevious: () -> Unit,
    onSkipToNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Text(
            text = stringResource(R.string.library_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(modifier = Modifier.height(24.dp))

        when (uiState) {
            LibraryUiState.PermissionRequired -> PermissionContent(onRequestPermission)
            LibraryUiState.Loading -> LoadingContent()
            LibraryUiState.Empty -> EmptyLibraryContent(onRefresh)
            LibraryUiState.Error -> ErrorContent(onRefresh)
            is LibraryUiState.Loaded -> TrackList(
                tracks = uiState.tracks,
                searchQuery = uiState.searchQuery,
                searchResults = uiState.searchResults,
                playbackUiState = playbackUiState,
                onRefresh = onRefresh,
                onSearchQueryChange = onSearchQueryChange,
                onPlayTrack = onPlayTrack,
                onTogglePlayPause = onTogglePlayPause,
                onSkipToPrevious = onSkipToPrevious,
                onSkipToNext = onSkipToNext,
                onSeekTo = onSeekTo,
                onToggleShuffle = onToggleShuffle,
                onCycleRepeatMode = onCycleRepeatMode,
            )
        }
    }
}

@Composable
private fun PermissionContent(onRequestPermission: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.library_permission_title),
            style = MaterialTheme.typography.titleLarge,
        )
        Text(text = stringResource(R.string.library_permission_message))
        Button(onClick = onRequestPermission) {
            Text(text = stringResource(R.string.library_permission_action))
        }
    }
}

@Composable
private fun LoadingContent() {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = stringResource(R.string.library_loading))
        }
    }
}

@Composable
private fun EmptyLibraryContent(onRefresh: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.library_empty_title),
            style = MaterialTheme.typography.titleLarge,
        )
        Text(text = stringResource(R.string.library_empty_message))
        Button(onClick = onRefresh) {
            Text(text = stringResource(R.string.library_refresh))
        }
    }
}

@Composable
private fun ErrorContent(onRefresh: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = stringResource(R.string.library_error))
        Button(onClick = onRefresh) {
            Text(text = stringResource(R.string.library_retry))
        }
    }
}

@Composable
private fun TrackList(
    tracks: List<MusicTrack>,
    searchQuery: String,
    searchResults: List<MusicTrack>,
    playbackUiState: PlaybackUiState,
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onPlayTrack: (List<MusicTrack>, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipToPrevious: () -> Unit,
    onSkipToNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
) {
    val currentTrack = tracks.firstOrNull { track ->
        track.mediaId.toString() == playbackUiState.currentMediaId
    }
    currentTrack?.let { track ->
        Text(
            text = stringResource(R.string.now_playing, track.title),
            style = MaterialTheme.typography.titleMedium,
        )
        if (playbackUiState.isPlaying) {
            Text(text = stringResource(R.string.playing_indicator))
        }
        Spacer(modifier = Modifier.height(12.dp))
        PlaybackControls(
            playbackUiState = playbackUiState,
            onTogglePlayPause = onTogglePlayPause,
            onSkipToPrevious = onSkipToPrevious,
            onSkipToNext = onSkipToNext,
            onSeekTo = onSeekTo,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeatMode = onCycleRepeatMode,
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
    Button(onClick = onRefresh) {
        Text(text = stringResource(R.string.library_refresh))
    }
    Spacer(modifier = Modifier.height(12.dp))
    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(text = stringResource(R.string.search_label)) },
        placeholder = { Text(text = stringResource(R.string.search_placeholder)) },
        singleLine = true,
    )
    Spacer(modifier = Modifier.height(12.dp))
    if (searchResults.isEmpty()) {
        Text(text = stringResource(R.string.search_empty))
        return
    }
    LazyColumn {
        itemsIndexed(searchResults, key = { _, track -> track.mediaId }) { index, track ->
            ListItem(
                modifier = Modifier.clickable { onPlayTrack(searchResults, index) },
                headlineContent = { Text(track.title) },
                supportingContent = {
                    Text(track.artist ?: stringResource(R.string.unknown_artist))
                },
                overlineContent = track.parentFolder?.let { folder ->
                    { Text(folder) }
                },
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun PlaybackControls(
    playbackUiState: PlaybackUiState,
    onTogglePlayPause: () -> Unit,
    onSkipToPrevious: () -> Unit,
    onSkipToNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
) {
    val durationMillis = playbackUiState.durationMillis.coerceAtLeast(1L)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Slider(
            value = playbackUiState.positionMillis.toFloat().coerceIn(0f, durationMillis.toFloat()),
            onValueChange = { position -> onSeekTo(position.toLong()) },
            valueRange = 0f..durationMillis.toFloat(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = formatDuration(playbackUiState.positionMillis))
            Text(text = formatDuration(playbackUiState.durationMillis))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onSkipToPrevious,
                enabled = playbackUiState.hasPrevious,
            ) {
                Text(text = stringResource(R.string.previous))
            }
            Button(onClick = onTogglePlayPause) {
                Text(
                    text = stringResource(
                        if (playbackUiState.isPlaying) R.string.pause else R.string.play,
                    ),
                )
            }
            Button(
                onClick = onSkipToNext,
                enabled = playbackUiState.hasNext,
            ) {
                Text(text = stringResource(R.string.next))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onToggleShuffle) {
                Text(
                    text = stringResource(
                        if (playbackUiState.shuffleEnabled) R.string.shuffle_on else R.string.shuffle_off,
                    ),
                )
            }
            Button(onClick = onCycleRepeatMode) {
                Text(text = stringResource(repeatModeLabel(playbackUiState.repeatMode)))
            }
        }
    }
}

private fun repeatModeLabel(repeatMode: Int): Int = when (repeatMode) {
    Player.REPEAT_MODE_ONE -> R.string.repeat_one
    Player.REPEAT_MODE_ALL -> R.string.repeat_all
    else -> R.string.repeat_off
}

private fun formatDuration(durationMillis: Long): String {
    val totalSeconds = durationMillis.coerceAtLeast(0L) / 1_000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

private fun Context.hasAudioPermission(): Boolean =
    checkSelfPermission(audioPermission()) == PackageManager.PERMISSION_GRANTED

private fun audioPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
