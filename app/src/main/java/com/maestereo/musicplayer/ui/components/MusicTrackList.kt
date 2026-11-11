package com.maestereo.musicplayer.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.maestereo.musicplayer.R
import com.maestereo.musicplayer.music.model.MusicTrack

@Composable
fun MusicTrackList(
    tracks: List<MusicTrack>,
    searchQuery: String,
    searchResults: List<MusicTrack>,
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onPlayTrack: (List<MusicTrack>, Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = pluralStringResource(R.plurals.library_tracks_count, tracks.size, tracks.size),
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
            )
            TextButton(onClick = onRefresh) {
                Text(text = stringResource(R.string.library_refresh))
            }
        }
        MusicSearchBar(query = searchQuery, onQueryChange = onSearchQueryChange)
        Spacer(modifier = Modifier.height(12.dp))
        if (searchResults.isEmpty()) {
            SearchEmptyContent()
        } else {
            TrackResults(
                tracks = searchResults,
                searchQuery = searchQuery,
                onPlayTrack = onPlayTrack,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TrackResults(
    tracks: List<MusicTrack>,
    searchQuery: String,
    onPlayTrack: (List<MusicTrack>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    var isDraggingScrollbar by remember { mutableStateOf(false) }
    val scrollbarState by remember(listState) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val visibleItems = layoutInfo.visibleItemsInfo.size
            ScrollbarState(
                thumbFraction = if (totalItems > 0) {
                    (visibleItems.toFloat() / totalItems).coerceIn(MIN_THUMB_FRACTION, 1f)
                } else {
                    1f
                },
                maxIndex = (totalItems - visibleItems).coerceAtLeast(0),
                progress = if (totalItems > visibleItems) {
                    (listState.firstVisibleItemIndex.toFloat() / (totalItems - visibleItems))
                        .coerceIn(0f, 1f)
                } else {
                    0f
                }
            )
        }
    }
    LaunchedEffect(searchQuery) {
        listState.scrollToItem(0)
    }
    val scrollbarAlpha by animateFloatAsState(
        targetValue = if (scrollbarState.maxIndex == 0) {
            0f
        } else if (listState.isScrollInProgress || isDraggingScrollbar) {
            1f
        } else {
            IDLE_SCROLLBAR_ALPHA
        },
        label = "scrollbarAlpha",
    )

    BoxWithConstraints(modifier = modifier) {
        val containerHeight = maxHeight
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 12.dp),
        ) {
            itemsIndexed(tracks, key = { _, track -> track.mediaId }) { index, track ->
                MusicTrackListItem(
                    track = track,
                    onClick = { onPlayTrack(tracks, index) },
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .fillMaxHeight()
                .width(SCROLLBAR_TOUCH_WIDTH)
                .pointerInput(scrollbarState.maxIndex, scrollbarState.thumbFraction, containerHeight) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            isDraggingScrollbar = true
                        },
                        onDragEnd = { isDraggingScrollbar = false },
                        onDragCancel = { isDraggingScrollbar = false },
                    ) { _, dragAmount ->
                        val layoutInfo = listState.layoutInfo
                        val visibleItems = layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
                        val estimatedScrollRange = layoutInfo.viewportSize.height.toFloat() *
                            (layoutInfo.totalItemsCount - visibleItems).coerceAtLeast(0) / visibleItems
                        val thumbTravel = (
                            containerHeight.toPx() * (1f - scrollbarState.thumbFraction)
                        ).coerceAtLeast(1f)
                        listState.dispatchRawDelta(dragAmount * estimatedScrollRange / thumbTravel)
                    }
                },
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .width(SCROLLBAR_WIDTH)
                    .height(containerHeight * scrollbarState.thumbFraction)
                    .offset(
                        y = containerHeight * (1f - scrollbarState.thumbFraction) * scrollbarState.progress,
                    )
                    .alpha(scrollbarAlpha)
                    .background(MaterialTheme.colorScheme.outlineVariant, RectangleShape),
            )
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
    onClick: () -> Unit,
) {
    val details = trackDetails(track)
    Column(
        modifier = Modifier
            .fillMaxWidth()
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

private data class ScrollbarState(
    val thumbFraction: Float,
    val maxIndex: Int,
    val progress: Float,
)

private const val MIN_THUMB_FRACTION = 0.12f
private const val IDLE_SCROLLBAR_ALPHA = 0.55f
private val SCROLLBAR_WIDTH = 5.dp
private val SCROLLBAR_TOUCH_WIDTH = 28.dp
