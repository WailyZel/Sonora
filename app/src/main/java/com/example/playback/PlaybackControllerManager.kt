package com.example.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.TrackEntity
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackSnapshot(
    val isConnected: Boolean = false,
    val isPlaying: Boolean = false,
    val currentMediaId: String? = null,
    val currentIndex: Int = -1,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val playbackSpeed: Float = 1.0f
)

class PlaybackControllerManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onTrackTransition: (String) -> Unit
) {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null

    private val _snapshot = MutableStateFlow(PlaybackSnapshot())
    val snapshot: StateFlow<PlaybackSnapshot> = _snapshot.asStateFlow()

    private var pendingQueue: List<TrackEntity>? = null
    private var pendingStartIndex: Int = 0
    private var pendingAutoPlay: Boolean = false

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updateFromPlayer()
            if (isPlaying) startProgressPolling() else stopProgressPolling()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            updateFromPlayer()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            updateFromPlayer()
            mediaItem?.mediaId?.let(onTrackTransition)
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            updateFromPlayer()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            updateFromPlayer()
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(
            context,
            ComponentName(context, SonoraPlaybackService::class.java)
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    updateFromPlayer()
                    if (controller.isPlaying) startProgressPolling()
                    pendingQueue?.let { queue ->
                        playQueue(queue, pendingStartIndex, pendingAutoPlay)
                        pendingQueue = null
                    }
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun disconnect() {
        stopProgressPolling()
        mediaController?.removeListener(playerListener)
        mediaController = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
    }

    fun playQueue(tracks: List<TrackEntity>, startIndex: Int, autoPlay: Boolean = true) {
        if (tracks.isEmpty()) return
        val controller = mediaController
        if (controller == null) {
            pendingQueue = tracks
            pendingStartIndex = startIndex
            pendingAutoPlay = autoPlay
            connect()
            return
        }

        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val mediaItems = tracks.map { track -> track.toMediaItem(context) }
        controller.setMediaItems(mediaItems, safeIndex, 0L)
        controller.prepare()
        if (autoPlay) {
            controller.play()
        }
        updateFromPlayer()
        onTrackTransition(tracks[safeIndex].uriString)
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_IDLE) {
                controller.prepare()
            }
            controller.play()
        }
    }

    fun pause() {
        mediaController?.pause()
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val clamped = positionMs.coerceAtLeast(0L)
        controller.seekTo(clamped)
        _snapshot.update { it.copy(positionMs = clamped) }
    }

    fun seekToNext() {
        mediaController?.skipToNext()
    }

    fun seekToPrevious() {
        mediaController?.skipToPrevious()
    }

    fun setShuffleEnabled(enabled: Boolean) {
        mediaController?.shuffleModeEnabled = enabled
        _snapshot.update { it.copy(shuffleEnabled = enabled) }
    }

    fun setRepeatMode(appRepeatMode: Int) {
        val exoMode = exoRepeatMode(appRepeatMode)
        mediaController?.repeatMode = exoMode
        _snapshot.update { it.copy(repeatMode = exoMode) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val safeSpeed = speed.coerceIn(0.5f, 2.0f)
        mediaController?.setPlaybackSpeed(safeSpeed)
        _snapshot.update { it.copy(playbackSpeed = safeSpeed) }
    }

    private fun updateFromPlayer() {
        val controller = mediaController ?: return
        val duration = controller.duration.takeIf { it > 0L } ?: 0L
        _snapshot.update {
            it.copy(
                isConnected = true,
                isPlaying = controller.isPlaying,
                currentMediaId = controller.currentMediaItem?.mediaId,
                currentIndex = controller.currentMediaItemIndex,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode,
                playbackSpeed = controller.playbackParameters.speed
            )
        }
    }

    private fun startProgressPolling() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val duration = controller.duration.takeIf { it > 0L } ?: 0L
                    _snapshot.update {
                        it.copy(
                            positionMs = controller.currentPosition.coerceAtLeast(0L),
                            durationMs = if (duration > 0L) duration else it.durationMs
                        )
                    }
                }
                delay(200L)
            }
        }
    }

    private fun stopProgressPolling() {
        progressJob?.cancel()
        progressJob = null
    }
}
