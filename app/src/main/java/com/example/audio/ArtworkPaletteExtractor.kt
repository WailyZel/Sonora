package com.example.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import com.example.data.local.TrackEntity
import com.example.ui.theme.GraphiteElevated
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ArtworkPaletteExtractor {

    suspend fun extractAmbientTint(context: Context, track: TrackEntity?): Color =
        withContext(Dispatchers.Default) {
            if (track == null) return@withContext GraphiteElevated

            val bitmap = loadScaledBitmap(context, track) ?: return@withContext GraphiteElevated
            try {
                var rSum = 0f
                var gSum = 0f
                var bSum = 0f
                var count = 0
                val w = bitmap.width
                val h = bitmap.height
                for (y in 0 until h step 3) {
                    for (x in 0 until w step 3) {
                        val pixel = bitmap.getPixel(x, y)
                        val r = ((pixel shr 16) and 0xFF) / 255f
                        val g = ((pixel shr 8) and 0xFF) / 255f
                        val b = (pixel and 0xFF) / 255f
                        val lum = 0.299f * r + 0.587f * g + 0.114f * b
                        if (lum > 0.12f) {
                            rSum += r
                            gSum += g
                            bSum += b
                            count++
                        }
                    }
                }
                if (count == 0) GraphiteElevated
                else Color(
                    red = (rSum / count).coerceIn(0.08f, 0.85f),
                    green = (gSum / count).coerceIn(0.08f, 0.85f),
                    blue = (bSum / count).coerceIn(0.08f, 0.85f),
                    alpha = 1f
                )
            } finally {
                bitmap.recycle()
            }
        }

    private fun loadScaledBitmap(context: Context, track: TrackEntity): Bitmap? {
        val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
        return when {
            !track.artworkFilePath.isNullOrBlank() -> {
                BitmapFactory.decodeFile(track.artworkFilePath, opts)
            }
            !track.artworkResName.isNullOrBlank() -> {
                val resId = context.resources.getIdentifier(
                    track.artworkResName,
                    "drawable",
                    context.packageName
                )
                if (resId != 0) BitmapFactory.decodeResource(context.resources, resId, opts) else null
            }
            else -> null
        }
    }
}
