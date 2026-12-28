package com.lonx.lyrico.ui.screens.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.song.library.AlbumSortBy
import com.lonx.lyrico.data.song.library.AlbumSortInfo
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarContainer
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.miuixTopBarSource
import com.lonx.lyrico.ui.components.bar.rememberMiuixTopBarBackdrop
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.icons.TopBarIcons
import com.lonx.lyrico.ui.components.input.MiuixMenuButton
import com.lonx.lyrico.ui.components.scaffold.scaffoldPageWindowInsets
import top.yukonga.miuix.kmp.basic.DropdownEntry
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
    onSortChange: (AlbumSortInfo) -> Unit,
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
                val rail = LocalLibraryRail.current
                MiuixTopAppBar(
                    titleAlpha = { rail?.progress ?: 1f },
                    centerObstructionStart = rail?.takeIf { !it.expanded && it.collapsedWidth > 0.dp }?.collapsedStart ?: Dp.Unspecified,
                    title = title,
                    subtitle = subtitle,
                    color = Color.Transparent,
                    modifier = Modifier,
                    scrollBehavior = scrollBehavior,
                    defaultWindowInsetsPadding = false,
                    navigationIcon = {
                        MiuixTopBarIconButton(onClick = onSettings) {
                            Icon(
                                imageVector = TopBarIcons.Settings,
                                contentDescription = null
                            )
                        }
                    },
                    actions = {
                        if (!LocalLibraryBottomSearch.current) {
                            MiuixTopBarIconButton(onClick = onSearch) {
                                Icon(
                                    imageVector = TopBarIcons.Search,
                                    contentDescription = stringResource(R.string.cd_search)
                                )
                            }
                        }
                        MiuixMenuButton(
                            entries = listOf(
                                albumGridColumnsDropdownEntry(
                                    columns = albumGridColumns,
                                    onColumnsChange = onGridColumnsChange
                                ),
                                albumSortDropdownEntry(sortInfo, onSortChange),
                            )
                        ) {
                            Icon(
                                imageVector = TopBarIcons.Sort,
                                contentDescription = stringResource(R.string.cd_sort)
                            )
                        }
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

@Composable
private fun albumGridColumnsDropdownEntry(
    columns: Int,
    onColumnsChange: (Int) -> Unit
): DropdownEntry {
    return DropdownEntry(
        items = listOf(2, 3, 4).map { count ->
            DropdownItem(
                text = stringResource(R.string.album_grid_columns_format, count),
                selected = columns == count,
                onClick = { onColumnsChange(count) }
            )
        }
    )
}

@Composable
private fun albumSortDropdownEntry(
    sortInfo: AlbumSortInfo,
    onSortChange: (AlbumSortInfo) -> Unit
): DropdownEntry {
    return DropdownEntry(
        items = AlbumSortBy.entries.map { sortBy ->
            val isSelected = sortInfo.sortBy == sortBy
            DropdownItem(
                text = stringResource(sortBy.labelRes),
                selected = isSelected,
                summary = if (isSelected) {
                    stringResource(
                        if (sortInfo.order == SortOrder.ASC) {
                            R.string.sort_ascending
                        } else {
                            R.string.sort_descending
                        }
                    )
                } else {
                    null
                },
                onClick = {
                    onSortChange(
                        AlbumSortInfo(
                            sortBy = sortBy,
                            order = if (isSelected && sortInfo.order == SortOrder.ASC) {
                                SortOrder.DESC
                            } else {
                                SortOrder.ASC
                            }
                        )
                    )
                }
            )
        }
    )
}
