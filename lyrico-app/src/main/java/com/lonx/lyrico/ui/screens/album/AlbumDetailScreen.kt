package com.lonx.lyrico.ui.screens.album

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.library.sortableAlbumYear
import com.lonx.lyrico.ui.components.artist.ArtistListItemContent
import com.lonx.lyrico.ui.components.cover.CoverImage
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.library.AlbumPlaceholder
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.LibraryDetailGrid
import com.lonx.lyrico.ui.components.library.illustration.ArtistsIllustration
import com.lonx.lyrico.ui.components.song.SongListContext
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.navigation.ArtistDetailDestination
import com.lonx.lyrico.ui.screens.library.AlbumDetailHeader
import com.lonx.lyrico.ui.screens.library.LibraryDetailScreen
import com.lonx.lyrico.ui.theme.LocalUiEngine
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun AlbumDetailScreen(navigator: AppNavigator, albumId: Long) {
    val viewModel: AlbumDetailViewModel = koinViewModel(parameters = { parametersOf(albumId) })
    val albumActionsViewModel: AlbumActionsViewModel = koinViewModel()
    val album by viewModel.album.collectAsStateWithLifecycle()
    val loadedSongs by viewModel.songs.collectAsStateWithLifecycle()
    val songs = loadedSongs.orEmpty()
    val albumActionsUiState by albumActionsViewModel.uiState.collectAsStateWithLifecycle()
    val deletingAlbumIds by albumActionsViewModel.deletingAlbumIds.collectAsStateWithLifecycle()
    val deleted = albumActionsUiState.deletedAlbumId == albumId
    val actionsEnabled = albumId !in deletingAlbumIds && !deleted
    val title = stringResource(R.string.album_detail_title)
    val albumName = album?.name?.takeIf(String::isNotBlank) ?: title
    val albumArtist = album?.albumArtist?.takeIf(String::isNotBlank)
        ?: songs.firstNotNullOfOrNull { it.albumArtist?.trim()?.takeIf(String::isNotBlank) }
        ?: stringResource(R.string.unknown_album_artist)
    val context = LocalContext.current
    var showDeleteAlbumDialog by remember { mutableStateOf(false) }
    var closingDeleteDialog by remember { mutableStateOf(false) }
    AlbumActionMessages(albumActionsViewModel)
    LaunchedEffect(deleted, closingDeleteDialog) {
        if (deleted && !closingDeleteDialog) {
            navigator.back()
        }
    }

    Box(Modifier.fillMaxSize()) {
        LibraryDetailScreen(
            navigator = navigator,
            loadedSongs = loadedSongs,
            songContext = SongListContext.Album,
            songActionsEnabled = actionsEnabled,
            name = albumName,
            relatedTab = stringResource(R.string.album_participating_artists),
            header = {
                AlbumDetailHeader(
                    name = albumName,
                    subtitle = albumArtist,
                    songs = songs,
                    year = album?.year.sortableAlbumYear(),
                ) { modifier ->
                    val shape = RoundedCornerShape(14.dp)
                    CoverImage(
                        uri = album?.coverSongUri ?: songs.firstOrNull()?.uri,
                        lastModified = album?.coverSongLastModified ?: songs.firstOrNull()?.fileLastModified ?: 0L,
                        previewEnabled = true,
                        contentDescription = albumName,
                        modifier = modifier.shadow(6.dp, shape),
                        shape = shape,
                        placeholder = { AlbumPlaceholder() },
                    )
                }
            },
            actions = {
                if (actionsEnabled && songs.isNotEmpty()) {
                    val onShare = { albumActionsViewModel.shareAlbum(context, songs) }
                    val onDelete = { showDeleteAlbumDialog = true }
                    val onCalculate = { albumActionsViewModel.calculateAlbumReplayGain(songs) }
                    when (LocalUiEngine.current) {
                        UiEngine.SALT -> AlbumActionsMenuSalt(
                            albumActionsUiState.isCalculatingAlbumReplayGain, onShare, onDelete, onCalculate,
                        )
                        UiEngine.MIUIX -> AlbumActionsMenuMiuix(
                            albumActionsUiState.isCalculatingAlbumReplayGain, onShare, onDelete, onCalculate,
                        )
                    }
                }
            },
        ) {
            val artists = viewModel.artists.collectAsStateWithLifecycle().value
            LibraryDetailGrid {
                if (artists != null && artists.isEmpty()) {
                    item("empty") {
                        IllustratedEmptyState(
                            illustration = { ArtistsIllustration(it) },
                            title = stringResource(R.string.empty_artists_title),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                items(artists.orEmpty(), key = { it.artist.id }) { (artist, candidates) ->
                    ArtistListItemContent(
                        artist = artist,
                        coverCandidates = candidates,
                        modifier = Modifier.fillMaxWidth()
                            .clickable(enabled = actionsEnabled) {
                                navigator.navigate(ArtistDetailDestination(artistId = artist.id))
                            }
                            .padding(vertical = 8.dp),
                    )
                }
            }
        }

        YesNoDialog(
            title = stringResource(R.string.dialog_delete_album_title),
            show = showDeleteAlbumDialog,
            summary = stringResource(
                R.string.dialog_delete_album_content,
                songs.size,
                albumName
            ),
            onConfirm = {
                if (showDeleteAlbumDialog && actionsEnabled) {
                    showDeleteAlbumDialog = false
                    closingDeleteDialog = true
                    albumActionsViewModel.deleteAlbum(albumId, songs)
                }
            },
            onDismissRequest = { showDeleteAlbumDialog = false },
            onDismissFinished = { closingDeleteDialog = false },
        )

        AlbumReplayGainProgressBottomSheet(
            uiState = albumActionsUiState,
            onDismissRequest = albumActionsViewModel::closeAlbumReplayGainProgressDialog,
            onDismissFinished = albumActionsViewModel::clearAlbumReplayGainProgressDialog,
            onAbort = albumActionsViewModel::cancelAlbumReplayGain
        )
    }
}
