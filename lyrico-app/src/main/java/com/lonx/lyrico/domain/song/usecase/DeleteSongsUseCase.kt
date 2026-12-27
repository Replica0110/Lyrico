package com.lonx.lyrico.domain.song.usecase

import android.content.IntentSender
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.song.file.DeleteSongFileResult
import com.lonx.lyrico.data.song.file.SongFileRepository
import com.lonx.lyrico.data.song.library.SongLibraryRepository
import com.lonx.lyrico.data.song.scan.LibraryOperationLock

class DeleteSongsUseCase(
    private val songFileRepository: SongFileRepository,
    private val songLibraryRepository: SongLibraryRepository,
    private val operationLock: LibraryOperationLock,
) {
    suspend operator fun invoke(songs: List<SongListRow>): DeleteSongsResult = operationLock.withLock {
        if (songs.isEmpty()) {
            return@withLock DeleteSongsResult(total = 0, deletedUris = emptyList(), items = emptyList())
        }

        val fileResult = songFileRepository.deleteFiles(songs)
        val deletedUris = fileResult.items
            .filter { item ->
                item.result == DeleteSongFileResult.Deleted ||
                    item.result == DeleteSongFileResult.AlreadyMissing
            }
            .map { it.song.uri }

        if (deletedUris.isNotEmpty()) {
            songLibraryRepository.deleteSongsByUris(deletedUris)
        }

        DeleteSongsResult(
            total = songs.size,
            deletedUris = deletedUris,
            items = fileResult.items.map { item ->
                DeleteSongsItemResult(item.song, item.result)
            }
        )
    }
}

data class DeleteSongsResult(
    val total: Int,
    val deletedUris: List<String>,
    val items: List<DeleteSongsItemResult>
) {
    val deleted: Int get() = deletedUris.size

    val permissionRequired: IntentSender?
        get() = items.firstNotNullOfOrNull { item ->
            (item.result as? DeleteSongFileResult.PermissionRequired)?.intentSender
        }
}

data class DeleteSongsItemResult(
    val song: SongListRow,
    val result: DeleteSongFileResult
)
