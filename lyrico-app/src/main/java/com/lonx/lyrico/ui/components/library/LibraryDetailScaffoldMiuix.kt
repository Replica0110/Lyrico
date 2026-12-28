package com.lonx.lyrico.ui.components.library

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.BindMiuixTopBarScrollState
import com.lonx.lyrico.ui.components.bar.LocalTopBarBackdrop
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.bar.SelectionTopBarState
import com.lonx.lyrico.ui.components.bar.SelectionTopBarTransition
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.PageScaffoldMiuix
import com.lonx.lyrico.ui.components.scaffold.pageScrollMiuix
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBarState
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.utils.springAnimateToPage

@Composable
internal fun LibraryDetailScaffoldMiuix(
    detail: LibraryDetailLayout,
    onBack: () -> Unit,
    actions: @Composable () -> Unit,
    header: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val scrollBehavior = rememberPageScrollBehavior()
    // 紧凑顶栏固定高度，单独按封面的实测高度折叠。切换标签共用这个进度。
    val headerScroll = MiuixScrollBehavior()
    val showTitle by remember(headerScroll) {
        derivedStateOf { headerScroll.state.collapsedFraction >= 1f / 3f }
    }
    PageScaffoldMiuix(
        topBar = {
            LibraryDetailTopBarMiuix(
                name = detail.name,
                showTitle = showTitle,
                selection = detail.selection,
                scrollBehavior = scrollBehavior,
                onBack = onBack,
                actions = actions,
            ) {
                Column {
                    Box(Modifier.fillMaxWidth().collapseHeader(headerScroll.state)) { header() }
                    val backdrop = LocalTopBarBackdrop.current
                    GlassSegmentedTabRow(
                        tabs = detail.tabs,
                        selectedIndex = detail.pager.targetPage,
                        onSelect = { index ->
                            detail.closeSelectionIfLeavingSongs(index)
                            scope.launch { detail.pager.springAnimateToPage(index) }
                        },
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = GlassTopAppBarDefaults.HorizontalPadding, vertical = 6.dp),
                        backdrop = backdrop ?: rememberLayerBackdrop(),
                        surfaceAlpha = if (backdrop != null && scrollBehavior.isContentScrolled()) 1f else 0f,
                    )
                }
            }
        },
    ) { padding ->
        detail.Pages(
            padding = padding,
            onThumbScroll = { offset ->
                val state = headerScroll.state
                state.heightOffset = if (offset > 0) state.heightOffsetLimit else 0f
            },
        ) { grid, active ->
            BindMiuixTopBarScrollState(scrollBehavior, active) {
                grid.canScrollBackward || scrollBehavior.state.overscrollOffset < -1f
            }
            val modifier = Modifier.pageScrollMiuix(scrollBehavior, active)
            if (active) modifier.nestedScroll(headerScroll.nestedScrollConnection) else modifier
        }
    }
}

@Composable
private fun LibraryDetailTopBarMiuix(
    name: String,
    showTitle: Boolean,
    selection: SelectionTopBarState?,
    scrollBehavior: PageScrollBehavior,
    onBack: () -> Unit,
    actions: @Composable () -> Unit,
    bottomContent: @Composable () -> Unit,
) {
    val buttonHeight = if (LocalTopBarBackdrop.current != null) GlassTopAppBarDefaults.ButtonSize else 40.dp
    val titleAlpha by animateFloatAsState(if (showTitle) 1f else 0f, label = "DetailTitle")
    MiuixTopAppBar(
        title = selection?.title ?: if (showTitle || titleAlpha > 0f) name else "",
        titleAlpha = { if (selection != null) 1f else titleAlpha },
        // 封面在顶栏内随滚动收起，不能用初始展开高度作为最小高度。
        retainHeight = false,
        scrollBehavior = scrollBehavior,
        navigationIcon = {
            SelectionTopBarTransition(
                selection, Alignment.CenterStart,
                height = buttonHeight,
            ) { selected ->
                if (selected == null) {
                    MiuixTopBarIconButton(onClick = onBack) {
                        Icon(LucideIcons.ArrowLeft, stringResource(R.string.action_back))
                    }
                } else {
                    MiuixTopBarIconButton(onClick = selected.onClose) {
                        Icon(LucideIcons.Close, stringResource(R.string.action_close))
                    }
                }
            }
        },
        actions = {
            SelectionTopBarTransition(
                selection, Alignment.CenterEnd,
                height = buttonHeight,
            ) { selected ->
                if (selected == null) {
                    actions()
                } else {
                    MiuixTopBarIconButton(onClick = selected.onToggleAll) {
                        Icon(
                            LucideIcons.ListChecks,
                            stringResource(if (selected.allSelected) R.string.action_deselect_all else R.string.action_select_all),
                        )
                    }
                }
            }
        },
        bottomContent = bottomContent,
    )
}

private fun Modifier.collapseHeader(state: TopAppBarState): Modifier = clipToBounds().layout { measurable, constraints ->
    val header = measurable.measure(constraints)
    val limit = -header.height.toFloat()
    if (state.heightOffsetLimit != limit) {
        val fraction = state.collapsedFraction
        state.heightOffsetLimit = limit
        state.heightOffset = limit * fraction
    }
    val offset = state.heightOffset.roundToInt().coerceIn(-header.height, 0)
    layout(header.width, header.height + offset) {
        header.placeRelativeWithLayer(0, offset) { alpha = (1f - 3f * state.collapsedFraction).coerceIn(0f, 1f) }
    }
}
