package com.lonx.lyrico.ui.screens.album

import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.song.library.LibraryIndexRepository
import com.lonx.lyrico.domain.song.usecase.DeleteSongsResult
import com.lonx.lyrico.domain.song.usecase.DeleteSongsUseCase
import com.lonx.lyrico.ui.SharedSelectionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/** 用户确认后允许离页，列表和详情共用同一组正在删除的专辑。 */
internal class AlbumDeletionManager(
    private val libraryIndexRepository: LibraryIndexRepository,
    private val deleteSongs: DeleteSongsUseCase,
    private val selection: SharedSelectionManager,
    private val appScope: CoroutineScope,
) {
    private val pending = MutableStateFlow(emptySet<Long>())
    val pendingAlbumIds = pending.asStateFlow()

    fun delete(albumId: Long, songs: List<SongListRow>?): Deferred<DeleteSongsResult>? {
        if (albumId in pending.getAndUpdate { it + albumId }) return null
        return appScope.async {
            try {
                val result = deleteSongs(songs ?: libraryIndexRepository.getSongsByAlbumId(albumId))
                withContext(Dispatchers.Main.immediate) {
                    selection.removeUris(result.deletedUris)
                }
                result
            } finally {
                pending.update { it - albumId }
            }
        }
    }
}
