package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TrackEntity
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.LiveSpectrumVisualizer
import com.example.ui.components.LyricsPanel
import com.example.ui.components.WaveformScrubber
import com.example.ui.components.formatDuration
import com.example.ui.components.formatSampleRate
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineSubtle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OledBlack
import com.example.ui.theme.SignalAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.LyricsUiState
import com.example.ui.viewmodel.PlayerUiState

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
    lyricsState: LyricsUiState,
    onLoadLyrics: (track: TrackEntity, forceRefresh: Boolean) -> Unit,
    onSeekToMs: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val track = uiState.currentTrack ?: return
    val ambient by animateColorAsState(targetValue = uiState.ambientTint, label = "np_ambient")
    var showSpectrum by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }

    LaunchedEffect(track.id, showLyrics) {
        if (showLyrics) onLoadLyrics(track, false)
    }

    val durationMs = uiState.playback.durationMs.takeIf { it > 0L } ?: track.durationMs
    val progress = if (durationMs > 0L) {
        (uiState.playback.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val artworkScale by animateFloatAsState(
        targetValue = if (uiState.playback.isPlaying) 1.0f else 0.94f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 240f),
        label = "artwork_scale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack)
            .background(
                Brush.verticalGradient(
                    0.0f to ambient.copy(alpha = 0.22f),
                    0.50f to OledBlack,
                    1.0f to OledBlack
                )
            )
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Subtle drag handle
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(HairlineBorder)
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Свернуть плеер",
                        tint = TextPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = track.album.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onEditMetadata(track) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_edit_id3_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Редактировать теги ID3",
                            tint = TextSecondary
                        )
                    }

                    IconButton(
                        onClick = {
                            showLyrics = !showLyrics
                            if (showLyrics) showSpectrum = false
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_lyrics_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = if (showLyrics) "Скрыть текст песни" else "Показать текст песни",
                            tint = if (showLyrics) SignalAccent else TextSecondary
                        )
                    }

                    IconButton(
                        onClick = {
                            showSpectrum = !showSpectrum
                            if (showSpectrum) showLyrics = false
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag(if (showSpectrum) "mode_cover_chip" else "mode_spectrum_chip")
                    ) {
                        Icon(
                            imageVector = if (showSpectrum) Icons.Rounded.Album else Icons.Rounded.GraphicEq,
                            contentDescription = if (showSpectrum) "Показать обложку" else "Показать спектроанализатор",
                            tint = if (showSpectrum) SignalAccent else TextSecondary
                        )
                    }

                    IconButton(
                        onClick = onOpenEqualizer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_eq_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Открыть эквалайзер",
                            tint = TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.5f))

            // Centerpiece Cover or Studio RTA Analyzer
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                if (showLyrics) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, HairlineBorder),
                        color = ObsidianSurface,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LyricsPanel(
                            state = lyricsState,
                            positionMs = uiState.playback.positionMs,
                            onSeek = onSeekToMs,
                            onRetry = { onLoadLyrics(track, true) },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 18.dp)
                        )
                    }
                } else if (!showSpectrum) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = 28.dp,
                        color = GraphiteCard,
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(artworkScale)
                    ) {
                        AlbumArtwork(
                            track = track,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, HairlineBorder),
                        color = ObsidianSurface,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "RTA SPECTRUM · 48 BANDS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                                Text(
                                    text = "${track.formatLabel} ${formatSampleRate(track.sampleRateHz)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SignalAccent
                                )
                            }
                            Box(modifier = Modifier.weight(1f).padding(top = 12.dp)) {
                                LiveSpectrumVisualizer(
                                    isPlaying = uiState.playback.isPlaying,
                                    bandLevelsMb = uiState.dspSettings.bandLevelsMb,
                                    bassBoostStrength = uiState.dspSettings.bassBoostStrength
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.6f))

            // Track Info + Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { onAddToPlaylist(track) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("np_add_playlist_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = "Добавить в плейлист",
                        tint = TextSecondary
                    )
                }

                IconButton(
                    onClick = { onToggleFavorite(track) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("np_favorite_button")
                ) {
                    Icon(
                        imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (track.isFavorite) "Убрать из избранного" else "В избранное",
                        tint = if (track.isFavorite) SignalAccent else TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Precision Waveform Scrubber
            WaveformScrubber(
                amplitudes = track.waveformAmplitudes(),
                progress = progress,
                onSeekFraction = onSeekFraction
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatDuration(uiState.playback.positionMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = "${track.formatLabel} · ${track.bitrateKbps} kbps",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    text = formatDuration(durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("np_shuffle_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Перемешивание",
                        tint = if (uiState.dspSettings.shuffleEnabled) SignalAccent else TextMuted
                    )
                }

                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("np_previous_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Предыдущий трек",
                        tint = TextPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = TextPrimary,
                    modifier = Modifier
                        .size(68.dp)
                        .testTag("np_play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (uiState.playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (uiState.playback.isPlaying) "Пауза" else "Воспроизвести",
                            tint = OledBlack,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("np_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Следующий трек",
                        tint = TextPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }

                IconButton(
                    onClick = onCycleRepeat,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("np_repeat_button")
                ) {
                    val repeatMode = uiState.dspSettings.repeatMode
                    Icon(
                        imageVector = if (repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Режим повтора",
                        tint = if (repeatMode == 0) TextMuted else SignalAccent
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Minimal Up Next Queue Toggle
            HorizontalDivider(thickness = 0.5.dp, color = HairlineSubtle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showQueue = !showQueue }
                    .padding(vertical = 12.dp)
                    .testTag("toggle_queue_button"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Очередь (${uiState.activeQueue.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                }
                Text(
                    text = if (showQueue) "СКРЫТЬ" else "ПОКАЗАТЬ",
                    style = MaterialTheme.typography.labelSmall,
                    color = SignalAccent
                )
            }

            AnimatedVisibility(visible = showQueue) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                ) {
                    items(uiState.activeQueue, key = { "q_${it.id}" }) { qTrack ->
                        val active = qTrack.id == track.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlayQueueTrack(qTrack) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AlbumArtwork(
                                track = qTrack,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.size(36.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = qTrack.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (active) SignalAccent else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = qTrack.artist,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = formatDuration(qTrack.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}
