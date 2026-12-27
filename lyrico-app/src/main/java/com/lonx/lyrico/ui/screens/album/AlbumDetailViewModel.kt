package com.lonx.lyrico.ui.screens.album

import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.data.artwork.CoverCandidate
import com.lonx.lyrico.data.db.dao.ArtistCoverCandidateRow
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.data.db.entity.ArtistEntity
import com.lonx.lyrico.data.song.library.LibraryIndexRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

class AlbumDetailViewModel(
    libraryIndexRepository: LibraryIndexRepository,
    albumId: Long
) : ViewModel() {

    val album: StateFlow<AlbumEntity?> = libraryIndexRepository
        .observeAlbumById(albumId)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            null
        )

    internal val artists: StateFlow<List<AlbumArtistRow>?> = combine(
        libraryIndexRepository.observeArtistsByAlbumId(albumId),
        libraryIndexRepository.observeArtistCoverCandidates(),
    ) { artists, candidates -> albumArtistRows(artists, candidates) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val songs: StateFlow<List<SongListRow>?> = libraryIndexRepository
        .observeSongsByAlbumId(albumId)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            null
        )
}

internal data class AlbumArtistRow(val artist: ArtistEntity, val candidates: List<CoverCandidate>)

internal fun albumArtistRows(
    artists: List<ArtistEntity>,
    candidates: List<ArtistCoverCandidateRow>,
): List<AlbumArtistRow> {
    // 海报也可能嵌在其他专辑里。沿用艺术家页的候选顺序，只转换本页艺术家的 URI。
    val ids = artists.mapTo(hashSetOf()) { it.id }
    val byArtist = candidates.asSequence()
        .filter { it.artistId in ids }
        .groupBy({ it.artistId }, { CoverCandidate(it.uri.toUri(), it.lastModified) })
    return artists.map { AlbumArtistRow(it, byArtist[it.id].orEmpty()) }
}
