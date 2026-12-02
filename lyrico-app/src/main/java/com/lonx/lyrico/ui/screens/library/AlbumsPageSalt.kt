@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.song.library.AlbumSortBy
import com.lonx.lyrico.data.song.library.AlbumSortInfo
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.ui.components.library.LibraryMenuAction

@Composable
internal fun AlbumsPageSalt(
    title: String,
    subtitle: String,
    albumGridColumns: Int,
    sortInfo: AlbumSortInfo,
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    onGridColumnsChange: (Int) -> Unit,
    onSortChange: (AlbumSortInfo) -> Unit,
    content: @Composable (PaddingValues, LibraryPageContent) -> Unit,
) {
    SaltLibraryPage(
        title = title,
        subtitle = subtitle,
        onSettings = onSettings,
        onSearch = onSearch,
        menu = listOf(2, 3, 4).map { count ->
            LibraryMenuAction(
                stringResource(R.string.album_grid_columns_format, count),
                albumGridColumns == count
            ) { onGridColumnsChange(count) }
        } + AlbumSortBy.entries.map { sortBy ->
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
                    AlbumSortInfo(
                        sortBy,
                        if (selected && sortInfo.order == SortOrder.ASC) SortOrder.DESC else SortOrder.ASC
                    )
                )
            }
        },
        content = { padding -> content(padding, LibraryPageContentSalt) },
    )
}
