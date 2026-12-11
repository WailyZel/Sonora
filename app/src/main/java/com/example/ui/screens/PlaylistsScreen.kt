package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PlaylistWithTracks
import com.example.data.local.TrackEntity
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.formatDuration
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineSubtle
import com.example.ui.theme.OledBlack
import com.example.ui.theme.SignalAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistWithTracks>,
    currentTrackId: Long?,
    bottomContentPadding: PaddingValues,
    onCreatePlaylistClick: () -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onPlayTrackInPlaylist: (TrackEntity, List<TrackEntity>) -> Unit,
    onShufflePlaylist: (List<TrackEntity>) -> Unit,
    onRemoveTrackFromPlaylist: (Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPlaylistId by rememberSaveable { mutableStateOf<Long?>(null) }
    val selectedPlaylist = playlists.find { it.playlist.id == selectedPlaylistId }

    if (selectedPlaylist != null) {
        BackHandler { selectedPlaylistId = null }
        PlaylistDetailView(
            playlistWithTracks = selectedPlaylist,
            currentTrackId = currentTrackId,
            bottomContentPadding = bottomContentPadding,
            onBack = { selectedPlaylistId = null },
            onDeletePlaylist = {
                onDeletePlaylist(selectedPlaylist.playlist.id)
                selectedPlaylistId = null
            },
            onPlayAll = {
                val tracks = selectedPlaylist.tracks
                if (tracks.isNotEmpty()) {
                    onPlayTrackInPlaylist(tracks.first(), tracks)
                }
            },
            onShuffle = { onShufflePlaylist(selectedPlaylist.tracks) },
            onTrackClick = { track ->
                onPlayTrackInPlaylist(track, selectedPlaylist.tracks)
            },
            onRemoveTrack = { track ->
                onRemoveTrackFromPlaylist(selectedPlaylist.playlist.id, track.id)
            },
            modifier = modifier
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(OledBlack)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "КОЛЛЕКЦИИ · ${playlists.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Text(
                        text = "Плейлисты",
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary
                    )
                }

                OutlinedButton(
                    onClick = onCreatePlaylistClick,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, HairlineBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = GraphiteCard,
                        contentColor = TextPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("create_playlist_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = SignalAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Новый", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (playlists.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "Нет плейлистов",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Соберите треки под настроение — для дороги, работы или отдыха.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    contentPadding = PaddingValues(
                        bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(playlists, key = { it.playlist.id }) { item ->
                        PlaylistGalleryTile(
                            item = item,
                            onClick = { selectedPlaylistId = item.playlist.id }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistGalleryTile(
    item: PlaylistWithTracks,
    onClick: () -> Unit
) {
    val totalDurationMs = item.tracks.sumOf { it.durationMs }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("playlist_card_${item.playlist.id}")
    ) {
        PlaylistMosaicCover(
            tracks = item.tracks,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = item.playlist.name,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${item.tracks.size} треков · ${formatDuration(totalDurationMs)}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlaylistMosaicCover(
    tracks: List<TrackEntity>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(GraphiteCard),
        contentAlignment = Alignment.Center
    ) {
        when {
            tracks.isEmpty() -> {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = "Пустой плейлист",
                    tint = TextMuted,
                    modifier = Modifier.size(38.dp)
                )
            }
            tracks.size < 4 -> {
                AlbumArtwork(
                    track = tracks.first(),
                    shape = RoundedCornerShape(0.dp),
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f)) {
                        AlbumArtwork(
                            track = tracks[0],
                            shape = RoundedCornerShape(0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                        AlbumArtwork(
                            track = tracks[1],
                            shape = RoundedCornerShape(0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                    }
                    Row(modifier = Modifier.weight(1f)) {
                        AlbumArtwork(
                            track = tracks[2],
                            shape = RoundedCornerShape(0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                        AlbumArtwork(
                            track = tracks[3],
                            shape = RoundedCornerShape(0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistDetailView(
    playlistWithTracks: PlaylistWithTracks,
    currentTrackId: Long?,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onDeletePlaylist: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onTrackClick: (TrackEntity) -> Unit,
    onRemoveTrack: (TrackEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack),
        contentPadding = PaddingValues(
            top = 8.dp,
            bottom = bottomContentPadding.calculateBottomPadding() + 16.dp
        )
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("playlist_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Назад к плейлистам",
                        tint = TextPrimary
                    )
                }

                IconButton(
                    onClick = onDeletePlaylist,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_playlist_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Удалить плейлист",
                        tint = TextMuted
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PlaylistMosaicCover(
                    tracks = playlistWithTracks.tracks,
                    modifier = Modifier
                        .size(188.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = playlistWithTracks.playlist.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                if (playlistWithTracks.playlist.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = playlistWithTracks.playlist.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onPlayAll,
                        enabled = playlistWithTracks.tracks.isNotEmpty(),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TextPrimary,
                            contentColor = OledBlack
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("playlist_play_all_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Слушать")
                    }
                    OutlinedButton(
                        onClick = onShuffle,
                        enabled = playlistWithTracks.tracks.isNotEmpty(),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(0.8.dp, HairlineBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = GraphiteCard,
                            contentColor = TextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("playlist_shuffle_button")
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = SignalAccent)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Микс")
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
            HorizontalDivider(thickness = 0.5.dp, color = HairlineSubtle)
        }

        if (playlistWithTracks.tracks.isEmpty()) {
            item {
                Text(
                    text = "Плейлист пуст. Добавьте треки через меню «⋯» в медиатеке.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            items(playlistWithTracks.tracks, key = { it.id }) { track ->
                val isCurrent = track.id == currentTrackId
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTrackClick(track) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AlbumArtwork(
                            track = track,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.size(48.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCurrent) SignalAccent else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${track.artist} · ${formatDuration(track.durationMs)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onRemoveTrack(track) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RemoveCircleOutline,
                                contentDescription = "Убрать из плейлиста",
                                tint = TextMuted
                            )
                        }
                    }
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = HairlineSubtle,
                        modifier = Modifier.padding(start = 82.dp, end = 20.dp)
                    )
                }
            }
        }
    }
}
