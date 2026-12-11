package com.example.audio

import android.content.Context
import android.net.Uri
import com.example.data.local.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

object AudioSynthesisEngine {

    private const val SAMPLE_RATE = 22050
    private const val DURATION_SECONDS = 24

    private data class StudioSeed(
        val fileName: String,
        val title: String,
        val artist: String,
        val album: String,
        val artworkResName: String,
        val chordsHz: List<DoubleArray>,
        val arpNotesHz: DoubleArray,
        val bpm: Double,
        val warmth: Double
    )

    private val starterSeeds = listOf(
        StudioSeed(
            fileName = "midnight_horizon.wav",
            title = "Midnight Horizon",
            artist = "Sonora Acoustic Lab",
            album = "Obsidian Sessions",
            artworkResName = "img_album_midnight_horizon",
            chordsHz = listOf(
                doubleArrayOf(146.83, 220.00, 261.63, 329.63), // Dm9
                doubleArrayOf(116.54, 174.61, 220.00, 293.66), // Bbmaj7
                doubleArrayOf(130.81, 196.00, 246.94, 293.66), // C6/9
                doubleArrayOf(110.00, 164.81, 220.00, 261.63)  // Am7
            ),
            arpNotesHz = doubleArrayOf(587.33, 659.25, 523.25, 440.00, 523.25, 659.25),
            bpm = 96.0,
            warmth = 0.85
        ),
        StudioSeed(
            fileName = "amber_vinyl.wav",
            title = "Amber Vinyl",
            artist = "Klangwerk & Aura",
            album = "Analog Warmth",
            artworkResName = "img_album_amber_vinyl",
            chordsHz = listOf(
                doubleArrayOf(130.81, 196.00, 246.94, 329.63), // Cmaj7
                doubleArrayOf(110.00, 164.81, 196.00, 261.63), // Am7
                doubleArrayOf(174.61, 220.00, 261.63, 329.63), // Fmaj7
                doubleArrayOf(196.00, 246.94, 293.66, 349.23)  // G7
            ),
            arpNotesHz = doubleArrayOf(523.25, 493.88, 392.00, 440.00, 523.25, 659.25),
            bpm = 82.0,
            warmth = 1.0
        ),
        StudioSeed(
            fileName = "aurora_pulse.wav",
            title = "Aurora Pulse",
            artist = "Nora Vex",
            album = "Bioluminescent",
            artworkResName = "img_album_aurora_pulse",
            chordsHz = listOf(
                doubleArrayOf(164.81, 246.94, 293.66, 392.00), // Em7
                doubleArrayOf(130.81, 196.00, 246.94, 329.63), // Cmaj7
                doubleArrayOf(196.00, 246.94, 293.66, 369.99), // Gmaj7
                doubleArrayOf(146.83, 220.00, 293.66, 369.99)  // D6
            ),
            arpNotesHz = doubleArrayOf(659.25, 783.99, 587.33, 493.88, 587.33, 739.99),
            bpm = 108.0,
            warmth = 0.72
        ),
        StudioSeed(
            fileName = "titanium_echo.wav",
            title = "Titanium Echo",
            artist = "S23 Sound Collective",
            album = "Flagship Acoustics",
            artworkResName = "img_album_titanium_echo",
            chordsHz = listOf(
                doubleArrayOf(110.00, 164.81, 220.00, 329.63), // Am9
                doubleArrayOf(123.47, 185.00, 246.94, 293.66), // Bm7
                doubleArrayOf(130.81, 196.00, 261.63, 392.00), // Csus2
                doubleArrayOf(146.83, 220.00, 261.63, 329.63)  // Dm7
            ),
            arpNotesHz = doubleArrayOf(440.00, 523.25, 659.25, 587.33, 493.88, 440.00),
            bpm = 118.0,
            warmth = 0.65
        )
    )

    suspend fun ensureStarterTracks(context: Context): List<TrackEntity> = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "studio_tracks").apply { mkdirs() }
        starterSeeds.mapIndexed { index, seed ->
            val file = File(dir, seed.fileName)
            val waveform = if (!file.exists() || file.length() < 1024L) {
                synthesizeWavTrack(file, seed)
            } else {
                extractWaveformFromWav(file)
            }
            TrackEntity(
                uriString = Uri.fromFile(file).toString(),
                title = seed.title,
                artist = seed.artist,
                album = seed.album,
                durationMs = DURATION_SECONDS * 1000L,
                artworkResName = seed.artworkResName,
                artworkFilePath = null,
                formatLabel = "WAV",
                bitrateKbps = 352,
                sampleRateHz = SAMPLE_RATE,
                isFavorite = index == 0 || index == 2,
                playCount = 0,
                lastPlayedAt = 0L,
                addedAt = System.currentTimeMillis() - (index * 1000L),
                isDeviceTrack = false,
                waveformCsv = waveform.joinToString(",") { String.format(java.util.Locale.US, "%.2f", it) }
            )
        }
    }

    private fun synthesizeWavTrack(outputFile: File, seed: StudioSeed): List<Float> {
        val totalSamples = SAMPLE_RATE * DURATION_SECONDS
        val pcm = ShortArray(totalSamples)
        val chordCount = seed.chordsHz.size
        val samplesPerChord = totalSamples / chordCount
        val samplesPerBeat = (SAMPLE_RATE * 60.0 / seed.bpm).toInt().coerceAtLeast(1)
        val samplesPerStep = (samplesPerBeat / 2).coerceAtLeast(1)

        val twoPi = 2.0 * PI
        val bucketCount = 48
        val samplesPerBucket = (totalSamples / bucketCount).coerceAtLeast(1)
        val bucketPeaks = FloatArray(bucketCount)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val chordIdx = (i / samplesPerChord).coerceIn(0, chordCount - 1)
            val chordPos = (i % samplesPerChord).toDouble() / samplesPerChord
            val chord = seed.chordsHz[chordIdx]

            // Smooth crossfade envelope per chord
            val fadeIn = (chordPos * 6.0).coerceAtMost(1.0)
            val fadeOut = ((1.0 - chordPos) * 6.0).coerceAtMost(1.0)
            val padEnv = fadeIn * fadeOut

            // Warm multi-voice pad with gentle vibrato
            var padSample = 0.0
            for (v in chord.indices) {
                val freq = chord[v]
                val detune = 1.0 + 0.0025 * sin(twoPi * 0.35 * t + v)
                padSample += sin(twoPi * freq * detune * t) * 0.24
                padSample += sin(twoPi * freq * 2.0 * t) * (0.06 * seed.warmth)
            }
            padSample *= padEnv

            // Sub-bass root pulse synced to beat
            val beatPos = (i % samplesPerBeat).toDouble() / samplesPerBeat
            val bassEnv = exp(-beatPos * 3.2)
            val bassFreq = chord[0] * 0.5
            val subBass = sin(twoPi * bassFreq * t) * 0.34 * bassEnv

            // Soft crystalline arpeggio
            val stepIdx = (i / samplesPerStep) % seed.arpNotesHz.size
            val stepPos = (i % samplesPerStep).toDouble() / samplesPerStep
            val arpEnv = exp(-stepPos * 5.5) * (1.0 - exp(-stepPos * 60.0))
            val arpFreq = seed.arpNotesHz[stepIdx]
            val arp = (sin(twoPi * arpFreq * t) + 0.25 * sin(twoPi * arpFreq * 2.0 * t)) * 0.16 * arpEnv

            // Subtle soft kick on beats 0 and 2
            val kickBeatPos = (i % (samplesPerBeat * 2)).toDouble() / samplesPerBeat
            val kick = if (kickBeatPos < 0.25) {
                val kFreq = 46.0 + 90.0 * exp(-kickBeatPos * 28.0)
                sin(twoPi * kFreq * (kickBeatPos * 60.0 / seed.bpm)) * exp(-kickBeatPos * 14.0) * 0.22
            } else 0.0

            // Master fade in/out at track boundaries for click-free looping
            val masterFade = when {
                i < 1200 -> i / 1200.0
                i > totalSamples - 1200 -> (totalSamples - i) / 1200.0
                else -> 1.0
            }

            val mixed = ((padSample + subBass + arp + kick) * masterFade * 0.72).coerceIn(-0.98, 0.98)
            val sampleShort = (mixed * Short.MAX_VALUE).toInt().toShort()
            pcm[i] = sampleShort

            val bucket = (i / samplesPerBucket).coerceIn(0, bucketCount - 1)
            val absVal = abs(mixed).toFloat()
            if (absVal > bucketPeaks[bucket]) bucketPeaks[bucket] = absVal
        }

        writeWavFile(outputFile, pcm, SAMPLE_RATE)

        val maxPeak = bucketPeaks.maxOrNull()?.takeIf { it > 0.05f } ?: 1f
        return bucketPeaks.map { (it / maxPeak).coerceIn(0.18f, 1.0f) }
    }

    private fun extractWaveformFromWav(file: File): List<Float> {
        val bytes = file.readBytes()
        if (bytes.size <= 44) return List(48) { 0.45f }
        val dataSize = bytes.size - 44
        val totalSamples = dataSize / 2
        val bucketCount = 48
        val step = (totalSamples / bucketCount).coerceAtLeast(1)
        val buffer = ByteBuffer.wrap(bytes, 44, dataSize).order(ByteOrder.LITTLE_ENDIAN)
        val peaks = FloatArray(bucketCount)
        for (b in 0 until bucketCount) {
            var peak = 0f
            val baseSample = b * step
            val sampleStride = (step / 24).coerceAtLeast(1)
            var s = 0
            while (s < step && (baseSample + s) < totalSamples) {
                val sampleIdx = (baseSample + s) * 2
                if (sampleIdx + 1 < dataSize) {
                    val v = abs(buffer.getShort(44 + sampleIdx).toFloat() / Short.MAX_VALUE)
                    if (v > peak) peak = v
                }
                s += sampleStride
            }
            peaks[b] = peak
        }
        val maxPeak = peaks.maxOrNull()?.takeIf { it > 0.05f } ?: 1f
        return peaks.map { (it / maxPeak).coerceIn(0.18f, 1.0f) }
    }

    private fun writeWavFile(file: File, pcm: ShortArray, sampleRate: Int) {
        val dataByteCount = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataByteCount)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16) // PCM chunk size
            putShort(1.toShort()) // Audio format = PCM
            putShort(1.toShort()) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // Byte rate
            putShort(2.toShort()) // Block align
            putShort(16.toShort()) // Bits per sample
            put("data".toByteArray())
            putInt(dataByteCount)
        }
        FileOutputStream(file).use { out ->
            out.write(header.array())
            val dataBuf = ByteBuffer.allocate(dataByteCount).order(ByteOrder.LITTLE_ENDIAN)
            pcm.forEach { dataBuf.putShort(it) }
            out.write(dataBuf.array())
        }
    }
}
