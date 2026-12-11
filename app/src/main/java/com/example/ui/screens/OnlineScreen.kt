package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.online.JamendoApi
import com.example.data.online.OnlineCatalogRequest
import com.example.data.online.OnlineTrack
import com.example.ui.components.formatDuration
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.HairlineSubtle
import com.example.ui.theme.OledBlack
import com.example.ui.theme.SignalAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.OnlineUiState

/** Online catalog: search, popular tracks and genres from Jamendo. */
@Composable
fun OnlineScreen(
    state: OnlineUiState,
    currentStreamUri: String?,
    isPlaying: Boolean,
    favoriteStreamUris: Set<String>,
    bottomContentPadding: PaddingValues,
    onOpened: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onSelectRequest: (OnlineCatalogRequest) -> Unit,
    onLoadMore: () -> Unit,
    onTrackClick: (OnlineTrack) -> Unit,
    onToggleFavorite: (OnlineTrack) -> Unit,
    onAddToPlaylist: (OnlineTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) { onOpened() }
    val focusManager = LocalFocusManager.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack)
            .testTag("online_screen"),
        contentPadding = PaddingValues(top = 8.dp, bottom = bottomContentPadding.calculateBottomPadding() + 16.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(12.dp))
                Text("Онлайн", style = MaterialTheme.typography.displaySmall, color = TextPrimary)
                Text(
                    "Свободная музыка с Jamendo · Creative Commons",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
                Spacer(Modifier.height(14.dp))
                SearchField(
                    query = state.query,
                    enabled = state.isConfigured,
                    onQueryChange = onQueryChange,
                    onSubmit = {
                        focusManager.clearFocus()
                        onSubmitSearch()
                    }
                )
                Spacer(Modifier.height(14.dp))
            }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    RequestChip(
                        label = "Популярное",
                        selected = state.request == OnlineCatalogRequest.Popular,
                        onClick = { onSelectRequest(OnlineCatalogRequest.Popular) }
                    )
                }
                items(JamendoApi.GENRES) { (tag, label) ->
                    RequestChip(
                        label = label,
                        selected = (state.request as? OnlineCatalogRequest.Genre)?.tag == tag,
                        onClick = { onSelectRequest(OnlineCatalogRequest.Genre(tag)) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.5.dp, color = HairlineSubtle)
        }

        when {
            !state.isConfigured -> item {
                CenteredMessage(
                    "Онлайн-музыка не настроена.\nДобавь JAMENDO_CLIENT_ID в файл .env и пересобери приложение."
                )
            }

            state.isLoading -> item {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SignalAccent, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                }
            }

            state.tracks.isEmpty() && state.error != null -> item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    CenteredMessage(state.error)
                    TextButton(onClick = { onSelectRequest(state.request) }) {
                        Text("Повторить", color = SignalAccent)
                    }
                }
            }

            state.tracks.isEmpty() -> item { CenteredMessage("Ничего не найдено") }

            else -> {
                items(state.tracks, key = { it.remoteId }) { track ->
                    OnlineTrackRow(
                        track = track,
                        isCurrent = track.streamUrl == currentStreamUri,
                        isPlaying = isPlaying,
                        isFavorite = track.streamUrl in favoriteStreamUris,
                        onClick = { onTrackClick(track) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) }
                    )
                }
                if (state.canLoadMore || state.isLoadingMore) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                            if (state.isLoadingMore) {
                                CircularProgressIndicator(color = SignalAccent, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                            } else {
                                TextButton(onClick = onLoadMore, modifier = Modifier.testTag("online_load_more")) {
                                    Text("Показать ещё", color = SignalAccent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    enabled: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(GraphiteCard)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text("Песня, исполнитель или жанр", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                enabled = enabled,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                cursorBrush = SolidColor(SignalAccent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("online_search_input")
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Очистить",
                tint = TextSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .clickable {
                        onQueryChange("")
                        onSubmit()
                    }
            )
        }
    }
}

@Composable
private fun RequestChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) OledBlack else TextSecondary,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) TextPrimary else GraphiteCard)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
private fun OnlineTrackRow(
    track: OnlineTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isCurrent) GraphiteCard.copy(alpha = 0.55f) else OledBlack)
            .clickable(onClick = onClick)
            .padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)
            .testTag("online_track_${track.remoteId}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AsyncImage(
            model = track.imageUrl,
            contentDescription = "Обложка ${track.title}",
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(GraphiteCard)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) SignalAccent else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = buildString {
                    append(track.artist)
                    append(" · ")
                    append(formatDuration(track.durationSec * 1000L))
                    if (isCurrent && isPlaying) append(" · играет")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onToggleFavorite, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) "Убрать из избранного" else "В избранное",
                tint = if (isFavorite) SignalAccent else TextMuted
            )
        }
        IconButton(onClick = onAddToPlaylist, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                contentDescription = "Добавить в плейлист",
                tint = TextMuted
            )
        }
    }
}

@Composable
private fun CenteredMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = TextMuted,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp)
    )
}
