package com.example.widget

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import com.example.audio.DotCoverArt
import kotlin.math.abs
import kotlin.math.roundToInt

/** Pictures for the widgets. RemoteViews can't draw, so dots are sent as bitmaps. */
object WidgetArt {

    private const val COLUMNS = 48
    private const val ROWS = 5
    private const val STEP = 14f

    private val INK = Color.rgb(0xF2, 0xF2, 0xF2)
    private val RED = Color.rgb(0xD7, 0x19, 0x21)
    private val DIM = Color.rgb(0x3A, 0x3A, 0x3A)

    fun playheadColumn(positionMs: Long, durationMs: Long): Int {
        if (durationMs <= 0L) return 0
        val progress = (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
        return (progress * (COLUMNS - 1)).roundToInt()
    }

    fun waveform(amplitudes: List<Float>, playhead: Int): Bitmap {
        val bitmap = Bitmap.createBitmap((COLUMNS * STEP).toInt(), (ROWS * STEP).toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (column in 0 until COLUMNS) {
            val amplitude = amplitudes.getOrElse(column * amplitudes.size / COLUMNS) { 0.4f }.coerceIn(0f, 1f)
            val half = (amplitude * (ROWS / 2)).roundToInt()
            paint.color = when {
                column == playhead -> RED
                column < playhead -> INK
                else -> DIM
            }
            for (row in 0 until ROWS) {
                if (column != playhead && abs(row - ROWS / 2) > half) continue
                canvas.drawCircle((column + 0.5f) * STEP, (row + 0.5f) * STEP, STEP * 0.36f, paint)
            }
        }
        return bitmap
    }

    fun dotMatrix(levels: FloatArray, grid: Int, step: Float = 12f): Bitmap {
        val side = (grid * step).toInt()
        val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK }
        levels.forEachIndexed { i, level ->
            canvas.drawCircle(
                (i % grid + 0.5f) * step,
                (i / grid + 0.5f) * step,
                DotCoverArt.dotRadius(level.coerceAtLeast(0.03f), step),
                paint
            )
        }
        return bitmap
    }

    fun roundCorners(source: Bitmap, radiusFraction: Float = 0.2f): Bitmap {
        val bitmap = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val radius = source.width * radiusFraction
        Canvas(bitmap).drawRoundRect(
            RectF(0f, 0f, source.width.toFloat(), source.height.toFloat()),
            radius,
            radius,
            paint
        )
        return bitmap
    }
}
