package com.maestereo.musicplayer.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.maestereo.musicplayer.R
import com.maestereo.musicplayer.music.model.MusicTrack
import com.maestereo.musicplayer.music.playback.PlaybackUiState

@Composable
fun MiniPlayer(
    track: MusicTrack?,
    playbackUiState: PlaybackUiState,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPlayRandom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (track != null) Modifier.clickable(onClick = onOpenPlayer) else Modifier,
            ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (track != null) {
                AlbumArtwork(
                    contentUri = track.contentUri,
                    modifier = Modifier.size(40.dp),
                )
            } else {
                Box(
                    modifier = Modifier.size(40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_music_note),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Spacer(modifier = Modifier.size(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track?.title ?: stringResource(R.string.no_music_playing),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = track?.artist ?: stringResource(R.string.play_random_hint),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            IconButton(onClick = if (track == null) onPlayRandom else onTogglePlayPause) {
                Icon(
                    painter = painterResource(
                        if (track != null && playbackUiState.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
                    ),
                    contentDescription = stringResource(
                        if (track == null) {
                            R.string.play_random
                        } else if (playbackUiState.isPlaying) {
                            R.string.pause
                        } else {
                            R.string.play
                        },
                    ),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}
