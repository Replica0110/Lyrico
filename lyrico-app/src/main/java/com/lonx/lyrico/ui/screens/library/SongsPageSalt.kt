@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.SongEntity
import com.lonx.lyrico.data.song.library.SongSortBy
import com.lonx.lyrico.data.song.library.SongSortInfo
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.ui.components.bar.SelectionTopBarState
import com.lonx.lyrico.ui.components.library.LibraryMenuAction

@Composable
internal fun SongsPageSalt(
    title: String,
    subtitle: String,
    songs: List<SongEntity>,
    sortInfo: SongSortInfo,
    isSelectionMode: Boolean,
    selectedSongUris: Set<String>,
    allSongsSelected: Boolean,
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    onSortChange: (SongSortInfo) -> Unit,
    onSelectAll: () -> Unit,
    onDeselectAll: () -> Unit,
    onExitSelection: () -> Unit,
    content: @Composable (PaddingValues, LibraryPageContent) -> Unit,
) {
    SaltLibraryPage(
        selection = if (isSelectionMode) {
            SelectionTopBarState(
                allSelected = allSongsSelected,
                title = stringResource(R.string.selection_mode_selected_count, selectedSongUris.size),
                onClose = onExitSelection,
                onToggleAll = { if (allSongsSelected) onDeselectAll() else onSelectAll() },
            )
        } else {
            null
        },
        title = title,
        subtitle = subtitle,
        onSettings = onSettings,
        onSearch = onSearch,
        menu = SongSortBy.entries.map { sortBy ->
            val selected = sortInfo.sortBy == sortBy
            LibraryMenuAction(
                title = stringResource(sortBy.labelRes),
                selected = selected,
                summary = if (selected) {
                    stringResource(
                        if (sortInfo.order == SortOrder.ASC) R.string.sort_ascending else R.string.sort_descending
                    )
                } else {
                    null
                },
            ) {
                onSortChange(
                    SongSortInfo(
                        sortBy,
                        if (selected && sortInfo.order == SortOrder.ASC) SortOrder.DESC else SortOrder.ASC
                    )
                )
            }
        },
        content = { padding -> content(padding, LibraryPageContentSalt) },
    )
}
