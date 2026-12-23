package com.lonx.lyrico.data.song.search

import android.util.Log
import com.lonx.lyrico.data.db.LyricoDatabase
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.song.scan.LibraryScanManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.retryWhen

sealed interface LyricIndexState {
    data object Idle : LyricIndexState
    data object Paused : LyricIndexState
    data class Indexing(val current: Int, val total: Int) : LyricIndexState
    data object Failed : LyricIndexState
}

/** 单个应用级消费者。未完成的任务由 song_lyrics 的空索引标记保留，重启后继续。 */
class LyricIndexManager(
    private val database: LyricoDatabase,
    private val settings: SettingsRepository,
    private val scans: LibraryScanManager
) {
    private val progress = MutableStateFlow<LyricIndexState>(LyricIndexState.Idle)
    val state = progress.asStateFlow()

    internal suspend fun run() {
        val busy = scans.state.map { it.isBusy }.distinctUntilChanged()
        combine(settings.lyricIndexEnabled, busy) { enabled, scanning -> enabled to scanning }
            .distinctUntilChanged()
            .collectLatest { (enabled, scanning) ->
                when {
                    !enabled -> progress.value = LyricIndexState.Idle
                    scanning -> progress.value = LyricIndexState.Paused
                    else -> observeChanges()
                }
            }
    }

    private suspend fun observeChanges() {
        // 监听期间自己的提交也会触发通知。只合并通知，不取消正在处理的批次。
        database.invalidationTracker.createFlow("song_lyrics")
            .conflate()
            .onStart { database.songDao().migrateLyricIndex() }
            .onEach {
                try {
                    LyricFtsIndexer.indexPending(database) { current, total ->
                        progress.value = LyricIndexState.Indexing(current, total)
                    }
                    progress.value = LyricIndexState.Idle
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Log.w("LyricIndex", "Failed to index lyrics", error)
                    progress.value = LyricIndexState.Failed
                }
            }
            .retryWhen { error, _ ->
                if (error !is Exception || error is CancellationException) return@retryWhen false
                Log.w("LyricIndex", "Failed to observe lyrics", error)
                progress.value = LyricIndexState.Failed
                delay(5_000)
                true
            }
            .collect {}
    }
}
