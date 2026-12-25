package com.lonx.lyrico.data.song.scan

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.lonx.audiotag.model.AudioTagData
import com.lonx.lyrico.data.db.LyricoDatabase
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.data.db.entity.SongLyricsEntity
import com.lonx.lyrico.data.log.AppLogLevel
import com.lonx.lyrico.data.log.AppLogRepository
import com.lonx.lyrico.data.log.AppLogType
import com.lonx.lyrico.data.log.recordOperation
import com.lonx.lyrico.data.log.withLogOperation
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.song.library.LibraryIndexRepository
import com.lonx.lyrico.data.song.mapper.SongMetadataMapper
import com.lonx.lyrico.data.song.tag.AudioTagReadOptions
import com.lonx.lyrico.data.song.tag.AudioTagRepository
import com.lonx.lyrico.platform.storage.UriUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class LibraryScanRepositoryImpl(
    private val context: Context,
    private val database: LyricoDatabase,
    private val mediaScanner: MediaScanner,
    private val settingsRepository: SettingsRepository,
    private val audioTagRepository: AudioTagRepository,
    private val songMetadataMapper: SongMetadataMapper,
    private val libraryIndexRepository: LibraryIndexRepository,
    private val appLogRepository: AppLogRepository,
    private val operationLock: LibraryOperationLock
) : LibraryScanRepository {

    private val songDao = database.songDao()
    private val folderDao = database.folderDao()

    override suspend fun synchronize(
        request: LibraryScanRequest,
        onProgress: suspend (LibraryScanProgress) -> Unit
    ): LibraryScanResult {
        return operationLock.withLock {
            withContext(Dispatchers.IO) {
                withLogOperation("library-scan") { synchronizeLocked(request, onProgress) }
            }
        }
    }

    private suspend fun synchronizeLocked(
        request: LibraryScanRequest,
        onProgress: suspend (LibraryScanProgress) -> Unit
    ): LibraryScanResult = try {
        coroutineScope {
            val started = System.nanoTime()
            var filteredShort = 0
            var unchanged = 0
            Log.d(TAG, "Start library sync: fullRescan=${request.fullRescan}")
            onProgress(LibraryScanProgress(stage = LibraryScanStage.LISTING_FILES))

            val removedSafFolders = if (request.removeMissingSafFolders) {
                removeSafFoldersWithoutPermission()
            } else {
                0
            }
            val dbSyncInfos = songDao.getAllSyncInfo()
            val dbSongMap = dbSyncInfos.associateBy { it.uri }

            val deviceUris = mutableSetOf<String>()
            val impactedFolderIds = mutableSetOf<Long>()
            val scannedFolderIds = mutableMapOf<Pair<Long, String>, Long>()
            val failures = mutableListOf<LibraryScanFailure>()
            var pending = mutableListOf<ScannedSongMetadata>()
            var writer: Deferred<Unit>? = null
            var pendingLyricsChars = 0
            var inserted = 0
            var updated = 0
            val separator = settingsRepository.separator.first()

            val safFolders = if (request.folderIds == null) {
                folderDao.getSafFolders()
            } else {
                folderDao.getScanRootFoldersFor(request.folderIds)
            }
            val safFolderById = safFolders.associateBy { it.id }
            val safScanResult = mediaScanner.querySongsFromSafFolders(safFolders)
            val deviceSongs = safScanResult.songs
            safScanResult.failedFolderIds.forEach { folderId ->
                val folder = safFolderById.getValue(folderId)
                failures.add(
                    LibraryScanFailure(
                        uri = folder.treeUri,
                        fileName = folder.path,
                        stage = LibraryScanFailureStage.Collecting,
                        message = "无法读取目录，请检查存储状态和访问权限"
                    )
                )
            }
            appLogRepository.recordOperation(AppLogType.APP, TAG, "Scan enumeration finished",
                "fullRescan=${request.fullRescan}\nignoreShortAudio=${request.ignoreShortAudio}\n" +
                    "roots=${safFolders.map { it.id }}\nfiles=${deviceSongs.size}\n" +
                    "successfulRoots=${safScanResult.successfulFolderIds}\nfailedRoots=${safScanResult.failedFolderIds}\nmissingRoots=${safScanResult.missingFolderIds}",
                level = if (safScanResult.failedFolderIds.isEmpty()) AppLogLevel.DEBUG else AppLogLevel.WARNING)

            onProgress(
                LibraryScanProgress(
                    stage = LibraryScanStage.READING_METADATA,
                    current = 0,
                    total = deviceSongs.size
                )
            )

            // 目录解析也会写库。它与歌曲写入共用串行写入端，避免读取端在跨目录时等待事务。
            suspend fun saveBatch(batch: List<ScannedSongMetadata>, refreshCounts: Boolean) {
                if (batch.isEmpty()) return
                val songs = batch.map { metadata ->
                    val rootId = metadata.entity.folderId
                    val folderId = scannedFolderIds.getOrPut(rootId to metadata.folderPath) {
                        val root = safFolderById.getValue(rootId)
                        folderDao.upsertScannedFolderTreeAndGetLeafId(
                            rootPath = root.path,
                            folderPath = metadata.folderPath,
                            isIgnored = root.isIgnored
                        )
                    }
                    impactedFolderIds.add(folderId)
                    metadata.entity.copy(folderId = folderId)
                }
                saveScannedSongs(batch, songs)
                if (refreshCounts) songs.map { it.folderId }.distinct().forEach { folderDao.refreshSongCount(it) }
            }

            readScanTags(deviceSongs, dbSongMap, request, read = { file ->
                audioTagRepository.read(
                    uri = file.uri.toString(),
                    options = AudioTagReadOptions(
                        strict = true,
                        readPictures = false,
                        fileName = file.fileName,
                        multiValueSeparator = separator
                    )
                )
            }) { index, scannedSong, tagRead ->
                val deviceSong = scannedSong.songFile
                val deviceUriString = deviceSong.uri.toString()
                try {
                    when (tagRead) {
                        is ScanTagRead.ShortAudio -> {
                            filteredShort++
                            if (filteredShort <= 20) appLogRepository.recordOperation(AppLogType.APP, TAG, "Scan skipped short audio",
                                "uri=$deviceUriString\ndurationMs=${tagRead.duration}\nthresholdMs=$SHORT_AUDIO_THRESHOLD_MS", deviceUriString)
                            return@readScanTags
                        }
                        ScanTagRead.Unchanged -> unchanged++
                        is ScanTagRead.Pending -> {
                            val audioData = tagRead.await()
                            val duration = audioData.durationMilliseconds.toLong()
                            if (request.shouldSkipDuration(duration)) {
                                filteredShort++
                                if (filteredShort <= 20) appLogRepository.recordOperation(AppLogType.APP, TAG, "Scan skipped short audio after tag read",
                                    "uri=$deviceUriString\ndurationMs=$duration\nthresholdMs=$SHORT_AUDIO_THRESHOLD_MS", deviceUriString)
                                return@readScanTags
                            }

                            val metadata = extractSongMetadata(scannedSong, audioData, tagRead.existingId)
                            pending.add(metadata)
                            pendingLyricsChars += metadata.lyrics.orEmpty().length
                            if (metadata.isInsert) inserted++ else updated++
                        }
                    }

                    deviceUris.add(deviceUriString)
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    // The file was enumerated; a read failure alone cannot confirm its deletion.
                    deviceUris.add(deviceUriString)
                    Log.e(TAG, "Failed to process song: ${deviceSong.fileName}", e)
                    failures.add(
                        LibraryScanFailure(
                            uri = deviceUriString,
                            fileName = deviceSong.fileName,
                            stage = LibraryScanFailureStage.ReadingMetadata,
                            message = e.message ?: e::class.java.simpleName,
                            throwable = e
                        )
                    )
                } finally {
                    onProgress(
                        LibraryScanProgress(
                            stage = LibraryScanStage.READING_METADATA,
                            current = index + 1,
                            total = deviceSongs.size,
                            currentFile = deviceSong.fileName
                        )
                    )
                }

                // 一批在写，一批在读。写入异常由父协程接收，不能当作单个文件读取失败。
                val batchFull = pending.size >= MAX_PENDING_SONGS || pendingLyricsChars >= MAX_PENDING_LYRICS_CHARS
                if (batchFull && index < deviceSongs.lastIndex) {
                    writer?.await()
                    val batch = pending
                    writer = async { database.withTransaction { saveBatch(batch, refreshCounts = true) } }
                    pending = mutableListOf()
                    pendingLyricsChars = 0
                }
            }

            // 保留最终读数，避免状态合流使界面跳过最后一首。
            onProgress(LibraryScanProgress(LibraryScanStage.WRITING_DATABASE, deviceSongs.size, deviceSongs.size))
            writer?.await()
            val missingSafFolderIds = safScanResult.missingFolderIds
            val successfulScannedFolderIds = folderDao
                .getFolderTreeIds(safScanResult.successfulFolderIds)
                .toSet()

            val deletedUris = dbSyncInfos
                .filter { info ->
                    info.source == "SAF" &&
                        info.folderId in successfulScannedFolderIds &&
                        info.uri !in deviceUris
                }
                .map { it.uri }
                .toSet()

            val missingFolderSongUris = dbSyncInfos
                .filter { info -> info.source == "SAF" && info.folderId in missingSafFolderIds }
                .map { it.uri }
                .toSet()

            val allDeletedUris = deletedUris + missingFolderSongUris
            if (allDeletedUris.isNotEmpty()) {
                impactedFolderIds.addAll(
                    dbSyncInfos
                        .filter { it.uri in allDeletedUris }
                        .map { it.folderId }
                )
            }
            impactedFolderIds.addAll(missingSafFolderIds)

            database.withTransaction {
                saveBatch(pending, refreshCounts = false)
                allDeletedUris.chunked(BATCH_SIZE).forEach { chunk ->
                    songDao.deleteByUris(chunk)
                }

                missingSafFolderIds.forEach { folderId ->
                    folderDao.deleteFolderTreePermanently(folderId)
                }

                folderDao.performPostScanCleanup()
                if (allDeletedUris.isNotEmpty() || missingSafFolderIds.isNotEmpty()) {
                    libraryIndexRepository.refreshAndPruneIndexes()
                } else {
                    libraryIndexRepository.pruneOrphansInTransaction()
                }
            }

            if (failures.isEmpty()) settingsRepository.saveLastScanTime(System.currentTimeMillis())
            val result = LibraryScanResult(
                scanned = deviceSongs.size,
                inserted = inserted,
                updated = updated,
                deleted = allDeletedUris.size,
                skipped = deviceSongs.size - inserted - updated,
                failures = failures
            )
            logResult(request, result, removedSafFolders, impactedFolderIds.size, filteredShort, unchanged,
                (System.nanoTime() - started) / 1_000_000)
            onProgress(LibraryScanProgress(stage = LibraryScanStage.FINISHED))
            result
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // 等写入子协程退出后再记录原始异常，避免在已取消的扫描作用域内丢失日志。
        logException("Library synchronization failed", e)
        throw e
    }

    // 歌曲和关联索引在同一批事务内提交，后续扫描中断时已保存的曲目仍可使用。
    private suspend fun saveScannedSongs(batch: List<ScannedSongMetadata>, songs: List<SongEntity>) {
        val uris = songs.map { it.uri }
        val insertedIds = songDao.upsertAll(songs)
        val lyrics = batch.mapIndexed { index, metadata ->
            // Room 在更新已有歌曲时返回 -1，只有新歌曲才使用返回的自增 ID。
            val id = if (metadata.isInsert) insertedIds[index] else metadata.entity.id
            check(id > 0L) { "Missing song ID after scan" }
            SongLyricsEntity(id, metadata.lyrics, lyricSearchText = null)
        }
        songDao.saveRawLyrics(lyrics)
        database.songCustomTagKeyDao().replaceForSongs(batch.associate { it.entity.uri to it.customKeys })
        // 新曲目的自增 ID 在写入后才可用。
        // 同一分组的歌曲可能在后续批次移入，扫描结束后再清理空分组，保留原 ID。
        libraryIndexRepository.reindexSongsInTransaction(uris, pruneOrphans = false)
    }

    private suspend fun removeSafFoldersWithoutPermission(): Int {
        val foldersWithoutPermission = folderDao.getSafFoldersForPermissionCheck()
            .filterNot { folder ->
                UriUtils.hasPersistedReadPermission(context, folder.treeUri)
            }
        val folderIds = foldersWithoutPermission.map { it.id }
        if (folderIds.isEmpty()) return 0
        database.withTransaction {
            folderIds.forEach { folderId ->
                folderDao.deleteFolderTreePermanently(folderId)
            }
            libraryIndexRepository.refreshAndPruneIndexes()
        }
        return folderIds.size
    }

    private fun extractSongMetadata(
        file: SafScannedSongFile,
        audioData: AudioTagData,
        existingId: Long
    ): ScannedSongMetadata {
        val entity = songMetadataMapper.fromScannedFile(
            file = file.songFile,
            tag = audioData,
            folderId = file.rootFolderId,
            existingId = existingId,
            source = "SAF"
        )
        return ScannedSongMetadata(
            entity = entity,
            lyrics = audioData.lyrics,
            folderPath = file.folderPath,
            customKeys = audioData.customFields.map { it.key },
            isInsert = existingId == 0L
        )
    }

    private suspend fun logResult(
        request: LibraryScanRequest,
        result: LibraryScanResult,
        removedSafFolders: Int,
        foldersUpdated: Int,
        filteredShort: Int,
        unchanged: Int,
        elapsedMs: Long
    ) {
        try {
            appLogRepository.log(
                level = if (result.failures.isEmpty()) AppLogLevel.INFO else AppLogLevel.WARNING,
                type = AppLogType.APP,
                tag = TAG,
                message = "Library synchronization finished",
                detail = buildString {
                    appendLine("fullRescan=${request.fullRescan}")
                    appendLine("scanned=${result.scanned}")
                    appendLine("inserted=${result.inserted}")
                    appendLine("updated=${result.updated}")
                    appendLine("deleted=${result.deleted}")
                    appendLine("removedSafFolders=$removedSafFolders")
                    appendLine("foldersUpdated=$foldersUpdated")
                    appendLine("failures=${result.failures.size}")
                    appendLine("ignoreShortAudio=${request.ignoreShortAudio}")
                    appendLine("filteredShort=$filteredShort")
                    appendLine("unchanged=$unchanged")
                    appendLine("elapsedMs=$elapsedMs")
                    appendLine("failureDetails=${result.failures.take(20).map { "${it.uri}|stage=${it.stage}|${it.throwable?.javaClass?.simpleName}:${it.message}" }}")
                }
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to write scan log", e)
        }
    }

    private suspend fun logException(message: String, throwable: Throwable) {
        try {
            appLogRepository.logException(
                type = AppLogType.APP,
                tag = TAG,
                message = message,
                throwable = throwable
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to write scan exception log", e)
        }
    }

    private data class ScannedSongMetadata(
        val entity: SongEntity,
        val lyrics: String?,
        val folderPath: String,
        val customKeys: List<String>,
        val isInsert: Boolean
    )

    private companion object {
        const val TAG = "LibraryScanRepository"
        const val BATCH_SIZE = 50
        const val MAX_PENDING_SONGS = 500
        const val MAX_PENDING_LYRICS_CHARS = 2 * 1024 * 1024
    }
}
