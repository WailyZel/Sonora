package com.example.playback

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.session.CacheBitmapLoader
import com.example.audio.DotCoverArt
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors

/**
 * Artwork for the system media player. A track with no cover, or with a cover that can't be read,
 * gets a dot-matrix picture, so the notification never shows an empty placeholder.
 */
@OptIn(UnstableApi::class)
class SonoraArtworkLoader(context: Context) : BitmapLoader {

    // The cache goes inside: CacheBitmapLoader on the outside would skip loadBitmapFromMetadata below.
    private val delegate = CacheBitmapLoader(DataSourceBitmapLoader(context))
    private var lastDotCover: Pair<String, Bitmap>? = null

    override fun supportsMimeType(mimeType: String): Boolean = delegate.supportsMimeType(mimeType)

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> = delegate.decodeBitmap(data)

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> = delegate.loadBitmap(uri)

    override fun loadBitmapFromMetadata(metadata: MediaMetadata): ListenableFuture<Bitmap>? {
        // Nothing is playing yet: there is no track to draw a cover for.
        if (metadata.title == null && metadata.artworkUri == null && metadata.artworkData == null) return null
        val original = delegate.loadBitmapFromMetadata(metadata)
            ?: return Futures.immediateFuture(dotCover(metadata))
        return Futures.catching(
            original,
            Exception::class.java,
            { dotCover(metadata) },
            MoreExecutors.directExecutor()
        )
    }

    @Synchronized
    private fun dotCover(metadata: MediaMetadata): Bitmap {
        val title = metadata.title?.toString().orEmpty()
        val artist = metadata.artist?.toString().orEmpty()
        val key = "$title|$artist"
        lastDotCover?.let { (cachedKey, bitmap) -> if (cachedKey == key) return bitmap }
        return DotCoverArt.renderCover(title, artist).also { lastDotCover = key to it }
    }
}
