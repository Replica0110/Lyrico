package com.lonx.lyrico.ui.screens.artist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.ui.components.album.AlbumListItem
import com.lonx.lyrico.ui.components.bar.BindMiuixTopBarScrollState
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.button.AppIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.illustration.AlbumsIllustration
import com.lonx.lyrico.ui.components.library.illustration.SongsIllustration
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.SelectableLibraryItem
import com.lonx.lyrico.ui.components.song.SongListItemActions
import com.lonx.lyrico.ui.components.song.SongListItemContent


@Composable
internal fun ArtistSongsPage(
    state: ArtistDetailLayoutState,
    bottomPadding: Dp,
    scrollModifier: Modifier,
    saltOverscroll: Boolean,
    onSongClick: (SongListRow) -> Unit,
    onToggleSelection: (SongListRow) -> Unit,
    onSwipeSelection: (SongListRow) -> Unit,
    onShowSongMenu: (SongListRow) -> Unit,
    topAppBarScrollBehavior: PageScrollBehavior? = null,
    active: Boolean = true,
) {
    val listState = rememberLazyListState()
    BindMiuixTopBarScrollState(topAppBarScrollBehavior, active) { listState.canScrollBackward }
    LazyColumn(
        state = listState,
        modifier = scrollModifier.fillMaxHeight(),
        contentPadding = PaddingValues(bottom = bottomPadding + 12.dp),
        overscrollEffect = if (saltOverscroll) rememberOverscrollEffect() else null,
    ) {
        if (state.songs.isEmpty()) {
            item("empty") {
                IllustratedEmptyState(
                    illustration = { SongsIllustration(it) },
                    title = stringResource(R.string.empty_songs_title),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        items(
            items = state.songs,
            key = { song -> song.uri.takeIf { it.isNotBlank() && it != "0" } ?: "song-${song.id}" },
        ) { song ->
            SelectableLibraryItem(
                itemKey = song.uri,
                isSelectionMode = state.isSelectionMode,
                isSelected = state.selectedSongUris.contains(song.uri),
                swipeSelectionLabel = state.swipeSelectionLabel,
                swipeSelectionSecondaryLabel = state.swipeSelectionSecondaryLabel,
                onClick = { onSongClick(song) },
                onToggleSelection = { onToggleSelection(song) },
                onSwipeSelection = { onSwipeSelection(song) },
            ) {
                SongListItemContent(
                    song = song,
                    showTrackNumbers = true,
                    trailingContent = {
                        Box(modifier = Modifier.padding(end = 8.dp)) {
                            SongListItemActions(
                                isSelectionMode = state.isSelectionMode,
                                isSelected = state.selectedSongUris.contains(song.uri),
                                onToggleSelection = { onToggleSelection(song) },
                                onShowMenu = { onShowSongMenu(song) },
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
internal fun ArtistAlbumsPage(
    albums: List<AlbumEntity>,
    bottomPadding: Dp,
    scrollModifier: Modifier,
    saltOverscroll: Boolean,
    onAlbumClick: (AlbumEntity) -> Unit,
    onAlbumActionClick: (AlbumEntity) -> Unit,
    topAppBarScrollBehavior: PageScrollBehavior? = null,
    active: Boolean = true,
) {
    val listState = rememberLazyListState()
    BindMiuixTopBarScrollState(topAppBarScrollBehavior, active) { listState.canScrollBackward }
    LazyColumn(
        state = listState,
        modifier = scrollModifier.fillMaxHeight(),
        contentPadding = PaddingValues(bottom = bottomPadding + 12.dp),
        overscrollEffect = if (saltOverscroll) rememberOverscrollEffect() else null,
    ) {
        if (albums.isEmpty()) {
            item("empty") {
                IllustratedEmptyState(
                    illustration = { AlbumsIllustration(it) },
                    title = stringResource(R.string.empty_albums_title),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        items(items = albums, key = { album -> album.id }) { album ->
            AlbumListItem(
                album = album,
                onClick = { onAlbumClick(album) },
                trailingContent = {
                    Box(modifier = Modifier.padding(end = 8.dp)) {
                        AppIconButton(
                            icon = LucideIcons.EllipsisVertical,
                            description = stringResource(R.string.cd_more_actions),
                            onClick = { onAlbumActionClick(album) },
                        )
                    }
                },
            )
        }
    }
}
