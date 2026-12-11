package com.example.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import com.example.data.local.DspSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EqPreset(
    val index: Int,
    val name: String,
    val bandsMb: List<Int>
)

data class DspHardwareInfo(
    val isHardwareAttached: Boolean = false,
    val bandFrequenciesHz: List<Int> = listOf(60, 230, 910, 3600, 14000),
    val minBandMb: Int = -1500,
    val maxBandMb: Int = 1500
)

class DspAudioEffectsManager {

    val presets = listOf(
        EqPreset(0, "Студия (Flat)", listOf(0, 0, 0, 0, 0)),
        EqPreset(1, "S23 Ultra Dolby", listOf(200, 100, 0, 250, 350)),
        EqPreset(2, "Глубокий бас", listOf(650, 400, 50, 100, 200)),
        EqPreset(3, "Электроника", listOf(500, 150, -100, 350, 550)),
        EqPreset(4, "Вокал", listOf(-150, 100, 450, 350, 150)),
        EqPreset(5, "Рок-сцена", listOf(450, 200, -150, 300, 500))
    )

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var currentSessionId: Int = 0
    private var lastSettings: DspSettings = DspSettings()

    private val _hardwareInfo = MutableStateFlow(DspHardwareInfo())
    val hardwareInfo: StateFlow<DspHardwareInfo> = _hardwareInfo.asStateFlow()

    @Synchronized
    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == currentSessionId) return
        releaseEffects()
        currentSessionId = audioSessionId

        try {
            val eq = Equalizer(0, audioSessionId)
            val bandsCount = eq.numberOfBands.toInt().coerceAtLeast(5)
            val range = eq.bandLevelRange
            val minMb = range.getOrElse(0) { -1500 }.toInt()
            val maxMb = range.getOrElse(1) { 1500 }.toInt()
            val freqs = (0 until minOf(5, bandsCount)).map { idx ->
                (eq.getCenterFreq(idx.toShort()) / 1000).coerceAtLeast(30)
            }
            equalizer = eq

            bassBoost = runCatching { BassBoost(0, audioSessionId) }.getOrNull()
            virtualizer = runCatching { Virtualizer(0, audioSessionId) }.getOrNull()

            _hardwareInfo.value = DspHardwareInfo(
                isHardwareAttached = true,
                bandFrequenciesHz = if (freqs.size == 5) freqs else listOf(60, 230, 910, 3600, 14000),
                minBandMb = minMb,
                maxBandMb = maxMb
            )
            applySettings(lastSettings)
        } catch (_: Throwable) {
            // Some virtual audio outputs disallow AudioEffect attachment; fall back gracefully
            _hardwareInfo.value = DspHardwareInfo(isHardwareAttached = false)
        }
    }

    @Synchronized
    fun applySettings(settings: DspSettings) {
        lastSettings = settings
        val hw = _hardwareInfo.value

        try {
            equalizer?.let { eq ->
                eq.enabled = settings.eqEnabled
                val count = minOf(eq.numberOfBands.toInt(), settings.bandLevelsMb.size)
                for (i in 0 until count) {
                    val clamped = settings.bandLevelsMb[i].coerceIn(hw.minBandMb, hw.maxBandMb)
                    eq.setBandLevel(i.toShort(), clamped.toShort())
                }
            }
        } catch (_: Throwable) {}

        try {
            bassBoost?.let { bb ->
                bb.enabled = settings.eqEnabled && settings.bassBoostStrength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(settings.bassBoostStrength.coerceIn(0, 1000).toShort())
                }
            }
        } catch (_: Throwable) {}

        try {
            virtualizer?.let { virt ->
                virt.enabled = settings.eqEnabled && settings.virtualizerStrength > 0
                if (virt.strengthSupported) {
                    virt.setStrength(settings.virtualizerStrength.coerceIn(0, 1000).toShort())
                }
            }
        } catch (_: Throwable) {}
    }

    @Synchronized
    fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        currentSessionId = 0
        _hardwareInfo.value = DspHardwareInfo(isHardwareAttached = false)
    }
}
