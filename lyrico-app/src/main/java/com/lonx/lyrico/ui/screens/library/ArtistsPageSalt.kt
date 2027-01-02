@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.song.library.ArtistSortBy
import com.lonx.lyrico.data.song.library.ArtistSortInfo
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.ui.components.bar.SelectionTopBarState
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text

@Composable
internal fun ArtistsPageSalt(
    title: String,
    subtitle: String,
    sortInfo: ArtistSortInfo,
    isSelectionMode: Boolean,
    selectedCount: Int,
    allSelected: Boolean,
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    onSortByChange: (ArtistSortBy) -> Unit,
    onSortOrderChange: (SortOrder) -> Unit,
    onToggleAll: () -> Unit,
    onExitSelection: () -> Unit,
    content: @Composable (PaddingValues, LibraryPageContent) -> Unit,
) {
    SaltLibraryPage(
        selection = if (isSelectionMode) {
            SelectionTopBarState(
                allSelected = allSelected,
                title = stringResource(R.string.selection_mode_selected_count, selectedCount),
                onClose = onExitSelection,
                onToggleAll = onToggleAll,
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
            ArtistSortBy.entries.forEach { field ->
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

@Composable
internal fun ArtistsPosterLoadingIndicatorSalt() {
    androidx.compose.material3.CircularProgressIndicator(
        modifier = Modifier.size(32.dp),
        color = SaltTheme.colors.highlight,
        trackColor = SaltTheme.colors.stroke,
    )
}
