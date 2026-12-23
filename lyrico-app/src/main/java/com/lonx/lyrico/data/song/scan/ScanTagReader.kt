package com.lonx.lyrico.data.song.scan

import com.lonx.audiotag.model.AudioTagData
import com.lonx.lyrico.data.db.dao.SongSyncInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive

private const val MAX_TAG_READS = 4
internal const val SHORT_AUDIO_THRESHOLD_MS = 60_000L

internal sealed interface ScanTagRead {
    data object Unchanged : ScanTagRead
    data class ShortAudio(val duration: Long) : ScanTagRead
    class Pending(val existingId: Long, private val tags: Deferred<Result<AudioTagData>>) : ScanTagRead {
        suspend fun await(): AudioTagData = tags.await().getOrThrow()
    }
}

internal fun LibraryScanRequest.shouldSkipDuration(duration: Long): Boolean =
    ignoreShortAudio && duration in 1L..SHORT_AUDIO_THRESHOLD_MS

// Only the read runs ahead. Limit both open descriptors and completed results waiting for a slow file.
internal suspend fun readScanTags(
    songs: List<SafScannedSongFile>,
    existing: Map<String, SongSyncInfo>,
    request: LibraryScanRequest,
    read: suspend (SongFile) -> AudioTagData,
    consume: suspend (Int, SafScannedSongFile, ScanTagRead) -> Unit
) = coroutineScope {
    fun skipped(file: SongFile, info: SongSyncInfo?): ScanTagRead? {
        val unchanged = !request.fullRescan && info != null &&
            info.fileLastModified == file.lastModified &&
            info.fileSize == file.fileSize &&
            info.filePath == file.filePath
        val duration = when {
            file.duration > 0L -> file.duration
            unchanged -> info.durationMilliseconds.toLong()
            else -> 0L
        }
        if (request.shouldSkipDuration(duration)) return ScanTagRead.ShortAudio(duration)
        return if (unchanged) ScanTagRead.Unchanged else null
    }

    fun schedule(file: SongFile, info: SongSyncInfo?) =
        ScanTagRead.Pending(info?.id ?: 0L, async {
            try {
                Result.success(read(file))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                // Deliver a single file failure to the scan without cancelling the other reads.
                Result.failure(error)
            }
        })

    // 预读窗口只计实际读文件的任务。跳过的歌曲按原顺序交付，不为它们缓存结果。
    val pending = ArrayDeque<IndexedValue<ScanTagRead.Pending>>(MAX_TAG_READS)
    var next = 0
    for ((index, song) in songs.withIndex()) {
        ensureActive()
        if (pending.firstOrNull()?.index != index) {
            val file = song.songFile
            val info = existing[file.uri.toString()]
            val skip = skipped(file, info)
            if (skip != null) {
                consume(index, song, skip)
                continue
            }
            pending.addLast(IndexedValue(index, schedule(file, info)))
            next = index + 1
        }
        while (pending.size < MAX_TAG_READS && next < songs.size) {
            ensureActive()
            val candidate = songs[next].songFile
            val info = existing[candidate.uri.toString()]
            if (skipped(candidate, info) == null) {
                pending.addLast(IndexedValue(next, schedule(candidate, info)))
            }
            next++
        }
        consume(index, song, pending.removeFirst().value)
    }
}
