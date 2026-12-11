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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.SignalAccent
import com.example.ui.theme.TextPrimary

@Composable
fun WaveformScrubber(
    amplitudes: List<Float>,
    progress: Float,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(progress) }
    val displayProgress = if (isDragging) dragProgress else progress.coerceIn(0f, 1f)

    val bars = remember(amplitudes) {
        if (amplitudes.isEmpty()) List(56) { 0.45f } else amplitudes
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .testTag("waveform_scrubber")
            .semantics {
                contentDescription = "Шкала перемотки трека"
            }
            .pointerInput(bars) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeekFraction(fraction)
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
                        onSeekFraction(dragProgress)
                        isDragging = false
                    },
                    onDragCancel = {
                        isDragging = false
                    }
                )
            }
    ) {
        val barCount = bars.size
        val totalWidth = size.width
        val height = size.height
        val slotWidth = totalWidth / barCount
        val barWidth = (slotWidth * 0.45f).coerceIn(1.5.dp.toPx(), 3.dp.toPx())
        val playheadX = displayProgress * totalWidth

        bars.forEachIndexed { index, rawAmp ->
            val x = index * slotWidth + (slotWidth - barWidth) / 2f
            val amp = rawAmp.coerceIn(0.14f, 1.0f)
            val barHeight = (amp * height * 0.84f).coerceAtLeast(4.dp.toPx())
            val top = (height - barHeight) / 2f
            val barProgress = (index + 0.5f) / barCount
            val isPlayed = barProgress <= displayProgress

            drawRoundRect(
                color = if (isPlayed) TextPrimary else HairlineBorder,
                topLeft = Offset(x, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }

        // Precision Signal Playhead Needle
        val needleX = playheadX.coerceIn(1.dp.toPx(), totalWidth - 1.dp.toPx())
        drawRoundRect(
            color = SignalAccent,
            topLeft = Offset(needleX - 1.dp.toPx(), 0f),
            size = Size(2.dp.toPx(), height),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        )
    }
}
