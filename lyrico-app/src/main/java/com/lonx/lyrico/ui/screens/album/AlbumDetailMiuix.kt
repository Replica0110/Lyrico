package com.lonx.lyrico.ui.screens.album

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.ui.components.bar.SongSelectionTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.cover.CoverImage
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.MiuixMenuButton
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun AlbumDetailMiuix(
    state: AlbumDetailPresentationState,
    actions: AlbumDetailActions,
    scrollBehavior: PageScrollBehavior,
    content: @Composable (PaddingValues, @Composable () -> Unit) -> Unit,
) {
    PageScaffold(
        title = state.title,
        onBack = actions.onBack,
        miuixTopBar = {
            AnimatedContent(
                targetState = state.isSelectionMode,
                label = "AlbumDetailTopBarAnimation",
                transitionSpec = {
                    val animationDuration = 300
                    val enter = fadeIn(tween(animationDuration)) +
                                slideInVertically(
                                    animationSpec = tween(
                                        animationDuration,
                                        easing = FastOutSlowInEasing
                                    ),
                                    initialOffsetY = { -it / 3 }
                                )
                    val exit = fadeOut(tween(animationDuration)) +
                                slideOutVertically(
                                    animationSpec = tween(
                                        animationDuration,
                                        easing = FastOutSlowInEasing
                                    ),
                                    targetOffsetY = { -it / 3 }
                                )

                    (enter togetherWith exit).using(null)
                },
                modifier = Modifier.fillMaxWidth()
            ) { selectionMode ->
                if (selectionMode) {
                    SongSelectionTopAppBar(
                        songs = state.songs,
                        selectedSongUris = state.selectedSongUris,
                        scrollBehavior = scrollBehavior,
                        onSelectAll = actions.onSelectAll,
                        onDeselectAll = actions.onDeselectAll,
                        onClose = actions.onExitSelection
                    )
                } else {
                    MiuixTopAppBar(
                        title = state.title,
                        navigationIcon = {
                            MiuixTopBarIconButton(onClick = actions.onBack) {
                                Icon(
                                    imageVector = LucideIcons.ArrowLeft,
                                    contentDescription = stringResource(R.string.action_back)
                                )
                            }
                        },
                        actions = {
                            MiuixMenuButton(
                                entries = listOf(
                                    albumActionsDropdownEntry(
                                        isCalculatingReplayGain = state.isCalculatingReplayGain,
                                        onShare = actions.onShare,
                                        onDelete = actions.onDelete,
                                        onCalculateReplayGain = actions.onCalculateReplayGain
                                    )
                                )
                            ) {
                                Icon(
                                    imageVector = LucideIcons.EllipsisVertical,
                                    contentDescription = stringResource(R.string.album_action_more)
                                )
                            }
                        },
                        scrollBehavior = scrollBehavior
                    )
                }
            }
        },
    ) { paddingValues ->
        content(paddingValues) {
            AlbumDetailHeaderMiuix(
                album = state.albumName,
                albumArtist = state.albumArtist,
                songCount = state.songs.size,
                coverSong = state.songs.firstOrNull()
            )
        }
    }
}

@Composable
private fun albumActionsDropdownEntry(
    isCalculatingReplayGain: Boolean,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onCalculateReplayGain: () -> Unit
): DropdownEntry {
    return DropdownEntry(
        items = listOf(
            DropdownItem(
                text = stringResource(R.string.menu_action_calculate_album_replay_gain),
                enabled = !isCalculatingReplayGain,
                onClick = {
                    if (!isCalculatingReplayGain) {
                        onCalculateReplayGain()
                    }
                }
            ),
            DropdownItem(
                text = stringResource(R.string.menu_action_share_album),
                onClick = onShare
            ),
            DropdownItem(
                text = stringResource(R.string.menu_action_delete_album),
                onClick = onDelete
            )
        )
    )
}

@Composable
private fun AlbumDetailHeaderMiuix(
    album: String,
    albumArtist: String?,
    songCount: Int,
    coverSong: SongEntity?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverImage(
            uri = coverSong?.uri,
            previewEnabled = true,
            lastModified = coverSong?.fileLastModified ?: 0L,
            modifier = Modifier.size(80.dp),
            shape = RoundedCornerShape(8.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = album.ifBlank { stringResource(R.string.album_detail_title) },
                style = MiuixTheme.textStyles.title3,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = albumArtist?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.unknown_album_artist),
                style = MiuixTheme.textStyles.main,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.song_count, songCount),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }
    }
}
