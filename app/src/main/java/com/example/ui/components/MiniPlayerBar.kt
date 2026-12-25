package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TrackEntity
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.SignalAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

private const val PROGRESS_DOTS = 56

/** Floating player card with a line of dots that shows the position in the track. */
@Composable
fun MiniPlayerBar(
    track: TrackEntity,
    isPlaying: Boolean,
    progress: Float,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onExpand,
        shape = RoundedCornerShape(20.dp),
        color = GraphiteElevated,
        modifier = modifier
            .fillMaxWidth()
            .testTag("mini_player_bar")
    ) {
        Column(modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AlbumArtwork(
                    track = track,
                    shape = RoundedCornerShape(12.dp),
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
                        text = track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                CircleIconButton(
                    icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Пауза" else "Воспроизвести",
                    onClick = onTogglePlayPause,
                    selected = true,
                    modifier = Modifier.testTag("mini_play_pause_button")
                )
                CircleIconButton(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = "Следующий трек",
                    onClick = onNext,
                    container = HairlineBorder,
                    modifier = Modifier.testTag("mini_next_button")
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .height(4.dp)
            ) {
                val step = size.width / PROGRESS_DOTS
                val head = (progress.coerceIn(0f, 1f) * (PROGRESS_DOTS - 1)).roundToInt()
                for (i in 0 until PROGRESS_DOTS) {
                    drawCircle(
                        color = when {
                            i == head -> SignalAccent
                            i < head -> TextPrimary
                            else -> HairlineBorder
                        },
                        radius = if (i == head) size.height / 2f else size.height * 0.34f,
                        center = Offset((i + 0.5f) * step, size.height / 2f)
                    )
                }
            }
        }
    }
}
