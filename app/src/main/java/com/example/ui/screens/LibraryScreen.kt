package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TrackEntity
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.formatDuration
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
import com.example.ui.viewmodel.LibraryFilter
import com.example.ui.viewmodel.PlayerUiState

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
    val totalDurationMs = remember(uiState.allTracks) {
        uiState.allTracks.sumOf { it.durationMs }
    }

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
                top = 8.dp,
                bottom = bottomContentPadding.calculateBottomPadding() +
                    if (uiState.isSelectionMode) 80.dp else 16.dp
            )
        ) {
            // Editorial Masthead or Selection Mode Header
            item {
                if (uiState.isSelectionMode) {
                    SelectionModeHeader(
                        selectedCount = uiState.selectedTrackIds.size,
                        totalCount = uiState.filteredTracks.size,
                        onSelectAll = onSelectAllFiltered,
                        onCancel = onClearSelection
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SONORA · ${uiState.allTracks.size} ТРЕКОВ · ${formatDuration(totalDurationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Watched Folders button with live indicator dot
                                Box {
                                    IconButton(
                                        onClick = onOpenWatchedFoldersClick,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("watched_folders_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FolderOpen,
                                            contentDescription = "Локальные папки с музыкой",
                                            tint = if (uiState.watchedFolders.isNotEmpty()) SignalAccent else TextSecondary
                                        )
                                    }
                                    if (uiState.watchedFolders.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 10.dp, end = 10.dp)
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(SignalGreen)
                                        )
                                    }
                                }

                                // Batch Select mode button
                                IconButton(
                                    onClick = { onEnterSelectionMode(null) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("batch_select_mode_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Checklist,
                                        contentDescription = "Массовое редактирование",
                                        tint = TextSecondary
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        searchExpanded = !searchExpanded
                                        if (!searchExpanded) onSearchChange("")
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("toggle_search_button")
                                ) {
                                    Icon(
                                        imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                        contentDescription = if (searchExpanded) "Закрыть поиск" else "Поиск",
                                        tint = if (searchExpanded) SignalAccent else TextSecondary
                                    )
                                }

                                IconButton(
                                    onClick = onImportAudioClick,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("import_audio_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Добавить файлы",
                                        tint = TextPrimary
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Медиатека",
                            style = MaterialTheme.typography.displaySmall,
                            color = TextPrimary
                        )

                        AnimatedVisibility(visible = searchExpanded || uiState.searchQuery.isNotEmpty()) {
                            Column {
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(GraphiteCard)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (uiState.searchQuery.isEmpty()) {
                                            Text(
                                                text = "Название, исполнитель или альбом",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextMuted
                                            )
                                        }
                                        BasicTextField(
                                            value = uiState.searchQuery,
                                            onValueChange = onSearchChange,
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                                            cursorBrush = SolidColor(SignalAccent),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("library_search_input")
                                        )
                                    }
                                    if (uiState.searchQuery.isNotEmpty()) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Очистить",
                                            tint = TextSecondary,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable { onSearchChange("") }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val first = uiState.filteredTracks.firstOrNull() ?: uiState.allTracks.firstOrNull()
                                    if (first != null) onTrackClick(first)
                                },
                                enabled = uiState.allTracks.isNotEmpty(),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TextPrimary,
                                    contentColor = OledBlack
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("play_all_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Слушать", style = MaterialTheme.typography.labelLarge)
                            }

                            OutlinedButton(
                                onClick = onShuffleAllClick,
                                enabled = uiState.allTracks.isNotEmpty(),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.8.dp, HairlineBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = GraphiteCard,
                                    contentColor = TextPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("shuffle_all_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = null,
                                    tint = SignalAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Микс", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                    }
                }
            }

            // Architectural Underline Filter Strip
            item {
                Column {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(22.dp)
                    ) {
                        items(LibraryFilter.entries) { filter ->
                            val selected = uiState.selectedFilter == filter
                            Column(
                                modifier = Modifier
                                    .clickable { onFilterChange(filter) }
                                    .padding(top = 4.dp)
                                    .testTag("filter_chip_${filter.name.lowercase()}"),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) TextPrimary else TextMuted,
                                    modifier = Modifier.padding(bottom = 10.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .height(2.dp)
                                        .background(if (selected) SignalAccent else OledBlack)
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = HairlineSubtle)
                }
            }

            if (uiState.filteredTracks.isEmpty() && !uiState.isLoading) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (uiState.selectedFilter == LibraryFilter.FAVORITES) {
                                "Нет избранных треков"
                            } else {
                                "Ничего не найдено"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = if (uiState.selectedFilter == LibraryFilter.FAVORITES) {
                                "Отметьте понравившиеся треки, чтобы они появились в этом разделе."
                            } else {
                                "Выберите локальную папку или добавьте аудиофайлы со смартфона."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                items(uiState.filteredTracks, key = { it.id }) { track ->
                    val isCurrent = uiState.currentTrack?.id == track.id
                    val isSelected = track.id in uiState.selectedTrackIds
                    TrackRowItem(
                        track = track,
                        isCurrent = isCurrent,
                        isPlaying = isCurrent && uiState.playback.isPlaying,
                        isSelectionMode = uiState.isSelectionMode,
                        isSelected = isSelected,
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
                shape = RoundedCornerShape(10.dp),
                color = GraphiteElevated,
                border = BorderStroke(0.8.dp, HairlineBorder),
                shadowElevation = 14.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onOpenBatchEditorClick,
                        enabled = uiState.selectedTrackIds.isNotEmpty(),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TextPrimary,
                            contentColor = OledBlack
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_batch_editor_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Теги (${uiState.selectedTrackIds.size})")
                    }

                    IconButton(
                        onClick = onDeleteSelectedClick,
                        enabled = uiState.selectedTrackIds.isNotEmpty(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("batch_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Удалить выбранные",
                            tint = SignalAccent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionModeHeader(
    selectedCount: Int,
    totalCount: Int,
    onSelectAll: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianSurface)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cancel_selection_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Выйти из выбора",
                        tint = TextPrimary
                    )
                }
                Text(
                    text = "Выбрано: $selectedCount / $totalCount",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }

            TextButton(
                onClick = onSelectAll,
                modifier = Modifier.testTag("select_all_tracks_button")
            ) {
                Text("Выбрать все", color = SignalAccent)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrackRowItem(
    track: TrackEntity,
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                when {
                    isSelected -> GraphiteElevated.copy(alpha = 0.7f)
                    isCurrent -> GraphiteCard.copy(alpha = 0.55f)
                    else -> OledBlack
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("track_card_${track.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isSelectionMode) {
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                    contentDescription = if (isSelected) "Выбрано" else "Не выбрано",
                    tint = if (isSelected) SignalAccent else TextMuted,
                    modifier = Modifier.size(22.dp)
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
                        SignalEqIndicator(isPlaying = isPlaying)
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) SignalAccent else TextPrimary,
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
                        tint = if (track.isFavorite) SignalAccent else TextMuted,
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
                        containerColor = GraphiteElevated
                    ) {
                        DropdownMenuItem(
                            text = { Text("Редактировать теги ID3", color = TextPrimary) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = SignalAccent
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
                                text = { Text("Удалить", color = SignalAccent) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = SignalAccent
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

        HorizontalDivider(
            thickness = 0.5.dp,
            color = HairlineSubtle,
            modifier = Modifier.padding(start = 84.dp, end = 20.dp)
        )
    }
}

@Composable
private fun SignalEqIndicator(isPlaying: Boolean) {
    val transition = rememberInfiniteTransition(label = "signal_bars")
    val b1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(400), RepeatMode.Reverse),
        label = "b1"
    )
    val b2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(320), RepeatMode.Reverse),
        label = "b2"
    )
    val b3 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(460), RepeatMode.Reverse),
        label = "b3"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(16.dp)
    ) {
        listOf(
            if (isPlaying) b1 else 0.4f,
            if (isPlaying) b2 else 0.7f,
            if (isPlaying) b3 else 0.5f
        ).forEach { frac ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((16f * frac).dp)
                    .background(SignalAccent)
            )
        }
    }
}
