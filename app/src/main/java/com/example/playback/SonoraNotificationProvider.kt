package com.example.playback

import android.content.Context
import android.os.Build
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.example.R
import com.google.common.collect.ImmutableList

/** Playback notification in the app's style: dot-matrix icon, charcoal or red accent, artist and album. */
@OptIn(UnstableApi::class)
class SonoraNotificationProvider(context: Context) : DefaultMediaNotificationProvider(context) {

    init {
        setSmallIcon(R.drawable.ic_stat_sonora)
    }

    override fun getNotificationContentText(metadata: MediaMetadata): CharSequence? =
        listOfNotNull(metadata.artist, metadata.albumTitle)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
            .ifEmpty { null }

    override fun addNotificationActions(
        mediaSession: MediaSession,
        mediaButtons: ImmutableList<CommandButton>,
        builder: NotificationCompat.Builder,
        actionFactory: MediaNotification.ActionFactory
    ): IntArray {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // The system player takes its background from the cover; this only tints the icon.
            builder.setColor(ACCENT_RED)
        } else {
            builder.setColor(CHARCOAL).setColorized(true)
        }
        return super.addNotificationActions(mediaSession, mediaButtons, builder, actionFactory)
    }

    private companion object {
        const val ACCENT_RED = 0xFFD71921.toInt()
        const val CHARCOAL = 0xFF1C1C1C.toInt()
    }
}
