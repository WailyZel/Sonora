package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineSubtle
import com.example.ui.theme.SignalAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun LiveSpectrumVisualizer(
    isPlaying: Boolean,
    bandLevelsMb: List<Int>,
    bassBoostStrength: Int,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "rta_phase")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val activityScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.14f,
        animationSpec = spring(stiffness = 220f),
        label = "activity_scale"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = "Спектроанализатор реального времени" }
    ) {
        val barCount = 48
        val totalW = size.width
        val totalH = size.height
        val slotW = totalW / barCount
        val barW = (slotW * 0.48f).coerceAtLeast(2.dp.toPx())
        val baseY = totalH - 12.dp.toPx()

        // Studio reference grid lines (-12dB, -6dB, 0dB)
        listOf(0.25f, 0.50f, 0.75f).forEach { frac ->
            val y = baseY * frac
            drawLine(
                color = HairlineSubtle,
                start = Offset(0f, y),
                end = Offset(totalW, y),
                strokeWidth = 0.8.dp.toPx()
            )
        }
        drawLine(
            color = HairlineBorder,
            start = Offset(0f, baseY),
            end = Offset(totalW, baseY),
            strokeWidth = 1.dp.toPx()
        )

        for (i in 0 until barCount) {
            val bandIdx = (i * 5 / barCount).coerceIn(0, 4)
            val eqBoost = 1f + ((bandLevelsMb.getOrElse(bandIdx) { 0 }) / 3000f)
            val bassFactor = if (i < 9) 1f + (bassBoostStrength / 2400f) else 1f

            val wave1 = abs(sin(phase * 2f + i * 0.37f))
            val wave2 = abs(sin(phase * 3f - i * 0.23f))
            val harmonic = (0.32f + 0.68f * (wave1 * 0.62f + wave2 * 0.38f))
            val normalized = (harmonic * eqBoost * bassFactor * activityScale).coerceIn(0.06f, 0.96f)

            val barH = normalized * (baseY - 14.dp.toPx())
            val x = i * slotW + (slotW - barW) / 2f
            val topY = baseY - barH

            // Crisp studio column
            drawRect(
                color = if (normalized > 0.78f) SignalAccent else TextPrimary.copy(alpha = 0.85f),
                topLeft = Offset(x, topY),
                size = Size(barW, barH)
            )

            // Peak-hold micro cap above column
            val peakY = (topY - 6.dp.toPx()).coerceAtLeast(4.dp.toPx())
            drawRect(
                color = if (normalized > 0.78f) SignalAccent else TextSecondary,
                topLeft = Offset(x, peakY),
                size = Size(barW, 2.dp.toPx())
            )
        }
    }
}
