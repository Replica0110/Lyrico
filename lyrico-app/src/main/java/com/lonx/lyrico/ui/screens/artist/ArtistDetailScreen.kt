package com.lonx.lyrico.ui.screens.artist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.audiotag.model.AudioPictureType
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.artist.ArtistInitial
import com.lonx.lyrico.ui.components.cover.CoverImage
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.image.ImageViewer
import com.lonx.lyrico.ui.components.library.AlbumActionBottomSheet
import com.lonx.lyrico.ui.components.library.AlbumGridItem
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.LibraryDetailGrid
import com.lonx.lyrico.ui.components.library.illustration.AlbumsIllustration
import com.lonx.lyrico.ui.components.poster.ArtistPosterActionsSheet
import com.lonx.lyrico.ui.components.poster.viewerItem
import com.lonx.lyrico.ui.components.song.SongListContext
import com.lonx.lyrico.ui.navigation.AlbumDetailDestination
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.screens.album.AlbumActionMessages
import com.lonx.lyrico.ui.screens.album.AlbumActionsViewModel
import com.lonx.lyrico.ui.screens.album.AlbumReplayGainProgressBottomSheet
import com.lonx.lyrico.ui.screens.library.ArtistDetailHeader
import com.lonx.lyrico.ui.screens.library.LibraryDetailScreen
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.Icon as SaltIcon
import com.moriafly.salt.ui.SaltTheme
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ArtistDetailScreen(
    navigator: AppNavigator,
    artistId: Long
) {
    val viewModel: ArtistDetailViewModel = koinViewModel(
        parameters = { parametersOf(artistId) }
    )
    val artist by viewModel.artist.collectAsStateWithLifecycle()
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()

    var selectedAlbum by remember { mutableStateOf<AlbumEntity?>(null) }
    val albumActionsViewModel: AlbumActionsViewModel = koinViewModel()
    AlbumActionMessages(albumActionsViewModel)
    val albumActionsUiState by albumActionsViewModel.uiState.collectAsStateWithLifecycle()

    val artistName = artist?.name.orEmpty()
    val title = stringResource(R.string.artist_detail_title)
    val name = artistName.ifBlank { title }
    val context = LocalContext.current
    // 候选曲目未加载时只展示占位，避免先用第一首歌的封面发起临时请求。
    val posterArtist = artist?.takeIf { tracks != null }
    val candidates = tracks?.candidates.orEmpty()

    // Resolve the same artist artwork used by the list and cover renderer.
    val artistPosterState by viewModel.artistPosterEmbedState.collectAsStateWithLifecycle()
    var showArtistPosterSheet by remember { mutableStateOf(false) }
    var showArtistPosterDestination by remember { mutableStateOf(false) }
    val removalViewModel: com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterEditViewModel = koinViewModel()
    val removalState by removalViewModel.state.collectAsStateWithLifecycle()
    val posterMenu by removalViewModel.menu.collectAsStateWithLifecycle()
    var previewPoster by remember { mutableStateOf<com.lonx.lyrico.domain.poster.ResolvedArtistPoster?>(null) }
    LaunchedEffect(showArtistPosterSheet, artistId, tracks) {
        if (showArtistPosterSheet) removalViewModel.loadPoster(artistId, candidates)
    }
    var pendingPosterRemoval by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingPosterExport by remember { mutableStateOf<Set<Long>>(emptySet()) }
    Box(Modifier.fillMaxSize()) {
        LibraryDetailScreen(
            navigator = navigator,
            loadedSongs = tracks?.songs,
            songContext = SongListContext.Artist,
            name = name,
            relatedTab = stringResource(R.string.artist_tab_albums),
            header = {
                ArtistDetailHeader(
                    name = name,
                    songCount = artist?.songCount ?: 0,
                    albumCount = artist?.albumCount ?: 0,
                ) { modifier ->
                    Box(modifier, contentAlignment = Alignment.BottomEnd) {
                        CoverImage(
                            uri = posterArtist?.coverSongUri,
                            lastModified = posterArtist?.coverSongLastModified ?: 0L,
                            modifier = Modifier.fillMaxSize(),
                            shape = CircleShape,
                            previewEnabled = true,
                            onClick = { showArtistPosterSheet = true },
                            onClickLabel = stringResource(R.string.label_set_artist_poster),
                            contentDescription = name,
                            pictureType = AudioPictureType.Artist,
                            fallbackPictureTypes = listOf(AudioPictureType.LeadArtist, AudioPictureType.Band),
                            fallbackToAny = true,
                            candidates = candidates,
                            artistName = posterArtist?.name,
                            placeholder = { ArtistInitial(name) },
                        )
                        ArtistPosterBadge()
                    }
                }
            },
        ) {
            val columns = viewModel.albumGridColumns.collectAsStateWithLifecycle().value
            val albums = viewModel.albums.collectAsStateWithLifecycle().value
            LibraryDetailGrid(columns) {
                if (albums != null && albums.isEmpty()) {
                    item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                        IllustratedEmptyState(
                            illustration = { AlbumsIllustration(it) },
                            title = stringResource(R.string.empty_albums_title),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                items(albums.orEmpty(), key = { it.id }) { album ->
                    AlbumGridItem(
                        album = album,
                        columns = columns,
                        onClick = { navigator.navigate(AlbumDetailDestination(albumId = album.id)) },
                        onLongClick = { selectedAlbum = album },
                    )
                }
            }
        }
        AlbumActionBottomSheet(
            album = selectedAlbum,
            isCalculatingReplayGain = albumActionsUiState.isCalculatingAlbumReplayGain,
            onDismissRequest = { selectedAlbum = null },
            onShare = { albumActionsViewModel.shareAlbum(context, it) },
            onDelete = albumActionsViewModel::deleteAlbum,
            onCalculateReplayGain = albumActionsViewModel::calculateAlbumReplayGain,
        )
        AlbumReplayGainProgressBottomSheet(
            uiState = albumActionsUiState,
            onDismissRequest = albumActionsViewModel::closeAlbumReplayGainProgressDialog,
            onDismissFinished = albumActionsViewModel::clearAlbumReplayGainProgressDialog,
            onAbort = albumActionsViewModel::cancelAlbumReplayGain,
        )

        // Both local image destinations share the picker and write workflow.
        ArtistPosterActionsSheet(
            show = showArtistPosterSheet,
            canViewPoster = !posterMenu.loading && posterMenu.source?.artistName == artistName,
            posterLoading = posterMenu.loading,
            posterError = posterMenu.error,
            onViewPoster = { previewPoster = posterMenu.source; showArtistPosterSheet = false },
            onAddLocalPoster = {
                showArtistPosterSheet = false
                showArtistPosterDestination = true
            },
            onDismissRequest = { showArtistPosterSheet = false },
            enabled = !artistPosterState.isRunning && !removalState.isRunning,
            onRemoveFromSongs = {
                showArtistPosterSheet = false
                pendingPosterRemoval = setOf(artistId)
            },
            onExportEmbedded = {
                showArtistPosterSheet = false
                pendingPosterExport = setOf(artistId)
            }
        )
        previewPoster?.let { source ->
            ImageViewer(
                items = listOf(source.viewerItem()), title = { source.artistName }, actionsEnabled = !removalState.isRunning && !artistPosterState.isRunning,
                cropTitle = stringResource(R.string.label_crop_artist_image),
                onCrop = { _, bitmap -> removalViewModel.cropPoster(source, bitmap) },
                onDismiss = { previewPoster = null }
            )
        }
        com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterAddHost(
            viewModel = viewModel,
            artist = artist,
            show = showArtistPosterDestination,
            onDismissRequest = { showArtistPosterDestination = false },
            enabled = !removalState.isRunning
        )

        com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterRemovalHost(
            removalViewModel, pendingPosterRemoval, { pendingPosterRemoval = emptySet() }
        )
        com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterExportHost(
            removalViewModel, pendingPosterExport, { pendingPosterExport = emptySet() }
        )
    }
}

@Composable
private fun ArtistPosterBadge() {
    val modifier = Modifier.size(28.dp).clip(CircleShape)
    when (LocalUiEngine.current) {
        UiEngine.MIUIX -> MiuixIcon(
            imageVector = LucideIcons.Image,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.primary,
            modifier = modifier.background(MiuixTheme.colorScheme.secondaryContainer).padding(5.dp),
        )
        UiEngine.SALT -> SaltIcon(
            painter = rememberVectorPainter(LucideIcons.Image),
            contentDescription = null,
            tint = SaltTheme.colors.highlight,
            modifier = modifier.background(SaltTheme.colors.subBackground).padding(5.dp),
        )
    }
}
