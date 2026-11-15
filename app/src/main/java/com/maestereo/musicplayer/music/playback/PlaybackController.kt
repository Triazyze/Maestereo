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
    private val playbackPreferences = context.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )
    private var controller: MediaController? = null
    private var pendingRequest: PlaybackRequest? = null
    private var activeQueueId: String? = null
    private val mutableUiState = MutableStateFlow(PlaybackUiState())

    val uiState = mutableUiState.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) = publishState()

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = publishState()

        override fun onPlaybackStateChanged(playbackState: Int) = publishState()

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) = publishState()

        override fun onRepeatModeChanged(repeatMode: Int) = publishState()

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = publishState()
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
                    restorePlaybackPreferences(it)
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

    fun play(tracks: List<MusicTrack>, startIndex: Int, queueId: String? = null) {
        val request = PlaybackRequest(tracks, startIndex, queueId)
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

    fun togglePlayPause() {
        controller?.let { availableController ->
            if (availableController.isPlaying) availableController.pause() else availableController.play()
        }
    }

    fun pause() {
        controller?.pause()
    }

    fun resume() {
        controller?.play()
    }

    fun skipToPrevious() {
        controller?.seekToPreviousMediaItem()
    }

    fun skipToNext() {
        controller?.seekToNextMediaItem()
    }

    fun seekTo(positionMillis: Long) {
        controller?.seekTo(positionMillis.coerceAtLeast(0L))
    }

    fun toggleShuffle() {
        controller?.let { availableController ->
            val shuffleEnabled = !availableController.shuffleModeEnabled
            playbackPreferences.edit().putBoolean(SHUFFLE_ENABLED_KEY, shuffleEnabled).apply()
            availableController.shuffleModeEnabled = shuffleEnabled
        }
    }

    fun cycleRepeatMode() {
        controller?.let { availableController ->
            val repeatMode = when (availableController.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
                Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
                else -> Player.REPEAT_MODE_OFF
            }
            playbackPreferences.edit().putInt(REPEAT_MODE_KEY, repeatMode).apply()
            availableController.repeatMode = repeatMode
        }
    }

    fun refreshProgress() {
        if (controller?.isPlaying == true) publishState()
    }

    private fun startPlayback(
        mediaController: MediaController,
        request: PlaybackRequest,
    ) {
        activeQueueId = request.queueId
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
            currentTrackIndex = availableController.currentMediaItemIndex,
            trackCount = availableController.mediaItemCount,
            activeQueueId = activeQueueId,
            isPlaying = availableController.isPlaying,
            positionMillis = availableController.currentPosition.coerceAtLeast(0L),
            durationMillis = availableController.duration.coerceAtLeast(0L),
            hasPrevious = availableController.hasPreviousMediaItem(),
            hasNext = availableController.hasNextMediaItem(),
            shuffleEnabled = availableController.shuffleModeEnabled,
            repeatMode = availableController.repeatMode,
        )
    }

    private fun restorePlaybackPreferences(mediaController: MediaController) {
        mediaController.shuffleModeEnabled = playbackPreferences.getBoolean(SHUFFLE_ENABLED_KEY, false)
        mediaController.repeatMode = playbackPreferences.getInt(
            REPEAT_MODE_KEY,
            Player.REPEAT_MODE_OFF,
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
        val queueId: String?,
    )

    private companion object {
        val DIRECT_EXECUTOR = Executor { command -> command.run() }

        const val PREFERENCES_NAME = "playback_preferences"
        const val SHUFFLE_ENABLED_KEY = "shuffle_enabled"
        const val REPEAT_MODE_KEY = "repeat_mode"
    }
}

data class PlaybackUiState(
    val currentMediaId: String? = null,
    val currentTrackIndex: Int = 0,
    val trackCount: Int = 0,
    val activeQueueId: String? = null,
    val isPlaying: Boolean = false,
    val positionMillis: Long = 0L,
    val durationMillis: Long = 0L,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
)
