package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.DspHardwareInfo
import com.example.audio.EqPreset
import com.example.data.local.DspSettings
import com.example.ui.components.formatCountdown
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineSubtle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OledBlack
import com.example.ui.theme.SignalAccent
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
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
            top = 14.dp,
            bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
        )
    ) {
        // Editorial Masthead
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (dspHardware.isHardwareAttached && dspSettings.eqEnabled) {
                                        SignalGreen
                                    } else {
                                        TextMuted
                                    }
                                )
                        )
                        Text(
                            text = if (dspHardware.isHardwareAttached) {
                                "DSP АКТИВЕН"
                            } else {
                                "ОЖИДАНИЕ ПОТОКА"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }

                    Switch(
                        checked = dspSettings.eqEnabled,
                        onCheckedChange = onEqEnabledChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SignalAccent,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = GraphiteElevated,
                            uncheckedBorderColor = HairlineBorder
                        ),
                        modifier = Modifier.testTag("eq_master_switch")
                    )
                }

                Text(
                    text = "Звук",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Preset Strip
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(presets, key = { it.index }) { preset ->
                    val selected = dspSettings.presetIndex == preset.index
                    Surface(
                        onClick = { onSelectPreset(preset) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) TextPrimary else GraphiteCard,
                        border = BorderStroke(
                            width = 0.6.dp,
                            color = if (selected) TextPrimary else HairlineBorder
                        ),
                        modifier = Modifier.testTag("eq_preset_${preset.index}")
                    ) {
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) OledBlack else TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // Unified Hardware Fader Console
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(10.dp),
                color = ObsidianSurface,
                border = BorderStroke(0.8.dp, HairlineBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ПАРАМЕТРИЧЕСКАЯ КРИВАЯ (5 ПОЛОС)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Text(
                            text = if (dspSettings.presetIndex == -1) "CUSTOM" else "PRESET",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (dspSettings.eqEnabled) SignalAccent else TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    MasteringFaderConsole(
                        bandsMb = dspSettings.bandLevelsMb,
                        frequenciesHz = dspHardware.bandFrequenciesHz,
                        minMb = dspHardware.minBandMb,
                        maxMb = dspHardware.maxBandMb,
                        enabled = dspSettings.eqEnabled,
                        onBandChange = onBandLevelChange
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        // Precision Horizontal Calibration Bars (Bass Boost & 3D Virtualizer)
        item {
            HorizontalDivider(thickness = 0.5.dp, color = HairlineSubtle)

            CalibratedHorizontalControl(
                label = "Усиление баса",
                specLabel = "SUB-BASS",
                value = dspSettings.bassBoostStrength,
                enabled = dspSettings.eqEnabled,
                onValueChange = onBassBoostChange,
                tag = "bass_boost_slider"
            )

            HorizontalDivider(
                thickness = 0.5.dp,
                color = HairlineSubtle,
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            CalibratedHorizontalControl(
                label = "Пространство 3D",
                specLabel = "VIRTUALIZER",
                value = dspSettings.virtualizerStrength,
                enabled = dspSettings.eqEnabled,
                onValueChange = onVirtualizerChange,
                tag = "virtualizer_slider"
            )

            HorizontalDivider(thickness = 0.5.dp, color = HairlineSubtle)
            Spacer(modifier = Modifier.height(20.dp))
        }

        // Playback Speed Segmented Bar
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Скорость воспроизведения",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "${dspSettings.playbackSpeed}x",
                        style = MaterialTheme.typography.labelMedium,
                        color = SignalAccent
                    )
                }

                SegmentedOptionRow(
                    options = listOf(0.75f to "0.75x", 1.0f to "1.0x", 1.25f to "1.25x", 1.5f to "1.5x"),
                    isSelected = { kotlin.math.abs(dspSettings.playbackSpeed - it) < 0.05f },
                    onSelect = onPlaybackSpeedChange,
                    tagPrefix = "speed_chip"
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
        }

        // Sleep Timer Segmented Bar
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Таймер сна",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = sleepTimerRemainingSec?.let { formatCountdown(it) } ?: "ВЫКЛ",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (sleepTimerRemainingSec != null) SignalAccent else TextMuted
                    )
                }

                SegmentedOptionRow(
                    options = listOf(0 to "Выкл", 15 to "15 м", 30 to "30 м", 60 to "60 м"),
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
}

@Composable
private fun MasteringFaderConsole(
    bandsMb: List<Int>,
    frequenciesHz: List<Int>,
    minMb: Int,
    maxMb: Int,
    enabled: Boolean,
    onBandChange: (Int, Int) -> Unit
) {
    val lineColor = if (enabled) SignalAccent else TextMuted
    val capColor = if (enabled) TextPrimary else TextMuted
    val span = (maxMb - minMb).coerceAtLeast(1)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left dB ruler
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 12.dp, horizontal = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text("+15", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text("  0", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text("-15", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }

            Spacer(modifier = Modifier.width(6.dp))

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                // Calibrated reference grid + cubic frequency curve
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val padV = 16.dp.toPx()
                    val usableH = h - padV * 2f

                    // +15, 0, -15 horizontal grid rules
                    listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                        val y = padV + usableH * frac
                        drawLine(
                            color = if (frac == 0.5f) HairlineBorder else HairlineSubtle,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = if (frac == 0.5f) 1.dp.toPx() else 0.5.dp.toPx()
                        )
                    }

                    val points = bandsMb.mapIndexed { idx, mb ->
                        val x = w * (idx + 0.5f) / bandsMb.size
                        val frac = ((mb - minMb).toFloat() / span).coerceIn(0f, 1f)
                        val y = h - padV - frac * usableH
                        Offset(x, y)
                    }

                    if (points.size >= 2) {
                        val path = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 0 until points.lastIndex) {
                                val p0 = points[i]
                                val p1 = points[i + 1]
                                val midX = (p0.x + p1.x) / 2f
                                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                            }
                        }

                        val fillPath = Path().apply {
                            addPath(path)
                            lineTo(points.last().x, h - padV)
                            lineTo(points.first().x, h - padV)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            color = lineColor.copy(alpha = 0.08f)
                        )
                        drawPath(
                            path = path,
                            color = lineColor,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // 5 Precision Hardware Fader Rails
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    bandsMb.forEachIndexed { index, mb ->
                        val frac = ((mb - minMb).toFloat() / span).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("eq_band_fader_$index")
                                .pointerInput(enabled, minMb, maxMb) {
                                    detectTapGestures { offset ->
                                        if (!enabled) return@detectTapGestures
                                        val pad = 16.dp.toPx()
                                        val usable = (size.height - pad * 2f).coerceAtLeast(1f)
                                        val newFrac = (1f - (offset.y - pad) / usable).coerceIn(0f, 1f)
                                        onBandChange(index, (minMb + newFrac * span).roundToInt())
                                    }
                                }
                                .pointerInput(enabled, minMb, maxMb) {
                                    detectVerticalDragGestures { change, _ ->
                                        if (!enabled) return@detectVerticalDragGestures
                                        change.consume()
                                        val pad = 16.dp.toPx()
                                        val usable = (size.height - pad * 2f).coerceAtLeast(1f)
                                        val newFrac = (1f - (change.position.y - pad) / usable).coerceIn(0f, 1f)
                                        onBandChange(index, (minMb + newFrac * span).roundToInt())
                                    }
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val pad = 16.dp.toPx()
                                val usable = size.height - pad * 2f
                                val cx = size.width / 2f
                                val thumbY = size.height - pad - frac * usable

                                // Recessed fader slot
                                drawLine(
                                    color = HairlineBorder,
                                    start = Offset(cx, pad),
                                    end = Offset(cx, size.height - pad),
                                    strokeWidth = 2.5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )

                                // Machined hardware fader cap
                                val capW = 24.dp.toPx()
                                val capH = 10.dp.toPx()
                                drawRoundRect(
                                    color = capColor,
                                    topLeft = Offset(cx - capW / 2f, thumbY - capH / 2f),
                                    size = Size(capW, capH),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                )
                                // Center indicator line on cap
                                drawLine(
                                    color = if (enabled) SignalAccent else OledBlack,
                                    start = Offset(cx - capW / 2f + 4.dp.toPx(), thumbY),
                                    end = Offset(cx + capW / 2f - 4.dp.toPx(), thumbY),
                                    strokeWidth = 1.5.dp.toPx()
                                )
                            }
                        }
                    }
                }
            }
        }

        // Aligned dB & Frequency labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 34.dp)
        ) {
            bandsMb.forEachIndexed { index, mb ->
                val db = mb / 100f
                val dbText = if (db >= 0) String.format(java.util.Locale.US, "+%.1f", db)
                else String.format(java.util.Locale.US, "%.1f", db)
                val freq = frequenciesHz.getOrElse(index) { 1000 }
                val freqLabel = if (freq >= 1000) "${freq / 1000}k" else "$freq"

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = dbText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (enabled) TextPrimary else TextMuted
                    )
                    Text(
                        text = "$freqLabel Hz",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun CalibratedHorizontalControl(
    label: String,
    specLabel: String,
    value: Int,
    enabled: Boolean,
    onValueChange: (Int) -> Unit,
    tag: String
) {
    val pct = (value / 10f).roundToInt()
    val fraction = (value / 1000f).coerceIn(0f, 1f)
    val activeColor = if (enabled) SignalAccent else TextMuted

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = specLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.titleLarge,
                color = if (enabled) TextPrimary else TextMuted
            )
        }

        // Tactile 28-tick calibrated drag bar
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .testTag(tag)
                .pointerInput(enabled) {
                    detectTapGestures { offset ->
                        if (!enabled) return@detectTapGestures
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onValueChange((frac * 1000f).roundToInt())
                    }
                }
                .pointerInput(enabled) {
                    detectHorizontalDragGestures { change, _ ->
                        if (!enabled) return@detectHorizontalDragGestures
                        change.consume()
                        val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onValueChange((frac * 1000f).roundToInt())
                    }
                }
        ) {
            val tickCount = 28
            val slotW = size.width / tickCount
            val tickW = 2.5.dp.toPx()
            val activeTicks = (fraction * tickCount).roundToInt()

            for (i in 0 until tickCount) {
                val x = i * slotW + (slotW - tickW) / 2f
                val isMajor = i % 7 == 0
                val tickH = if (isMajor) size.height * 0.78f else size.height * 0.48f
                val top = (size.height - tickH) / 2f
                val lit = i < activeTicks

                drawRoundRect(
                    color = if (lit) activeColor else HairlineBorder,
                    topLeft = Offset(x, top),
                    size = Size(tickW, tickH),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun <T> SegmentedOptionRow(
    options: List<Pair<T, String>>,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit,
    tagPrefix: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(ObsidianSurface)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEach { (value, label) ->
            val selected = isSelected(value)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) GraphiteElevated else Color.Transparent)
                    .clickable { onSelect(value) }
                    .padding(vertical = 10.dp)
                    .testTag("${tagPrefix}_$value"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) TextPrimary else TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
