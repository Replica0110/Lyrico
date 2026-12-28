package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.lonx.lyrico.R
import com.lonx.lyrico.data.artwork.CoverRequest
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.effect.MiuixPanelBackdrop
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.image.PreviewableImage
import com.lonx.lyrico.ui.components.image.rememberTintedPainter
import com.lonx.lyrico.ui.components.library.illustration.CoverIllustration
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.sheet.MiuixBottomSheet
import com.lonx.lyrico.ui.components.sheet.MiuixSheetCard
import com.lonx.lyrico.ui.theme.LyricoColors
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import androidx.compose.foundation.lazy.grid.items as gridItems


@Composable
internal fun BatchEditCoverMiuixMenu(
    show: Boolean,
    canRevert: Boolean,
    onDismiss: () -> Unit,
    onChangeCover: () -> Unit,
    onPickFromSongs: () -> Unit,
    onSameAlbum: () -> Unit,
    onRemove: () -> Unit,
    onRevert: () -> Unit
) {
    MiuixBottomSheet(show = show, onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().scrollEndHaptic().overScrollVertical(),
            overscrollEffect = null
        ) {
            item {
                MiuixSheetCard {
                    ArrowPreference(
                        startAction = { PreferenceIcon(LucideIcons.ImageAdd, PreferenceIconTone.Appearance) },
                        title = stringResource(R.string.batch_edit_cover_change),
                        onClick = { onDismiss(); onChangeCover() }
                    )
                    ArrowPreference(
                        startAction = { PreferenceIcon(LucideIcons.ImageLibrary, PreferenceIconTone.Tools) },
                        title = stringResource(R.string.batch_edit_select_cover_from_selected_songs),
                        onClick = { onDismiss(); onPickFromSongs() }
                    )
                    ArrowPreference(
                        startAction = { PreferenceIcon(LucideIcons.Disc, PreferenceIconTone.Library) },
                        title = stringResource(R.string.label_select_same_album_cover),
                        onClick = { onDismiss(); onSameAlbum() }
                    )
                    ArrowPreference(
                        startAction = { PreferenceIcon(LucideIcons.Trash, PreferenceIconTone.Danger) },
                        title = stringResource(R.string.batch_edit_cover_remove),
                        onClick = { onDismiss(); onRemove() }
                    )
                    if (canRevert) {
                        ArrowPreference(
                            startAction = { PreferenceIcon(LucideIcons.Undo, PreferenceIconTone.Lyrics) },
                            title = stringResource(R.string.batch_edit_cover_revert),
                            onClick = { onDismiss(); onRevert() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BatchEditCoverMiuixPicker(
    show: Boolean,
    loading: Boolean,
    covers: List<BatchEditSelectableCover>,
    onDismiss: () -> Unit,
    onPick: (BatchEditSelectableCover) -> Unit
) {
    MiuixBottomSheet(
        show = show,
        enableNestedScroll = false,
        title = stringResource(R.string.batch_edit_select_cover_from_selected_songs),
        onDismissRequest = onDismiss
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 96.dp),
            modifier = Modifier.fillMaxWidth().scrollEndHaptic().overScrollVertical(),
            contentPadding = PaddingValues(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            overscrollEffect = null
        ) {
            if (loading || covers.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    if (loading) {
                        MiuixSheetCard {
                            BasicComponent(title = stringResource(R.string.batch_edit_loading_selected_values))
                        }
                    } else {
                        IllustratedEmptyState(
                            illustration = { CoverIllustration(it) },
                            title = stringResource(R.string.batch_edit_no_selected_covers),
                            compact = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            if (!loading && covers.isNotEmpty()) {
                gridItems(items = covers, key = { "${it.sourceUri}\n${it.fileLastModified}" }) { option ->
                    val selectCover = { onPick(option) }
                    CoverOptionCard(onClick = selectCover) {
                        PreviewableImage(
                            model = CoverRequest(option.previewUri.toUri(), option.fileLastModified),
                            onClick = selectCover,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(LyricoColors.coverPlaceholder),
                            placeholder = rememberTintedPainter(painterResource(R.drawable.ic_album_24dp), LyricoColors.coverPlaceholderIcon),
                            error = rememberTintedPainter(painterResource(R.drawable.ic_album_24dp), LyricoColors.coverPlaceholderIcon)
                        )
                        Spacer(Modifier.height(5.dp))
                        val labelModifier = Modifier.align(Alignment.CenterHorizontally)
                        Text(
                            option.title,
                            modifier = labelModifier,
                            style = MiuixTheme.textStyles.footnote1,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (option.summary.isNotBlank()) {
                            Text(
                                option.summary,
                                modifier = labelModifier,
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverOptionCard(onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    if (LocalMiuixBackdrop.current is MiuixPanelBackdrop) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 6.dp,
            insideMargin = PaddingValues(6.dp),
            showIndication = true,
            onClick = onClick,
            content = content,
        )
    } else {
        Column(
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(MiuixTheme.colorScheme.secondaryContainer)
                .clickable(onClick = onClick)
                .padding(6.dp),
            content = content,
        )
    }
}
