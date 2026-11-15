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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.maestereo.musicplayer.R
import com.maestereo.musicplayer.music.model.MusicTrack
import com.maestereo.musicplayer.music.playback.PlaybackUiState
import com.maestereo.musicplayer.music.playlist.Playlist
import com.maestereo.musicplayer.ui.components.MusicTrackList
import com.maestereo.musicplayer.ui.player.MiniPlayer
import com.maestereo.musicplayer.ui.search.ActiveSearchScreen

@Composable
fun LibraryScreen(
    uiState: LibraryUiState,
    playlists: List<Playlist>,
    activeSearchUiState: ActiveSearchUiState,
    playbackUiState: PlaybackUiState,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onActiveSearchQueryChange: (String) -> Unit,
    onActiveSearchSubmit: () -> Unit,
    onStartVoiceSearch: () -> Unit,
    onCancelVoiceSearch: () -> Unit,
    onOpenPlayer: () -> Unit,
    onPlayTrack: (List<MusicTrack>, Int) -> Unit,
    onPlayRandom: (List<MusicTrack>) -> Unit,
    onPlayPlaylistTrack: (String, List<MusicTrack>, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onAddTracksToPlaylist: (String, Collection<Long>) -> Unit,
    onRemoveTrackFromPlaylist: (String, Long) -> Unit,
) {
    var selectedPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }
    var isAddingTracks by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 16.dp),
    ) {
        MenuBar(
            onNavigateBack = selectedPlaylistId?.let {
                {
                    if (isAddingTracks) isAddingTracks = false else selectedPlaylistId = null
                }
            },
        )
        HorizontalDivider()
        Spacer(modifier = Modifier.height(4.dp))

        when (uiState) {
            LibraryUiState.PermissionRequired -> LibraryContentPadding {
                PermissionContent(onRequestPermission)
            }
            LibraryUiState.Empty -> LibraryContentPadding { EmptyLibraryContent(onRefresh) }
            LibraryUiState.Error -> LibraryContentPadding { ErrorContent(onRefresh) }
            LibraryUiState.Loading,
            is LibraryUiState.Loaded -> {
                val loadedState = uiState as? LibraryUiState.Loaded
                LibraryContent(
                tracks = loadedState?.tracks.orEmpty(),
                searchQuery = loadedState?.searchQuery.orEmpty(),
                searchResults = loadedState?.searchResults.orEmpty(),
                isLibraryLoading = uiState == LibraryUiState.Loading,
                isRefreshing = loadedState?.isRefreshing == true,
                playlists = playlists,
                activeSearchUiState = activeSearchUiState,
                playbackUiState = playbackUiState,
                onRefresh = onRefresh,
                onSearchQueryChange = onSearchQueryChange,
                onActiveSearchQueryChange = onActiveSearchQueryChange,
                onActiveSearchSubmit = onActiveSearchSubmit,
                onStartVoiceSearch = onStartVoiceSearch,
                onCancelVoiceSearch = onCancelVoiceSearch,
                onOpenPlayer = onOpenPlayer,
                onPlayTrack = onPlayTrack,
                onPlayRandom = onPlayRandom,
                onPlayPlaylistTrack = onPlayPlaylistTrack,
                onTogglePlayPause = onTogglePlayPause,
                onCreatePlaylist = onCreatePlaylist,
                onRenamePlaylist = onRenamePlaylist,
                onDeletePlaylist = onDeletePlaylist,
                onAddTracksToPlaylist = onAddTracksToPlaylist,
                onRemoveTrackFromPlaylist = onRemoveTrackFromPlaylist,
                selectedPlaylistId = selectedPlaylistId,
                onSelectPlaylist = {
                    selectedPlaylistId = it
                    isAddingTracks = false
                },
                isAddingTracks = isAddingTracks,
                onStartAddingTracks = { isAddingTracks = true },
                onFinishAddingTracks = { isAddingTracks = false },
            )
            }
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
private fun MenuBar(onNavigateBack: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onNavigateBack != null) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.back_to_playlists),
                )
            }
        } else {
            Spacer(modifier = Modifier.width(48.dp).height(48.dp))
        }
        Icon(
            painter = painterResource(R.drawable.ic_settings),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LibraryContent(
    tracks: List<MusicTrack>,
    searchQuery: String,
    searchResults: List<MusicTrack>,
    isLibraryLoading: Boolean,
    isRefreshing: Boolean,
    playlists: List<Playlist>,
    activeSearchUiState: ActiveSearchUiState,
    playbackUiState: PlaybackUiState,
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onActiveSearchQueryChange: (String) -> Unit,
    onActiveSearchSubmit: () -> Unit,
    onStartVoiceSearch: () -> Unit,
    onCancelVoiceSearch: () -> Unit,
    onOpenPlayer: () -> Unit,
    onPlayTrack: (List<MusicTrack>, Int) -> Unit,
    onPlayRandom: (List<MusicTrack>) -> Unit,
    onPlayPlaylistTrack: (String, List<MusicTrack>, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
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
    val currentTrack = tracks.firstOrNull { it.mediaId.toString() == playbackUiState.currentMediaId }
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(ACTIVE_SEARCH_TAB_INDEX) }
    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTabIndex) {
            Tab(
                selected = selectedTabIndex == ACTIVE_SEARCH_TAB_INDEX,
                onClick = { selectedTabIndex = ACTIVE_SEARCH_TAB_INDEX },
                text = { Text(stringResource(R.string.active_search_tab)) },
            )
            Tab(
                selected = selectedTabIndex == ALL_TRACKS_TAB_INDEX,
                onClick = { selectedTabIndex = ALL_TRACKS_TAB_INDEX },
                text = { Text(stringResource(R.string.all_tracks)) },
            )
            Tab(
                selected = selectedTabIndex == PLAYLISTS_TAB_INDEX,
                onClick = { selectedTabIndex = PLAYLISTS_TAB_INDEX },
                text = { Text(stringResource(R.string.playlists)) },
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            when (selectedTabIndex) {
                ACTIVE_SEARCH_TAB_INDEX -> ActiveSearchScreen(
                    uiState = activeSearchUiState,
                    isLibraryLoading = isLibraryLoading,
                    onQueryChange = onActiveSearchQueryChange,
                    onSubmit = onActiveSearchSubmit,
                    onStartVoiceSearch = onStartVoiceSearch,
                    onCancelVoiceSearch = onCancelVoiceSearch,
                )
                ALL_TRACKS_TAB_INDEX -> {
                MusicTrackList(
                    tracks = tracks,
                    searchQuery = searchQuery,
                    searchResults = searchResults,
                    playbackUiState = playbackUiState,
                    isLibraryLoading = isLibraryLoading,
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    onSearchQueryChange = onSearchQueryChange,
                    onPlayTrack = onPlayTrack,
                )
                }
                else -> {
                PlaylistsScreen(
                    tracks = tracks,
                    playlists = playlists,
                    onPlayPlaylistTrack = onPlayPlaylistTrack,
                    playbackUiState = playbackUiState,
                    onCreatePlaylist = onCreatePlaylist,
                    onRenamePlaylist = onRenamePlaylist,
                    onDeletePlaylist = onDeletePlaylist,
                    onAddTracksToPlaylist = onAddTracksToPlaylist,
                    onRemoveTrackFromPlaylist = onRemoveTrackFromPlaylist,
                    selectedPlaylistId = selectedPlaylistId,
                    onSelectPlaylist = onSelectPlaylist,
                    isAddingTracks = isAddingTracks,
                    onStartAddingTracks = onStartAddingTracks,
                    onFinishAddingTracks = onFinishAddingTracks,
                )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        MiniPlayer(
            track = currentTrack,
            playbackUiState = playbackUiState,
            onOpenPlayer = onOpenPlayer,
            onTogglePlayPause = onTogglePlayPause,
            onPlayRandom = { onPlayRandom(tracks) },
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }
}

private const val ACTIVE_SEARCH_TAB_INDEX = 0
private const val ALL_TRACKS_TAB_INDEX = 1
private const val PLAYLISTS_TAB_INDEX = 2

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
