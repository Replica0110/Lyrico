package com.lonx.lyrico.ui.screens.library

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.domain.song.usecase.DeleteSongsUseCase
import com.lonx.lyrico.domain.song.usecase.RenameSongUseCase
import com.lonx.lyrico.platform.player.ExternalPlayerLauncher
import com.lonx.lyrico.ui.SharedSelectionManager
import kotlinx.coroutines.launch


class SongSelectionViewModel(
    private val deleteSongsUseCase: DeleteSongsUseCase,
    private val renameSongUseCase: RenameSongUseCase,
    private val externalPlayerLauncher: ExternalPlayerLauncher,
    private val selectionManager: SharedSelectionManager
) : ViewModel() {

    val selectedSongUris = selectionManager.selectedUris
    val isSelectionMode = selectionManager.isSelectionMode
    val swipeAnchorUri = selectionManager.swipeAnchorUri

    fun toggleSelection(uri: String) {
        selectionManager.toggle(uri)
    }

    fun swipeSelect(song: SongListRow, visibleSongs: List<SongListRow>) {
        selectionManager.selectSwipeRange(
            uri = song.uri,
            visibleUris = visibleSongs.map { it.uri }
        )
    }

    fun exitSelectionMode() {
        selectionManager.exitSelectionMode()
    }

    fun deselectAll() {
        selectionManager.deselectAll()
    }

    fun selectAll(songs: List<SongListRow>) {
        selectionManager.selectAll(songs.map { it.uri }.toSet())
    }

    fun setSelectionUris(): Boolean {
        val selectedUris = selectedSongUris.value
        if (selectedUris.isEmpty()) return false

        selectionManager.setUris(selectedUris)
        return true
    }

    fun play(context: Context, song: SongListRow, onFailure: (String) -> Unit) {
        viewModelScope.launch { externalPlayerLauncher.launch(context, song.uri.toUri(), onFailure) }
    }

    fun delete(song: SongListRow) {
        viewModelScope.launch {
            deleteSongsUseCase(listOf(song))
        }
    }

    fun batchDelete(songs: List<SongListRow>) {
        val selectedUris = selectedSongUris.value
        val toDelete = songs.filter { it.uri in selectedUris }

        viewModelScope.launch {
            deleteSongsUseCase(toDelete)
            exitSelectionMode()
        }
    }

    fun batchShare(context: Context, songs: List<SongListRow>) {
        val selectedUris = selectedSongUris.value
        val toShare = songs.filter { it.uri in selectedUris }
        if (toShare.isEmpty()) return

        val uris = toShare.map { it.uri.toUri() }.toCollection(ArrayList())

        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "audio/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(
            Intent.createChooser(
                intent,
                context.getString(R.string.share_chooser_title)
            )
        )
    }

    fun renameSong(song: SongListRow, newFileName: String) {
        viewModelScope.launch {
            renameSongUseCase(song, newFileName)
        }
    }
}
