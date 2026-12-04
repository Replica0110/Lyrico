package com.lonx.lyrico.plugin.source

import android.util.Log
import com.lonx.lyrico.data.db.entity.SourcePluginEntity
import com.lonx.lyrico.data.db.entity.capabilities
import com.lonx.lyrico.data.db.entity.displayName
import com.lonx.lyrico.data.log.AppLogLevel
import com.lonx.lyrico.data.log.AppLogRepository
import com.lonx.lyrico.data.log.AppLogType
import com.lonx.lyrico.data.log.newLogOperation
import com.lonx.lyrico.data.lyrics.LyricsCandidateResult
import com.lonx.lyrico.data.lyrics.LyricsResult
import com.lonx.lyrico.data.plugin.PluginCapability
import com.lonx.lyrico.data.plugin.PluginConfigField
import com.lonx.lyrico.data.plugin.PluginManifest
import com.lonx.lyrico.data.plugin.SourceRuntimeConfig
import com.lonx.lyrico.data.plugin.normalizedPluginCapabilities
import com.lonx.lyrico.data.song.search.SearchSource
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.plugin.runtime.PluginJsRuntime
import com.lonx.lyrico.plugin.runtime.QuickJsRuntime
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json


class ScriptSearchSource(
    private val manifest: PluginManifest,
    private val script: String,
    private val displayName: String = manifest.name,
    override val iconPath: String? = null,
    override var metadataEnabled: Boolean = true,
    override var lyricsEnabled: Boolean = true,
    override var coverEnabled: Boolean = true,
    override var metadataSortOrder: Int = 0,
    override var lyricsSortOrder: Int = 0,
    override var coverSortOrder: Int = 0,
    private val appLogRepository: AppLogRepository? = null,
    private val json: Json = defaultJson,
    private val runtimeFactory: () -> PluginJsRuntime = { QuickJsRuntime() },
    private val localizedManifest: (() -> PluginManifest)? = null,
    private var customName: String? = null,
    private val moduleRoot: String? = null
) : SearchSource, AutoCloseable {
    override val id: String = manifest.id
    override val name: String
        get() = customName?.trim()?.takeIf { it.isNotEmpty() } ?: localizedManifest?.invoke()?.name ?: displayName
    override val apiVersion: Int = manifest.apiVersion
    override val minHostApiVersion: Int = manifest.minHostApiVersion
    override val capabilities: Set<PluginCapability> =
        manifest.capabilities.normalizedPluginCapabilities()
    override val configFields: List<PluginConfigField>
        get() = localizedManifest?.invoke()?.configFields ?: manifest.configFields
    private val lifecycleLock = Any()
    private var closing = false
    private var activeSessions = 0
    private var executionContext: RuntimeExecutionContext? = null

    private fun executionContext(): RuntimeExecutionContext = synchronized(lifecycleLock) {
        check(activeSessions > 0) { "Plugin execution requires an active session" }
        executionContext ?: run {
            val executor = Executors.newSingleThreadExecutor { runnable ->
                Thread(null, runnable, "QuickJS-$id", 4L * 1024L * 1024L)
            }
            RuntimeExecutionContext(executor, executor.asCoroutineDispatcher()).also { executionContext = it }
        }
    }
    private val parser = PluginJsonParser(json)
    @Volatile private var config = SourceRuntimeConfig()
    private var runtimeInstance: PluginJsRuntime? = null
    private val runtime: PluginJsRuntime
        get() = runtimeInstance ?: runtimeFactory().also { runtimeInstance = it }
    private var scriptInitialized = false

    override fun applyConfig(config: SourceRuntimeConfig) {
        this.config = config
    }

    override suspend fun searchSongs(
        keyword: String,
        page: Int,
        separator: String,
        pageSize: Int
    ): List<SongSearchResult> = execute("plugin-search") {
        val started = System.nanoTime()
        try {
            if (PluginCapability.SEARCH_SONGS !in capabilities) {
                return@execute emptyList()
            }

            val request = PluginSearchSongsRequest(
                keyword = keyword,
                page = page,
                pageSize = pageSize,
                separator = separator,
                config = config.values
            )
            val raw = callRuntime(FUNCTION_SEARCH_SONGS, json.encodeToString(request))
            val results = parser.parseSongResults(
                rawJson = raw,
                pluginId = id,
                pluginName = name
            )
            logPluginCall(
                level = AppLogLevel.DEBUG,
                message = "Plugin song search returned ${results.size} result(s)",
                detail = buildString {
                    appendLine("plugin=$id")
                    appendLine("name=$name")
                    appendLine("version=${manifest.versionName}(${manifest.versionCode})")
                    appendLine("keyword=$keyword")
                    appendLine("page=$page")
                    appendLine("pageSize=$pageSize")
                    appendLine("resultCount=${results.size}")
                    appendLine("top=${results.take(5).map { "${it.id}:${it.title}" }}")
                    appendLine("fieldKeys=${results.take(5).map { it.id to it.normalizedFields().keys }}")
                    appendLine("responseChars=${raw.length}")
                    appendLine("elapsedMs=${(System.nanoTime() - started) / 1_000_000}")
                }
            )
            results
        } catch (throwable: Exception) {
            if (throwable is CancellationException) throw throwable
            Log.w(TAG, "search failed for plugin $id ($name)", throwable)
            logPluginException(
                message = "Plugin song search failed",
                throwable = throwable,
                detail = "plugin=$id\nname=$name\nkeyword=$keyword\npage=$page\npageSize=$pageSize"
            )
            throw throwable
        }
    }

    override suspend fun getLyrics(song: SongSearchResult): LyricsResult? =
        getLyricsCandidates(song).firstOrNull()?.lyrics

    override suspend fun getLyricsCandidates(
        song: SongSearchResult,
        page: Int,
        pageSize: Int
    ): List<LyricsCandidateResult> = execute("plugin-lyrics") {
        val started = System.nanoTime()
        try {
            if (PluginCapability.GET_LYRICS !in capabilities) {
                return@execute emptyList()
            }

            val request = PluginGetLyricsRequest(
                song = song.toPluginSongRequest(),
                page = page,
                pageSize = pageSize,
                config = config.values
            )
            val raw = callRuntime(FUNCTION_GET_LYRICS, json.encodeToString(request))
            val candidates = parser.parseLyricsCandidates(
                rawJson = raw,
                pluginId = id,
                pluginName = name,
                fallbackSong = song,
                enforceApi4Contract = apiVersion >= 4
            )
            logPluginCall(
                level = if (candidates.isEmpty()) AppLogLevel.WARNING else AppLogLevel.DEBUG,
                message = if (candidates.isEmpty()) {
                    "Plugin lyrics call returned no usable lyrics"
                } else {
                    "Plugin lyrics call returned ${candidates.size} candidate(s)"
                },
                detail = buildString {
                    appendLine("plugin=$id")
                    appendLine("name=$name")
                    appendLine("song=${song.id}:${song.title}")
                    appendLine("page=$page")
                    appendLine("pageSize=$pageSize")
                    appendLine("candidateCount=${candidates.size}")
                    appendLine("payloadTypes=${candidates.map { it.lyrics.payloadType }}")
                    appendLine("responseChars=${raw.length}")
                    appendLine("elapsedMs=${(System.nanoTime() - started) / 1_000_000}")
                }
            )
            candidates
        } catch (throwable: Exception) {
            if (throwable is CancellationException) throw throwable
            Log.w(TAG, "getLyrics failed for plugin $id ($name)", throwable)
            logPluginException(
                message = "Plugin lyrics call failed",
                throwable = throwable,
                detail = "plugin=$id\nname=$name\nsong=${song.id}:${song.title}\npage=$page\npageSize=$pageSize"
            )
            throw throwable
        }
    }

    override suspend fun searchCovers(keyword: String, page: Int, pageSize: Int): List<SongSearchResult> =
        execute("plugin-covers") {
            val started = System.nanoTime()
            try {
                if (PluginCapability.SEARCH_COVERS !in capabilities) {
                    return@execute emptyList()
                }

                val request = PluginSearchCoversRequest(
                    keyword = keyword,
                    page = page,
                    pageSize = pageSize,
                    config = config.values
                )
                val raw = callRuntime(FUNCTION_SEARCH_COVERS, json.encodeToString(request))
                val results = parser.parseCoverResults(
                    rawJson = raw,
                    pluginId = id,
                    pluginName = name,
                    enforceApi4Contract = apiVersion >= 4
                )
                logPluginCall(
                    level = AppLogLevel.DEBUG,
                    message = "Plugin cover search returned ${results.size} result(s)",
                    detail = "plugin=$id\nname=$name\nkeyword=$keyword\npage=$page\npageSize=$pageSize\n" +
                            "coverCount=${results.count { it.picUrl.isNotBlank() }}\nresponseChars=${raw.length}\nelapsedMs=${(System.nanoTime() - started) / 1_000_000}"
                )
                results
            } catch (throwable: Exception) {
                if (throwable is CancellationException) throw throwable
                Log.w(TAG, "searchCover failed for plugin $id ($name)", throwable)
                logPluginException(
                    message = "Plugin cover search failed",
                    throwable = throwable,
                    detail = "plugin=$id\nname=$name\nkeyword=$keyword\npage=$page\npageSize=$pageSize"
                )
                throw throwable
            }
        }

    override suspend fun searchCovers(song: SongSearchResult, page: Int, pageSize: Int): List<SongSearchResult> =
        execute("plugin-covers") {
            val started = System.nanoTime()
            try {
                if (PluginCapability.SEARCH_COVERS !in capabilities) {
                    return@execute emptyList()
                }

                val request = PluginSearchCoversRequest(
                    keyword = listOf(song.title, song.artist).filter { it.isNotBlank() }.joinToString(" "),
                    song = song.toPluginSongRequest(),
                    page = page,
                    pageSize = pageSize,
                    config = config.values
                )
                val raw = callRuntime(FUNCTION_SEARCH_COVERS, json.encodeToString(request))
                val results = parser.parseCoverResults(
                    rawJson = raw,
                    pluginId = id,
                    pluginName = name,
                    enforceApi4Contract = apiVersion >= 4
                )
                logPluginCall(
                    level = AppLogLevel.DEBUG,
                    message = "Plugin cover search returned ${results.size} result(s)",
                    detail = "plugin=$id\nname=$name\nsong=${song.id}:${song.title}\npage=$page\npageSize=$pageSize\n" +
                            "coverCount=${results.count { it.picUrl.isNotBlank() }}\nresponseChars=${raw.length}\nelapsedMs=${(System.nanoTime() - started) / 1_000_000}"
                )
                results
            } catch (throwable: Exception) {
                if (throwable is CancellationException) throw throwable
                Log.w(TAG, "searchCover failed for plugin $id ($name)", throwable)
                logPluginException(
                    message = "Plugin cover search failed",
                    throwable = throwable,
                    detail = "plugin=$id\nname=$name\nsong=${song.id}:${song.title}\npage=$page\npageSize=$pageSize"
                )
                throw throwable
            }
        }

    fun updateUserState(plugin: SourcePluginEntity) {
        customName = plugin.customName
        metadataEnabled = plugin.metadataEnabled
        lyricsEnabled = plugin.lyricsEnabled
        coverEnabled = plugin.coverEnabled
        metadataSortOrder = plugin.metadataSortOrder
        lyricsSortOrder = plugin.lyricsSortOrder
        coverSortOrder = plugin.coverSortOrder
    }

    private suspend fun callRuntime(function: String, request: String): String {
        val instance = runtime
        instance.resetCancellation()
        return suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { instance.cancelInvocation() }
            if (continuation.isActive) {
                continuation.resumeWith(runCatching {
                    if (!scriptInitialized) {
                        try {
                            if (moduleRoot != null) {
                                instance.loadModule(moduleRoot, manifest.entry)
                            } else {
                                instance.eval(script, manifest.entry)
                            }
                            scriptInitialized = true
                        } catch (error: Throwable) {
                            // An interrupted initializer may have left partial globals behind.
                            runtimeInstance = null
                            instance.close()
                            throw error
                        }
                    }
                    try {
                        instance.call(function, request)
                    } catch (error: Throwable) {
                        if (!instance.isReusable) {
                            runtimeInstance = null
                            scriptInitialized = false
                            instance.close()
                        }
                        throw error
                    }
                })
            }
        }
    }

    internal fun snapshot(plugin: SourcePluginEntity): SearchSource {
        val localized = localizedManifest?.invoke() ?: manifest
        val name = plugin.customName?.trim()?.takeIf { it.isNotEmpty() } ?: localized.name
        return SourceSnapshot(this, plugin, name, localized.configFields)
    }

    override suspend fun <T> withSession(block: suspend SearchSource.() -> T): T = lease { block(this) }

    private suspend fun <T> execute(operation: String, block: suspend () -> T): T = lease {
        withContext(executionContext().dispatcher + newLogOperation(operation)) { block() }
    }

    private suspend fun <T> lease(block: suspend () -> T): T {
        val held = currentCoroutineContext()[RuntimeSessions]?.sources.orEmpty()
        if (this in held) return block()
        synchronized(lifecycleLock) {
            check(!closing) { "Plugin instance has been retired" }
            activeSessions++
        }
        try {
            return withContext(RuntimeSessions(held + this)) { block() }
        } finally {
            synchronized(lifecycleLock) {
                activeSessions--
                disposeIfIdle()
            }
        }
    }

    override fun close() = synchronized(lifecycleLock) {
        closing = true
        disposeIfIdle()
    }

    private fun disposeIfIdle() {
        if (!closing || activeSessions != 0) return
        val context = executionContext ?: return
        executionContext = null
        context.executor.execute {
            try {
                runtimeInstance?.close()
                runtimeInstance = null
            } finally {
                context.dispatcher.close()
                context.executor.shutdown()
            }
        }
    }

    private class RuntimeSessions(val sources: Set<ScriptSearchSource>) : AbstractCoroutineContextElement(Key) {
        companion object Key : CoroutineContext.Key<RuntimeSessions>
    }

    private data class SourceSnapshot(
        val source: ScriptSearchSource,
        val plugin: SourcePluginEntity,
        override val name: String,
        override val configFields: List<PluginConfigField>
    ) : SearchSource by source {
        override val iconPath: String? = plugin.iconPath
        override val metadataEnabled: Boolean = plugin.metadataEnabled
        override val lyricsEnabled: Boolean = plugin.lyricsEnabled
        override val coverEnabled: Boolean = plugin.coverEnabled
        override val metadataSortOrder: Int = plugin.metadataSortOrder
        override val lyricsSortOrder: Int = plugin.lyricsSortOrder
        override val coverSortOrder: Int = plugin.coverSortOrder

        override suspend fun <T> withSession(block: suspend SearchSource.() -> T): T =
            source.withSession { block(this@SourceSnapshot) }
    }

    private fun SongSearchResult.toPluginSongRequest(): PluginSongRequest {
        return PluginSongRequest(
            id = id,
            title = title,
            artist = artist,
            album = album,
            date = date,
            duration = duration,
            sourceId = pluginId,
            pluginId = pluginId,
            fields = fields,
            internal = internal
        )
    }

    private suspend fun logPluginCall(
        level: AppLogLevel,
        message: String,
        detail: String
    ) {
        runCatching {
            appLogRepository?.log(
                level = level,
                type = AppLogType.PLUGIN,
                tag = TAG,
                message = message,
                detail = detail.take(LOG_DETAIL_PREVIEW_LIMIT),
                relatedId = id
            )
        }.onFailure { throwable ->
            Log.w(TAG, "Failed to write plugin call log", throwable)
        }
    }

    private suspend fun logPluginException(
        message: String,
        throwable: Throwable,
        detail: String
    ) {
        runCatching {
            appLogRepository?.logException(
                type = AppLogType.PLUGIN,
                tag = TAG,
                message = "$message\nversion=${manifest.versionName}(${manifest.versionCode}) API=$apiVersion\n$detail",
                throwable = throwable,
                relatedId = id
            )
        }.onFailure { logThrowable ->
            Log.w(TAG, "Failed to write plugin exception log", logThrowable)
        }
    }

    private data class RuntimeExecutionContext(
        val executor: ExecutorService,
        val dispatcher: kotlinx.coroutines.ExecutorCoroutineDispatcher
    )

    private companion object {
        const val FUNCTION_SEARCH_SONGS = "searchSongs"
        const val FUNCTION_GET_LYRICS = "getLyrics"
        const val FUNCTION_SEARCH_COVERS = "searchCovers"
        const val TAG = "PlatformPlugin"
        const val LOG_DETAIL_PREVIEW_LIMIT = 4_000

        val defaultJson: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            explicitNulls = false
        }
    }
}
