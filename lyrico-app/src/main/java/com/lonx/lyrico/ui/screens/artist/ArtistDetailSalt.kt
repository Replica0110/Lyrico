package com.lonx.lyrico.ui.screens.artist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.audiotag.model.AudioPictureType
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.cover.CoverImage
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding
import com.lonx.lyrico.ui.components.tabs.AppTabs
import com.lonx.lyrico.ui.components.text.AppText
import com.lonx.lyrico.ui.components.text.AppTextTone
import com.moriafly.salt.ui.Icon
import com.moriafly.salt.ui.SaltTheme


@Composable
internal fun ArtistDetailPageSalt(
    state: ArtistDetailLayoutState,
    actions: ArtistDetailActions,
    songActions: @Composable () -> Unit,
) {
    PageScaffold(
        title = state.artistName.ifBlank { stringResource(R.string.artist_detail_title) },
        onBack = actions.onBack,
        selection = state.selection,
    ) { paddingValues ->
        Box {
            Column(modifier = Modifier.fillMaxSize().padding(scaffoldTopHorizontalPadding(paddingValues))) {
                ArtistDetailHeaderSalt(state, actions.onAvatarClick)
                AppTabs(
                    tabs = listOf(stringResource(R.string.artist_tab_songs), stringResource(R.string.artist_tab_albums)),
                    selectedIndex = state.pagerState.currentPage,
                    onSelected = actions.onTabSelected,
                    modifier = Modifier.fillMaxWidth(),
                )
                HorizontalPager(
                    state = state.pagerState,
                    userScrollEnabled = false,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                ) { page ->
                    if (page == 0) {
                        ArtistSongsPage(
                            state, paddingValues.calculateBottomPadding(), Modifier, true,
                            actions.onSongClick, actions.onToggleSelection,
                            actions.onSwipeSelection, actions.onShowSongMenu,
                        )
                    } else {
                        ArtistAlbumsPage(
                            state.albums, paddingValues.calculateBottomPadding(), Modifier, true,
                            actions.onAlbumClick, actions.onAlbumActionClick,
                        )
                    }
                }
            }
            songActions()
        }
    }
}

@Composable
private fun ArtistDetailHeaderSalt(state: ArtistDetailLayoutState, onAvatarClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            CoverImage(
                uri = state.artist?.coverSongUri,
                lastModified = state.artist?.coverSongLastModified ?: 0L,
                modifier = Modifier.size(80.dp).clip(CircleShape),
                previewEnabled = true,
                onClick = onAvatarClick,
                onClickLabel = stringResource(R.string.label_set_artist_poster),
                shape = CircleShape,
                contentDescription = state.artistName,
                pictureType = AudioPictureType.Artist,
                fallbackPictureTypes = listOf(AudioPictureType.LeadArtist, AudioPictureType.Band),
                fallbackToAny = true,
                candidates = state.artist?.coverCandidates(state.songs).orEmpty(),
                artistName = state.artistName,
            )
            val badgeModifier = Modifier.size(28.dp).clip(CircleShape)
                .background(SaltTheme.colors.subBackground).padding(5.dp)
            Icon(
                painter = rememberVectorPainter(LucideIcons.Image),
                contentDescription = null,
                tint = SaltTheme.colors.highlight,
                modifier = badgeModifier,
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = state.artistName.ifBlank { stringResource(R.string.artist_detail_title) },
                tone = AppTextTone.Title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            AppText(
                text = stringResource(R.string.album_song_count, state.albums.size, state.songs.size),
                tone = AppTextTone.Secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
