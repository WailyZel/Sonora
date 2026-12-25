package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.SignalAccent
import com.example.ui.theme.TextPrimary
import kotlin.math.abs
import kotlin.math.roundToInt

private const val SCRUBBER_COLUMNS = 48

@Composable
fun WaveformScrubber(
    amplitudes: List<Float>,
    progress: Float,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    // The gesture handlers outlive a track change, so they must call the newest callback.
    val currentOnSeek by rememberUpdatedState(onSeekFraction)
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(progress) }
    val displayProgress = if (isDragging) dragProgress else progress.coerceIn(0f, 1f)

    val bars = remember(amplitudes) {
        if (amplitudes.isEmpty()) List(56) { 0.45f } else amplitudes
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag("waveform_scrubber")
            .semantics {
                contentDescription = "Шкала перемотки трека"
                progressBarRangeInfo = ProgressBarRangeInfo(displayProgress, 0f..1f)
                setProgress { target ->
                    currentOnSeek(target.coerceIn(0f, 1f))
                    true
                }
            }
            .pointerInput(bars) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    currentOnSeek(fraction)
                }
            }
            .pointerInput(bars) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        dragProgress = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragProgress = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        currentOnSeek(dragProgress)
                        isDragging = false
                    },
                    onDragCancel = {
                        isDragging = false
                    }
                )
            }
    ) {
        val columns = SCRUBBER_COLUMNS
        val step = size.width / columns
        val rows = (size.height / step).toInt().coerceAtLeast(3).let { if (it % 2 == 0) it - 1 else it }
        val top = (size.height - rows * step) / 2f
        val radius = step * 0.33f
        val playheadColumn = (displayProgress * (columns - 1)).roundToInt()

        for (column in 0 until columns) {
            val amplitude = bars[column * bars.size / columns].coerceIn(0f, 1f)
            // Dots grow from the middle row, so the column height is always odd.
            val half = (amplitude * (rows / 2)).roundToInt()
            for (row in 0 until rows) {
                val isPlayhead = column == playheadColumn
                if (!isPlayhead && abs(row - rows / 2) > half) continue
                drawCircle(
                    color = when {
                        isPlayhead -> SignalAccent
                        column < playheadColumn -> TextPrimary
                        else -> HairlineBorder
                    },
                    radius = radius,
                    center = Offset((column + 0.5f) * step, top + (row + 0.5f) * step)
                )
            }
        }
    }
}
