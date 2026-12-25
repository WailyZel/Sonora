package com.example.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.example.data.local.TrackEntity
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Square dot-matrix pictures. Every dot is a level from 0 (no dot) to 1 (full size), row by row. */
object DotCoverArt {

    const val COVER_GRID = 15
    const val ARTWORK_GRID = 40

    /** A pattern that is always the same for the same track, for tracks that have no cover. */
    fun pattern(title: String, artist: String, grid: Int = COVER_GRID): FloatArray {
        val hash = "$title|$artist".hashCode()
        val petals = 2 + (hash and 0x3)
        val rings = 2.2f + ((hash ushr 4) and 0x7) * 0.35f
        val phase = ((hash ushr 8) and 0xFF) / 255f * 2f * PI.toFloat()
        val twist = if ((hash ushr 16) and 1 == 0) 1f else -1f
        val center = (grid - 1) / 2f
        return FloatArray(grid * grid) { i ->
            val dx = (i % grid - center) / center
            val dy = (i / grid - center) / center
            val distance = sqrt(dx * dx + dy * dy)
            if (distance > 1.02f) {
                0f
            } else {
                val wave = sin(distance * rings * PI.toFloat() + twist * petals * atan2(dy, dx) + phase)
                (0.55f + 0.45f * wave).coerceIn(0.12f, 1f)
            }
        }
    }

    /** The real cover of the track as dot sizes, or null when the track has no readable cover. */
    suspend fun sampleArtwork(context: Context, track: TrackEntity, grid: Int = ARTWORK_GRID): FloatArray? =
        withContext(Dispatchers.IO) {
            val square = loadSquareCover(context, track, grid * 4) ?: return@withContext null
            val small = Bitmap.createScaledBitmap(square, grid, grid, true)
            val pixels = IntArray(grid * grid)
            small.getPixels(pixels, 0, grid, 0, 0, grid, grid)
            stretchContrast(
                FloatArray(pixels.size) { i ->
                    val p = pixels[i]
                    (0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)) / 255f
                }
            )
        }

    /** Dark covers would give almost invisible dots, so spread the levels over the full range. */
    fun stretchContrast(levels: FloatArray): FloatArray {
        val sorted = levels.sortedArray()
        val low = sorted[(sorted.size * 0.05f).toInt()]
        val high = sorted[(sorted.size * 0.97f).toInt()]
        val span = (high - low).coerceAtLeast(0.05f)
        return FloatArray(levels.size) { i -> ((levels[i] - low) / span).coerceIn(0f, 1f) }
    }

    /** Cover for the system player when the track has none of its own. */
    fun renderCover(title: String, artist: String, sizePx: Int = 640): Bitmap {
        val levels = pattern(title, artist)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(0x14, 0x14, 0x14))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val inset = sizePx * 0.1f
        val step = (sizePx - inset * 2f) / COVER_GRID
        levels.forEachIndexed { i, level ->
            if (level > 0f) {
                paint.color = if (i == accentIndex(COVER_GRID)) {
                    Color.rgb(0xD7, 0x19, 0x21)
                } else {
                    Color.rgb(0xF2, 0xF2, 0xF2)
                }
                canvas.drawCircle(
                    inset + (i % COVER_GRID + 0.5f) * step,
                    inset + (i / COVER_GRID + 0.5f) * step,
                    dotRadius(if (i == accentIndex(COVER_GRID)) 1f else level, step),
                    paint
                )
            }
        }
        return bitmap
    }

    fun accentIndex(grid: Int): Int = (grid / 2) * grid + grid / 2

    fun dotRadius(level: Float, step: Float): Float = step * 0.46f * sqrt(level)

    /** The middle square of the track's cover scaled to [sizePx], or null without a readable cover. */
    fun loadSquareCover(context: Context, track: TrackEntity, sizePx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        decodeArtwork(context, track, bounds)
        val shortSide = min(bounds.outWidth, bounds.outHeight)
        if (shortSide <= 0) return null

        var sampleSize = 1
        while (shortSide / (sampleSize * 2) >= sizePx) sampleSize *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inScaled = false
        }
        val source = decodeArtwork(context, track, options) ?: return null
        val side = min(source.width, source.height)
        val square = Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side)
        return Bitmap.createScaledBitmap(square, sizePx, sizePx, true)
    }

    private fun decodeArtwork(context: Context, track: TrackEntity, options: BitmapFactory.Options): Bitmap? {
        val filePath = track.artworkFilePath
        val resName = track.artworkResName
        return when {
            !filePath.isNullOrBlank() -> BitmapFactory.decodeFile(filePath, options)
            !resName.isNullOrBlank() -> {
                val resId = context.resources.getIdentifier(resName, "drawable", context.packageName)
                if (resId != 0) BitmapFactory.decodeResource(context.resources, resId, options) else null
            }
            else -> null
        }
    }
}
