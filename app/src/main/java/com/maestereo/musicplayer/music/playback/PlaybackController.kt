package com.maestereo.musicplayer.music.playback

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.maestereo.musicplayer.music.model.MusicTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executor

class PlaybackController(
    context: Context,
) {
    private val controllerFuture: ListenableFuture<MediaController>
    private var controller: MediaController? = null
    private var pendingRequest: PlaybackRequest? = null
    private val mutableUiState = MutableStateFlow(PlaybackUiState())

    val uiState = mutableUiState.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) = publishState()

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = publishState()

        override fun onPlaybackStateChanged(playbackState: Int) = publishState()
    }

    init {
        val sessionToken = SessionToken(
            context,
            ComponentName(context, PlaybackService::class.java),
        )
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture.addListener(
            {
                controller = runCatching { controllerFuture.get() }.getOrNull()?.also {
                    it.addListener(playerListener)
                }
                publishState()
                pendingRequest?.let { request ->
                    pendingRequest = null
                    controller?.let { startPlayback(it, request) }
                }
            },
            DIRECT_EXECUTOR,
        )
    }

    fun play(tracks: List<MusicTrack>, startIndex: Int) {
        val request = PlaybackRequest(tracks, startIndex)
        val availableController = controller
        if (availableController == null) {
            pendingRequest = request
        } else {
            startPlayback(availableController, request)
        }
    }

    fun release() {
        controller?.removeListener(playerListener)
        MediaController.releaseFuture(controllerFuture)
        controller = null
    }

    private fun startPlayback(
        mediaController: MediaController,
        request: PlaybackRequest,
    ) {
        mediaController.setMediaItems(
            request.tracks.map(::mediaItemFromTrack),
            request.startIndex,
            0L,
        )
        mediaController.prepare()
        mediaController.play()
    }

    private fun publishState() {
        val availableController = controller ?: return
        mutableUiState.value = PlaybackUiState(
            currentMediaId = availableController.currentMediaItem?.mediaId,
            isPlaying = availableController.isPlaying,
        )
    }

    private fun mediaItemFromTrack(track: MusicTrack): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .apply {
                track.artist?.let(::setArtist)
                track.album?.let(::setAlbumTitle)
            }
            .build()

        return MediaItem.Builder()
            .setMediaId(track.mediaId.toString())
            .setUri(track.contentUri)
            .setMediaMetadata(metadata)
            .build()
    }

    private data class PlaybackRequest(
        val tracks: List<MusicTrack>,
        val startIndex: Int,
    )

    private companion object {
        val DIRECT_EXECUTOR = Executor { command -> command.run() }
    }
}

data class PlaybackUiState(
    val currentMediaId: String? = null,
    val isPlaying: Boolean = false,
)
