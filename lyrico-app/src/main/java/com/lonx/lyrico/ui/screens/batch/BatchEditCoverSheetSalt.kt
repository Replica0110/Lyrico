@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.lonx.lyrico.R
import com.lonx.lyrico.data.artwork.CoverRequest
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.image.PreviewableImage
import com.lonx.lyrico.ui.components.library.illustration.CoverIllustration
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.sheet.ItemMenuAction
import com.lonx.lyrico.ui.components.sheet.ItemMenuBottomSheet
import com.lonx.lyrico.ui.components.sheet.SaltBottomSheet
import com.moriafly.salt.ui.Card
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import androidx.compose.foundation.lazy.grid.items as gridItems


@Composable
internal fun BatchEditCoverSaltMenu(
    show: Boolean,
    canRevert: Boolean,
    onDismiss: () -> Unit,
    onChangeCover: () -> Unit,
    onPickFromSongs: () -> Unit,
    onSameAlbum: () -> Unit,
    onRemove: () -> Unit,
    onRevert: () -> Unit
) {
    ItemMenuBottomSheet(show = show, label = stringResource(R.string.label_cover), onDismissRequest = onDismiss) {
        ItemMenuAction(stringResource(R.string.batch_edit_cover_change), LucideIcons.ImageAdd, PreferenceIconTone.Appearance) { onDismiss(); onChangeCover() }
        ItemMenuAction(stringResource(R.string.batch_edit_select_cover_from_selected_songs), LucideIcons.ImageLibrary, PreferenceIconTone.Tools) { onDismiss(); onPickFromSongs() }
        ItemMenuAction(stringResource(R.string.label_select_same_album_cover), LucideIcons.Disc, PreferenceIconTone.Library) { onDismiss(); onSameAlbum() }
        ItemMenuAction(stringResource(R.string.batch_edit_cover_remove), LucideIcons.Trash, PreferenceIconTone.Danger) { onDismiss(); onRemove() }
        if (canRevert) {
            ItemMenuAction(stringResource(R.string.batch_edit_cover_revert), LucideIcons.Undo, PreferenceIconTone.Lyrics) { onDismiss(); onRevert() }
        }
    }
}

@Composable
internal fun BatchEditCoverSaltPicker(
    show: Boolean,
    loading: Boolean,
    covers: List<BatchEditSelectableCover>,
    onDismiss: () -> Unit,
    onPick: (BatchEditSelectableCover) -> Unit
) {
    SaltBottomSheet(show, onDismiss, title = stringResource(R.string.batch_edit_select_cover_from_selected_songs)) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(96.dp),
            modifier = Modifier.heightIn(max = 420.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (loading || covers.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                if (loading) {
                    Text(stringResource(R.string.batch_edit_loading_selected_values), modifier = Modifier.padding(16.dp))
                } else {
                    IllustratedEmptyState(
                        illustration = { CoverIllustration(it) },
                        title = stringResource(R.string.batch_edit_no_selected_covers),
                        compact = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (!loading) gridItems(covers, key = { "${it.sourceUri}\n${it.fileLastModified}" }) { option ->
                Card {
                    Column(
                        Modifier.clickable { onPick(option) }.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PreviewableImage(
                            CoverRequest(option.previewUri.toUri(), option.fileLastModified), null,
                            onClick = { onPick(option) },
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Text(option.title, style = SaltTheme.textStyles.sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (option.summary.isNotBlank()) {
                            Text(option.summary, style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
