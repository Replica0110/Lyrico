package com.lonx.lyrico.ui.screens.library

import com.lonx.lyrico.data.song.scan.LibraryScanProgress
import com.lonx.lyrico.data.song.scan.LibraryScanStage
import com.lonx.lyrico.data.song.scan.LibraryScanState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingCommand
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch

internal data class LibraryPageState<T, S>(
    val items: List<T>,
    val sortInfo: S,
    val refreshing: Boolean = false,
)

private val Flow<LibraryScanState>.busy: Flow<Boolean>
    get() = map { it.isBusy }.distinctUntilChanged()

// 列表首次查询返回前仍展示保存阶段，避免短暂切到空页面。
internal val LibraryScanState.displayProgress: LibraryScanProgress
    get() = when {
        progress?.stage == LibraryScanStage.FINISHED -> LibraryScanProgress(LibraryScanStage.WRITING_DATABASE)
        progress != null -> progress
        isBusy -> LibraryScanProgress(LibraryScanStage.LISTING_FILES)
        else -> LibraryScanProgress(LibraryScanStage.WRITING_DATABASE)
    }

// 只在有订阅且未扫描时查询列表。离开页面后仍跟踪扫描状态，避免返回时重放过期的刷新动画。
internal fun <T, S> Flow<LibraryPageState<T, S>>.libraryPageState(
    scope: CoroutineScope,
    scans: StateFlow<LibraryScanState>,
    initialSort: S,
): StateFlow<LibraryPageState<T, S>> {
    val page = MutableStateFlow(LibraryPageState<T, S>(emptyList(), initialSort, refreshing = scans.value.isBusy))
    val subscriptions = SharingStarted.WhileSubscribed(5000).command(page.subscriptionCount)
        .onStart { emit(SharingCommand.STOP) }
    scope.launch {
        combine(scans.busy, subscriptions, ::Pair).collectLatest { (scanning, command) ->
            if (scanning || command != SharingCommand.START) {
                page.value = page.value.copy(refreshing = scanning)
            } else {
                // 排序选择、字母栏和列表使用同一次查询的结果，避免扫描时新排序配上旧列表。
                this@libraryPageState.collect { page.value = it }
            }
        }
    }
    return page.asStateFlow()
}

@OptIn(ExperimentalCoroutinesApi::class)
internal fun <T> Flow<T>.whileLibraryIdle(scans: StateFlow<LibraryScanState>): Flow<T> =
    scans.busy.flatMapLatest { scanning -> if (scanning) emptyFlow() else this@whileLibraryIdle }
