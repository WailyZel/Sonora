package com.example

import android.Manifest
import android.graphics.Color as AndroidColor
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.TrackEntity
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.NothingSnackbar
import com.example.ui.components.WatchedFoldersDialog
import com.example.ui.screens.BatchMetadataEditorScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.SingleMetadataEditorScreen
import com.example.ui.theme.OledBlack
import com.example.ui.theme.SonoraTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.MainTab
import com.example.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            SonoraTheme {
                SonoraApp()
            }
        }
    }
}

@Composable
fun SonoraApp(viewModel: PlayerViewModel = viewModel()) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.LIBRARY) }
    var isNowPlayingOpen by rememberSaveable { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showWatchedFoldersDialog by remember { mutableStateOf(false) }
    var trackForPlaylistDialog by remember { mutableStateOf<TrackEntity?>(null) }
    var editingSingleTrack by remember { mutableStateOf<TrackEntity?>(null) }
    var isBatchEditorOpen by rememberSaveable { mutableStateOf(false) }
    var hasRequestedNotificationPerm by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onStart()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                viewModel.importDeviceTracks(uris)
            }
        }
    )

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
        onResult = { treeUri ->
            if (treeUri != null) {
                viewModel.addWatchedFolder(treeUri)
            }
        }
    )

    val ensureNotificationPermissionOnce = {
        if (!hasRequestedNotificationPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                hasRequestedNotificationPerm = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(uiState.statusBanner) {
        val msg = uiState.statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    if (currentTab != MainTab.LIBRARY &&
        !isNowPlayingOpen &&
        editingSingleTrack == null &&
        !isBatchEditorOpen
    ) {
        BackHandler { currentTab = MainTab.LIBRARY }
    }

    val currentTrack = uiState.currentTrack
    val durationMs = uiState.playback.durationMs.takeIf { it > 0L } ?: (currentTrack?.durationMs ?: 0L)
    val progress = if (durationMs > 0L) {
        (uiState.playback.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        Scaffold(
            containerColor = OledBlack,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                // Lists scroll under the floating player and fade out behind it.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, OledBlack)))
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center
                ) {
                    if (currentTrack != null) {
                        MiniPlayerBar(
                            track = currentTrack,
                            isPlaying = uiState.playback.isPlaying,
                            progress = progress,
                            onExpand = { isNowPlayingOpen = true },
                            onTogglePlayPause = {
                                ensureNotificationPermissionOnce()
                                viewModel.togglePlayPause()
                            },
                            onNext = viewModel::nextTrack,
                            modifier = Modifier
                                .widthIn(max = 560.dp)
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(modifier = Modifier.widthIn(max = 840.dp)) {
                    SonoraTabs(currentTab = currentTab, onSelect = { currentTab = it })
                    when (currentTab) {
                        MainTab.LIBRARY -> {
                            LibraryScreen(
                                uiState = uiState,
                                bottomContentPadding = innerPadding,
                                onSearchChange = viewModel::setSearchQuery,
                                onFilterChange = viewModel::setFilter,
                                onImportAudioClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                onOpenWatchedFoldersClick = { showWatchedFoldersDialog = true },
                                onShuffleAllClick = {
                                    ensureNotificationPermissionOnce()
                                    viewModel.shuffleAndPlay()
                                },
                                onTrackClick = { track ->
                                    ensureNotificationPermissionOnce()
                                    viewModel.playTrack(track)
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onEditMetadataClick = { track -> editingSingleTrack = track },
                                onAddToPlaylistClick = { track -> trackForPlaylistDialog = track },
                                onDeleteTrackClick = viewModel::deleteTrack,
                                onEnterSelectionMode = viewModel::enterSelectionMode,
                                onToggleTrackSelection = viewModel::toggleTrackSelection,
                                onSelectAllFiltered = viewModel::selectAllFiltered,
                                onClearSelection = viewModel::clearSelectionMode,
                                onOpenBatchEditorClick = { isBatchEditorOpen = true },
                                onDeleteSelectedClick = viewModel::deleteSelectedTracks
                            )
                        }

                        MainTab.PLAYLISTS -> {
                            PlaylistsScreen(
                                playlists = uiState.playlists,
                                currentTrackId = currentTrack?.id,
                                bottomContentPadding = innerPadding,
                                onCreatePlaylistClick = { showCreatePlaylistDialog = true },
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onPlayTrackInPlaylist = { track, queue ->
                                    ensureNotificationPermissionOnce()
                                    viewModel.playTrack(track, queue)
                                },
                                onShufflePlaylist = { tracks ->
                                    ensureNotificationPermissionOnce()
                                    viewModel.shuffleAndPlay(tracks)
                                },
                                onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist
                            )
                        }

                        MainTab.EQUALIZER -> {
                            EqualizerScreen(
                                dspSettings = uiState.dspSettings,
                                dspHardware = uiState.dspHardware,
                                presets = viewModel.presets,
                                sleepTimerRemainingSec = uiState.sleepTimerRemainingSec,
                                bottomContentPadding = innerPadding,
                                onEqEnabledChange = viewModel::setEqEnabled,
                                onSelectPreset = viewModel::selectPreset,
                                onBandLevelChange = viewModel::updateBandLevel,
                                onBassBoostChange = viewModel::updateBassBoost,
                                onVirtualizerChange = viewModel::updateVirtualizer,
                                onPlaybackSpeedChange = viewModel::updatePlaybackSpeed,
                                onSleepTimerChange = viewModel::setSleepTimerMinutes
                            )
                        }
                    }
                }
            }
        }

        // Now Playing Full-Screen Overlay
        AnimatedVisibility(
            visible = isNowPlayingOpen && currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            NowPlayingScreen(
                uiState = uiState,
                onClose = { isNowPlayingOpen = false },
                onTogglePlayPause = {
                    ensureNotificationPermissionOnce()
                    viewModel.togglePlayPause()
                },
                onNext = viewModel::nextTrack,
                onPrevious = viewModel::previousTrack,
                onSeekFraction = { fraction ->
                    val targetMs = (fraction * durationMs.toFloat()).toLong()
                    viewModel.seekTo(targetMs)
                },
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeatMode,
                onToggleFavorite = viewModel::toggleFavorite,
                onEditMetadata = { track -> editingSingleTrack = track },
                onAddToPlaylist = { track -> trackForPlaylistDialog = track },
                onOpenEqualizer = {
                    isNowPlayingOpen = false
                    currentTab = MainTab.EQUALIZER
                },
                onPlayQueueTrack = { track ->
                    ensureNotificationPermissionOnce()
                    viewModel.playTrack(track, uiState.activeQueue)
                }
            )
        }

        // Single-Track ID3 Metadata Editor Overlay
        AnimatedVisibility(
            visible = editingSingleTrack != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            editingSingleTrack?.let { target ->
                SingleMetadataEditorScreen(
                    track = target,
                    onClose = { editingSingleTrack = null },
                    onSave = { payload, newCoverUri, resetCover ->
                        viewModel.saveSingleTrackMetadata(target, payload, newCoverUri, resetCover)
                    }
                )
            }
        }

        // Batch Metadata Editor Overlay
        AnimatedVisibility(
            visible = isBatchEditorOpen,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            val selectedTracks = uiState.allTracks.filter { it.id in uiState.selectedTrackIds }
            BatchMetadataEditorScreen(
                tracks = selectedTracks,
                onClose = { isBatchEditorOpen = false },
                onSaveBatch = { batchEdit ->
                    viewModel.saveBatchMetadata(selectedTracks, batchEdit)
                }
            )
        }

        // Last in the box, so it is visible above the player and the editors too.
        SnackbarHost(
            hostState = snackbarHostState,
            snackbar = { data -> NothingSnackbar(data) },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp)
        )
    }

    if (showWatchedFoldersDialog) {
        WatchedFoldersDialog(
            folders = uiState.watchedFolders,
            isSyncing = uiState.isSyncingFolders,
            onDismiss = { showWatchedFoldersDialog = false },
            onPickFolder = { folderPickerLauncher.launch(null) },
            onSyncNow = { viewModel.syncWatchedFolders(silent = false) },
            onRemoveFolder = viewModel::removeWatchedFolder
        )
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylistDialog = false },
            onCreate = viewModel::createPlaylist
        )
    }

    trackForPlaylistDialog?.let { targetTrack ->
        AddToPlaylistDialog(
            track = targetTrack,
            playlists = uiState.playlists,
            onDismiss = { trackForPlaylistDialog = null },
            onSelectPlaylist = { playlist ->
                viewModel.addTrackToPlaylist(
                    playlistId = playlist.playlist.id,
                    track = targetTrack,
                    playlistName = playlist.playlist.name
                )
            },
            onRequestCreatePlaylist = { showCreatePlaylistDialog = true }
        )
    }
}

/** Section names as large serif titles at the top, instead of a bottom bar. */
@Composable
private fun SonoraTabs(currentTab: MainTab, onSelect: (MainTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup()
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        MainTab.entries.forEach { tab ->
            val selected = currentTab == tab
            val color by animateColorAsState(
                targetValue = if (selected) TextPrimary else TextMuted,
                label = "tab_color"
            )
            Text(
                text = tabLabel(tab),
                style = MaterialTheme.typography.headlineSmall,
                color = color,
                maxLines = 1,
                modifier = Modifier
                    .clip(CircleShape)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(tab) })
                    .padding(horizontal = 9.dp, vertical = 9.dp)
                    .testTag("nav_tab_${tab.name.lowercase()}")
            )
        }
    }
}

private fun tabLabel(tab: MainTab): String = when (tab) {
    MainTab.LIBRARY -> "Медиатека"
    MainTab.PLAYLISTS -> "Плейлисты"
    MainTab.EQUALIZER -> "Звук"
}
