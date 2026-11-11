package com.maestereo.musicplayer.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                itemsIndexed(searchResults, key = { _, track -> track.mediaId }) { index, track ->
                    MusicTrackListItem(
                        track = track,
                        onClick = { onPlayTrack(searchResults, index) },
                    )
                }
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
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        ),
    ) {
        ListItem(
            headlineContent = { Text(track.title, maxLines = 1) },
            supportingContent = {
                Text(track.artist ?: stringResource(R.string.unknown_artist), maxLines = 1)
            },
            overlineContent = track.parentFolder?.let { folder ->
                { Text(folder, maxLines = 1) }
            },
        )
    }
}
