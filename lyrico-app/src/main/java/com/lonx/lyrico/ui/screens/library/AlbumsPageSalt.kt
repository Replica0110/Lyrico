@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.ALBUM_GRID_COLUMN_RANGE
import com.lonx.lyrico.data.song.library.AlbumSortBy
import com.lonx.lyrico.data.song.library.AlbumSortInfo
import com.lonx.lyrico.data.song.library.SortOrder
import com.moriafly.salt.ui.Text

@Composable
internal fun AlbumsPageSalt(
    title: String,
    subtitle: String,
    albumGridColumns: Int,
    sortInfo: AlbumSortInfo,
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    onGridColumnsChange: (Int) -> Unit,
    onSortByChange: (AlbumSortBy) -> Unit,
    onSortOrderChange: (SortOrder) -> Unit,
    content: @Composable (PaddingValues, LibraryPageContent) -> Unit,
) {
    SaltLibraryPage(
        title = title,
        subtitle = subtitle,
        onSettings = onSettings,
        onSearch = onSearch,
        sortOrder = sortInfo.order,
        onSortOrderChange = onSortOrderChange,
        sortOptions = {
            AlbumSortBy.entries.forEach { field ->
                radioItem(
                    text = { Text(stringResource(field.labelRes)) },
                    selected = field == sortInfo.sortBy,
                    onClick = { onSortByChange(field) },
                    closeOnClick = false,
                )
            }
            divider()
            ALBUM_GRID_COLUMN_RANGE.forEach { count ->
                radioItem(
                    text = { Text(stringResource(R.string.album_grid_columns_format, count)) },
                    selected = count == albumGridColumns,
                    onClick = { onGridColumnsChange(count) },
                    closeOnClick = false,
                )
            }
        },
        content = { padding -> content(padding, LibraryPageContentSalt) },
    )
}
