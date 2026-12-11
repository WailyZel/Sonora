package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.audio.Id3TagPayload
import com.example.data.local.TrackEntity
import com.example.data.repository.BatchMetadataEdit
import com.example.ui.components.AlbumArtwork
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

@Composable
fun SingleMetadataEditorScreen(
    track: TrackEntity,
    onClose: () -> Unit,
    onSave: (payload: Id3TagPayload, newCoverUri: Uri?, resetCover: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    var title by remember(track.id) { mutableStateOf(track.title) }
    var artist by remember(track.id) { mutableStateOf(track.artist) }
    var album by remember(track.id) { mutableStateOf(track.album) }
    var genre by remember(track.id) { mutableStateOf(track.genre) }
    var year by remember(track.id) { mutableStateOf(track.year) }
    var trackNumber by remember(track.id) { mutableStateOf(track.trackNumber) }
    var comment by remember(track.id) { mutableStateOf(track.comment) }
    var selectedCoverUri by remember(track.id) { mutableStateOf<Uri?>(null) }
    var resetCover by remember(track.id) { mutableStateOf(false) }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                selectedCoverUri = uri
                resetCover = false
            }
        }
    )

    val isMp3 = track.formatLabel.equals("MP3", ignoreCase = true)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack)
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("editor_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть редактор",
                        tint = TextPrimary
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "РЕДАКТОР ID3",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalAccent
                    )
                    Text(
                        text = "Метаданные трека",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }

                Button(
                    onClick = {
                        onSave(
                            Id3TagPayload(
                                title = title.trim(),
                                artist = artist.trim(),
                                album = album.trim(),
                                genre = genre.trim(),
                                year = year.trim(),
                                trackNumber = trackNumber.trim(),
                                comment = comment.trim()
                            ),
                            selectedCoverUri,
                            resetCover
                        )
                        onClose()
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TextPrimary,
                        contentColor = OledBlack
                    ),
                    modifier = Modifier.testTag("editor_save_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Сохранить")
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = HairlineSubtle)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Cover Art Replacement Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(104.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(GraphiteCard)
                    ) {
                        when {
                            selectedCoverUri != null -> {
                                AsyncImage(
                                    model = selectedCoverUri,
                                    contentDescription = "Новая обложка",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            resetCover -> {
                                AlbumArtwork(
                                    track = track.copy(artworkFilePath = null),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            else -> {
                                AlbumArtwork(
                                    track = track,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                coverPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.8.dp, HairlineBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = GraphiteCard,
                                contentColor = TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_pick_cover_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                tint = SignalAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Заменить обложку")
                        }

                        if (selectedCoverUri != null || track.artworkFilePath != null) {
                            TextButton(
                                onClick = {
                                    selectedCoverUri = null
                                    resetCover = true
                                },
                                modifier = Modifier.testTag("editor_reset_cover_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Сбросить обложку", color = TextSecondary)
                            }
                        }
                    }
                }

                // ID3 Mode Indicator
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(0.5.dp, HairlineBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isMp3) {
                                "ID3v2.3 · Прямая запись тегов и обложки в MP3"
                            } else {
                                "${track.formatLabel} · Обновление метаданных в базе Sonora"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isMp3) SignalGreen else TextSecondary
                        )
                    }
                }

                Id3TextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Название трека (TIT2)",
                    tag = "editor_title_input"
                )
                Id3TextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = "Исполнитель (TPE1)",
                    tag = "editor_artist_input"
                )
                Id3TextField(
                    value = album,
                    onValueChange = { album = it },
                    label = "Альбом (TALB)",
                    tag = "editor_album_input"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Id3TextField(
                        value = genre,
                        onValueChange = { genre = it },
                        label = "Жанр (TCON)",
                        tag = "editor_genre_input",
                        modifier = Modifier.weight(1.3f)
                    )
                    Id3TextField(
                        value = year,
                        onValueChange = { year = it },
                        label = "Год (TYER)",
                        tag = "editor_year_input",
                        modifier = Modifier.weight(0.7f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Id3TextField(
                        value = trackNumber,
                        onValueChange = { trackNumber = it },
                        label = "Трек № (TRCK)",
                        tag = "editor_track_number_input",
                        modifier = Modifier.weight(0.7f)
                    )
                    Id3TextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = "Комментарий (COMM)",
                        tag = "editor_comment_input",
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }
        }
    }
}

@Composable
fun BatchMetadataEditorScreen(
    tracks: List<TrackEntity>,
    onClose: () -> Unit,
    onSaveBatch: (BatchMetadataEdit) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    var applyArtist by remember { mutableStateOf(false) }
    var artist by remember { mutableStateOf(tracks.firstOrNull()?.artist ?: "") }

    var applyAlbum by remember { mutableStateOf(false) }
    var album by remember { mutableStateOf(tracks.firstOrNull()?.album ?: "") }

    var applyGenre by remember { mutableStateOf(false) }
    var genre by remember { mutableStateOf(tracks.firstOrNull()?.genre ?: "") }

    var applyYear by remember { mutableStateOf(false) }
    var year by remember { mutableStateOf(tracks.firstOrNull()?.year ?: "") }

    var applyComment by remember { mutableStateOf(false) }
    var comment by remember { mutableStateOf("") }

    var autoNumberTracks by remember { mutableStateOf(false) }
    var selectedCoverUri by remember { mutableStateOf<Uri?>(null) }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) selectedCoverUri = uri
        }
    )

    val hasAnyChange = applyArtist || applyAlbum || applyGenre || applyYear ||
        applyComment || autoNumberTracks || selectedCoverUri != null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack)
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("batch_editor_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть массовый редактор",
                        tint = TextPrimary
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "МАССОВЫЙ РЕДАКТОР",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalAccent
                    )
                    Text(
                        text = "Выбрано треков: ${tracks.size}",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }

                Button(
                    onClick = {
                        onSaveBatch(
                            BatchMetadataEdit(
                                applyArtist = applyArtist,
                                artist = artist,
                                applyAlbum = applyAlbum,
                                album = album,
                                applyGenre = applyGenre,
                                genre = genre,
                                applyYear = applyYear,
                                year = year,
                                applyComment = applyComment,
                                comment = comment,
                                autoNumberTracks = autoNumberTracks,
                                newCoverUri = selectedCoverUri
                            )
                        )
                        onClose()
                    },
                    enabled = hasAnyChange,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TextPrimary,
                        contentColor = OledBlack
                    ),
                    modifier = Modifier.testTag("batch_editor_save_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Применить")
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = HairlineSubtle)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Selected tracks summary strip
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(0.5.dp, HairlineBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "ВЫБРАННЫЕ ФАЙЛЫ",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Text(
                            text = tracks.joinToString(" · ") { it.title },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Batch cover picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(GraphiteCard),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedCoverUri != null) {
                            AsyncImage(
                                model = selectedCoverUri,
                                contentDescription = "Обложка для пакета",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                coverPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.8.dp, HairlineBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = GraphiteCard,
                                contentColor = TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("batch_pick_cover_button")
                        ) {
                            Text(
                                if (selectedCoverUri == null) "Заменить обложку всем" else "Выбрана новая обложка"
                            )
                        }
                        if (selectedCoverUri != null) {
                            Text(
                                text = "Будет применена ко всем ${tracks.size} трекам",
                                style = MaterialTheme.typography.labelSmall,
                                color = SignalAccent
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = HairlineSubtle)

                BatchFieldRow(
                    checked = applyArtist,
                    onCheckedChange = { applyArtist = it },
                    value = artist,
                    onValueChange = {
                        artist = it
                        applyArtist = true
                    },
                    label = "Исполнитель (TPE1)",
                    tag = "batch_artist"
                )

                BatchFieldRow(
                    checked = applyAlbum,
                    onCheckedChange = { applyAlbum = it },
                    value = album,
                    onValueChange = {
                        album = it
                        applyAlbum = true
                    },
                    label = "Альбом (TALB)",
                    tag = "batch_album"
                )

                BatchFieldRow(
                    checked = applyGenre,
                    onCheckedChange = { applyGenre = it },
                    value = genre,
                    onValueChange = {
                        genre = it
                        applyGenre = true
                    },
                    label = "Жанр (TCON)",
                    tag = "batch_genre"
                )

                BatchFieldRow(
                    checked = applyYear,
                    onValueChange = {
                        year = it
                        applyYear = true
                    },
                    onCheckedChange = { applyYear = it },
                    value = year,
                    label = "Год (TYER)",
                    tag = "batch_year"
                )

                BatchFieldRow(
                    checked = applyComment,
                    onCheckedChange = { applyComment = it },
                    value = comment,
                    onValueChange = {
                        comment = it
                        applyComment = true
                    },
                    label = "Комментарий (COMM)",
                    tag = "batch_comment"
                )

                // Auto-numbering switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { autoNumberTracks = !autoNumberTracks }
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Авто-нумерация (TRCK)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Проставить номера от 1/${tracks.size} до ${tracks.size}/${tracks.size}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = autoNumberTracks,
                        onCheckedChange = { autoNumberTracks = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SignalAccent,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = GraphiteElevated,
                            uncheckedBorderColor = HairlineBorder
                        ),
                        modifier = Modifier.testTag("batch_auto_number_switch")
                    )
                }
            }
        }
    }
}

@Composable
private fun BatchFieldRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = SignalAccent,
                uncheckedColor = HairlineBorder,
                checkmarkColor = Color.White
            ),
            modifier = Modifier.testTag("${tag}_checkbox")
        )
        Id3TextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            tag = "${tag}_input",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun Id3TextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    tag: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(8.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = ObsidianSurface,
            unfocusedContainerColor = ObsidianSurface,
            focusedBorderColor = SignalAccent,
            unfocusedBorderColor = HairlineBorder,
            focusedLabelColor = SignalAccent,
            unfocusedLabelColor = TextMuted,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(tag)
    )
}
