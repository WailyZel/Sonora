package com.example.widget

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.SonoraAppContainer
import com.example.playback.SonoraPlaybackService
import com.example.playback.skipToNext
import com.example.playback.skipToPrevious
import com.example.playback.toMediaItem
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

enum class WidgetAction {
    TOGGLE_PLAY,
    NEXT,
    PREVIOUS,
    TOGGLE_FAVORITE;

    val intentAction: String = "com.example.widget.$name"

    companion object {
        fun of(intentAction: String?): WidgetAction? = entries.find { it.intentAction == intentAction }
    }
}

/** Runs a widget button. Works with the app closed: the playback service starts by itself. */
suspend fun performWidgetAction(context: Context, action: WidgetAction) {
    if (action == WidgetAction.TOGGLE_FAVORITE) {
        SonoraWidgets.currentTrack(context)?.let {
            SonoraAppContainer.get(context).musicRepository.toggleFavorite(it)
        }
        SonoraWidgets.refresh(context)
        return
    }

    withContext(Dispatchers.Main) {
        val token = SessionToken(context, ComponentName(context, SonoraPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        try {
            val controller = future.await()
            if (controller.mediaItemCount == 0) {
                startFromLibrary(context, controller, action)
            } else {
                control(controller, action)
            }
            if (controller.playWhenReady) {
                // Stay connected until sound starts: then the service holds itself in the foreground.
                withTimeoutOrNull(5000L) { while (!controller.isPlaying) delay(50L) }
                delay(300L)
            }
        } finally {
            MediaController.releaseFuture(future)
        }
    }
}

private fun control(player: Player, action: WidgetAction) {
    when (action) {
        WidgetAction.NEXT -> player.skipToNext()
        WidgetAction.PREVIOUS -> player.skipToPrevious()
        else -> if (player.playWhenReady && player.playbackState in ACTIVE_STATES) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_IDLE) player.prepare()
            if (player.playbackState == Player.STATE_ENDED) player.seekToDefaultPosition()
            player.play()
        }
    }
}

private val ACTIVE_STATES = listOf(Player.STATE_READY, Player.STATE_BUFFERING)

/** The queue is empty after a restart: play the whole library from the track on the widget. */
private suspend fun startFromLibrary(context: Context, player: Player, action: WidgetAction) {
    val tracks = SonoraAppContainer.get(context).musicRepository.allTracks.first()
    if (tracks.isEmpty()) return
    val shownId = SonoraWidgets.currentTrack(context)?.id
    val shown = tracks.indexOfFirst { it.id == shownId }.coerceAtLeast(0)
    val start = when (action) {
        WidgetAction.NEXT -> shown + 1
        WidgetAction.PREVIOUS -> shown - 1
        else -> shown
    }.mod(tracks.size)
    player.setMediaItems(tracks.map { it.toMediaItem(context) }, start, 0L)
    player.prepare()
    player.play()
}

private suspend fun <T> ListenableFuture<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addListener(
        {
            runCatching { get() }.fold(continuation::resume, continuation::resumeWithException)
        },
        MoreExecutors.directExecutor()
    )
}
