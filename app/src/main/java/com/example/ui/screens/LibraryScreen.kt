package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.example.ui.components.rememberWavePhase
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.OledBlack
import com.example.ui.theme.SignalAccent
import com.example.ui.theme.SignalAccentText
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.LibraryFilter
import com.example.ui.viewmodel.PlayerUiState
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun LibraryScreen(
    uiState: PlayerUiState,
    bottomContentPadding: PaddingValues,
    onSearchChange: (String) -> Unit,
    onFilterChange: (LibraryFilter) -> Unit,
    onImportAudioClick: () -> Unit,
    onOpenWatchedFoldersClick: () -> Unit,
    onShuffleAllClick: () -> Unit,
    onTrackClick: (TrackEntity) -> Unit,
    onToggleFavorite: (TrackEntity) -> Unit,
    onEditMetadataClick: (TrackEntity) -> Unit,
    onAddToPlaylistClick: (TrackEntity) -> Unit,
    onDeleteTrackClick: (TrackEntity) -> Unit,
    onEnterSelectionMode: (Long?) -> Unit,
    onToggleTrackSelection: (Long) -> Unit,
    onSelectAllFiltered: () -> Unit,
    onClearSelection: () -> Unit,
    onOpenBatchEditorClick: () -> Unit,
    onDeleteSelectedClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    val tracks = uiState.filteredTracks

    if (uiState.isSelectionMode) {
        BackHandler(onBack = onClearSelection)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomContentPadding.calculateBottomPadding() +
                    if (uiState.isSelectionMode) 96.dp else 16.dp
            )
        ) {
            item(key = "header") {
                if (uiState.isSelectionMode) {
                    SelectionModeHeader(
                        selectedCount = uiState.selectedTrackIds.size,
                        totalCount = tracks.size,
                        onSelectAll = onSelectAllFiltered,
                        onCancel = onClearSelection
                    )
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        LibraryActions(
                            hasWatchedFolders = uiState.watchedFolders.isNotEmpty(),
                            searchExpanded = searchExpanded,
                            onOpenWatchedFoldersClick = onOpenWatchedFoldersClick,
                            onSelectClick = { onEnterSelectionMode(null) },
                            onSearchClick = {
                                searchExpanded = !searchExpanded
                                if (!searchExpanded) onSearchChange("")
                            },
                            onImportAudioClick = onImportAudioClick
                        )
                        AnimatedVisibility(visible = searchExpanded || uiState.searchQuery.isNotEmpty()) {
                            SearchField(query = uiState.searchQuery, onSearchChange = onSearchChange)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        LibraryStats(
                            allTracks = uiState.allTracks,
                            onFavoritesClick = { onFilterChange(LibraryFilter.FAVORITES) }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RedPillButton(
                                text = "Слушать",
                                icon = Icons.Rounded.PlayArrow,
                                onClick = {
                                    val first = tracks.firstOrNull() ?: uiState.allTracks.firstOrNull()
                                    if (first != null) onTrackClick(first)
                                },
                                enabled = uiState.allTracks.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("play_all_button")
                            )
                            CircleIconButton(
                                icon = Icons.Rounded.Shuffle,
                                contentDescription = "Перемешать",
                                onClick = onShuffleAllClick,
                                enabled = uiState.allTracks.isNotEmpty(),
                                size = 52.dp,
                                modifier = Modifier.testTag("shuffle_all_button")
                            )
                        }
                    }
                }
            }

            item(key = "filters") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 16.dp, bottom = 12.dp)
                ) {
                    items(LibraryFilter.entries) { filter ->
                        FilterPill(
                            label = filter.label,
                            selected = uiState.selectedFilter == filter,
                            onClick = { onFilterChange(filter) },
                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (tracks.isEmpty() && !uiState.isLoading) {
                item(key = "empty") {
                    EmptyLibraryTile(isFavorites = uiState.selectedFilter == LibraryFilter.FAVORITES)
                }
            } else {
                itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                    val isCurrent = uiState.currentTrack?.id == track.id
                    TrackRowItem(
                        track = track,
                        shape = groupedRowShape(index, tracks.size),
                        isCurrent = isCurrent,
                        isPlaying = isCurrent && uiState.playback.isPlaying,
                        isSelectionMode = uiState.isSelectionMode,
                        isSelected = track.id in uiState.selectedTrackIds,
                        onClick = {
                            if (uiState.isSelectionMode) {
                                onToggleTrackSelection(track.id)
                            } else {
                                onTrackClick(track)
                            }
                        },
                        onLongClick = {
                            if (!uiState.isSelectionMode) {
                                onEnterSelectionMode(track.id)
                            } else {
                                onToggleTrackSelection(track.id)
                            }
                        },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onEditMetadata = { onEditMetadataClick(track) },
                        onAddToPlaylist = { onAddToPlaylistClick(track) },
                        onDeleteTrack = { onDeleteTrackClick(track) }
                    )
                }
            }
        }

        // Batch Action Floating Bar when Selection Mode is active
        AnimatedVisibility(
            visible = uiState.isSelectionMode,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 10.dp
                )
        ) {
            Surface(
                shape = CircleShape,
                color = GraphiteElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onOpenBatchEditorClick,
                        enabled = uiState.selectedTrackIds.isNotEmpty(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TextPrimary,
                            contentColor = OledBlack,
                            disabledContainerColor = GraphiteCard,
                            disabledContentColor = TextMuted
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("open_batch_editor_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Изменить теги (${uiState.selectedTrackIds.size})")
                    }

                    CircleIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "Удалить выбранные",
                        onClick = onDeleteSelectedClick,
                        enabled = uiState.selectedTrackIds.isNotEmpty(),
                        modifier = Modifier.testTag("batch_delete_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryActions(
    hasWatchedFolders: Boolean,
    searchExpanded: Boolean,
    onOpenWatchedFoldersClick: () -> Unit,
    onSelectClick: () -> Unit,
    onSearchClick: () -> Unit,
    onImportAudioClick: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CircleIconButton(
            icon = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
            contentDescription = if (searchExpanded) "Закрыть поиск" else "Поиск",
            onClick = onSearchClick,
            selected = searchExpanded,
            modifier = Modifier.testTag("toggle_search_button")
        )
        Box {
            CircleIconButton(
                icon = Icons.Rounded.FolderOpen,
                contentDescription = "Локальные папки с музыкой",
                onClick = onOpenWatchedFoldersClick,
                modifier = Modifier.testTag("watched_folders_button")
            )
            if (hasWatchedFolders) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(SignalGreen)
                )
            }
        }
        CircleIconButton(
            icon = Icons.Rounded.Checklist,
            contentDescription = "Выбрать несколько треков",
            onClick = onSelectClick,
            modifier = Modifier.testTag("batch_select_mode_button")
        )
        Spacer(modifier = Modifier.weight(1f))
        CircleIconButton(
            icon = Icons.Rounded.Add,
            contentDescription = "Добавить файлы",
            onClick = onImportAudioClick,
            modifier = Modifier.testTag("import_audio_button")
        )
    }
}

@Composable
private fun SearchField(query: String, onSearchChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(CircleShape)
            .background(GraphiteCard)
            .padding(start = 18.dp, end = 6.dp)
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = "Название, исполнитель или альбом",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onSearchChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                cursorBrush = SolidColor(SignalAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_search_input")
            )
        }
        if (query.isNotEmpty()) {
            CircleIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Очистить",
                onClick = { onSearchChange("") },
                size = 36.dp,
                iconSize = 18.dp,
                container = GraphiteElevated
            )
        }
    }
}

@Composable
private fun LibraryStats(allTracks: List<TrackEntity>, onFavoritesClick: () -> Unit) {
    val totalDurationMs = remember(allTracks) { allTracks.sumOf { it.durationMs } }
    val favorites = remember(allTracks) { allTracks.count { it.isFavorite } }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(TileGap)) {
        StatTile(
            title = "Треки",
            status = formatTotalDuration(totalDurationMs),
            value = allTracks.size,
            modifier = Modifier.weight(1f)
        )
        StatTile(
            title = "Избранное",
            status = if (favorites == 0) "Пока пусто" else "Показать",
            value = favorites,
            onClick = onFavoritesClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatTile(
    title: String,
    status: String,
    value: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    NothingTile(modifier = modifier, onClick = onClick) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Text(text = status, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Spacer(modifier = Modifier.height(14.dp))
        DotLabel(text = value.toString().padStart(2, '0'), color = TextPrimary, size = 48)
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        selected = selected,
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) TextPrimary else GraphiteCard,
        contentColor = if (selected) OledBlack else TextSecondary,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun EmptyLibraryTile(isFavorites: Boolean) {
    NothingTile(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
        Text(
            text = if (isFavorites) "Нет избранных треков" else "Ничего не найдено",
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isFavorites) {
                "Нажмите на сердце у трека, и он появится здесь."
            } else {
                "Выберите папку с музыкой или добавьте файлы кнопкой «+»."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}

@Composable
private fun SelectionModeHeader(
    selectedCount: Int,
    totalCount: Int,
    onSelectAll: () -> Unit,
    onCancel: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircleIconButton(
            icon = Icons.Rounded.Close,
            contentDescription = "Выйти из выбора",
            onClick = onCancel,
            modifier = Modifier.testTag("cancel_selection_button")
        )
        DotLabel(
            text = "Выбрано $selectedCount/$totalCount",
            color = TextPrimary,
            size = 20,
            modifier = Modifier.weight(1f)
        )
        FilterPill(
            label = "Выбрать все",
            selected = totalCount > 0 && selectedCount == totalCount,
            onClick = onSelectAll,
            modifier = Modifier.testTag("select_all_tracks_button")
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrackRowItem(
    track: TrackEntity,
    shape: Shape,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEditMetadata: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDeleteTrack: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = TileGap)
            .clip(shape)
            .background(if (isSelected || (isCurrent && !isSelectionMode)) GraphiteElevated else GraphiteCard)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("track_card_${track.id}")
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isSelectionMode) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (isSelected) "Выбрано" else "Не выбрано",
                tint = if (isSelected) TextPrimary else TextMuted,
                modifier = Modifier.size(24.dp)
            )
        }

        Box(modifier = Modifier.size(50.dp)) {
            AlbumArtwork(
                track = track,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxSize()
            )
            if (isCurrent && !isSelectionMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(OledBlack.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    PlayingIndicator(isPlaying = isPlaying)
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${track.artist} · ${track.formatLabel} · ${formatDuration(track.durationMs)}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (!isSelectionMode) {
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("favorite_button_${track.id}")
            ) {
                Icon(
                    imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (track.isFavorite) "Убрать из избранного" else "В избранное",
                    tint = if (track.isFavorite) TextPrimary else TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("track_menu_button_${track.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "Действия",
                        tint = TextMuted
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = RoundedCornerShape(20.dp),
                    containerColor = GraphiteElevated
                ) {
                    DropdownMenuItem(
                        text = { Text("Редактировать теги ID3", color = TextPrimary) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = TextPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onEditMetadata()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Добавить в плейлист", color = TextPrimary) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                contentDescription = null,
                                tint = TextPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onAddToPlaylist()
                        }
                    )
                    if (track.isDeviceTrack) {
                        DropdownMenuItem(
                            text = { Text("Удалить", color = SignalAccentText) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = SignalAccentText
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteTrack()
                            }
                        )
                    }
                }
            }
        }
    }
}

/** Three columns of dots that move while the track plays. */
@Composable
private fun PlayingIndicator(isPlaying: Boolean) {
    val wavePhase = if (isPlaying) rememberWavePhase(1200) else remember { mutableFloatStateOf(0f) }
    Canvas(modifier = Modifier.size(20.dp)) {
        val phase = wavePhase.value
        val step = size.width / 4
        for (column in 0 until 3) {
            val level = if (isPlaying) 0.5f + 0.5f * sin(phase + column * 2.1f) else 0f
            val lit = 1 + (level * 3f).roundToInt()
            for (row in 0 until lit) {
                drawCircle(
                    color = SignalAccentText,
                    radius = step * 0.36f,
                    center = Offset((column + 1f) * step, size.height - (row + 0.5f) * step)
                )
            }
        }
    }
}
