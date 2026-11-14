package com.maestereo.musicplayer.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.maestereo.musicplayer.R
import com.maestereo.musicplayer.music.model.MusicTrack
import com.maestereo.musicplayer.music.playback.PlaybackUiState
import com.maestereo.musicplayer.music.search.SearchNormalizer
import kotlinx.coroutines.launch

@Composable
fun MusicTrackList(
    tracks: List<MusicTrack>,
    searchQuery: String,
    searchResults: List<MusicTrack>,
    playbackUiState: PlaybackUiState,
    isLibraryLoading: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onPlayTrack: (List<MusicTrack>, Int) -> Unit,
) {
    val currentLibraryIndex = remember(tracks, playbackUiState.currentMediaId) {
        tracks.indexOfFirst { track -> track.mediaId.toString() == playbackUiState.currentMediaId }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.padding(horizontal = CONTENT_HORIZONTAL_PADDING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (playbackUiState.activeQueueId == null && currentLibraryIndex >= 0) {
                    stringResource(
                        R.string.queue_position,
                        currentLibraryIndex + 1,
                        tracks.size,
                    )
                } else {
                    pluralStringResource(R.plurals.library_tracks_count, tracks.size, tracks.size)
                },
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
            )
            IconButton(onClick = onRefresh, enabled = !isLibraryLoading && !isRefreshing) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_refresh),
                        contentDescription = stringResource(R.string.library_refresh),
                    )
                }
            }
        }
        MusicSearchBar(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            enabled = !isLibraryLoading,
            modifier = Modifier.padding(horizontal = CONTENT_HORIZONTAL_PADDING),
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (isLibraryLoading) {
            LoadingResults()
        } else if (searchResults.isEmpty()) {
            SearchEmptyContent()
        } else {
            TrackResults(
                tracks = searchResults,
                searchQuery = searchQuery,
                currentMediaId = playbackUiState.currentMediaId,
                onPlayTrack = onPlayTrack,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LoadingResults() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.library_loading),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TrackResults(
    tracks: List<MusicTrack>,
    searchQuery: String,
    currentMediaId: String?,
    onPlayTrack: (List<MusicTrack>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val alphabeticalTargets = remember(tracks) { alphabeticalTargets(tracks) }
    LaunchedEffect(searchQuery) {
        listState.scrollToItem(0)
    }

    Box(modifier = modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = CONTENT_HORIZONTAL_PADDING,
                end = CONTENT_HORIZONTAL_PADDING + ALPHABETICAL_INDEX_WIDTH,
                bottom = 12.dp,
            ),
        ) {
            itemsIndexed(tracks, key = { _, track -> track.mediaId }) { index, track ->
                MusicTrackListItem(
                    track = track,
                    isCurrentTrack = track.mediaId.toString() == currentMediaId,
                    onClick = { onPlayTrack(tracks, index) },
                )
            }
        }
        if (searchQuery.isBlank() && alphabeticalTargets.size > 1) {
            AlphabeticalIndex(
                targets = alphabeticalTargets,
                onJumpToTrack = { trackIndex ->
                    coroutineScope.launch { listState.scrollToItem(trackIndex) }
                },
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }
    }
}

@Composable
private fun AlphabeticalIndex(
    targets: Map<Char, Int>,
    onJumpToTrack: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val letters = remember { listOf('#') + ('A'..'Z') }
    Column(
        modifier = modifier
            .width(ALPHABETICAL_INDEX_WIDTH)
            .fillMaxHeight()
            .pointerInput(targets) {
                detectVerticalDragGestures { change, _ ->
                    val letterIndex = (change.position.y / size.height * letters.size)
                        .toInt()
                        .coerceIn(0, letters.lastIndex)
                    targets[letters[letterIndex]]?.let(onJumpToTrack)
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        letters.forEach { letter ->
            val target = targets[letter]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clickable(enabled = target != null) { onJumpToTrack(target!!) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = letter.toString(),
                    color = if (target == null) {
                        MaterialTheme.colorScheme.outlineVariant
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@Composable
private fun SearchEmptyContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.search_empty),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun MusicTrackListItem(
    track: MusicTrack,
    isCurrentTrack: Boolean,
    onClick: () -> Unit,
) {
    val details = trackDetails(track)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (isCurrentTrack) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = CURRENT_TRACK_BACKGROUND_ALPHA)
                } else {
                    MaterialTheme.colorScheme.surface
                },
            )
            .clickable(onClick = onClick),
    ) {
        Text(
            text = track.title,
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp),
            maxLines = 1,
            style = MaterialTheme.typography.titleSmall,
        )
        if (details.isNotEmpty()) {
            Text(
                text = details,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                style = MaterialTheme.typography.bodySmall,
            )
        } else {
            Spacer(modifier = Modifier.height(8.dp))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    }
}

private fun trackDetails(track: MusicTrack): String = listOfNotNull(
    track.artist,
    track.parentFolder,
).joinToString(separator = " · ")

private fun alphabeticalTargets(tracks: List<MusicTrack>): Map<Char, Int> = buildMap {
    tracks.forEachIndexed { index, track ->
        putIfAbsent(alphabeticalGroup(track.title), index)
    }
}

private fun alphabeticalGroup(title: String): Char {
    val firstCharacter = SearchNormalizer.normalize(title).firstOrNull() ?: return '#'
    return firstCharacter.uppercaseChar().takeIf { it in 'A'..'Z' } ?: '#'
}

private val ALPHABETICAL_INDEX_WIDTH = 28.dp
private val CONTENT_HORIZONTAL_PADDING = 20.dp
private const val CURRENT_TRACK_BACKGROUND_ALPHA = 0.5f
