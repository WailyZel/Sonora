package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.audio.AudioSynthesisEngine
import com.example.audio.DeviceAudioImporter
import com.example.audio.FolderSyncSummary
import com.example.audio.Id3TagEngine
import com.example.audio.Id3TagPayload
import com.example.audio.LocalFolderWatcher
import com.example.data.local.DspSettings
import com.example.data.local.EqPreferencesStore
import com.example.data.local.MusicDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackCrossRef
import com.example.data.local.PlaylistWithTracks
import com.example.data.local.TrackEntity
import com.example.data.local.WatchedFolderEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow

data class MetadataSaveResult(
    val updatedTracks: List<TrackEntity>,
    val id3FilesWritten: Int
)

data class BatchMetadataEdit(
    val applyArtist: Boolean = false,
    val artist: String = "",
    val applyAlbum: Boolean = false,
    val album: String = "",
    val applyGenre: Boolean = false,
    val genre: String = "",
    val applyYear: Boolean = false,
    val year: String = "",
    val applyComment: Boolean = false,
    val comment: String = "",
    val autoNumberTracks: Boolean = false,
    val newCoverUri: Uri? = null
)

class MusicRepository(
    private val context: Context,
    private val musicDao: MusicDao,
    private val eqPreferencesStore: EqPreferencesStore
) {
    private val folderWatcher = LocalFolderWatcher(context, musicDao)

    val allTracks: Flow<List<TrackEntity>> = musicDao.observeAllTracks()
    val favoriteTracks: Flow<List<TrackEntity>> = musicDao.observeFavoriteTracks()
    val recentTracks: Flow<List<TrackEntity>> = musicDao.observeRecentTracks()
    val playlistsWithTracks: Flow<List<PlaylistWithTracks>> = musicDao.observePlaylistsWithTracks()
    val watchedFolders: Flow<List<WatchedFolderEntity>> = musicDao.observeWatchedFolders()
    val dspSettings: Flow<DspSettings> = eqPreferencesStore.dspSettingsFlow

    suspend fun initializeLibraryIfEmpty() {
        val count = musicDao.getTrackCount()
        if (count == 0) {
            val starterTracks = AudioSynthesisEngine.ensureStarterTracks(context)
            val insertedIds = musicDao.insertTracks(starterTracks)
            val playlistId = musicDao.insertPlaylist(
                PlaylistEntity(
                    name = "Ночной дрейф",
                    description = "Подборка атмосферного синтезаторного звука для S23 Ultra"
                )
            )
            insertedIds.forEach { trackId ->
                musicDao.addTrackToPlaylist(
                    PlaylistTrackCrossRef(playlistId = playlistId, trackId = trackId)
                )
            }
        } else {
            AudioSynthesisEngine.ensureStarterTracks(context)
        }
    }

    suspend fun importDeviceAudio(uris: List<Uri>): Int {
        val imported = DeviceAudioImporter.importAudioUris(context, uris)
        var addedCount = 0
        for (track in imported) {
            val existing = musicDao.getTrackByUri(track.uriString)
            if (existing == null) {
                musicDao.insertTrack(track)
                addedCount++
            }
        }
        return addedCount
    }

    suspend fun addAndSyncFolder(treeUri: Uri): FolderSyncSummary {
        return folderWatcher.registerAndSyncFolder(treeUri)
    }

    suspend fun syncAllWatchedFolders(): List<FolderSyncSummary> {
        return folderWatcher.syncAllWatchedFolders()
    }

    suspend fun removeWatchedFolder(folder: WatchedFolderEntity) {
        folderWatcher.removeWatchedFolder(folder)
    }

    fun startDynamicFolderWatching(
        scope: CoroutineScope,
        onChangesDetected: (List<FolderSyncSummary>) -> Unit
    ) {
        folderWatcher.startDynamicWatching(scope, onChangesDetected)
    }

    fun stopDynamicFolderWatching() {
        folderWatcher.stopDynamicWatching()
    }

    suspend fun updateSingleTrackMetadata(
        track: TrackEntity,
        payload: Id3TagPayload,
        newCoverUri: Uri?,
        resetCoverToDefault: Boolean
    ): MetadataSaveResult {
        val preparedCover = if (newCoverUri != null) {
            Id3TagEngine.prepareCoverImage(context, newCoverUri, track.uriString)
        } else null

        val newArtPath = when {
            preparedCover != null -> preparedCover.first
            resetCoverToDefault -> null
            else -> track.artworkFilePath
        }
        val newArtRes = when {
            preparedCover != null -> null
            resetCoverToDefault -> track.artworkResName ?: "img_album_midnight_horizon"
            else -> track.artworkResName
        }

        val updated = track.copy(
            title = payload.title.ifBlank { track.title },
            artist = payload.artist.ifBlank { track.artist },
            album = payload.album.ifBlank { track.album },
            genre = payload.genre.trim(),
            year = payload.year.trim(),
            trackNumber = payload.trackNumber.trim(),
            comment = payload.comment.trim(),
            artworkFilePath = newArtPath,
            artworkResName = newArtRes
        )

        var id3Written = 0
        if (updated.formatLabel.equals("MP3", ignoreCase = true)) {
            val ok = Id3TagEngine.writeId3v23ToMp3(
                context = context,
                uri = Uri.parse(updated.uriString),
                payload = payload,
                newCoverJpeg = preparedCover?.second,
                preserveExistingCover = !resetCoverToDefault
            )
            if (ok) id3Written = 1
        }

        musicDao.updateTrack(updated)
        return MetadataSaveResult(listOf(updated), id3Written)
    }

    suspend fun batchUpdateMetadata(
        tracks: List<TrackEntity>,
        edit: BatchMetadataEdit
    ): MetadataSaveResult {
        val preparedCover = if (edit.newCoverUri != null) {
            Id3TagEngine.prepareCoverImage(context, edit.newCoverUri, "batch_${System.currentTimeMillis()}")
        } else null

        var id3Written = 0
        val updatedTracks = tracks.mapIndexed { index, track ->
            val newTrackNum = if (edit.autoNumberTracks) {
                "${index + 1}/${tracks.size}"
            } else {
                track.trackNumber
            }

            val updated = track.copy(
                artist = if (edit.applyArtist && edit.artist.isNotBlank()) edit.artist.trim() else track.artist,
                album = if (edit.applyAlbum && edit.album.isNotBlank()) edit.album.trim() else track.album,
                genre = if (edit.applyGenre) edit.genre.trim() else track.genre,
                year = if (edit.applyYear) edit.year.trim() else track.year,
                comment = if (edit.applyComment) edit.comment.trim() else track.comment,
                trackNumber = newTrackNum,
                artworkFilePath = preparedCover?.first ?: track.artworkFilePath,
                artworkResName = if (preparedCover != null) null else track.artworkResName
            )

            if (updated.formatLabel.equals("MP3", ignoreCase = true)) {
                val payload = Id3TagPayload(
                    title = updated.title,
                    artist = updated.artist,
                    album = updated.album,
                    genre = updated.genre,
                    year = updated.year,
                    trackNumber = updated.trackNumber,
                    comment = updated.comment
                )
                val ok = Id3TagEngine.writeId3v23ToMp3(
                    context = context,
                    uri = Uri.parse(updated.uriString),
                    payload = payload,
                    newCoverJpeg = preparedCover?.second,
                    preserveExistingCover = true
                )
                if (ok) id3Written++
            }
            updated
        }

        musicDao.updateTracks(updatedTracks)
        return MetadataSaveResult(updatedTracks, id3Written)
    }

    /**
     * Saves online tracks to the library (hidden from "Все" until they are favorited or played)
     * and returns them with database ids, in the same order. Already saved tracks are reused.
     */
    suspend fun saveOnlineTracks(tracks: List<TrackEntity>): List<TrackEntity> {
        if (tracks.isEmpty()) return emptyList()
        val existing = musicDao.getTracksByUris(tracks.map { it.uriString }).associateBy { it.uriString }
        val missing = tracks.filter { it.uriString !in existing }.distinctBy { it.uriString }
        if (missing.isNotEmpty()) musicDao.insertTracks(missing)
        val saved = musicDao.getTracksByUris(tracks.map { it.uriString }).associateBy { it.uriString }
        return tracks.mapNotNull { saved[it.uriString] }
    }

    suspend fun toggleFavorite(track: TrackEntity) {
        musicDao.setFavorite(track.id, !track.isFavorite)
    }

    suspend fun markPlayed(trackId: Long) {
        musicDao.markTrackPlayed(trackId, System.currentTimeMillis())
    }

    suspend fun deleteTrack(trackId: Long) {
        musicDao.deleteTrackById(trackId)
    }

    suspend fun createPlaylist(name: String, description: String): Long {
        return musicDao.insertPlaylist(
            PlaylistEntity(name = name.trim(), description = description.trim())
        )
    }

    suspend fun deletePlaylist(playlistId: Long) {
        musicDao.clearPlaylistTracks(playlistId)
        musicDao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        musicDao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId = playlistId, trackId = trackId))
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        musicDao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun setEqEnabled(enabled: Boolean) = eqPreferencesStore.updateEqEnabled(enabled)
    suspend fun setEqPreset(presetIndex: Int, bandsMb: List<Int>) =
        eqPreferencesStore.updatePreset(presetIndex, bandsMb)
    suspend fun setEqBands(bandsMb: List<Int>) = eqPreferencesStore.updateBandLevels(bandsMb)
    suspend fun setBassBoost(strength: Int) = eqPreferencesStore.updateBassBoost(strength)
    suspend fun setVirtualizer(strength: Int) = eqPreferencesStore.updateVirtualizer(strength)
    suspend fun setPlaybackSpeed(speed: Float) = eqPreferencesStore.updatePlaybackSpeed(speed)
    suspend fun setShuffle(enabled: Boolean) = eqPreferencesStore.updateShuffle(enabled)
    suspend fun setRepeatMode(mode: Int) = eqPreferencesStore.updateRepeatMode(mode)
}
