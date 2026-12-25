package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import com.example.audio.DspHardwareInfo
import com.example.audio.EqPreset
import com.example.data.local.DspSettings
import com.example.ui.components.CircleOption
import com.example.ui.components.DotLabel
import com.example.ui.components.NothingTile
import com.example.ui.components.SegmentLevelBar
import com.example.ui.components.TileGap
import com.example.ui.components.formatCountdown
import com.example.ui.components.nothingSwitchColors
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.OledBlack
import com.example.ui.theme.SignalAccent
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.dotTextStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(
    dspSettings: DspSettings,
    dspHardware: DspHardwareInfo,
    presets: List<EqPreset>,
    sleepTimerRemainingSec: Int?,
    bottomContentPadding: PaddingValues,
    onEqEnabledChange: (Boolean) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onBandLevelChange: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onSleepTimerChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(TileGap)
    ) {
        item {
            EqualizerTile(
                dspSettings = dspSettings,
                dspHardware = dspHardware,
                presets = presets,
                onEqEnabledChange = onEqEnabledChange,
                onSelectPreset = onSelectPreset,
                onBandLevelChange = onBandLevelChange
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(TileGap)) {
                LevelTile(
                    title = "Бас",
                    value = dspSettings.bassBoostStrength,
                    enabled = dspSettings.eqEnabled,
                    onValueChange = onBassBoostChange,
                    sliderTag = "bass_boost_slider",
                    modifier = Modifier.weight(1f)
                )
                LevelTile(
                    title = "Звук 3D",
                    value = dspSettings.virtualizerStrength,
                    enabled = dspSettings.eqEnabled,
                    onValueChange = onVirtualizerChange,
                    sliderTag = "virtualizer_slider",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            OptionsTile(
                title = "Скорость",
                status = if (abs(dspSettings.playbackSpeed - 1f) < 0.05f) "Обычная" else "Изменена",
                options = listOf(
                    Option(0.75f, "0.75", "Медленно"),
                    Option(1.0f, "1.0", "Обычная"),
                    Option(1.25f, "1.25", "Быстрее"),
                    Option(1.5f, "1.5", "Быстро")
                ),
                isSelected = { abs(dspSettings.playbackSpeed - it) < 0.05f },
                onSelect = onPlaybackSpeedChange,
                tagPrefix = "speed_chip"
            )
        }

        item {
            OptionsTile(
                title = "Таймер сна",
                status = sleepTimerRemainingSec?.let { "Осталось ${formatCountdown(it)}" } ?: "Выключен",
                options = listOf(
                    Option(0, "–", "Выкл"),
                    Option(15, "15", "минут"),
                    Option(30, "30", "минут"),
                    Option(60, "60", "минут")
                ),
                isSelected = { mins ->
                    if (mins == 0) sleepTimerRemainingSec == null
                    else sleepTimerRemainingSec != null &&
                        sleepTimerRemainingSec in ((mins - 14) * 60)..(mins * 60)
                },
                onSelect = onSleepTimerChange,
                tagPrefix = "sleep_timer"
            )
        }
    }
}

@Composable
private fun EqualizerTile(
    dspSettings: DspSettings,
    dspHardware: DspHardwareInfo,
    presets: List<EqPreset>,
    onEqEnabledChange: (Boolean) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onBandLevelChange: (Int, Int) -> Unit
) {
    NothingTile(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Эквалайзер",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val active = dspHardware.isHardwareAttached && dspSettings.eqEnabled
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (active) SignalGreen else TextMuted)
                    )
                    Text(
                        text = when {
                            !dspSettings.eqEnabled -> "Выключен"
                            dspHardware.isHardwareAttached -> "Работает"
                            else -> "Включится с музыкой"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
            Switch(
                checked = dspSettings.eqEnabled,
                onCheckedChange = onEqEnabledChange,
                colors = nothingSwitchColors(),
                modifier = Modifier.testTag("eq_master_switch")
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            DotMatrixFaders(
                bandsMb = dspSettings.bandLevelsMb,
                frequenciesHz = dspHardware.bandFrequenciesHz,
                minMb = dspHardware.minBandMb,
                maxMb = dspHardware.maxBandMb,
                enabled = dspSettings.eqEnabled,
                onBandChange = onBandLevelChange
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(presets, key = { it.index }) { preset ->
                val selected = dspSettings.presetIndex == preset.index
                Surface(
                    selected = selected,
                    onClick = { onSelectPreset(preset) },
                    shape = CircleShape,
                    color = if (selected) TextPrimary else GraphiteElevated,
                    contentColor = if (selected) OledBlack else TextSecondary,
                    modifier = Modifier.testTag("eq_preset_${preset.index}")
                ) {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

private const val MATRIX_COLUMNS = 35
private const val MATRIX_ROWS = 17

/** Level between two bands, eased so the curve has no corners. [position] is measured in bands. */
private fun curveAt(levels: List<Float>, position: Float): Float {
    val clamped = position.coerceIn(0f, levels.lastIndex.toFloat())
    val left = clamped.toInt().coerceAtMost(levels.lastIndex)
    val right = (left + 1).coerceAtMost(levels.lastIndex)
    val t = clamped - left
    val eased = (1f - cos(t * PI.toFloat())) / 2f
    return levels[left] + (levels[right] - levels[left]) * eased
}

/** Five faders on a dot matrix. Dots between zero and the curve are lit. */
@Composable
private fun DotMatrixFaders(
    bandsMb: List<Int>,
    frequenciesHz: List<Int>,
    minMb: Int,
    maxMb: Int,
    enabled: Boolean,
    onBandChange: (Int, Int) -> Unit
) {
    val span = (maxMb - minMb).coerceAtLeast(1)
    val levels = bandsMb.map { ((it - minMb).toFloat() / span).coerceIn(0f, 1f) }
    val currentOnBandChange by rememberUpdatedState(onBandChange)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (levels.isEmpty()) return@Canvas
            val pad = FADER_PADDING.toPx()
            val usable = size.height - pad * 2f
            val stepX = size.width / MATRIX_COLUMNS
            val stepY = usable / (MATRIX_ROWS - 1)
            val radius = minOf(stepX, stepY) * 0.24f
            val zeroRow = ((1f - (-minMb).toFloat() / span) * (MATRIX_ROWS - 1)).roundToInt()

            for (column in 0 until MATRIX_COLUMNS) {
                val position = (column + 0.5f) / MATRIX_COLUMNS * levels.size - 0.5f
                val curveRow = ((1f - curveAt(levels, position)) * (MATRIX_ROWS - 1)).roundToInt()
                for (row in 0 until MATRIX_ROWS) {
                    val lit = row in minOf(curveRow, zeroRow)..maxOf(curveRow, zeroRow)
                    drawCircle(
                        color = when {
                            !lit -> HairlineBorder
                            enabled -> TextPrimary
                            else -> TextMuted
                        },
                        radius = if (lit) radius * 1.35f else radius,
                        center = Offset((column + 0.5f) * stepX, pad + row * stepY)
                    )
                }
            }

            levels.forEachIndexed { index, level ->
                val center = Offset(
                    x = size.width * (index + 0.5f) / levels.size,
                    y = pad + (1f - level) * usable
                )
                drawCircle(color = GraphiteCard, radius = 15.dp.toPx(), center = center)
                drawCircle(color = if (enabled) TextPrimary else TextMuted, radius = 12.dp.toPx(), center = center)
                drawCircle(color = if (enabled) SignalAccent else GraphiteCard, radius = 3.dp.toPx(), center = center)
            }
        }

        Row(modifier = Modifier.fillMaxSize()) {
            bandsMb.forEachIndexed { index, mb ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("eq_band_fader_$index")
                        .semantics {
                            contentDescription = "Полоса ${frequencyLabel(frequenciesHz.getOrElse(index) { 1000 })} Гц"
                            progressBarRangeInfo =
                                ProgressBarRangeInfo(mb / 100f, (minMb / 100f)..(maxMb / 100f))
                            if (enabled) {
                                setProgress { target ->
                                    currentOnBandChange(index, (target * 100f).roundToInt().coerceIn(minMb, maxMb))
                                    true
                                }
                            }
                        }
                        .pointerInput(enabled, minMb, maxMb) {
                            if (!enabled) return@pointerInput
                            detectTapGestures { offset ->
                                val pad = FADER_PADDING.toPx()
                                val usable = (size.height - pad * 2f).coerceAtLeast(1f)
                                val fraction = (1f - (offset.y - pad) / usable).coerceIn(0f, 1f)
                                currentOnBandChange(index, (minMb + fraction * span).roundToInt())
                            }
                        }
                        .pointerInput(enabled, minMb, maxMb) {
                            if (!enabled) return@pointerInput
                            detectVerticalDragGestures { change, _ ->
                                change.consume()
                                val pad = FADER_PADDING.toPx()
                                val usable = (size.height - pad * 2f).coerceAtLeast(1f)
                                val fraction = (1f - (change.position.y - pad) / usable).coerceIn(0f, 1f)
                                currentOnBandChange(index, (minMb + fraction * span).roundToInt())
                            }
                        }
                )
            }
        }
    }

    Row(modifier = Modifier.fillMaxWidth()) {
        bandsMb.forEachIndexed { index, mb ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DotLabel(
                    text = if (mb == 0) "0" else String.format(Locale.US, "%+.1f", mb / 100f),
                    color = if (enabled) TextPrimary else TextMuted,
                    size = 18
                )
                Text(
                    text = "${frequencyLabel(frequenciesHz.getOrElse(index) { 1000 })} Гц",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}

private val FADER_PADDING = 16.dp

private fun frequencyLabel(hz: Int): String = if (hz >= 1000) "${hz / 1000}k" else "$hz"

@Composable
private fun LevelTile(
    title: String,
    value: Int,
    enabled: Boolean,
    onValueChange: (Int) -> Unit,
    sliderTag: String,
    modifier: Modifier = Modifier
) {
    val percent = (value / 10f).roundToInt()
    NothingTile(modifier = modifier) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Text(
            text = when {
                !enabled -> "Выключено"
                percent == 0 -> "Без усиления"
                else -> "Включено"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))
        DotLabel(text = "$percent%", color = if (enabled) TextPrimary else TextMuted, size = 36)
        SegmentLevelBar(
            fraction = (value / 1000f).coerceIn(0f, 1f),
            enabled = enabled,
            label = title,
            onFractionChange = { onValueChange((it * 1000f).roundToInt()) },
            modifier = Modifier.testTag(sliderTag)
        )
    }
}

private data class Option<T>(val value: T, val dots: String, val caption: String)

@Composable
private fun <T> OptionsTile(
    title: String,
    status: String,
    options: List<Option<T>>,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit,
    tagPrefix: String
) {
    NothingTile(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(text = status, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            options.forEach { option ->
                CircleOption(
                    label = option.caption,
                    selected = isSelected(option.value),
                    onClick = { onSelect(option.value) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${tagPrefix}_${option.value}")
                ) {
                    Text(text = option.dots, style = dotTextStyle(22), color = LocalContentColor.current)
                }
            }
        }
    }
}
