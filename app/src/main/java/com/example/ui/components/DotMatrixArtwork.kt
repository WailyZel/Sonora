package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.audio.DotCoverArt
import com.example.data.local.TrackEntity
import com.example.ui.theme.SignalAccent
import com.example.ui.theme.TextPrimary
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

/** Placeholder cover: a dot pattern unique to the track, the same one the system player shows. */
@Composable
fun DotCover(title: String, artist: String, modifier: Modifier = Modifier) {
    val grid = DotCoverArt.COVER_GRID
    val levels = remember(title, artist) { DotCoverArt.pattern(title, artist) }
    Canvas(modifier = modifier.fillMaxSize()) {
        val inset = size.minDimension * 0.1f
        val step = (size.minDimension - inset * 2f) / grid
        levels.forEachIndexed { i, level ->
            if (level > 0f) {
                val accent = i == DotCoverArt.accentIndex(grid)
                drawCircle(
                    color = if (accent) SignalAccent else TextPrimary,
                    radius = DotCoverArt.dotRadius(if (accent) 1f else level, step),
                    center = Offset(inset + (i % grid + 0.5f) * step, inset + (i / grid + 0.5f) * step)
                )
            }
        }
    }
}

/** The track's cover drawn with dots. While music plays, a slow wave runs from the centre. */
@Composable
fun DotMatrixArtwork(track: TrackEntity, isPlaying: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val grid = DotCoverArt.ARTWORK_GRID
    val levels by produceState<FloatArray?>(
        initialValue = null,
        track.id,
        track.artworkFilePath,
        track.artworkResName
    ) {
        value = DotCoverArt.sampleArtwork(context, track, grid)
            ?: DotCoverArt.pattern(track.title, track.artist, grid)
    }
    val wavePhase = if (isPlaying) rememberWavePhase() else remember { mutableFloatStateOf(0f) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = "Обложка трека ${track.title} из точек" }
    ) {
        val dots = levels ?: return@Canvas
        val step = size.minDimension / grid
        val center = (grid - 1) / 2f
        val phase = wavePhase.value
        for (i in dots.indices) {
            val column = i % grid
            val row = i / grid
            val wave = if (isPlaying) {
                0.86f + 0.14f * sin(hypot(column - center, row - center) * 0.55f - phase)
            } else {
                1f
            }
            // A faint dot stays where the cover is black, so the matrix itself is visible.
            val level = (dots[i] * wave).coerceAtLeast(0.03f)
            drawCircle(
                color = TextPrimary,
                radius = DotCoverArt.dotRadius(level, step),
                center = Offset((column + 0.5f) * step, (row + 0.5f) * step)
            )
        }
    }
}

/** Endless phase from 0 to 2π for wave animations. Use only while music plays. */
@Composable
fun rememberWavePhase(periodMs: Int = 2400): State<Float> =
    rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(periodMs, easing = LinearEasing)),
        label = "wave_phase"
    )
