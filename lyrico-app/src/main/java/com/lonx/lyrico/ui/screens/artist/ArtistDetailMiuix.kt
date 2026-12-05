package com.lonx.lyrico.ui.screens.artist

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.audiotag.model.AudioPictureType
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.SongSelectionTopAppBar
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.cover.CoverImage
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.pageScroll
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding
import com.lonx.lyrico.ui.components.tabs.AppTabs
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun ArtistDetailPageMiuix(
    state: ArtistDetailLayoutState,
    actions: ArtistDetailActions,
    songActions: @Composable () -> Unit,
) {
    val scrollBehavior = rememberPageScrollBehavior()
    PageScaffold(
        title = state.artistName.ifBlank { stringResource(R.string.artist_detail_title) },
        onBack = actions.onBack,
        selection = state.selection,
        miuixTopBar = {
            AnimatedContent(
                targetState = state.isSelectionMode,
                label = "ArtistDetailTopBarAnimation",
                transitionSpec = {
                    val animationDuration = 300
                    val enter = fadeIn(tween(animationDuration)) + slideInVertically(
                        animationSpec = tween(animationDuration, easing = FastOutSlowInEasing),
                        initialOffsetY = { -it / 3 },
                    )
                    val exit = fadeOut(tween(animationDuration)) + slideOutVertically(
                        animationSpec = tween(animationDuration, easing = FastOutSlowInEasing),
                        targetOffsetY = { -it / 3 },
                    )
                    (enter togetherWith exit).using(null)
                },
                modifier = Modifier.fillMaxWidth(),
            ) { selectionMode ->
                if (selectionMode) {
                    SongSelectionTopAppBar(
                        songs = state.songs,
                        selectedSongUris = state.selectedSongUris,
                        scrollBehavior = scrollBehavior,
                        onSelectAll = { actions.onSelectAll() },
                        onDeselectAll = { actions.onDeselectAll() },
                        onClose = actions.onCloseSelection,
                    )
                } else {
                    MiuixTopAppBar(
                        title = state.artistName.ifBlank { stringResource(R.string.artist_detail_title) },
                        navigationIcon = {
                            MiuixTopBarIconButton(onClick = actions.onBack) {
                                Icon(LucideIcons.ArrowLeft, stringResource(R.string.action_back))
                            }
                        },
                        scrollBehavior = scrollBehavior,
                    )
                }
            }
        },
    ) { paddingValues ->
        Box {
            Column(
                modifier = Modifier.fillMaxSize().padding(scaffoldTopHorizontalPadding(paddingValues)),
            ) {
                ArtistDetailHeaderMiuix(state, actions.onAvatarClick)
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
                            state, paddingValues.calculateBottomPadding(),
                            Modifier.pageScroll(scrollBehavior, active = page == state.pagerState.currentPage), false,
                            actions.onSongClick, actions.onToggleSelection,
                            actions.onSwipeSelection, actions.onShowSongMenu,
                            topAppBarScrollBehavior = scrollBehavior,
                            active = page == state.pagerState.currentPage,
                        )
                    } else {
                        ArtistAlbumsPage(
                            state.albums, paddingValues.calculateBottomPadding(),
                            Modifier.pageScroll(scrollBehavior, active = page == state.pagerState.currentPage), false,
                            actions.onAlbumClick, actions.onAlbumActionClick,
                            topAppBarScrollBehavior = scrollBehavior,
                            active = page == state.pagerState.currentPage,
                        )
                    }
                }
            }
            songActions()
        }
    }
}

@Composable
private fun ArtistDetailHeaderMiuix(state: ArtistDetailLayoutState, onAvatarClick: () -> Unit) {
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
                .background(MiuixTheme.colorScheme.secondaryContainer).padding(5.dp)
            Icon(
                imageVector = LucideIcons.Image,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.primary,
                modifier = badgeModifier,
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = state.artistName.ifBlank { stringResource(R.string.artist_detail_title) },
                style = MiuixTheme.textStyles.title3,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.album_song_count, state.albums.size, state.songs.size),
                style = MiuixTheme.textStyles.main,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
