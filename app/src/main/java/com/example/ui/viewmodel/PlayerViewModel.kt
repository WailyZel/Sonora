package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SonoraAppContainer
import com.example.audio.ArtworkPaletteExtractor
import com.example.audio.DspHardwareInfo
import com.example.audio.EqPreset
import com.example.audio.Id3TagPayload
import com.example.data.local.DspSettings
import com.example.data.local.PlaylistWithTracks
import com.example.data.local.TrackEntity
import com.example.data.local.WatchedFolderEntity
import com.example.data.lyrics.Lyrics
import com.example.data.lyrics.LyricsResult
import com.example.data.repository.BatchMetadataEdit
import com.example.playback.PlaybackControllerManager
import com.example.playback.PlaybackSnapshot
import com.example.ui.theme.GraphiteElevated
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class LibraryFilter(val label: String) {
    ALL("Все"),
    FAVORITES("Избранное"),
    RECENT("Недавние"),
    DEVICE("С устройства")
}

enum class MainTab {
    LIBRARY,
    PLAYLISTS,
    EQUALIZER
}

data class PlayerUiState(
    val isLoading: Boolean = true,
    val allTracks: List<TrackEntity> = emptyList(),
    val filteredTracks: List<TrackEntity> = emptyList(),
    val playlists: List<PlaylistWithTracks> = emptyList(),
    val watchedFolders: List<WatchedFolderEntity> = emptyList(),
    val activeQueue: List<TrackEntity> = emptyList(),
    val currentTrack: TrackEntity? = null,
    val ambientTint: Color = GraphiteElevated,
    val playback: PlaybackSnapshot = PlaybackSnapshot(),
    val dspSettings: DspSettings = DspSettings(),
    val dspHardware: DspHardwareInfo = DspHardwareInfo(),
    val searchQuery: String = "",
    val selectedFilter: LibraryFilter = LibraryFilter.ALL,
    val selectedTrackIds: Set<Long> = emptySet(),
    val isSelectionMode: Boolean = false,
    val isSyncingFolders: Boolean = false,
    val sleepTimerRemainingSec: Int? = null,
    val statusBanner: String? = null
)

sealed interface LyricsUiState {
    data object Idle : LyricsUiState
    data object Loading : LyricsUiState
    data class Loaded(val trackId: Long, val lyrics: Lyrics) : LyricsUiState
    data class NotFound(val trackId: Long) : LyricsUiState
    data class Failed(val trackId: Long, val message: String) : LyricsUiState
}

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val container = SonoraAppContainer.get(application)
    private val repository = container.musicRepository
    private val dspManager = container.dspAudioEffectsManager
    private val lyricsRepository = container.lyricsRepository

    private val _lyricsState = MutableStateFlow<LyricsUiState>(LyricsUiState.Idle)
    val lyricsState: StateFlow<LyricsUiState> = _lyricsState
    private var lyricsJob: Job? = null
    private var lyricsTrackId: Long? = null

    private val _searchQuery = MutableStateFlow("")
    private val _selectedFilter = MutableStateFlow(LibraryFilter.ALL)
    private val _activeQueue = MutableStateFlow<List<TrackEntity>>(emptyList())
    private val _selectedTrackUri = MutableStateFlow<String?>(null)
    private val _accentColor = MutableStateFlow(GraphiteElevated)
    private val _selectedTrackIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _isSelectionMode = MutableStateFlow(false)
    private val _isSyncingFolders = MutableStateFlow(false)
    private val _sleepTimerRemainingSec = MutableStateFlow<Int?>(null)
    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _isInitializing = MutableStateFlow(true)

    private var sleepTimerJob: Job? = null

    val presets: List<EqPreset> = dspManager.presets

    val playbackController = PlaybackControllerManager(
        context = application,
        scope = viewModelScope,
        onTrackTransition = { uri ->
            _selectedTrackUri.value = uri
            viewModelScope.launch {
                val track = uiState.value.allTracks.find { it.uriString == uri }
                if (track != null) {
                    repository.markPlayed(track.id)
                    updateAccentForTrack(track)
                }
            }
        }
    )

    private val libraryStateFlow = combine(
        repository.allTracks,
        repository.favoriteTracks,
        repository.recentTracks,
        _searchQuery,
        _selectedFilter
    ) { all, favorites, recent, query, filter ->
        val base = when (filter) {
            LibraryFilter.ALL -> all
            LibraryFilter.FAVORITES -> favorites
            LibraryFilter.RECENT -> recent
            LibraryFilter.DEVICE -> all.filter { it.isDeviceTrack }
        }
        val filtered = if (query.isBlank()) {
            base
        } else {
            val q = query.trim().lowercase()
            base.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q)
            }
        }
        Triple(all, filtered, filter)
    }

    private val metaStateFlow = combine(
        _activeQueue,
        _selectedTrackUri,
        _accentColor,
        _sleepTimerRemainingSec,
        _statusBanner
    ) { queue, selectedUri, accent, sleepSec, banner ->
        MetaHolder(queue, selectedUri, accent, sleepSec, banner)
    }

    private val selectionFlow = combine(
        _selectedTrackIds,
        _isSelectionMode,
        _isSyncingFolders,
        repository.watchedFolders
    ) { ids, selMode, syncing, folders ->
        SelectionHolder(ids, selMode, syncing, folders)
    }

    val uiState: StateFlow<PlayerUiState> = combine(
        libraryStateFlow,
        repository.playlistsWithTracks,
        playbackController.snapshot,
        repository.dspSettings,
        dspManager.hardwareInfo,
        metaStateFlow,
        selectionFlow,
        _isInitializing
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val libTriple = values[0] as Triple<List<TrackEntity>, List<TrackEntity>, LibraryFilter>
        @Suppress("UNCHECKED_CAST")
        val playlists = values[1] as List<PlaylistWithTracks>
        val playback = values[2] as PlaybackSnapshot
        val dspSettings = values[3] as DspSettings
        val dspHardware = values[4] as DspHardwareInfo
        val meta = values[5] as MetaHolder
        val sel = values[6] as SelectionHolder
        val isInitializing = values[7] as Boolean

        val allTracks = libTriple.first
        val currentUri = playback.currentMediaId ?: meta.selectedUri
        val currentTrack = allTracks.find { it.uriString == currentUri } ?: allTracks.firstOrNull()
        val effectiveQueue = meta.queue.ifEmpty { allTracks }

        PlayerUiState(
            isLoading = isInitializing && allTracks.isEmpty(),
            allTracks = allTracks,
            filteredTracks = libTriple.second,
            playlists = playlists,
            watchedFolders = sel.watchedFolders,
            activeQueue = effectiveQueue,
            currentTrack = currentTrack,
            ambientTint = meta.accentColor,
            playback = playback,
            dspSettings = dspSettings,
            dspHardware = dspHardware,
            searchQuery = _searchQuery.value,
            selectedFilter = libTriple.third,
            selectedTrackIds = sel.selectedIds,
            isSelectionMode = sel.isSelectionMode,
            isSyncingFolders = sel.isSyncingFolders,
            sleepTimerRemainingSec = meta.sleepRemainingSec,
            statusBanner = meta.banner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PlayerUiState()
    )

    init {
        playbackController.connect()
        viewModelScope.launch {
            repository.initializeLibraryIfEmpty()
            _isInitializing.value = false
            repository.syncAllWatchedFolders()
        }
        repository.startDynamicFolderWatching(viewModelScope) { summaries ->
            val added = summaries.sumOf { it.addedCount }
            val removed = summaries.sumOf { it.removedCount }
            if (added > 0 || removed > 0) {
                _statusBanner.value = "Синхронизация папок: +$added / -$removed"
            }
        }
        viewModelScope.launch {
            repository.dspSettings.collect { settings ->
                dspManager.applySettings(settings)
                playbackController.setPlaybackSpeed(settings.playbackSpeed)
                playbackController.setShuffleEnabled(settings.shuffleEnabled)
                playbackController.setRepeatMode(settings.repeatMode)
            }
        }
        viewModelScope.launch {
            repository.allTracks.collect { tracks ->
                if (_selectedTrackUri.value == null && tracks.isNotEmpty()) {
                    _selectedTrackUri.value = tracks.first().uriString
                    updateAccentForTrack(tracks.first())
                }
            }
        }
    }

    private fun updateAccentForTrack(track: TrackEntity) {
        viewModelScope.launch {
            _accentColor.value = ArtworkPaletteExtractor.extractAmbientTint(getApplication(), track)
        }
    }

    fun onStart() {
        playbackController.connect()
        syncWatchedFolders(silent = true)
    }

    override fun onCleared() {
        sleepTimerJob?.cancel()
        repository.stopDynamicFolderWatching()
        playbackController.disconnect()
        super.onCleared()
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: LibraryFilter) {
        _selectedFilter.value = filter
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun playTrack(track: TrackEntity, queue: List<TrackEntity> = uiState.value.filteredTracks) {
        val targetQueue = if (queue.any { it.id == track.id }) queue else uiState.value.allTracks
        val startIndex = targetQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        _activeQueue.value = targetQueue
        _selectedTrackUri.value = track.uriString
        updateAccentForTrack(track)
        playbackController.playQueue(targetQueue, startIndex, autoPlay = true)
    }

    fun shuffleAndPlay(tracks: List<TrackEntity> = uiState.value.filteredTracks) {
        val list = tracks.ifEmpty { uiState.value.allTracks }
        if (list.isEmpty()) return
        val shuffled = list.shuffled()
        _activeQueue.value = shuffled
        _selectedTrackUri.value = shuffled.first().uriString
        updateAccentForTrack(shuffled.first())
        viewModelScope.launch { repository.setShuffle(true) }
        playbackController.playQueue(shuffled, 0, autoPlay = true)
    }

    fun togglePlayPause() {
        val state = uiState.value
        if (state.playback.currentMediaId == null) {
            val target = state.currentTrack ?: state.allTracks.firstOrNull()
            if (target != null) {
                playTrack(target, state.activeQueue.ifEmpty { state.allTracks })
                return
            }
        }
        playbackController.togglePlayPause()
    }

    /** Loads lyrics for [track] unless they are already loaded or loading. */
    fun loadLyrics(track: TrackEntity, forceRefresh: Boolean = false) {
        if (!forceRefresh && lyricsTrackId == track.id && _lyricsState.value !is LyricsUiState.Failed) return
        lyricsTrackId = track.id
        lyricsJob?.cancel()
        _lyricsState.value = LyricsUiState.Loading
        lyricsJob = viewModelScope.launch {
            _lyricsState.value = when (val result = lyricsRepository.getLyrics(track, forceRefresh)) {
                is LyricsResult.Found -> LyricsUiState.Loaded(track.id, result.lyrics)
                LyricsResult.NotFound -> LyricsUiState.NotFound(track.id)
                is LyricsResult.Error -> LyricsUiState.Failed(track.id, result.message)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        playbackController.seekTo(positionMs)
    }

    fun nextTrack() {
        val state = uiState.value
        if (state.playback.currentMediaId == null && state.allTracks.isNotEmpty()) {
            val idx = state.allTracks.indexOfFirst { it.id == state.currentTrack?.id }
            val next = state.allTracks[(idx + 1) % state.allTracks.size]
            playTrack(next, state.allTracks)
            return
        }
        playbackController.seekToNext()
    }

    fun previousTrack() {
        val state = uiState.value
        if (state.playback.currentMediaId == null && state.allTracks.isNotEmpty()) {
            val idx = state.allTracks.indexOfFirst { it.id == state.currentTrack?.id }.coerceAtLeast(0)
            val prev = state.allTracks[(idx - 1 + state.allTracks.size) % state.allTracks.size]
            playTrack(prev, state.allTracks)
            return
        }
        playbackController.seekToPrevious()
    }

    fun toggleShuffle() {
        val next = !uiState.value.dspSettings.shuffleEnabled
        viewModelScope.launch { repository.setShuffle(next) }
        playbackController.setShuffleEnabled(next)
    }

    fun cycleRepeatMode() {
        val next = (uiState.value.dspSettings.repeatMode + 1) % 3
        viewModelScope.launch { repository.setRepeatMode(next) }
        playbackController.setRepeatMode(next)
    }

    fun toggleFavorite(track: TrackEntity) {
        viewModelScope.launch { repository.toggleFavorite(track) }
    }

    fun deleteTrack(track: TrackEntity) {
        viewModelScope.launch {
            repository.deleteTrack(track.id)
            _statusBanner.value = "Трек «${track.title}» удалён из медиатеки"
        }
    }

    fun importDeviceTracks(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val added = repository.importDeviceAudio(uris)
            _statusBanner.value = if (added > 0) {
                "Добавлено треков: $added"
            } else {
                "Выбранные треки уже есть в медиатеке"
            }
        }
    }

    fun addWatchedFolder(treeUri: Uri) {
        viewModelScope.launch {
            _isSyncingFolders.value = true
            val summary = repository.addAndSyncFolder(treeUri)
            _isSyncingFolders.value = false
            repository.startDynamicFolderWatching(viewModelScope) { summaries ->
                val added = summaries.sumOf { it.addedCount }
                val removed = summaries.sumOf { it.removedCount }
                if (added > 0 || removed > 0) {
                    _statusBanner.value = "Синхронизация папок: +$added / -$removed"
                }
            }
            _statusBanner.value = "Папка «${summary.folderName}»: найдено ${summary.totalCount} треков"
        }
    }

    fun syncWatchedFolders(silent: Boolean = false) {
        viewModelScope.launch {
            _isSyncingFolders.value = true
            val summaries = repository.syncAllWatchedFolders()
            _isSyncingFolders.value = false
            if (!silent) {
                val added = summaries.sumOf { it.addedCount }
                val removed = summaries.sumOf { it.removedCount }
                _statusBanner.value = if (added > 0 || removed > 0) {
                    "Синхронизировано: +$added / -$removed"
                } else {
                    "Все папки актуальны"
                }
            }
        }
    }

    fun removeWatchedFolder(folder: WatchedFolderEntity) {
        viewModelScope.launch {
            repository.removeWatchedFolder(folder)
            _statusBanner.value = "Отслеживание папки «${folder.displayName}» остановлено"
        }
    }

    // Selection Mode for Batch Metadata Editing
    fun enterSelectionMode(initialTrackId: Long? = null) {
        _isSelectionMode.value = true
        if (initialTrackId != null) {
            _selectedTrackIds.value = setOf(initialTrackId)
        }
    }

    fun toggleTrackSelection(trackId: Long) {
        _selectedTrackIds.update { current ->
            if (trackId in current) current - trackId else current + trackId
        }
    }

    fun selectAllFiltered() {
        val ids = uiState.value.filteredTracks.map { it.id }.toSet()
        _selectedTrackIds.value = ids
    }

    fun clearSelectionMode() {
        _isSelectionMode.value = false
        _selectedTrackIds.value = emptySet()
    }

    fun deleteSelectedTracks() {
        val ids = _selectedTrackIds.value
        val toDelete = uiState.value.allTracks.filter { it.id in ids && it.isDeviceTrack }
        viewModelScope.launch {
            toDelete.forEach { repository.deleteTrack(it.id) }
            clearSelectionMode()
            _statusBanner.value = if (toDelete.isNotEmpty()) {
                "Удалено локальных треков: ${toDelete.size}"
            } else {
                "Встроенные треки нельзя удалить"
            }
        }
    }

    fun saveSingleTrackMetadata(
        track: TrackEntity,
        payload: Id3TagPayload,
        newCoverUri: Uri?,
        resetCoverToDefault: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.updateSingleTrackMetadata(
                track = track,
                payload = payload,
                newCoverUri = newCoverUri,
                resetCoverToDefault = resetCoverToDefault
            )
            res.updatedTracks.firstOrNull()?.let { updated ->
                if (uiState.value.currentTrack?.id == updated.id) {
                    updateAccentForTrack(updated)
                }
            }
            _statusBanner.value = if (res.id3FilesWritten > 0) {
                "Теги ID3v2.3 записаны в файл"
            } else {
                "Метаданные обновлены в библиотеке"
            }
        }
    }

    fun saveBatchMetadata(
        tracks: List<TrackEntity>,
        edit: BatchMetadataEdit
    ) {
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            val res = repository.batchUpdateMetadata(tracks, edit)
            uiState.value.currentTrack?.let { cur ->
                res.updatedTracks.find { it.id == cur.id }?.let { updateAccentForTrack(it) }
            }
            clearSelectionMode()
            _statusBanner.value = if (res.id3FilesWritten > 0) {
                "Обновлено треков: ${res.updatedTracks.size} (ID3v2.3 в ${res.id3FilesWritten} файлах)"
            } else {
                "Обновлено треков: ${res.updatedTracks.size}"
            }
        }
    }

    fun createPlaylist(name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createPlaylist(name, description)
            _statusBanner.value = "Плейлист «${name.trim()}» создан"
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            _statusBanner.value = "Плейлист удалён"
        }
    }

    fun addTrackToPlaylist(playlistId: Long, track: TrackEntity, playlistName: String) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, track.id)
            _statusBanner.value = "Добавлено в «$playlistName»"
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun setEqEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setEqEnabled(enabled) }
    }

    fun selectPreset(preset: EqPreset) {
        viewModelScope.launch { repository.setEqPreset(preset.index, preset.bandsMb) }
    }

    fun updateBandLevel(bandIndex: Int, levelMb: Int) {
        val current = uiState.value.dspSettings.bandLevelsMb.toMutableList()
        if (bandIndex in current.indices) {
            current[bandIndex] = levelMb
            viewModelScope.launch { repository.setEqBands(current) }
        }
    }

    fun updateBassBoost(strength: Int) {
        viewModelScope.launch { repository.setBassBoost(strength) }
    }

    fun updateVirtualizer(strength: Int) {
        viewModelScope.launch { repository.setVirtualizer(strength) }
    }

    fun updatePlaybackSpeed(speed: Float) {
        viewModelScope.launch { repository.setPlaybackSpeed(speed) }
        playbackController.setPlaybackSpeed(speed)
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _sleepTimerRemainingSec.value = null
            _statusBanner.value = "Таймер сна отключён"
            return
        }
        val totalSec = minutes * 60
        _sleepTimerRemainingSec.value = totalSec
        _statusBanner.value = "Таймер сна установлен на $minutes мин."
        sleepTimerJob = viewModelScope.launch {
            var remaining = totalSec
            while (isActive && remaining > 0) {
                delay(1000L)
                remaining--
                _sleepTimerRemainingSec.value = remaining
            }
            if (isActive) {
                playbackController.pause()
                _sleepTimerRemainingSec.value = null
                _statusBanner.value = "Таймер сна: воспроизведение остановлено"
            }
        }
    }

    private data class MetaHolder(
        val queue: List<TrackEntity>,
        val selectedUri: String?,
        val accentColor: Color,
        val sleepRemainingSec: Int?,
        val banner: String?
    )

    private data class SelectionHolder(
        val selectedIds: Set<Long>,
        val isSelectionMode: Boolean,
        val isSyncingFolders: Boolean,
        val watchedFolders: List<WatchedFolderEntity>
    )
}
