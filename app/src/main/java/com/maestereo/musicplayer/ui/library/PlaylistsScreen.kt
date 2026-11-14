package com.maestereo.musicplayer.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.maestereo.musicplayer.R
import com.maestereo.musicplayer.music.model.MusicTrack
import com.maestereo.musicplayer.music.playback.PlaybackUiState
import com.maestereo.musicplayer.music.playlist.Playlist
import com.maestereo.musicplayer.music.search.SearchNormalizer
import com.maestereo.musicplayer.ui.components.MusicSearchBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun PlaylistsScreen(
    tracks: List<MusicTrack>,
    playlists: List<Playlist>,
    onPlayPlaylistTrack: (String, List<MusicTrack>, Int) -> Unit,
    playbackUiState: PlaybackUiState,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onAddTracksToPlaylist: (String, Collection<Long>) -> Unit,
    onRemoveTrackFromPlaylist: (String, Long) -> Unit,
    selectedPlaylistId: String?,
    onSelectPlaylist: (String) -> Unit,
    isAddingTracks: Boolean,
    onStartAddingTracks: () -> Unit,
    onFinishAddingTracks: () -> Unit,
) {
    val selectedPlaylist = playlists.firstOrNull { it.id == selectedPlaylistId }

    if (selectedPlaylist == null) {
        PlaylistOverview(
            playlists = playlists,
            onOpenPlaylist = onSelectPlaylist,
            onCreatePlaylist = onCreatePlaylist,
            onRenamePlaylist = onRenamePlaylist,
            onDeletePlaylist = onDeletePlaylist,
        )
    } else {
        PlaylistDetail(
            playlist = selectedPlaylist,
            tracks = tracks,
            onPlayTrack = onPlayPlaylistTrack,
            playbackUiState = playbackUiState,
            onAddTracksToPlaylist = onAddTracksToPlaylist,
            onRemoveTrackFromPlaylist = onRemoveTrackFromPlaylist,
            isAddingTracks = isAddingTracks,
            onStartAddingTracks = onStartAddingTracks,
            onFinishAddingTracks = onFinishAddingTracks,
        )
    }
}

@Composable
private fun PlaylistOverview(
    playlists: List<Playlist>,
    onOpenPlaylist: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.playlists),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
            )
            TextButton(onClick = { showCreateDialog = true }) {
                Text(stringResource(R.string.create_playlist))
            }
        }
        if (playlists.isEmpty()) {
            Text(
                text = stringResource(R.string.playlists_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
            )
        } else {
            LazyColumn {
                items(playlists, key = Playlist::id) { playlist ->
                    PlaylistListItem(
                        playlist = playlist,
                        onOpen = { onOpenPlaylist(playlist.id) },
                        onRename = onRenamePlaylist,
                        onDelete = onDeletePlaylist,
                    )
                }
            }
        }
    }
    if (showCreateDialog) {
        PlaylistNameDialog(
            title = stringResource(R.string.create_playlist),
            initialName = "",
            confirmLabel = stringResource(R.string.create),
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                onCreatePlaylist(name)
                showCreateDialog = false
            },
        )
    }
}

@Composable
private fun PlaylistListItem(
    playlist: Playlist,
    onOpen: () -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(playlist.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(
                        R.string.playlist_track_count,
                        playlist.trackMediaIds.size,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            IconButton(onClick = { showRenameDialog = true }) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit),
                    contentDescription = stringResource(R.string.rename),
                )
            }
            IconButton(onClick = { onDelete(playlist.id) }) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = stringResource(R.string.delete),
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
    if (showRenameDialog) {
        PlaylistNameDialog(
            title = stringResource(R.string.rename_playlist),
            initialName = playlist.name,
            confirmLabel = stringResource(R.string.save),
            onDismiss = { showRenameDialog = false },
            onConfirm = { name ->
                onRename(playlist.id, name)
                showRenameDialog = false
            },
        )
    }
}

@Composable
private fun PlaylistDetail(
    playlist: Playlist,
    tracks: List<MusicTrack>,
    onPlayTrack: (String, List<MusicTrack>, Int) -> Unit,
    playbackUiState: PlaybackUiState,
    onAddTracksToPlaylist: (String, Collection<Long>) -> Unit,
    onRemoveTrackFromPlaylist: (String, Long) -> Unit,
    isAddingTracks: Boolean,
    onStartAddingTracks: () -> Unit,
    onFinishAddingTracks: () -> Unit,
) {
    val tracksById = remember(tracks) { tracks.associateBy(MusicTrack::mediaId) }
    val playlistTracks = playlist.trackMediaIds.mapNotNull(tracksById::get)

    if (isAddingTracks) {
        TrackPicker(
            playlist = playlist,
            tracks = tracks,
            onAddTracks = { mediaIds ->
                onAddTracksToPlaylist(playlist.id, mediaIds)
                onFinishAddingTracks()
            },
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = playlist.name,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                style = MaterialTheme.typography.titleLarge,
            )
            IconButton(onClick = onStartAddingTracks) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.add_tracks),
                )
            }
        }
        Text(
            text = if (playbackUiState.activeQueueId == playlist.id && playbackUiState.trackCount > 0) {
                stringResource(
                    R.string.queue_position,
                    playbackUiState.currentTrackIndex.coerceAtLeast(0) + 1,
                    playbackUiState.trackCount,
                )
            } else {
                stringResource(R.string.playlist_track_count, playlistTracks.size)
            },
            modifier = Modifier.padding(horizontal = 20.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
        if (playlistTracks.isEmpty()) {
            Text(
                text = stringResource(R.string.playlist_empty),
                modifier = Modifier.padding(horizontal = 20.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyColumn {
                itemsIndexed(playlistTracks, key = { _, track -> track.mediaId }) { index, track ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = if (track.mediaId.toString() == playbackUiState.currentMediaId) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = CURRENT_TRACK_BACKGROUND_ALPHA)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                            )
                            .clickable { onPlayTrack(playlist.id, playlistTracks, index) }
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, maxLines = 1, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = track.artist ?: stringResource(R.string.unknown_artist),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        IconButton(onClick = { onRemoveTrackFromPlaylist(playlist.id, track.mediaId) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.remove),
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                }
            }
        }
    }
}

@Composable
private fun TrackPicker(
    playlist: Playlist,
    tracks: List<MusicTrack>,
    onAddTracks: (Collection<Long>) -> Unit,
) {
    val selectedTrackIds = remember(playlist.id) { mutableStateListOf<Long>() }
    val existingTrackIds = remember(playlist.trackMediaIds) { playlist.trackMediaIds.toSet() }
    var searchQuery by rememberSaveable(playlist.id) { mutableStateOf("") }
    var filteredTracks by remember(tracks) { mutableStateOf(tracks) }
    LaunchedEffect(tracks, searchQuery) {
        delay(TRACK_PICKER_SEARCH_DEBOUNCE_MILLIS)
        filteredTracks = withContext(Dispatchers.Default) {
            tracks.filter { track -> track.matchesPlaylistQuery(searchQuery) }
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.add_tracks),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
            )
            Button(
                onClick = { onAddTracks(selectedTrackIds) },
                enabled = selectedTrackIds.isNotEmpty(),
            ) {
                Text(stringResource(R.string.add))
            }
        }
        MusicSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        LazyColumn {
            items(filteredTracks, key = MusicTrack::mediaId) { track ->
                val isAlreadyAdded = track.mediaId in existingTrackIds
                val isSelected = track.mediaId in selectedTrackIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isAlreadyAdded) {
                            if (isSelected) selectedTrackIds.remove(track.mediaId) else selectedTrackIds.add(track.mediaId)
                        }
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = isSelected || isAlreadyAdded,
                        onCheckedChange = null,
                        enabled = !isAlreadyAdded,
                    )
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text(track.title, maxLines = 1, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = track.artist ?: stringResource(R.string.unknown_artist),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.playlist_name)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

private fun MusicTrack.matchesPlaylistQuery(query: String): Boolean {
    val normalizedQuery = SearchNormalizer.normalize(query)
    if (normalizedQuery.isEmpty()) return true
    val searchableValues = buildList {
        add(title)
        add(filename)
        artist?.let(::add)
        album?.let(::add)
        addAll(folderSegments)
    }
    val normalizedValues = searchableValues.joinToString(" ", transform = SearchNormalizer::normalize)
    return normalizedQuery.split(' ').all(normalizedValues::contains)
}

private const val TRACK_PICKER_SEARCH_DEBOUNCE_MILLIS = 200L
private const val CURRENT_TRACK_BACKGROUND_ALPHA = 0.5f
