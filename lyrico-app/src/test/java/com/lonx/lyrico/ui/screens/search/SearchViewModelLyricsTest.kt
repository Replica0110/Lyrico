package com.lonx.lyrico.ui.screens.search

import android.app.Application
import android.os.Looper
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.data.editfield.EditFieldConfigRepository
import com.lonx.lyrico.data.log.AppLogLevel
import com.lonx.lyrico.data.log.AppLogRepository
import com.lonx.lyrico.data.log.AppLogType
import com.lonx.lyrico.data.lyrics.LyricsPayloadType
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.lyrics.LyricsResult
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.plugin.PluginCapability
import com.lonx.lyrico.data.plugin.SourceRuntimeConfig
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.song.search.SearchConfig
import com.lonx.lyrico.data.song.search.SearchSource
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.plugin.source.SearchSourceConfigApplier
import java.lang.reflect.Proxy
import kotlin.concurrent.thread
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, manifest = Config.NONE)
class SearchViewModelLyricsTest {
    @Test
    fun delayedSuccessLogCannotReplaceTheNextCandidate() = switchDuringLog(fail = false)

    @Test
    fun delayedFailureLogCannotStopTheNextCandidateLoading() = switchDuringLog(fail = true)

    private fun switchDuringLog(fail: Boolean) {
        val first = SongSearchResult("a", "plugin", "Demo")
        val second = first.copy(id = "b")
        val pendingLog = CompletableDeferred<Unit>()
        val secondResult = CompletableDeferred<LyricsResult>()
        val requests = mutableListOf<SongSearchResult>()
        var logging = false
        suspend fun delayLog() {
            logging = true
            pendingLog.await()
        }
        val logs = object : AppLogRepository by stub<AppLogRepository>() {
            override suspend fun log(
                level: AppLogLevel, type: AppLogType, tag: String, message: String, detail: String?,
                relatedId: String?, recordingStartedAt: Long?, occurredAt: Long,
            ) = delayLog()

            override suspend fun logException(
                type: AppLogType, tag: String, message: String, throwable: Throwable, relatedId: String?,
            ) = delayLog()
        }
        val source = object : SearchSource {
            override val id = first.pluginId
            override val name = first.pluginName
            override val capabilities = setOf(PluginCapability.SEARCH_SONGS, PluginCapability.GET_LYRICS)

            override suspend fun getLyrics(song: SongSearchResult): LyricsResult {
                requests += song
                if (song == second) return secondResult.await()
                if (fail) error("First song failed")
                return lyrics("First")
            }

            override suspend fun searchSongs(keyword: String, page: Int, separator: String, pageSize: Int) =
                error("Unexpected song search")

            override suspend fun searchCovers(keyword: String, page: Int, pageSize: Int) =
                error("Unexpected cover search")
        }
        val settings = object : SettingsRepository by stub<SettingsRepository>() {
            override val uncheckedSearchResultFields = flowOf(emptySet<MetadataFieldTarget>())
            override val sourceSettingsByIdFlow = flowOf(emptyMap<String, SourceRuntimeConfig>())
            override val searchConfigFlow = flowOf(SearchConfig())
            override val lyricRenderConfigFlow = emptyFlow<LyricsRenderConfig>()
        }
        val scope = CoroutineScope(Dispatchers.Main.immediate)
        val viewModel = SearchViewModel(
            flowOf(listOf(source)), settings, SearchSourceConfigApplier(settings), logs,
            scope, EditFieldConfigRepository(RuntimeEnvironment.getApplication()),
        )
        val main = shadowOf(Looper.getMainLooper())
        val state = viewModel.uiState
        try {
            state.launchIn(scope)
            main.idle()
            assertEquals(listOf(source.toUiModel()), state.value.availableSources)
            viewModel.loadLyrics(first, null)
            main.idle()
            check(logging)
            val initial = state.value.lyricsState
            assertEquals(first, initial.song)
            if (fail) assertNotNull(initial.error) else assertEquals(lyrics("First"), initial.lyricsResult)

            // 日志已完成，恢复旧协程的消息仍在主线程队列中。先关详情并开始加载另一首歌。
            thread { pendingLog.complete(Unit) }.join()
            viewModel.clearLyrics()
            viewModel.loadLyrics(second, "ja")
            assertEquals(listOf(first, second), requests)
            // 等待页面的 combine 发布新状态，同时让上一首歌的日志协程恢复。
            main.idle()
            val loading = LyricsUiState(song = second, songLanguage = "ja", isLoading = true)
            assertEquals(loading, state.value.lyricsState)

            val result = lyrics("Second")
            secondResult.complete(result)
            main.idle()
            assertEquals(loading.copy(isLoading = false, lyricsResult = result), state.value.lyricsState)
        } finally {
            scope.cancel()
            viewModel.viewModelScope.cancel()
        }
    }

    private fun lyrics(text: String) = LyricsResult(
        emptyMap(), emptyList(), null, null,
        payloadType = LyricsPayloadType.RAW_PLAIN_LRC, rawPlainLrc = "[00:01.00]$text",
    )

    private inline fun <reified T> stub(): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            error("Unexpected call to $method")
        } as T
}
