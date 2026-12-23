package com.lonx.lyrico.ui.screens.library

import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.data.song.scan.LibraryScanState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryPageStateTest {
    @Test
    fun returningAfterAnOffscreenScanDoesNotReplayRefreshingOrQueryWhileHidden() = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        try {
            val rows = MutableStateFlow(listOf(277))
            val scans = MutableStateFlow(LibraryScanState())
            val page = rows.map { LibraryPageState(it, SortOrder.ASC) }
                .libraryPageState(scope, scans, SortOrder.ASC)
            withTimeout(10_000) {
                val observer = scope.launch { page.collect {} }
                page.first { it.items == rows.value }
                scans.value = LibraryScanState(isScanning = true)
                page.first { it.refreshing }
                observer.cancelAndJoin()
                delay(5_200) // Exceed the same grace period used for switching tabs.
                rows.value = listOf(489)
                scans.value = LibraryScanState(error = "Unreadable file")
                while (page.value.refreshing) yield()
                assertEquals(0, rows.subscriptionCount.value)
                assertEquals(LibraryPageState(listOf(277), SortOrder.ASC), page.first())
                assertEquals(LibraryPageState(rows.value, SortOrder.ASC), page.first { it.items == rows.value })
            }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun changingSortDuringRefreshPublishesOrderAndItemsTogether() = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        try {
            val rows = MutableStateFlow(listOf("A", "Z"))
            val order = MutableStateFlow(SortOrder.ASC)
            val scans = MutableStateFlow(LibraryScanState())
            val page = combine(rows, order) { items, sort ->
                LibraryPageState(if (sort == SortOrder.ASC) items else items.reversed(), sort)
            }.libraryPageState(scope, scans, order.value)
            scope.launch { page.collect {} }
            withTimeout(5000) {
                val initial = page.first { it.items.isNotEmpty() }
                scans.value = LibraryScanState(isScanning = true)
                page.first { it.refreshing }
                rows.subscriptionCount.first { it == 0 }
                order.value = SortOrder.DESC
                rows.value = listOf("A", "B", "Z")
                yield()
                assertEquals(initial.copy(refreshing = true), page.value)
                scans.value = LibraryScanState()
                assertEquals(
                    LibraryPageState(listOf("Z", "B", "A"), SortOrder.DESC),
                    page.first { !it.refreshing }
                )
            }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun firstScanAndRefreshPublishOnlyCompleteLists() = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        try {
            val rows = MutableStateFlow(emptyList<Int>())
            val scans = MutableStateFlow(LibraryScanState())
            val observed = mutableListOf<List<Int>>()
            val page = rows.onEach { observed += it }.map { LibraryPageState(it, SortOrder.ASC) }
                .libraryPageState(scope, scans, SortOrder.ASC)
            scope.launch { page.collect {} }
            withTimeout(5000) {
                rows.subscriptionCount.first { it == 1 }
                repeat(2) { run ->
                    val previous = rows.value
                    scans.value = LibraryScanState(queuedScanCount = 1)
                    page.first { it.refreshing }
                    rows.subscriptionCount.first { it == 0 }
                    scans.value = LibraryScanState(isScanning = true)
                    rows.value = listOf(277)
                    yield()
                    assertEquals(LibraryPageState(previous, SortOrder.ASC, refreshing = true), page.value)
                    rows.value = listOf(489 + run)
                    scans.value = LibraryScanState(error = if (run == 0) "Unreadable file" else null)
                    val result = page.first { !it.refreshing }
                    assertEquals(LibraryPageState(rows.value, SortOrder.ASC), result)
                }
            }
            assertEquals(listOf(emptyList(), listOf(489), listOf(490)), observed)
        } finally {
            scope.cancel()
        }
    }
}
