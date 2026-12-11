package com.example.audio

import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import com.example.data.local.MusicDao
import com.example.data.local.WatchedFolderEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class FolderSyncSummary(
    val folderName: String,
    val addedCount: Int,
    val removedCount: Int,
    val totalCount: Int
)

class LocalFolderWatcher(
    private val context: Context,
    private val musicDao: MusicDao
) {
    private val syncMutex = Mutex()
    private val registeredObservers = mutableMapOf<String, ContentObserver>()
    private var pollingJob: Job? = null
    private var debounceJob: Job? = null

    private val supportedExtensions = setOf("mp3", "flac", "wav", "m4a", "ogg", "aac", "opus")

    suspend fun registerAndSyncFolder(treeUri: Uri): FolderSyncSummary = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {}
        }

        val displayName = queryTreeDisplayName(treeUri)
            ?: treeUri.lastPathSegment?.substringAfterLast(':')?.ifBlank { "Музыка" }
            ?: "Локальная папка"

        val existing = musicDao.getWatchedFolderByUri(treeUri.toString())
        val folderEntity = existing ?: WatchedFolderEntity(
            treeUriString = treeUri.toString(),
            displayName = displayName,
            trackCount = 0,
            lastSyncedAt = System.currentTimeMillis()
        )
        if (existing == null) {
            musicDao.upsertWatchedFolder(folderEntity)
        }

        syncSingleFolder(treeUri, displayName)
    }

    suspend fun syncAllWatchedFolders(): List<FolderSyncSummary> = withContext(Dispatchers.IO) {
        val folders = musicDao.getAllWatchedFolders()
        folders.mapNotNull { folder ->
            runCatching {
                val uri = Uri.parse(folder.treeUriString)
                syncSingleFolder(uri, folder.displayName)
            }.getOrNull()
        }
    }

    suspend fun removeWatchedFolder(folder: WatchedFolderEntity) = withContext(Dispatchers.IO) {
        unregisterObserver(folder.treeUriString)
        musicDao.deleteAllFolderTracks(folder.treeUriString)
        musicDao.deleteWatchedFolder(folder.id)
    }

    fun startDynamicWatching(
        scope: CoroutineScope,
        onChangesDetected: (List<FolderSyncSummary>) -> Unit
    ) {
        scope.launch(Dispatchers.IO) {
            val folders = musicDao.getAllWatchedFolders()
            refreshObservers(folders, scope, onChangesDetected)
        }

        if (pollingJob?.isActive == true) return
        pollingJob = scope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(12_000L)
                val folders = musicDao.getAllWatchedFolders()
                if (folders.isNotEmpty()) {
                    refreshObservers(folders, scope, onChangesDetected)
                    val summaries = syncAllWatchedFolders()
                    if (summaries.any { it.addedCount > 0 || it.removedCount > 0 }) {
                        onChangesDetected(summaries)
                    }
                }
            }
        }
    }

    fun stopDynamicWatching() {
        pollingJob?.cancel()
        pollingJob = null
        debounceJob?.cancel()
        debounceJob = null
        registeredObservers.values.forEach { observer ->
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
        registeredObservers.clear()
    }

    private fun refreshObservers(
        folders: List<WatchedFolderEntity>,
        scope: CoroutineScope,
        onChangesDetected: (List<FolderSyncSummary>) -> Unit
    ) {
        val activeUris = folders.map { it.treeUriString }.toSet()
        val toRemove = registeredObservers.keys.filter { it !in activeUris }
        toRemove.forEach { unregisterObserver(it) }

        folders.forEach { folder ->
            if (!registeredObservers.containsKey(folder.treeUriString)) {
                runCatching {
                    val treeUri = Uri.parse(folder.treeUriString)
                    val rootId = DocumentsContract.getTreeDocumentId(treeUri)
                    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootId)
                    val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                        override fun onChange(selfChange: Boolean) {
                            debounceJob?.cancel()
                            debounceJob = scope.launch(Dispatchers.IO) {
                                delay(700L)
                                val summary = syncSingleFolder(treeUri, folder.displayName)
                                if (summary.addedCount > 0 || summary.removedCount > 0) {
                                    onChangesDetected(listOf(summary))
                                }
                            }
                        }
                    }
                    context.contentResolver.registerContentObserver(childrenUri, true, observer)
                    registeredObservers[folder.treeUriString] = observer
                }
            }
        }
    }

    private fun unregisterObserver(treeUriString: String) {
        registeredObservers.remove(treeUriString)?.let { observer ->
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }

    private suspend fun syncSingleFolder(treeUri: Uri, displayName: String): FolderSyncSummary =
        syncMutex.withLock {
            val treeKey = treeUri.toString()
            val discoveredUris = scanTreeRecursively(treeUri)
            val discoveredUriStrings = discoveredUris.map { it.toString() }.toSet()

            val existingTracks = musicDao.getTracksByFolderUri(treeKey)
            val existingUriStrings = existingTracks.map { it.uriString }.toSet()

            val newUris = discoveredUris.filter { it.toString() !in existingUriStrings }
            var addedCount = 0
            if (newUris.isNotEmpty()) {
                val imported = DeviceAudioImporter.importAudioUris(
                    context = context,
                    uris = newUris,
                    folderTreeUri = treeKey
                )
                for (track in imported) {
                    val existingByUri = musicDao.getTrackByUri(track.uriString)
                    if (existingByUri == null) {
                        musicDao.insertTrack(track)
                        addedCount++
                    } else if (existingByUri.folderTreeUri != treeKey) {
                        musicDao.updateTrack(existingByUri.copy(folderTreeUri = treeKey))
                    }
                }
            }

            val removedUris = existingUriStrings.filter { it !in discoveredUriStrings }
            val removedCount = removedUris.size
            if (removedCount > 0) {
                if (discoveredUriStrings.isEmpty()) {
                    musicDao.deleteAllFolderTracks(treeKey)
                } else {
                    musicDao.deleteMissingFolderTracks(treeKey, discoveredUriStrings.toList())
                }
            }

            val existingFolder = musicDao.getWatchedFolderByUri(treeKey)
            val updatedFolder = (existingFolder ?: WatchedFolderEntity(
                treeUriString = treeKey,
                displayName = displayName
            )).copy(
                displayName = displayName,
                trackCount = discoveredUris.size,
                lastSyncedAt = System.currentTimeMillis()
            )
            musicDao.upsertWatchedFolder(updatedFolder)

            FolderSyncSummary(
                folderName = displayName,
                addedCount = addedCount,
                removedCount = removedCount,
                totalCount = discoveredUris.size
            )
        }

    private fun scanTreeRecursively(treeUri: Uri): List<Uri> {
        val results = mutableListOf<Uri>()
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val queue = ArrayDeque<String>()
        queue.add(rootDocId)

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )

        while (queue.isNotEmpty()) {
            val currentDocId = queue.removeFirst()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, currentDocId)
            runCatching {
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)

                    while (cursor.moveToNext()) {
                        val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                        val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "" else ""
                        val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) ?: "" else ""

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            queue.add(docId)
                        } else {
                            val ext = name.substringAfterLast('.', "").lowercase()
                            if (mime.startsWith("audio/") || ext in supportedExtensions) {
                                results.add(DocumentsContract.buildDocumentUriUsingTree(treeUri, docId))
                            }
                        }
                    }
                }
            }
        }
        return results
    }

    private fun queryTreeDisplayName(treeUri: Uri): String? {
        return runCatching {
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val rootUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
            context.contentResolver.query(
                rootUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
                } else null
            }
        }.getOrNull()
    }
}
