package com.maestereo.musicplayer.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.maestereo.musicplayer.R
import com.maestereo.musicplayer.music.playback.PlaybackUiState

@Composable
fun PlaybackControls(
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onSkipToPrevious, enabled = playbackUiState.hasPrevious) {
                Icon(
                    painter = painterResource(R.drawable.ic_skip_previous),
                    contentDescription = stringResource(R.string.previous),
                )
            }
            IconButton(
                onClick = {
                    onSeekTo((playbackUiState.positionMillis - SEEK_STEP_MILLIS).coerceAtLeast(0L))
                },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_fast_rewind),
                    contentDescription = stringResource(R.string.rewind),
                )
            }
            FilledIconButton(onClick = onTogglePlayPause) {
                Icon(
                    painter = painterResource(
                        if (playbackUiState.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
                    ),
                    contentDescription = stringResource(
                        if (playbackUiState.isPlaying) R.string.pause else R.string.play,
                    ),
                )
            }
            IconButton(
                onClick = {
                    onSeekTo(
                        (playbackUiState.positionMillis + SEEK_STEP_MILLIS)
                            .coerceAtMost(playbackUiState.durationMillis),
                    )
                },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_fast_forward),
                    contentDescription = stringResource(R.string.fast_forward),
                )
            }
            IconButton(onClick = onSkipToNext, enabled = playbackUiState.hasNext) {
                Icon(
                    painter = painterResource(R.drawable.ic_skip_next),
                    contentDescription = stringResource(R.string.next),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onToggleShuffle) {
                Icon(
                    painter = painterResource(
                        if (playbackUiState.shuffleEnabled) R.drawable.ic_shuffle else R.drawable.ic_shuffle_off,
                    ),
                    contentDescription = stringResource(
                        if (playbackUiState.shuffleEnabled) R.string.shuffle_on else R.string.shuffle_off,
                    ),
                    tint = if (playbackUiState.shuffleEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                )
            }
            Text(
                text = stringResource(repeatModeLabel(playbackUiState.repeatMode)),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                style = MaterialTheme.typography.labelMedium,
            )
            IconButton(onClick = onCycleRepeatMode) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_repeat),
                        contentDescription = stringResource(repeatModeLabel(playbackUiState.repeatMode)),
                        tint = if (playbackUiState.repeatMode == Player.REPEAT_MODE_OFF) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                    repeatModeSymbol(playbackUiState.repeatMode)?.let { symbol ->
                        Text(
                            text = symbol,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
    }
}

private fun repeatModeLabel(repeatMode: Int): Int = when (repeatMode) {
    Player.REPEAT_MODE_ONE -> R.string.repeat_one
    Player.REPEAT_MODE_ALL -> R.string.repeat_all
    else -> R.string.repeat_off
}

private fun repeatModeSymbol(repeatMode: Int): String? = when (repeatMode) {
    Player.REPEAT_MODE_ONE -> "1"
    Player.REPEAT_MODE_ALL -> "A"
    else -> null
}

private fun formatDuration(durationMillis: Long): String {
    val totalSeconds = durationMillis.coerceAtLeast(0L) / 1_000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

private const val SEEK_STEP_MILLIS = 10_000L
