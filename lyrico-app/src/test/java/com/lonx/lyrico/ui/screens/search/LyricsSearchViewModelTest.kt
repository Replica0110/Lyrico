package com.lonx.lyrico.ui.screens.search

import android.app.Application
import android.os.Looper
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.data.editfield.EditFieldConfigRepository
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.plugin.PluginCapability
import com.lonx.lyrico.data.plugin.PluginManifest
import com.lonx.lyrico.data.plugin.SourceRuntimeConfig
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.song.search.SearchConfig
import com.lonx.lyrico.plugin.runtime.PluginJsRuntime
import com.lonx.lyrico.plugin.source.ScriptSearchSource
import com.lonx.lyrico.plugin.source.SearchSourceConfigApplier
import java.lang.reflect.Proxy
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, manifest = Config.NONE)
class LyricsSearchViewModelTest {
    @Test
    fun firstPageAndCacheKeepTheFirstSongPerSourceAndId() {
        fun songs(id: String) = source(id, searchSongs = true) { page ->
            when (page) {
                1 -> """[{"id":"x","title":"First"},{"id":"x","title":"Duplicate"}]"""
                2 -> """[{"id":"x","title":"Changed"},{"id":"y","title":"Second"}]"""
                else -> "[]"
            }
        }
        withSearch(songs("a"), songs("b")) {
            val first = awaitState { it.results.size == 2 && it.availableSources.size == 2 }
            val songs = first.results.values.flatten().map { it.song }
            assertEquals(listOf("First", "First"), songs.map { it.title })
            assertEquals(2, songs.distinctBy { it.resultKey }.size)

            onSourceSelected(first.availableSources.first { it.id == "a" })
            val restored = awaitState { it.selectedSource?.id == "a" }
            assertEquals(first.results, restored.results)
            loadNextPage("a")
            val next = awaitState { it.results["a"]?.size == 2 }
            assertEquals(listOf("First", "Second"), next.results.getValue("a").map { it.song.title })
            loadNextPage("a")
            val last = awaitState { it.hasMoreBySource["a"] == false }
            assertEquals(next.results, last.results)
            assertTrue(last.hasMoreBySource.getValue("b"))
        }
    }

    @Test
    fun lyricsOnlyPagesKeepDifferentVersionsAndStopOnRepeatedContent() {
        fun candidate(text: String) = """{"type":"rawPlainLrc","rawPlainLrc":"[00:01.00]$text",
            "tags":{"ti":"Title","ar":"Artist","al":"Album","date":"2026"}}"""
        val source = source("lyrics", searchSongs = false) { page ->
            when (page) {
                1 -> "[${candidate("A")},${candidate("B")}]"
                2 -> "[${candidate("C")},${candidate("D")}]"
                3 -> "[${candidate("E")}]"
                else -> """[{"tags":{"date":"2026","al":"Album","ar":"Artist","ti":"Title"},
                    "rawPlainLrc":"[00:01.00]C","type":"rawPlainLrc"}]"""
            }
        }
        withSearch(source) {
            val first = awaitState { it.hasMoreBySource["lyrics"] == true }
            assertEquals(2, first.results.getValue("lyrics").size)
            loadNextPage()
            val second = awaitState { it.results["lyrics"]?.size == 4 || it.hasMoreBySource["lyrics"] == false }
            assertEquals(4, second.results.getValue("lyrics").size)
            loadNextPage()
            val third = awaitState { it.results["lyrics"]?.size == 5 }
            val all = third.results.getValue("lyrics")
            assertEquals(listOf("A", "B", "C", "D", "E"), all.map { it.lyrics?.rawPlainLrc?.takeLast(1) })
            assertEquals(5, all.distinctBy { it.song.resultKey }.size)
            loadNextPage()
            val last = awaitState { it.hasMoreBySource["lyrics"] == false }
            assertEquals(third.results, last.results)
        }
    }

    private fun source(id: String, searchSongs: Boolean, response: (Int) -> String): ScriptSearchSource {
        val capabilities = buildSet {
            add(PluginCapability.GET_LYRICS)
            if (searchSongs) add(PluginCapability.SEARCH_SONGS)
        }
        return ScriptSearchSource(
            manifest = PluginManifest(id, id, 1, "1", apiVersion = 4, capabilities = capabilities),
            script = "",
            runtimeFactory = {
                object : PluginJsRuntime {
                    override fun eval(script: String, filename: String) = "undefined"
                    override fun close() = Unit
                    override fun call(functionName: String, requestJson: String): String {
                        check(functionName == if (searchSongs) "searchSongs" else "getLyrics")
                        return response(Json.parseToJsonElement(requestJson).jsonObject.getValue("page").jsonPrimitive.int)
                    }
                }
            }
        )
    }

    private fun withSearch(vararg sources: ScriptSearchSource, test: LyricsSearchViewModel.() -> Unit) {
        val type = SettingsRepository::class.java
        val settings = Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { _, method, _ ->
            when (method.name) {
                "getSourceSettingsByIdFlow" -> flowOf(emptyMap<String, SourceRuntimeConfig>())
                "getSearchConfigFlow" -> flowOf(SearchConfig())
                "getLyricRenderConfigFlow" -> flowOf(LyricsRenderConfig(LyricsFormat.PLAIN_LRC, true))
                "getSearchPageSize" -> flowOf(2)
                "getSeparator" -> flowOf("/")
                else -> error("Unexpected call to $method")
            }
        } as SettingsRepository
        val viewModel = LyricsSearchViewModel(
            flowOf(sources.toList()), settings, SearchSourceConfigApplier(settings),
            EditFieldConfigRepository(RuntimeEnvironment.getApplication()),
        )
        try {
            viewModel.uiState.launchIn(viewModel.viewModelScope)
            viewModel.initialize("Title", "Artist", "Album", "2026", null)
            viewModel.test()
        } finally {
            viewModel.viewModelScope.cancel()
            sources.forEach { it.close() }
        }
    }

    private fun LyricsSearchViewModel.awaitState(ready: (LyricsSearchUiState) -> Boolean): LyricsSearchUiState {
        val main = shadowOf(Looper.getMainLooper())
        val deadline = System.nanoTime() + 5_000_000_000L
        while (true) {
            main.idle()
            val state = uiState.value
            if (ready(state)) return state
            check(System.nanoTime() < deadline) { state }
            Thread.yield()
        }
    }
}
