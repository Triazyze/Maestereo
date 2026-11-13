package com.maestereo.musicplayer.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.maestereo.musicplayer.R
import com.maestereo.musicplayer.music.model.MusicTrack
import com.maestereo.musicplayer.music.playback.PlaybackUiState
import com.maestereo.musicplayer.ui.components.MusicTrackList
import com.maestereo.musicplayer.ui.player.MiniPlayer

@Composable
fun LibraryScreen(
    uiState: LibraryUiState,
    playbackUiState: PlaybackUiState,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenPlayer: () -> Unit,
    onPlayTrack: (List<MusicTrack>, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 16.dp),
    ) {
        MenuBar()
        Spacer(modifier = Modifier.height(12.dp))

        when (uiState) {
            LibraryUiState.PermissionRequired -> LibraryContentPadding {
                PermissionContent(onRequestPermission)
            }
            LibraryUiState.Loading -> LibraryContentPadding { LoadingContent() }
            LibraryUiState.Empty -> LibraryContentPadding { EmptyLibraryContent(onRefresh) }
            LibraryUiState.Error -> LibraryContentPadding { ErrorContent(onRefresh) }
            is LibraryUiState.Loaded -> LibraryContent(
                state = uiState,
                playbackUiState = playbackUiState,
                onRefresh = onRefresh,
                onSearchQueryChange = onSearchQueryChange,
                onOpenPlayer = onOpenPlayer,
                onPlayTrack = onPlayTrack,
                onTogglePlayPause = onTogglePlayPause,
            )
        }
    }
}

@Composable
private fun LibraryContentPadding(content: @Composable () -> Unit) {
    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
        content()
    }
}

@Composable
private fun MenuBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_settings),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LibraryContent(
    state: LibraryUiState.Loaded,
    playbackUiState: PlaybackUiState,
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenPlayer: () -> Unit,
    onPlayTrack: (List<MusicTrack>, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
) {
    val currentTrack = state.tracks.firstOrNull { it.mediaId.toString() == playbackUiState.currentMediaId }
    Column(modifier = Modifier.fillMaxSize()) {
        currentTrack?.let { track ->
            MiniPlayer(
                track = track,
                playbackUiState = playbackUiState,
                onOpenPlayer = onOpenPlayer,
                onTogglePlayPause = onTogglePlayPause,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
        MusicTrackList(
            tracks = state.tracks,
            searchQuery = state.searchQuery,
            searchResults = state.searchResults,
            onRefresh = onRefresh,
            onSearchQueryChange = onSearchQueryChange,
            onPlayTrack = onPlayTrack,
        )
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
