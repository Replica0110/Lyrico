package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.ALBUM_GRID_COLUMN_RANGE
import com.lonx.lyrico.data.song.library.AlbumSortBy
import com.lonx.lyrico.data.song.library.AlbumSortInfo
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarContainer
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.miuixTopBarSource
import com.lonx.lyrico.ui.components.bar.rememberMiuixTopBarBackdrop
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.LibrarySortMenuMiuix
import com.lonx.lyrico.ui.components.scaffold.scaffoldPageWindowInsets
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold

@Composable
internal fun AlbumsPageMiuix(
    title: String,
    subtitle: String,
    albumGridColumns: Int,
    sortInfo: AlbumSortInfo,
    isContentScrolled: () -> Boolean,
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    onGridColumnsChange: (Int) -> Unit,
    onSortByChange: (AlbumSortBy) -> Unit,
    onSortOrderChange: (SortOrder) -> Unit,
    modifier: Modifier,
    content: @Composable (PaddingValues, LibraryPageContent) -> Unit,
) {
    val scrollBehavior = rememberPageScrollBehavior(isContentScrolled)
    val appearance = remember(scrollBehavior) { LibraryPageContentMiuix(scrollBehavior) }
    val topBarBackdrop = rememberMiuixTopBarBackdrop()
    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = scaffoldPageWindowInsets(),
        topBar = {
            MiuixTopBarContainer(backdrop = topBarBackdrop) {
                MiuixTopAppBar(
                    title = title,
                    subtitle = subtitle,
                    color = Color.Transparent,
                    modifier = Modifier,
                    scrollBehavior = scrollBehavior,
                    defaultWindowInsetsPadding = false,
                    navigationIcon = {
                        MiuixTopBarIconButton(onClick = onSettings) {
                            Icon(
                                imageVector = LucideIcons.Settings,
                                contentDescription = null
                            )
                        }
                    },
                    actions = {
                        MiuixTopBarIconButton(onClick = onSearch) {
                            Icon(
                                imageVector = LucideIcons.Search,
                                contentDescription = stringResource(R.string.cd_search)
                            )
                        }
                        LibrarySortMenuMiuix(
                            order = sortInfo.order,
                            onOrderChange = onSortOrderChange,
                            fields = AlbumSortBy.entries.map { field ->
                                DropdownItem(
                                    text = stringResource(field.labelRes),
                                    selected = field == sortInfo.sortBy,
                                    onClick = { onSortByChange(field) },
                                )
                            },
                            columns = ALBUM_GRID_COLUMN_RANGE.map { count ->
                                DropdownItem(
                                    text = stringResource(R.string.album_grid_columns_format, count),
                                    selected = count == albumGridColumns,
                                    onClick = { onGridColumnsChange(count) },
                                )
                            },
                        )
                    }
                )
            }
        }
    ) { paddingValues ->
        Box(Modifier.fillMaxSize().miuixTopBarSource(topBarBackdrop)) {
            content(paddingValues, appearance)
        }
    }
}
