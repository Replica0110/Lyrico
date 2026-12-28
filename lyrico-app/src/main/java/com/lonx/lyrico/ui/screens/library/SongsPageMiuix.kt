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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.song.library.SongSortBy
import com.lonx.lyrico.data.song.library.SongSortInfo
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarContainer
import com.lonx.lyrico.ui.components.bar.SongSelectionTopAppBar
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
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton as IconButton

@Composable
internal fun SongsPageMiuix(
    title: String,
    subtitle: String,
    songs: List<SongListRow>,
    sortInfo: SongSortInfo,
    isSelectionMode: Boolean,
    selectedSongUris: Set<String>,
    isContentScrolled: () -> Boolean,
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    onSortChange: (SongSortInfo) -> Unit,
    onSelectAll: (List<SongListRow>) -> Unit,
    onDeselectAll: () -> Unit,
    onExitSelection: () -> Unit,
    content: @Composable (PaddingValues, LibraryPageContent) -> Unit,
) {
    val scrollBehavior = rememberPageScrollBehavior(isContentScrolled)
    val appearance = remember(scrollBehavior) { LibraryPageContentMiuix(scrollBehavior) }
    val topBarBackdrop = rememberMiuixTopBarBackdrop()
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = scaffoldPageWindowInsets(),
        topBar = {
            MiuixTopBarContainer(backdrop = topBarBackdrop) {
                val topBarState = when {
                    isSelectionMode -> TopBarState.Selection
                    else -> TopBarState.Default
                }

                AnimatedContent(
                    targetState = topBarState,
                    label = "TopBarAnimation",
                    transitionSpec = {
                        val animationDuration = 300
                        val enter = fadeIn(tween(animationDuration)) +
                                slideInVertically(
                                    animationSpec = tween(
                                        animationDuration,
                                        easing = FastOutSlowInEasing
                                    ),
                                    initialOffsetY = { -it / 3 }
                                )
                        val exit = fadeOut(tween(animationDuration)) +
                                slideOutVertically(
                                    animationSpec = tween(
                                        animationDuration,
                                        easing = FastOutSlowInEasing
                                    ),
                                    targetOffsetY = { -it / 3 }
                                )

                        (enter togetherWith exit).using(SizeTransform(clip = false))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { state ->
                    when (state) {
                        TopBarState.Selection -> {
                            SongSelectionTopAppBar(
                                songs = songs,
                                selectedSongUris = selectedSongUris,
                                scrollBehavior = scrollBehavior,
                                color = Color.Transparent,
                                applyInsets = false,
                                onSelectAll = onSelectAll,
                                onDeselectAll = onDeselectAll,
                                onClose = onExitSelection
                            )
                        }

                        TopBarState.Default -> {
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
                                    IconButton(onClick = onSettings) {
                                        Icon(
                                            imageVector = TopBarIcons.Settings,
                                            contentDescription = null
                                        )
                                    }
                                },
                                actions = {
                                    if (!LocalLibraryBottomSearch.current) {
                                        IconButton(onClick = onSearch) {
                                            Icon(
                                                imageVector = TopBarIcons.Search,
                                                contentDescription = stringResource(R.string.cd_search)
                                            )
                                        }
                                    }
                                    val sortTypes = SongSortBy.entries.toList()
                                    val sortEntries = DropdownEntry(
                                        items = sortTypes.mapIndexed { _, sortBy ->
                                            val isSelected = sortInfo.sortBy == sortBy
                                            DropdownItem(
                                                text = stringResource(sortBy.labelRes),
                                                selected = isSelected,
                                                summary = if (isSelected) {
                                                    stringResource(
                                                        when (sortInfo.order) {
                                                            SortOrder.ASC -> R.string.sort_ascending
                                                            SortOrder.DESC -> R.string.sort_descending
                                                        }
                                                    )
                                                } else {
                                                    null
                                                },
                                                onClick = {
                                                    val newOrder = if (isSelected) {
                                                        if (sortInfo.order == SortOrder.ASC) SortOrder.DESC else SortOrder.ASC
                                                    } else {
                                                        SortOrder.ASC
                                                    }
                                                    onSortChange(SongSortInfo(sortBy, newOrder))
                                                }
                                            )
                                        }
                                    )
                                    MiuixMenuButton(
                                        entries = listOf(sortEntries),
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
        }
    ) { paddingValues ->
        Box(Modifier.fillMaxSize().miuixTopBarSource(topBarBackdrop)) {
            content(paddingValues, appearance)
        }
    }
}

private enum class TopBarState {
    Selection,
    Default,
}
