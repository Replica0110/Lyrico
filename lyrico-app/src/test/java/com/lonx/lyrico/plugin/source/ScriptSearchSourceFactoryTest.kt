package com.lonx.lyrico.plugin.source

import com.lonx.lyrico.data.db.entity.SourcePluginEntity
import com.lonx.lyrico.data.plugin.PluginCapability
import com.lonx.lyrico.data.plugin.PluginManifest
import com.lonx.lyrico.data.plugin.PluginScriptType
import com.lonx.lyrico.data.plugin.PluginSourceType
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.plugin.runtime.PluginJsRuntime
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ScriptSearchSourceFactoryTest {
    @get:Rule
    val temporary = TemporaryFolder()
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `module initialization is lazy once per runtime and covers all callbacks`() = runBlocking {
        val root = temporary.newFolder()
        val manifest = manifest().copy(scriptType = PluginScriptType.MODULE, minHostApiVersion = 5, entry = "source.mjs")
        File(root, "manifest.json").writeText(json.encodeToString(manifest))
        File(root, "source.mjs").writeText("export function searchSongs() { return []; }")
        val runtime = RecordingRuntime()
        val source = ScriptSearchSourceFactory(json, runtimeFactory = { _, _ -> runtime }).create(entity(root, manifest))
        assertTrue(runtime.events.isEmpty())
        source.searchSongs("one", 1, "/", 20)
        source.searchSongs("two", 1, "/", 20)
        source.getLyricsCandidates(SongSearchResult(id = "1", pluginId = manifest.id, pluginName = manifest.name, title = "Song"))
        source.searchCovers("cover", 1, 20)
        source.close()
        assertTrue(runtime.closed.await(5, TimeUnit.SECONDS))
        assertEquals(listOf("module:${root.canonicalPath}:source.mjs", "searchSongs", "searchSongs", "getLyrics", "searchCovers", "close"), runtime.events)
        assertTrue(runtime.scripts.isEmpty())
    }

    @Test
    fun `legacy include files retain sorted concatenation before entry`() = runBlocking {
        val root = temporary.newFolder()
        val manifest = manifest().copy(includeDirs = listOf("lib"))
        File(root, "manifest.json").writeText(json.encodeToString(manifest))
        File(root, "lib").mkdirs()
        File(root, "lib/b.js").writeText("var second = 2;")
        File(root, "lib/a.js").writeText("var first = 1;")
        File(root, "source.js").writeText("function searchSongs() { return []; }")
        val runtime = RecordingRuntime()
        val source = ScriptSearchSourceFactory(json, runtimeFactory = { _, _ -> runtime }).create(entity(root, manifest))
        source.searchSongs("one", 1, "/", 20)
        source.close()
        assertTrue(runtime.closed.await(5, TimeUnit.SECONDS))
        val script = runtime.scripts.single()
        assertTrue(script.indexOf("var first") < script.indexOf("var second"))
        assertTrue(script.indexOf("var second") < script.indexOf("function searchSongs"))
        assertTrue(script.contains("globalThis.include"))
        assertEquals(listOf("script:source.js", "searchSongs", "close"), runtime.events)
    }

    @Test
    fun availableSearchActionsMatchEnabledAndSupportedSources() = runBlocking {
        val root = temporary.newFolder()
        val manifest = manifest().copy(capabilities = setOf(PluginCapability.SEARCH_SONGS, PluginCapability.GET_LYRICS))
        File(root, "manifest.json").writeText(json.encodeToString(manifest))
        File(root, "source.js").writeText("var source = {};")
        val plugin = entity(root, manifest).copy(metadataEnabled = false, lyricsEnabled = true, coverEnabled = true)
        val source = ScriptSearchSourceFactory(json, runtimeFactory = { _, _ -> RecordingRuntime() }).create(plugin)
        try {
            val sources = listOf(source.snapshot(plugin))
            assertEquals(setOf(PluginSourceType.LYRICS), sources.availableSourceTypes())
            for (type in PluginSourceType.entries) {
                assertEquals(sources.forSourceType(type).isNotEmpty(), type in sources.availableSourceTypes())
            }
        } finally {
            source.close()
        }
    }

    private fun manifest() = PluginManifest(
        id = "test.source", name = "Source", versionCode = 1, versionName = "1", apiVersion = 5,
        capabilities = setOf(PluginCapability.SEARCH_SONGS, PluginCapability.GET_LYRICS, PluginCapability.SEARCH_COVERS)
    )

    @Test
    fun `cancelled runtime with unfinished jobs is recreated on the next call`() = runBlocking {
        val root = temporary.newFolder()
        val manifest = manifest().copy(scriptType = PluginScriptType.MODULE, minHostApiVersion = 5)
        File(root, "manifest.json").writeText(json.encodeToString(manifest))
        File(root, "source.js").writeText("export async function searchSongs(){return [];}")
        val first = RecordingRuntime(failWithCancellation = true)
        val second = RecordingRuntime()
        val instances = listOf(first, second).iterator()
        val source = ScriptSearchSourceFactory(json, runtimeFactory = { _, _ -> instances.next() }).create(entity(root, manifest))
        try {
            val error = runCatching { source.searchSongs("cancelled", 1, "/", 20) }.exceptionOrNull()
            assertTrue(error is CancellationException)
            assertTrue(first.closed.await(5, TimeUnit.SECONDS))
            source.searchSongs("retry", 1, "/", 20)
        } finally {
            source.close()
        }
        assertTrue(second.closed.await(5, TimeUnit.SECONDS))
        for (runtime in listOf(first, second)) {
            assertEquals(listOf("module:${root.canonicalPath}:source.js", "searchSongs", "close"), runtime.events)
        }
    }

    private fun entity(root: File, manifest: PluginManifest) = SourcePluginEntity(
        id = manifest.id, name = manifest.name, versionCode = 1, versionName = "1", author = "", description = "",
        apiVersion = 5, minHostApiVersion = manifest.minHostApiVersion, pluginDir = root.path, entryFile = manifest.entry,
        includeDirsJson = "[]", customName = null, iconPath = null, enabled = true, sortOrder = 0, installedAt = 0, updatedAt = 0
    )

    private class RecordingRuntime(private val failWithCancellation: Boolean = false) : PluginJsRuntime {
        override var isReusable: Boolean = true
        val events = mutableListOf<String>()
        val scripts = mutableListOf<String>()
        val closed = CountDownLatch(1)
        override fun eval(script: String, filename: String): String {
            events += "script:$filename"
            scripts += script
            return "undefined"
        }
        override fun loadModule(pluginRoot: String, entry: String) {
            events += "module:$pluginRoot:$entry"
        }
        override fun call(functionName: String, requestJson: String): String {
            events += functionName
            if (failWithCancellation) {
                isReusable = false
                throw CancellationException("Cancelled with unfinished jobs")
            }
            return "[]"
        }
        override fun close() {
            events += "close"
            closed.countDown()
        }
    }
}
