package com.lonx.lyrico.ui.components.bar

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.ui.theme.LocalUiEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal sealed interface AlphabetSideBarItem {
    data object ScrollTop : AlphabetSideBarItem
    data class Section(val value: String) : AlphabetSideBarItem
}

@Composable
fun AlphabetSideBar(
    sections: List<String>,
    sectionIndexMap: Map<String, Int>,
    order: SortOrder,
    scrollController: AlphabetSideBarScrollController,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var scrollJob by remember { mutableStateOf<Job?>(null) }
    var currentItem by remember { mutableStateOf<AlphabetSideBarItem?>(null) }
    var lastSelectedIndex by remember { mutableIntStateOf(-1) }
    var indicatorItem by remember {
        mutableStateOf<AlphabetSideBarItem?>(null)
    }

    var indicatorVisible by remember {
        mutableStateOf(false)
    }
    val items = remember(sections) {
        listOf<AlphabetSideBarItem>(AlphabetSideBarItem.ScrollTop) +
                sections.map { AlphabetSideBarItem.Section(it) }
    }

    val resolvedSectionIndexMap = remember(sectionIndexMap, sections, order) {
        sections.associateWith { section ->
            findScrollIndex(
                section = section,
                sectionIndexMap = sectionIndexMap,
                order = order
            )
        }
    }

    LaunchedEffect(sections, sectionIndexMap, order, scrollController) {
        scrollJob?.cancel()
        scrollJob = null
        currentItem = null
        indicatorItem = null
        indicatorVisible = false
        lastSelectedIndex = -1
    }
    LaunchedEffect(indicatorVisible) {
        if (!indicatorVisible) {
            delay(180)
            if (!indicatorVisible) {
                indicatorItem = null
            }
        }
    }

    fun scrollToIndexFromSideBar(index: Int) {
        if (index < 0) return

        if (scrollController.firstVisibleItemIndex == index) {
            return
        }

        scrollJob?.cancel()
        scrollJob = scope.launch {
            scrollController.scrollToItem(index)
        }
    }

    fun handleItemSelected(item: AlphabetSideBarItem) {
        when (item) {
            AlphabetSideBarItem.ScrollTop -> {
                scrollToIndexFromSideBar(0)
            }

            is AlphabetSideBarItem.Section -> {
                val targetIndex = resolvedSectionIndexMap[item.value] ?: 0
                scrollToIndexFromSideBar(targetIndex)
            }
        }
    }

    fun updateSelection(index: Int) {
        if (index == -1 || index == lastSelectedIndex) return
        if (index !in items.indices) return

        lastSelectedIndex = index

        val item = items[index]

        currentItem = item
        indicatorItem = item
        indicatorVisible = true

        handleItemSelected(item)

        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun clearSelection() {
        currentItem = null
        indicatorVisible = false
        lastSelectedIndex = -1
    }

    BoxWithConstraints(
        modifier = modifier
    ) {
        if (items.isEmpty()) {
            return@BoxWithConstraints
        }

        val preferredCellSize = 20.dp
        val itemCount = items.size

        val cellSize = (maxHeight / itemCount.toFloat())
            .coerceAtMost(preferredCellSize)
            .coerceAtLeast(10.dp)

        val barHeight = cellSize * itemCount

        val cellHeightPx = with(density) { cellSize.toPx() }

        fun getItemIndex(offsetY: Float): Int {
            if (cellHeightPx <= 0f) return -1

            return (offsetY / cellHeightPx)
                .toInt()
                .coerceIn(0, items.lastIndex)
        }

        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .height(maxHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            AlphabetSideBarIndicator(
                item = indicatorItem,
                visible = indicatorVisible
            )

            Box(
                modifier = Modifier.width(12.dp)
            )

            Column(
                modifier = Modifier
                    .width(cellSize)
                    .height(barHeight)
                    .pointerInput(items, cellSize, barHeight, resolvedSectionIndexMap) {
                        detectVerticalDragGestures(
                            onDragStart = { offset ->
                                updateSelection(getItemIndex(offset.y))
                            },
                            onDragEnd = {
                                clearSelection()
                            },
                            onDragCancel = {
                                clearSelection()
                            }
                        ) { change, _ ->
                            change.consume()
                            updateSelection(getItemIndex(change.position.y))
                        }
                    }
                    .pointerInput(items, cellSize, barHeight, resolvedSectionIndexMap) {
                        detectTapGestures(
                            onPress = { offset ->
                                updateSelection(getItemIndex(offset.y))
                                tryAwaitRelease()
                                clearSelection()
                            }
                        )
                    },
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items.forEach { item ->
                    AlphabetSideBarCell(
                        item = item,
                        selected = currentItem == item,
                        size = cellSize
                    )
                }
            }
        }
    }
}
@Composable
private fun AlphabetSideBarIndicator(
    item: AlphabetSideBarItem?,
    visible: Boolean
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> AlphabetSideBarIndicatorSalt(item, visible)
        UiEngine.MIUIX -> AlphabetSideBarIndicatorMiuix(item, visible)
    }
}
interface AlphabetSideBarScrollController {
    val firstVisibleItemIndex: Int
    suspend fun scrollToItem(index: Int)
}

private class LazyListAlphabetScrollController(
    private val state: LazyListState
) : AlphabetSideBarScrollController {
    override val firstVisibleItemIndex: Int
        get() = state.firstVisibleItemIndex

    override suspend fun scrollToItem(index: Int) {
        state.scrollToItem(index)
    }
}

private class LazyGridAlphabetScrollController(
    private val state: LazyGridState
) : AlphabetSideBarScrollController {
    override val firstVisibleItemIndex: Int
        get() = state.firstVisibleItemIndex

    override suspend fun scrollToItem(index: Int) {
        state.scrollToItem(index)
    }
}

@Composable
fun rememberAlphabetSideBarScrollController(
    state: LazyListState
): AlphabetSideBarScrollController {
    return remember(state) {
        LazyListAlphabetScrollController(state)
    }
}

@Composable
fun rememberAlphabetSideBarScrollController(
    state: LazyGridState
): AlphabetSideBarScrollController {
    return remember(state) {
        LazyGridAlphabetScrollController(state)
    }
}
@Composable
private fun AlphabetSideBarCell(
    item: AlphabetSideBarItem,
    selected: Boolean,
    size: Dp
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> AlphabetSideBarCellSalt(item, selected, size)
        UiEngine.MIUIX -> AlphabetSideBarCellMiuix(item, selected, size)
    }
}

fun findScrollIndex(
    section: String,
    sectionIndexMap: Map<String, Int>,
    order: SortOrder
): Int {
    if (sectionIndexMap.isEmpty()) return 0

    sectionIndexMap[section]?.let { return it }

    val keys = sectionIndexMap.keys.sorted()
    if (keys.isEmpty()) return 0

    return if (order == SortOrder.ASC) {
        keys.firstOrNull { it >= section }
            ?.let { sectionIndexMap[it] }
            ?: sectionIndexMap[keys.last()]
            ?: 0
    } else {
        keys.lastOrNull { it <= section }
            ?.let { sectionIndexMap[it] }
            ?: sectionIndexMap[keys.first()]
            ?: 0
    }
}
