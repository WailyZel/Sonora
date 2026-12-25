package com.example.playback

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import com.example.data.local.TrackEntity

/** Next track; after the last one the queue starts again. */
fun Player.skipToNext() {
    if (hasNextMediaItem()) {
        seekToNextMediaItem()
    } else if (mediaItemCount > 0) {
        seekTo(0, 0L)
    }
}

/** Start of the track, or the previous track during the first three seconds. */
fun Player.skipToPrevious() {
    if (currentPosition > 3000L) {
        seekTo(0L)
    } else if (hasPreviousMediaItem()) {
        seekToPreviousMediaItem()
    } else if (mediaItemCount > 0) {
        seekTo(mediaItemCount - 1, 0L)
    }
}

/** The app stores repeat as 0 = off, 1 = all, 2 = one. */
fun exoRepeatMode(appRepeatMode: Int): Int = when (appRepeatMode) {
    1 -> Player.REPEAT_MODE_ALL
    2 -> Player.REPEAT_MODE_ONE
    else -> Player.REPEAT_MODE_OFF
}

fun TrackEntity.toMediaItem(context: Context): MediaItem {
    val artworkUri = when {
        !artworkFilePath.isNullOrBlank() -> Uri.parse("file://$artworkFilePath")
        !artworkResName.isNullOrBlank() -> {
            val resId = context.resources.getIdentifier(artworkResName, "drawable", context.packageName)
            if (resId != 0) {
                Uri.parse("android.resource://${context.packageName}/$resId")
            } else null
        }
        else -> null
    }

    val metadata = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist)
        .setAlbumTitle(album)
        .apply { artworkUri?.let { setArtworkUri(it) } }
        .build()

    return MediaItem.Builder()
        .setMediaId(uriString)
        .setUri(Uri.parse(uriString))
        .setMediaMetadata(metadata)
        .build()
}
