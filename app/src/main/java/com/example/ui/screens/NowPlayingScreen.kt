package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TrackEntity
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.CircleIconButton
import com.example.ui.components.CircleOption
import com.example.ui.components.DotLabel
import com.example.ui.components.DotMatrixArtwork
import com.example.ui.components.LiveSpectrumVisualizer
import com.example.ui.components.NothingTile
import com.example.ui.components.TileGap
import com.example.ui.components.TileShape
import com.example.ui.components.WaveformScrubber
import com.example.ui.components.formatDuration
import com.example.ui.components.formatSampleRate
import com.example.ui.components.groupedRowShape
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.OledBlack
import com.example.ui.theme.SignalAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.PlayerUiState

private enum class CenterView(val label: String, val testTag: String) {
    COVER("Обложка", "mode_cover_chip"),
    DOTS("Точки", "mode_dots_chip"),
    SPECTRUM("Спектр", "mode_spectrum_chip"),
    QUEUE("Очередь", "toggle_queue_button")
}

@Composable
fun NowPlayingScreen(
    uiState: PlayerUiState,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onEditMetadata: (TrackEntity) -> Unit,
    onAddToPlaylist: (TrackEntity) -> Unit,
    onOpenEqualizer: () -> Unit,
    onPlayQueueTrack: (TrackEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val track = uiState.currentTrack ?: return
    var centerView by rememberSaveable { mutableStateOf(CenterView.COVER) }

    val center: @Composable (Modifier) -> Unit = { centerModifier ->
        CenterStage(
            view = centerView,
            track = track,
            uiState = uiState,
            onPlayQueueTrack = onPlayQueueTrack,
            modifier = centerModifier
        )
    }
    val controls: @Composable () -> Unit = {
        TrackHeading(track, onAddToPlaylist, onToggleFavorite)
        Spacer(modifier = Modifier.height(12.dp))
        SeekSection(track, uiState, onSeekFraction)
        Spacer(modifier = Modifier.height(12.dp))
        TransportRow(uiState, onTogglePlayPause, onNext, onPrevious, onToggleShuffle, onCycleRepeat)
        Spacer(modifier = Modifier.height(16.dp))
        ViewSelector(selected = centerView, onSelect = { centerView = it })
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack)
            // Keeps taps on empty areas from reaching the screen below.
            .pointerInput(Unit) { detectTapGestures { } }
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isLandscape = maxWidth > maxHeight
        Column(
            modifier = Modifier
                .widthIn(max = if (isLandscape) 960.dp else 560.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            PlayerTopBar(
                onClose = onClose,
                onEditMetadata = { onEditMetadata(track) },
                onOpenEqualizer = onOpenEqualizer
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (isLandscape) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    center(Modifier.weight(0.8f).fillMaxHeight())
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) { controls() }
                }
            } else {
                center(Modifier.weight(1f).fillMaxWidth())
                Spacer(modifier = Modifier.height(16.dp))
                controls()
            }
        }
    }
}

@Composable
private fun PlayerTopBar(
    onClose: () -> Unit,
    onEditMetadata: () -> Unit,
    onOpenEqualizer: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CircleIconButton(
            icon = Icons.Rounded.KeyboardArrowDown,
            contentDescription = "Свернуть плеер",
            onClick = onClose,
            iconSize = 26.dp,
            modifier = Modifier.testTag("now_playing_close_button")
        )
        DotLabel(
            text = "Сейчас играет",
            size = 18,
            modifier = Modifier
                .weight(1f)
                .padding(start = 6.dp)
        )
        CircleIconButton(
            icon = Icons.Rounded.Edit,
            contentDescription = "Редактировать теги ID3",
            onClick = onEditMetadata,
            iconSize = 20.dp,
            modifier = Modifier.testTag("now_playing_edit_id3_button")
        )
        CircleIconButton(
            icon = Icons.Rounded.Tune,
            contentDescription = "Открыть эквалайзер",
            onClick = onOpenEqualizer,
            modifier = Modifier.testTag("now_playing_eq_button")
        )
    }
}

@Composable
private fun CenterStage(
    view: CenterView,
    track: TrackEntity,
    uiState: PlayerUiState,
    onPlayQueueTrack: (TrackEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val isPlaying = uiState.playback.isPlaying
    val artworkScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.94f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 240f),
        label = "artwork_scale"
    )

    if (view == CenterView.QUEUE) {
        QueueList(uiState.activeQueue, track.id, onPlayQueueTrack, modifier)
        return
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(modifier = Modifier.aspectRatio(1f)) {
            when (view) {
                CenterView.COVER -> AlbumArtwork(
                    track = track,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(artworkScale)
                )
                CenterView.DOTS -> DotMatrixArtwork(track = track, isPlaying = isPlaying)
                else -> LiveSpectrumVisualizer(
                    isPlaying = isPlaying,
                    bandLevelsMb = uiState.dspSettings.bandLevelsMb,
                    bassBoostStrength = uiState.dspSettings.bassBoostStrength
                )
            }
        }
    }
}

@Composable
private fun QueueList(
    queue: List<TrackEntity>,
    currentTrackId: Long,
    onPlayQueueTrack: (TrackEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentIndex = queue.indexOfFirst { it.id == currentTrackId }.coerceAtLeast(0)
    LazyColumn(
        state = rememberLazyListState(initialFirstVisibleItemIndex = currentIndex),
        verticalArrangement = Arrangement.spacedBy(TileGap),
        modifier = modifier.clip(TileShape)
    ) {
        itemsIndexed(queue, key = { _, item -> "q_${item.id}" }) { index, item ->
            val active = item.id == currentTrackId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(groupedRowShape(index, queue.size))
                    .background(if (active) GraphiteElevated else GraphiteCard)
                    .clickable { onPlayQueueTrack(item) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AlbumArtwork(
                    track = item,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(40.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.artist,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (active) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(SignalAccent)
                    )
                } else {
                    DotLabel(text = formatDuration(item.durationMs), color = TextMuted)
                }
            }
        }
    }
}

@Composable
private fun TrackHeading(
    track: TrackEntity,
    onAddToPlaylist: (TrackEntity) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOf(track.artist, track.album).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        CircleIconButton(
            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
            contentDescription = "Добавить в плейлист",
            onClick = { onAddToPlaylist(track) },
            modifier = Modifier.testTag("np_add_playlist_button")
        )
        CircleIconButton(
            icon = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (track.isFavorite) "Убрать из избранного" else "В избранное",
            onClick = { onToggleFavorite(track) },
            selected = track.isFavorite,
            modifier = Modifier.testTag("np_favorite_button")
        )
    }
}

@Composable
private fun SeekSection(track: TrackEntity, uiState: PlayerUiState, onSeekFraction: (Float) -> Unit) {
    val durationMs = uiState.playback.durationMs.takeIf { it > 0L } ?: track.durationMs
    val progress = if (durationMs > 0L) {
        (uiState.playback.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val amplitudes = remember(track.id, track.waveformCsv) { track.waveformAmplitudes() }

    WaveformScrubber(
        amplitudes = amplitudes,
        progress = progress,
        onSeekFraction = onSeekFraction
    )
    Spacer(modifier = Modifier.height(4.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        DotLabel(text = formatDuration(uiState.playback.positionMs), color = TextPrimary, size = 20)
        Text(
            text = "${track.formatLabel} · ${track.bitrateKbps} kbps · ${formatSampleRate(track.sampleRateHz)}",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        DotLabel(text = formatDuration(durationMs), size = 20)
    }
}

@Composable
private fun TransportRow(
    uiState: PlayerUiState,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit
) {
    val isPlaying = uiState.playback.isPlaying
    val repeatMode = uiState.dspSettings.repeatMode
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircleIconButton(
            icon = Icons.Rounded.Shuffle,
            contentDescription = if (uiState.dspSettings.shuffleEnabled) {
                "Перемешивание включено"
            } else {
                "Перемешивание выключено"
            },
            onClick = onToggleShuffle,
            selected = uiState.dspSettings.shuffleEnabled,
            modifier = Modifier.testTag("np_shuffle_button")
        )
        CircleIconButton(
            icon = Icons.Rounded.SkipPrevious,
            contentDescription = "Предыдущий трек",
            onClick = onPrevious,
            size = 60.dp,
            iconSize = 30.dp,
            modifier = Modifier.testTag("np_previous_button")
        )
        CircleIconButton(
            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "Пауза" else "Воспроизвести",
            onClick = onTogglePlayPause,
            selected = true,
            size = 76.dp,
            iconSize = 36.dp,
            modifier = Modifier.testTag("np_play_pause_button")
        )
        CircleIconButton(
            icon = Icons.Rounded.SkipNext,
            contentDescription = "Следующий трек",
            onClick = onNext,
            size = 60.dp,
            iconSize = 30.dp,
            modifier = Modifier.testTag("np_next_button")
        )
        CircleIconButton(
            icon = if (repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            contentDescription = when (repeatMode) {
                1 -> "Повтор всей очереди"
                2 -> "Повтор одного трека"
                else -> "Повтор выключен"
            },
            onClick = onCycleRepeat,
            selected = repeatMode != 0,
            modifier = Modifier.testTag("np_repeat_button")
        )
    }
}

@Composable
private fun ViewSelector(selected: CenterView, onSelect: (CenterView) -> Unit) {
    NothingTile(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            CenterView.entries.forEach { view ->
                CircleOption(
                    label = view.label,
                    selected = selected == view,
                    onClick = { onSelect(view) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag(view.testTag)
                ) {
                    Icon(
                        imageVector = when (view) {
                            CenterView.COVER -> Icons.Rounded.Album
                            CenterView.DOTS -> Icons.Rounded.Grain
                            CenterView.SPECTRUM -> Icons.Rounded.GraphicEq
                            CenterView.QUEUE -> Icons.AutoMirrored.Rounded.QueueMusic
                        },
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
