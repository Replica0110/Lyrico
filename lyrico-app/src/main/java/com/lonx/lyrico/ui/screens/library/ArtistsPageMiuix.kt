package com.lonx.lyrico.ui.screens.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import com.lonx.lyrico.data.song.library.ArtistSortBy
import com.lonx.lyrico.data.song.library.ArtistSortInfo
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarContainer
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.SelectionTopAppBar
import com.lonx.lyrico.ui.components.bar.miuixTopBarSource
import com.lonx.lyrico.ui.components.bar.rememberMiuixTopBarBackdrop
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.icons.TopBarIcons
import com.lonx.lyrico.ui.components.input.MiuixMenuButton
import com.lonx.lyrico.ui.components.scaffold.scaffoldPageWindowInsets
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold

@Composable
internal fun ArtistsPageMiuix(
    title: String,
    subtitle: String,
    sortInfo: ArtistSortInfo,
    isSelectionMode: Boolean,
    selectedCount: Int,
    allSelected: Boolean,
    isContentScrolled: () -> Boolean,
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    onSortChange: (ArtistSortInfo) -> Unit,
    onToggleAll: () -> Unit,
    onExitSelection: () -> Unit,
    content: @Composable (PaddingValues, LibraryPageContent) -> Unit,
) {
    val scrollBehavior = rememberPageScrollBehavior(isContentScrolled)
    val appearance = remember(scrollBehavior) { LibraryPageContentMiuix(scrollBehavior) }
    val topBarBackdrop = rememberMiuixTopBarBackdrop()
    Scaffold(
        contentWindowInsets = scaffoldPageWindowInsets(),
        topBar = {
            MiuixTopBarContainer(backdrop = topBarBackdrop) {
                AnimatedContent(
                    targetState = isSelectionMode, label = "TopBarAnimation",
                    transitionSpec = {
                        val enter = fadeIn(tween(300)) + slideInVertically(tween(300, easing = FastOutSlowInEasing)) { -it / 3 }
                        val exit = fadeOut(tween(300)) + slideOutVertically(tween(300, easing = FastOutSlowInEasing)) { -it / 3 }
                        (enter togetherWith exit).using(SizeTransform(clip = false))
                    }
                ) { selectionMode ->
                    if (selectionMode) {
                        SelectionTopAppBar(
                            selectedCount = selectedCount,
                            allSelected = allSelected,
                            scrollBehavior = scrollBehavior, color = Color.Transparent, applyInsets = false,
                            onToggleAll = onToggleAll,
                            onClose = onExitSelection
                        )
                    } else {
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
                                        artistSortDropdownEntry(sortInfo, onSortChange),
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
            }
        }
    ) { paddingValues ->
        Box(Modifier.fillMaxSize().miuixTopBarSource(topBarBackdrop)) {
            content(paddingValues, appearance)
        }
    }
}

@Composable
internal fun ArtistsPosterLoadingIndicatorMiuix() {
    CircularProgressIndicator()
}

@Composable
private fun artistSortDropdownEntry(
    sortInfo: ArtistSortInfo,
    onSortChange: (ArtistSortInfo) -> Unit
): DropdownEntry {
    return DropdownEntry(
        items = ArtistSortBy.entries.map { sortBy ->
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
                        ArtistSortInfo(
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
