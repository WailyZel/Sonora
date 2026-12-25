package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.ui.theme.HairlineSubtle
import com.example.ui.theme.SignalAccent
import com.example.ui.theme.TextPrimary
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private const val COLUMNS = 24
private const val ROWS = 24

/** Animated dot-matrix equalizer. Its shape follows the equalizer bands and the bass boost. */
@Composable
fun LiveSpectrumVisualizer(
    isPlaying: Boolean,
    bandLevelsMb: List<Int>,
    bassBoostStrength: Int,
    modifier: Modifier = Modifier
) {
    val wavePhase = if (isPlaying) rememberWavePhase() else remember { mutableFloatStateOf(0f) }
    val activityScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.14f,
        animationSpec = spring(stiffness = 220f),
        label = "activity_scale"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = "Анимация спектра" }
    ) {
        val phase = wavePhase.value
        val stepX = size.width / COLUMNS
        val stepY = size.height / ROWS
        val radius = minOf(stepX, stepY) * 0.34f

        for (column in 0 until COLUMNS) {
            val band = (column * 5 / COLUMNS).coerceIn(0, 4)
            val eqBoost = 1f + bandLevelsMb.getOrElse(band) { 0 } / 3000f
            val bassFactor = if (column < 5) 1f + bassBoostStrength / 2400f else 1f
            // Whole multiples of the phase keep the loop seamless.
            val wave1 = abs(sin(phase * 2f + column * 0.74f))
            val wave2 = abs(sin(phase * 3f - column * 0.46f))
            val harmonic = 0.25f + 0.75f * (wave1 * 0.6f + wave2 * 0.4f)
            val level = (harmonic * eqBoost * bassFactor * activityScale * 0.8f).coerceIn(0.05f, 1f)
            val lit = (level * ROWS).roundToInt()

            for (row in 0 until ROWS) {
                val fromBottom = ROWS - 1 - row
                drawCircle(
                    color = when {
                        fromBottom >= lit -> HairlineSubtle
                        fromBottom == lit - 1 && isPlaying -> SignalAccent
                        else -> TextPrimary
                    },
                    radius = radius,
                    center = Offset((column + 0.5f) * stepX, (row + 0.5f) * stepY)
                )
            }
        }
    }
}
