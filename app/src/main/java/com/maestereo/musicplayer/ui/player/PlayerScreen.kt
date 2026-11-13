package com.maestereo.musicplayer.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.maestereo.musicplayer.R
import com.maestereo.musicplayer.music.model.MusicTrack
import com.maestereo.musicplayer.music.playback.PlaybackUiState

@Composable
fun PlayerScreen(
    tracks: List<MusicTrack>,
    playbackUiState: PlaybackUiState,
    onNavigateBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipToPrevious: () -> Unit,
    onSkipToNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
) {
    val currentTrack = tracks.firstOrNull { it.mediaId.toString() == playbackUiState.currentMediaId }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        IconButton(onClick = onNavigateBack) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.back_to_library),
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        if (currentTrack == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = stringResource(R.string.no_track_selected))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
            ) {
                AlbumArtwork(
                    contentUri = currentTrack.contentUri,
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .aspectRatio(1f)
                        .align(Alignment.CenterHorizontally),
                )
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = currentTrack.title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = currentTrack.artist ?: stringResource(R.string.unknown_artist),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                )
                displayFolderPath(currentTrack.relativeFolderPath)?.let { folderPath ->
                    Text(
                        text = folderPath,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Spacer(modifier = Modifier.height(28.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                ) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        PlaybackControls(
                            playbackUiState = playbackUiState,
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
        }
    }
}

private fun displayFolderPath(relativeFolderPath: String): String? {
    val segments = relativeFolderPath
        .split('/')
        .map(String::trim)
        .filter(String::isNotEmpty)
        .takeLast(3)
    return segments.joinToString(separator = " / ").takeIf(String::isNotEmpty)
}
