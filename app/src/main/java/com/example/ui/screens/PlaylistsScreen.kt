package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PlaylistWithTracks
import com.example.data.local.TrackEntity
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.CircleIconButton
import com.example.ui.components.DotLabel
import com.example.ui.components.NothingTile
import com.example.ui.components.RedPillButton
import com.example.ui.components.TileGap
import com.example.ui.components.formatDuration
import com.example.ui.components.formatTotalDuration
import com.example.ui.components.groupedRowShape
import com.example.ui.components.pluralTracks
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteElevated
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
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 150.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(TileGap),
            horizontalArrangement = Arrangement.spacedBy(TileGap),
            modifier = modifier
                .fillMaxSize()
                .background(OledBlack)
        ) {
            items(playlists, key = { it.playlist.id }) { item ->
                PlaylistTile(item = item, onClick = { selectedPlaylistId = item.playlist.id })
            }
            item(key = "create") {
                CreatePlaylistTile(onClick = onCreatePlaylistClick)
            }
            if (playlists.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = "Плейлистов пока нет. Соберите треки для дороги, работы или отдыха.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaylistTile(item: PlaylistWithTracks, onClick: () -> Unit) {
    NothingTile(
        onClick = onClick,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("playlist_card_${item.playlist.id}")
    ) {
        PlaylistMosaicCover(
            tracks = item.tracks,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        )
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                text = item.playlist.name,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${pluralTracks(item.tracks.size)} · ${formatTotalDuration(item.tracks.sumOf { it.durationMs })}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CreatePlaylistTile(onClick: () -> Unit) {
    NothingTile(
        onClick = onClick,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("create_playlist_button")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(GraphiteElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null, tint = TextPrimary)
            }
        }
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                text = "Новый плейлист",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Создать",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun PlaylistMosaicCover(
    tracks: List<TrackEntity>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(GraphiteElevated),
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
    val tracks = playlistWithTracks.tracks
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = bottomContentPadding.calculateBottomPadding() + 16.dp
        )
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                CircleIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Назад к плейлистам",
                    onClick = onBack,
                    modifier = Modifier.testTag("playlist_back_button")
                )
                CircleIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "Удалить плейлист",
                    onClick = onDeletePlaylist,
                    modifier = Modifier.testTag("delete_playlist_button")
                )
            }
        }

        item {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                PlaylistMosaicCover(
                    tracks = tracks,
                    modifier = Modifier
                        .size(200.dp)
                        .clip(RoundedCornerShape(24.dp))
                )
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = playlistWithTracks.playlist.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                if (playlistWithTracks.playlist.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = playlistWithTracks.playlist.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                DotLabel(
                    text = "${pluralTracks(tracks.size)} · ${formatTotalDuration(tracks.sumOf { it.durationMs })}"
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RedPillButton(
                        text = "Слушать",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = onPlayAll,
                        enabled = tracks.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("playlist_play_all_button")
                    )
                    CircleIconButton(
                        icon = Icons.Rounded.Shuffle,
                        contentDescription = "Перемешать",
                        onClick = onShuffle,
                        enabled = tracks.isNotEmpty(),
                        size = 52.dp,
                        modifier = Modifier.testTag("playlist_shuffle_button")
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }

        if (tracks.isEmpty()) {
            item {
                Text(
                    text = "Плейлист пуст. Добавьте треки через меню «⋯» в медиатеке.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(4.dp)
                )
            }
        } else {
            itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                PlaylistTrackRow(
                    track = track,
                    isCurrent = track.id == currentTrackId,
                    shape = groupedRowShape(index, tracks.size),
                    onClick = { onTrackClick(track) },
                    onRemove = { onRemoveTrack(track) }
                )
            }
        }
    }
}

@Composable
private fun PlaylistTrackRow(
    track: TrackEntity,
    isCurrent: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = TileGap)
            .clip(shape)
            .background(if (isCurrent) GraphiteElevated else GraphiteCard)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                color = TextPrimary,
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
        if (isCurrent) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(SignalAccent)
            )
        }
        IconButton(onClick = onRemove) {
            Icon(
                imageVector = Icons.Rounded.RemoveCircleOutline,
                contentDescription = "Убрать из плейлиста",
                tint = TextMuted
            )
        }
    }
}
