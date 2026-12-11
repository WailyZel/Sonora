package com.example.audio

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.sin

object DeviceAudioImporter {

    suspend fun importAudioUris(
        context: Context,
        uris: List<Uri>,
        folderTreeUri: String? = null
    ): List<TrackEntity> = withContext(Dispatchers.IO) {
        val artworkDir = File(context.filesDir, "artwork").apply { mkdirs() }
        uris.mapNotNull { uri ->
            try {
                if (folderTreeUri == null) {
                    try {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        )
                    } catch (_: SecurityException) {
                        try {
                            context.contentResolver.takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        } catch (_: SecurityException) {}
                    }
                }

                val displayName = queryDisplayName(context, uri) ?: "Audio Track"
                val extension = displayName.substringAfterLast('.', "").uppercase()
                    .takeIf { it.isNotBlank() && it.length <= 5 } ?: "AUDIO"

                val retriever = MediaMetadataRetriever()
                var title = displayName.substringBeforeLast('.')
                var artist = "Неизвестный исполнитель"
                var album = "Локальная коллекция"
                var genre = ""
                var year = ""
                var trackNumber = ""
                var durationMs = 0L
                var bitrateKbps = 320
                var sampleRateHz = 44100
                var artworkPath: String? = null

                try {
                    retriever.setDataSource(context, uri)
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                        ?.takeIf { it.isNotBlank() }?.let { title = it.trim() }
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                        ?.takeIf { it.isNotBlank() }?.let { artist = it.trim() }
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                        ?.takeIf { it.isNotBlank() }?.let { album = it.trim() }
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                        ?.takeIf { it.isNotBlank() }?.let { genre = it.trim() }
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                        ?.takeIf { it.isNotBlank() }?.let { year = it.trim() }
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                        ?.takeIf { it.isNotBlank() }?.let { trackNumber = it.trim() }
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull()?.let { durationMs = it }
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                        ?.toIntOrNull()?.let { bitrateKbps = (it / 1000).coerceAtLeast(64) }
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
                            ?.toIntOrNull()?.let { sampleRateHz = it }
                    }

                    val embeddedArt = retriever.embeddedPicture
                    if (embeddedArt != null && embeddedArt.isNotEmpty()) {
                        val artFile = File(artworkDir, "art_${uri.toString().hashCode()}.jpg")
                        artFile.writeBytes(embeddedArt)
                        artworkPath = artFile.absolutePath
                    }
                } finally {
                    retriever.release()
                }

                val comment = if (extension == "MP3") {
                    Id3TagEngine.readId3Extras(context, uri).first
                } else ""

                val fallbackCovers = listOf(
                    "img_album_midnight_horizon",
                    "img_album_amber_vinyl",
                    "img_album_aurora_pulse",
                    "img_album_titanium_echo"
                )
                val assignedRes = if (artworkPath == null) {
                    fallbackCovers[abs(title.hashCode()) % fallbackCovers.size]
                } else null

                val waveform = List(48) { i ->
                    val seed = (title.hashCode() and 0xFF) * 0.07 + i * 0.45
                    (0.22f + 0.72f * abs(sin(seed)).toFloat()).coerceIn(0.18f, 1.0f)
                }.joinToString(",") { String.format(java.util.Locale.US, "%.2f", it) }

                TrackEntity(
                    uriString = uri.toString(),
                    title = title,
                    artist = artist,
                    album = album,
                    durationMs = durationMs.coerceAtLeast(1000L),
                    artworkResName = assignedRes,
                    artworkFilePath = artworkPath,
                    formatLabel = extension,
                    bitrateKbps = bitrateKbps,
                    sampleRateHz = sampleRateHz,
                    isFavorite = false,
                    playCount = 0,
                    lastPlayedAt = 0L,
                    addedAt = System.currentTimeMillis(),
                    isDeviceTrack = true,
                    waveformCsv = waveform,
                    genre = genre,
                    year = year,
                    trackNumber = trackNumber,
                    comment = comment,
                    folderTreeUri = folderTreeUri
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        return uri.lastPathSegment
    }
}
