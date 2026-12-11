package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.eqDataStore: DataStore<Preferences> by preferencesDataStore(name = "sonora_dsp_prefs")

data class DspSettings(
    val eqEnabled: Boolean = true,
    val presetIndex: Int = 1, // Default: S23 Ultra Studio
    val bandLevelsMb: List<Int> = listOf(200, 100, 0, 250, 350),
    val bassBoostStrength: Int = 350, // 0..1000
    val virtualizerStrength: Int = 400, // 0..1000
    val playbackSpeed: Float = 1.0f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = 0 // 0 = OFF, 1 = ALL, 2 = ONE
)

class EqPreferencesStore(private val context: Context) {

    private object Keys {
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val PRESET_INDEX = intPreferencesKey("preset_index")
        val BAND_LEVELS = stringPreferencesKey("band_levels_mb")
        val BASS_BOOST = intPreferencesKey("bass_boost_strength")
        val VIRTUALIZER = intPreferencesKey("virtualizer_strength")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = intPreferencesKey("repeat_mode")
    }

    val dspSettingsFlow: Flow<DspSettings> = context.eqDataStore.data.map { prefs ->
        val rawBands = prefs[Keys.BAND_LEVELS]
        val parsedBands = rawBands?.split(",")
            ?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.size == 5 }
            ?: listOf(200, 100, 0, 250, 350)

        DspSettings(
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: true,
            presetIndex = prefs[Keys.PRESET_INDEX] ?: 1,
            bandLevelsMb = parsedBands,
            bassBoostStrength = (prefs[Keys.BASS_BOOST] ?: 350).coerceIn(0, 1000),
            virtualizerStrength = (prefs[Keys.VIRTUALIZER] ?: 400).coerceIn(0, 1000),
            playbackSpeed = (prefs[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED] ?: false,
            repeatMode = (prefs[Keys.REPEAT_MODE] ?: 0).coerceIn(0, 2)
        )
    }

    suspend fun updateEqEnabled(enabled: Boolean) {
        context.eqDataStore.edit { it[Keys.EQ_ENABLED] = enabled }
    }

    suspend fun updatePreset(presetIndex: Int, bandLevelsMb: List<Int>) {
        context.eqDataStore.edit {
            it[Keys.PRESET_INDEX] = presetIndex
            it[Keys.BAND_LEVELS] = bandLevelsMb.joinToString(",")
        }
    }

    suspend fun updateBandLevels(bandLevelsMb: List<Int>) {
        context.eqDataStore.edit {
            it[Keys.PRESET_INDEX] = -1 // Custom
            it[Keys.BAND_LEVELS] = bandLevelsMb.joinToString(",")
        }
    }

    suspend fun updateBassBoost(strength: Int) {
        context.eqDataStore.edit { it[Keys.BASS_BOOST] = strength.coerceIn(0, 1000) }
    }

    suspend fun updateVirtualizer(strength: Int) {
        context.eqDataStore.edit { it[Keys.VIRTUALIZER] = strength.coerceIn(0, 1000) }
    }

    suspend fun updatePlaybackSpeed(speed: Float) {
        context.eqDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun updateShuffle(enabled: Boolean) {
        context.eqDataStore.edit { it[Keys.SHUFFLE_ENABLED] = enabled }
    }

    suspend fun updateRepeatMode(mode: Int) {
        context.eqDataStore.edit { it[Keys.REPEAT_MODE] = mode.coerceIn(0, 2) }
    }
}
