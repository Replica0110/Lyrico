package com.lonx.lyrico.data.song.file

import com.lonx.lyrico.data.db.dao.SongListRow

interface SongFileRepository {
    suspend fun deleteFile(song: SongListRow): DeleteSongFileResult

    suspend fun deleteFiles(songs: List<SongListRow>): BatchSongFileOperationResult

    suspend fun renameFile(
        song: SongListRow,
        newFileName: String
    ): RenameSongFileResult
}
