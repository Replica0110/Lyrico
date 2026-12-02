@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.album

import androidx.compose.foundation.layout.Box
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
import com.lonx.lyrico.ui.components.button.AppIconButton
import com.lonx.lyrico.ui.components.cover.CoverImage
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.text.AppText
import com.lonx.lyrico.ui.components.text.AppTextTone
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.popup.PopupMenu
import com.moriafly.salt.ui.popup.PopupMenuItem
import com.moriafly.salt.ui.popup.rememberPopupState


@Composable
internal fun AlbumDetailSalt(
    state: AlbumDetailPresentationState,
    actions: AlbumDetailActions,
    content: @Composable (PaddingValues, @Composable () -> Unit) -> Unit,
) {
    PageScaffold(
        title = state.title,
        onBack = actions.onBack,
        selection = state.selection,
        actions = {
            SaltAlbumActionsMenu(
                isCalculatingReplayGain = state.isCalculatingReplayGain,
                onShare = actions.onShare,
                onDelete = actions.onDelete,
                onCalculateReplayGain = actions.onCalculateReplayGain
            )
        },
    ) { paddingValues ->
        content(paddingValues) {
            AlbumDetailHeaderSalt(
                album = state.albumName,
                albumArtist = state.albumArtist,
                songCount = state.songs.size,
                coverSong = state.songs.firstOrNull()
            )
        }
    }
}

@Composable
private fun SaltAlbumActionsMenu(
    isCalculatingReplayGain: Boolean,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onCalculateReplayGain: () -> Unit
) {
    val popup = rememberPopupState()
    Box {
        AppIconButton(
            icon = LucideIcons.EllipsisVertical,
            description = stringResource(R.string.album_action_more),
            onClick = popup::expend
        )
        PopupMenu(expanded = popup.expend, onDismissRequest = popup::dismiss) {
            PopupMenuItem(
                text = { Text(stringResource(R.string.menu_action_calculate_album_replay_gain)) },
                enabled = !isCalculatingReplayGain,
                onClick = {
                    popup.dismiss()
                    onCalculateReplayGain()
                },
            )
            PopupMenuItem(
                text = stringResource(R.string.menu_action_share_album),
                onClick = {
                    popup.dismiss()
                    onShare()
                }
            )
            PopupMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.menu_action_delete_album),
                        color = SaltTheme.colors.error,
                    )
                },
                onClick = {
                    popup.dismiss()
                    onDelete()
                }
            )
        }
    }
}

@Composable
private fun AlbumDetailHeaderSalt(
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
            AppText(
                text = album.ifBlank { stringResource(R.string.album_detail_title) },
                tone = AppTextTone.Title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            AppText(
                text = albumArtist?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.unknown_album_artist),
                tone = AppTextTone.Secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AppText(
                text = stringResource(R.string.song_count, songCount),
                tone = AppTextTone.Secondary
            )
        }
    }
}
