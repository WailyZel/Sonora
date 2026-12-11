package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uriString: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val artworkResName: String? = null,
    val artworkFilePath: String? = null,
    val formatLabel: String = "WAV",
    val bitrateKbps: Int = 1411,
    val sampleRateHz: Int = 44100,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val addedAt: Long = System.currentTimeMillis(),
    val isDeviceTrack: Boolean = false,
    val waveformCsv: String = "",
    val genre: String = "",
    val year: String = "",
    val trackNumber: String = "",
    val comment: String = "",
    val folderTreeUri: String? = null,
    /** Cover image URL for online tracks. */
    val artworkUrl: String? = null,
    /** True for tracks streamed from an online catalog (Jamendo). */
    val isOnline: Boolean = false,
    /** Track id in the online catalog, e.g. Jamendo track id. */
    val remoteId: String? = null,
    /** Direct download URL, empty when the artist does not allow downloads. */
    val downloadUrl: String = "",
    /** Creative Commons license URL of an online track. */
    val licenseUrl: String = ""
) {
    fun waveformAmplitudes(): List<Float> {
        if (waveformCsv.isBlank()) {
            return List(48) { idx ->
                val phase = (idx * 0.42 + (title.hashCode() and 0xFF) * 0.05)
                (0.25f + 0.65f * kotlin.math.abs(kotlin.math.sin(phase)).toFloat()).coerceIn(0.15f, 1f)
            }
        }
        return waveformCsv.split(",").mapNotNull { it.toFloatOrNull() }.ifEmpty {
            List(48) { 0.4f }
        }
    }
}

@Entity(tableName = "watched_folders")
data class WatchedFolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val treeUriString: String,
    val displayName: String,
    val trackCount: Int = 0,
    val lastSyncedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_track_cross_ref",
    primaryKeys = ["playlistId", "trackId"]
)
data class PlaylistTrackCrossRef(
    val playlistId: Long,
    val trackId: Long,
    val addedAt: Long = System.currentTimeMillis()
)

data class PlaylistWithTracks(
    @Embedded val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = PlaylistTrackCrossRef::class,
            parentColumn = "playlistId",
            entityColumn = "trackId"
        )
    )
    val tracks: List<TrackEntity>
)
