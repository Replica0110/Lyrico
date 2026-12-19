package com.lonx.lyrico.domain.song.usecase

import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.song.file.RenameSongFileResult
import com.lonx.lyrico.data.song.file.SongFileRepository
import com.lonx.lyrico.data.song.library.SongLibraryRepository
import com.lonx.lyrico.data.song.scan.LibraryOperationLock
import kotlinx.coroutines.CancellationException

class RenameSongUseCase(
    private val songFileRepository: SongFileRepository,
    private val songLibraryRepository: SongLibraryRepository,
    private val operationLock: LibraryOperationLock
) {
    suspend operator fun invoke(song: SongListRow, newFileName: String): RenameSongFileResult =
        operationLock.withLock {
            val result = songFileRepository.renameFile(song, newFileName)
            if (result is RenameSongFileResult.Success) {
                try {
                    songLibraryRepository.synchronizeRenamedSong(song.id, result)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    return@withLock RenameSongFileResult.Failed(e)
                }
            }
            result
        }
}
