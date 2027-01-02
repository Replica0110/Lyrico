@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.song.library.SongSortBy
import com.lonx.lyrico.data.song.library.SongSortInfo
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.ui.components.bar.SelectionTopBarState
import com.moriafly.salt.ui.Text

@Composable
internal fun SongsPageSalt(
    title: String,
    subtitle: String,
    sortInfo: SongSortInfo,
    isSelectionMode: Boolean,
    selectedSongUris: Set<String>,
    allSongsSelected: Boolean,
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    onSortByChange: (SongSortBy) -> Unit,
    onSortOrderChange: (SortOrder) -> Unit,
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
        sortOrder = sortInfo.order,
        onSortOrderChange = onSortOrderChange,
        sortOptions = {
            SongSortBy.entries.forEach { field ->
                radioItem(
                    text = { Text(stringResource(field.labelRes)) },
                    selected = field == sortInfo.sortBy,
                    onClick = { onSortByChange(field) },
                    closeOnClick = false,
                )
            }
        },
        content = { padding -> content(padding, LibraryPageContentSalt) },
    )
}
