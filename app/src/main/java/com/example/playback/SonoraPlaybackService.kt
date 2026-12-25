package com.example.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.os.PowerManager
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.R
import com.example.SonoraAppContainer
import com.example.data.local.TrackEntity
import com.example.data.repository.MusicRepository
import com.example.widget.SonoraWidgets
import com.example.widget.WidgetArt
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class SonoraPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val currentMediaId = MutableStateFlow<String?>(null)
    private val isPlaying = MutableStateFlow(false)
    private val shuffleEnabled = MutableStateFlow(false)
    private var currentTrack: TrackEntity? = null
    private lateinit var repository: MusicRepository

    override fun onCreate() {
        super.onCreate()

        val container = SonoraAppContainer.get(this)
        repository = container.musicRepository
        setMediaNotificationProvider(SonoraNotificationProvider(this))

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                container.dspAudioEffectsManager.attachToAudioSession(audioSessionId)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                currentMediaId.value = mediaItem?.mediaId
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                shuffleEnabled.value = shuffleModeEnabled
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying.value = playing
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                    serviceScope.launch { publishToWidgets(player) }
                }
            }
        })

        if (player.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
            container.dspAudioEffectsManager.attachToAudioSession(player.audioSessionId)
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val session = MediaSession.Builder(this, player)
            .setSessionActivity(pendingIntent)
            .setCallback(NotificationButtonsCallback())
            .setBitmapLoader(SonoraArtworkLoader(this))
            .setMediaButtonPreferences(notificationButtons(isFavorite = false, isShuffled = false))
            .build()
        mediaSession = session
        restoreSettings(player)
        keepNotificationButtonsUpdated(session)
        keepWidgetsUpdated(player)
    }

    /** The app does this too, but a widget can start playback while the app is closed. */
    private fun restoreSettings(player: Player) {
        serviceScope.launch {
            val settings = repository.dspSettings.first()
            SonoraAppContainer.get(this@SonoraPlaybackService).dspAudioEffectsManager.applySettings(settings)
            player.shuffleModeEnabled = settings.shuffleEnabled
            player.repeatMode = exoRepeatMode(settings.repeatMode)
            player.setPlaybackSpeed(settings.playbackSpeed)
        }
    }

    private fun keepWidgetsUpdated(player: Player) {
        serviceScope.launch {
            combine(repository.allTracks, currentMediaId, isPlaying) { tracks, mediaId, playing ->
                // Play statistics change often and are not on the widget.
                val track = tracks.find { it.uriString == mediaId }?.copy(playCount = 0, lastPlayedAt = 0L)
                Triple(track, mediaId, playing)
            }
                .distinctUntilChanged()
                .collect { publishToWidgets(player) }
        }
        serviceScope.launch {
            val powerManager = getSystemService(PowerManager::class.java)
            isPlaying.collectLatest { playing ->
                var shownColumn = -1
                while (playing) {
                    // One step of the dotted waveform is a few seconds, so redraw only when it moves.
                    val column = WidgetArt.playheadColumn(player.currentPosition, player.duration)
                    if (column != shownColumn && powerManager.isInteractive) {
                        shownColumn = column
                        publishToWidgets(player)
                    }
                    delay(1000L)
                }
            }
        }
    }

    private suspend fun publishToWidgets(player: Player) {
        SonoraWidgets.live = SonoraWidgets.Live(
            mediaId = player.currentMediaItem?.mediaId,
            isPlaying = player.isPlaying,
            positionMs = player.currentPosition,
            durationMs = player.duration
        )
        SonoraWidgets.refresh(this)
    }

    /** The heart and shuffle buttons follow changes made in the app, not only in the notification. */
    private fun keepNotificationButtonsUpdated(session: MediaSession) {
        serviceScope.launch {
            combine(repository.allTracks, currentMediaId, shuffleEnabled) { tracks, mediaId, shuffled ->
                tracks.find { it.uriString == mediaId } to shuffled
            }
                .map { (track, shuffled) ->
                    currentTrack = track
                    (track?.isFavorite == true) to shuffled
                }
                .distinctUntilChanged()
                .collect { (isFavorite, isShuffled) ->
                    session.setMediaButtonPreferences(notificationButtons(isFavorite, isShuffled))
                }
        }
    }

    private fun notificationButtons(isFavorite: Boolean, isShuffled: Boolean): ImmutableList<CommandButton> =
        ImmutableList.of(
            CommandButton.Builder(
                if (isFavorite) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED
            )
                .setCustomIconResId(if (isFavorite) R.drawable.ic_dot_heart_filled else R.drawable.ic_dot_heart)
                .setDisplayName(
                    getString(if (isFavorite) R.string.action_remove_favorite else R.string.action_add_favorite)
                )
                .setSessionCommand(TOGGLE_FAVORITE)
                .setSlots(CommandButton.SLOT_OVERFLOW)
                .build(),
            CommandButton.Builder(
                if (isShuffled) CommandButton.ICON_SHUFFLE_ON else CommandButton.ICON_SHUFFLE_OFF
            )
                .setCustomIconResId(if (isShuffled) R.drawable.ic_dot_shuffle_on else R.drawable.ic_dot_shuffle_off)
                .setDisplayName(
                    getString(if (isShuffled) R.string.action_shuffle_off else R.string.action_shuffle_on)
                )
                .setSessionCommand(TOGGLE_SHUFFLE)
                .setSlots(CommandButton.SLOT_OVERFLOW)
                .build()
        )

    private inner class NotificationButtonsCallback : MediaSession.Callback {

        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
            // The service is exported: only the system and this app may change the library.
            if (session.isMediaNotificationController(controller) ||
                controller.packageName == packageName ||
                controller.isTrusted
            ) {
                commands.add(TOGGLE_FAVORITE).add(TOGGLE_SHUFFLE)
            }
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(commands.build())
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            when (customCommand) {
                TOGGLE_FAVORITE -> currentTrack?.let { track ->
                    serviceScope.launch { repository.toggleFavorite(track) }
                }
                TOGGLE_SHUFFLE -> {
                    val enabled = !session.player.shuffleModeEnabled
                    session.player.shuffleModeEnabled = enabled
                    serviceScope.launch { repository.setShuffle(enabled) }
                }
                else -> return super.onCustomCommand(session, controller, customCommand, args)
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        SonoraWidgets.live = null
        SonoraWidgets.refreshInBackground(this)
        SonoraAppContainer.get(this).dspAudioEffectsManager.releaseEffects()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    private companion object {
        val TOGGLE_FAVORITE = SessionCommand("com.example.sonora.TOGGLE_FAVORITE", Bundle.EMPTY)
        val TOGGLE_SHUFFLE = SessionCommand("com.example.sonora.TOGGLE_SHUFFLE", Bundle.EMPTY)
    }
}
