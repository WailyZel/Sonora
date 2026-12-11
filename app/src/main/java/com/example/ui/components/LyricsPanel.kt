package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.lyrics.LrcParser
import com.example.data.lyrics.LyricLine
import com.example.ui.theme.SignalAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.LyricsUiState

/**
 * Shows lyrics for the current track. Synced lyrics highlight and auto-scroll to the current
 * line; tapping a line seeks to it.
 */
@Composable
fun LyricsPanel(
    state: LyricsUiState,
    positionMs: Long,
    onSeek: (Long) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.testTag("lyrics_panel"), contentAlignment = Alignment.Center) {
        when (state) {
            LyricsUiState.Idle, LyricsUiState.Loading -> CircularProgressIndicator(
                color = SignalAccent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(28.dp)
            )

            is LyricsUiState.NotFound -> LyricsMessage("Текст для этой песни не найден")

            is LyricsUiState.Failed -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                LyricsMessage(state.message)
                TextButton(onClick = onRetry) { Text("Повторить", color = SignalAccent) }
            }

            is LyricsUiState.Loaded -> {
                val lyrics = state.lyrics
                when {
                    lyrics.isSynced -> SyncedLyrics(lyrics.syncedLines, positionMs, onSeek)
                    lyrics.plainText.isNotBlank() -> PlainLyrics(lyrics.plainText)
                    lyrics.isInstrumental -> LyricsMessage("Инструментальная композиция")
                    else -> LyricsMessage("Текст для этой песни не найден")
                }
            }
        }
    }
}

@Composable
private fun SyncedLyrics(lines: List<LyricLine>, positionMs: Long, onSeek: (Long) -> Unit) {
    val listState = rememberLazyListState()
    val activeIndex = remember(lines, positionMs) { LrcParser.activeLineIndex(lines, positionMs) }

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) {
            // Keep the active line roughly in the upper third of the panel.
            listState.animateScrollToItem(index = (activeIndex - 2).coerceAtLeast(0))
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 24.dp, horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        itemsIndexed(lines) { index, line ->
            val isActive = index == activeIndex
            val color by animateColorAsState(
                targetValue = when {
                    isActive -> TextPrimary
                    index < activeIndex -> TextMuted
                    else -> TextSecondary
                },
                label = "lyric_color"
            )
            val alpha by animateFloatAsState(if (isActive) 1f else 0.7f, label = "lyric_alpha")
            Text(
                text = line.text.ifBlank { "♪" },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                color = color,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(alpha)
                    .clickable { onSeek(line.timeMs) }
                    .padding(vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun PlainLyrics(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = TextSecondary,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp, horizontal = 4.dp)
    )
}

@Composable
private fun LyricsMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = TextMuted,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(16.dp)
    )
}
