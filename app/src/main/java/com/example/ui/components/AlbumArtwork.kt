package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.TrackEntity
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.TextMuted
import java.io.File

@Composable
fun AlbumArtwork(
    track: TrackEntity?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp)
) {
    val context = LocalContext.current
    val resId = remember(track?.artworkResName) {
        val name = track?.artworkResName
        if (!name.isNullOrBlank()) {
            context.resources.getIdentifier(name, "drawable", context.packageName)
        } else 0
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(GraphiteCard),
        contentAlignment = Alignment.Center
    ) {
        when {
            !track?.artworkFilePath.isNullOrBlank() && File(track!!.artworkFilePath!!).exists() -> {
                AsyncImage(
                    model = File(track.artworkFilePath!!),
                    contentDescription = "Обложка трека ${track.title}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            !track?.artworkUrl.isNullOrBlank() -> {
                AsyncImage(
                    model = track!!.artworkUrl,
                    contentDescription = "Обложка трека ${track.title}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            resId != 0 -> {
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = "Обложка трека ${track?.title ?: ""}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = "Аудиотрек",
                    tint = TextMuted,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
