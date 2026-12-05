package com.lonx.lyrico.plugin.source

import com.lonx.lyrico.data.db.entity.SourcePluginEntity
import com.lonx.lyrico.data.db.entity.displayName
import com.lonx.lyrico.data.log.AppLogRepository
import com.lonx.lyrico.data.plugin.PluginManifest
import com.lonx.lyrico.data.plugin.PluginScriptType
import com.lonx.lyrico.plugin.i18n.PluginLocales
import com.lonx.lyrico.plugin.i18n.PluginStrings
import com.lonx.lyrico.plugin.runtime.PluginJsRuntime
import com.lonx.lyrico.plugin.runtime.QuickJsRuntime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

class ScriptSearchSourceFactory(
    private val json: Json,
    private val appLogRepository: AppLogRepository? = null,
    private val runtimeFactory: (SourcePluginEntity, PluginStrings) -> PluginJsRuntime = { _, strings ->
        QuickJsRuntime(hostApi = com.lonx.lyrico.plugin.runtime.QuickJsHostApi(pluginStrings = strings))
    }
) {
    suspend fun create(plugin: SourcePluginEntity): ScriptSearchSource =
        withContext(Dispatchers.IO) {
            val pluginDir = File(plugin.pluginDir)
            val manifestFile = File(pluginDir, MANIFEST_FILE)
            val manifest = json.decodeFromString<PluginManifest>(manifestFile.readText())
            val strings = PluginStrings.load(pluginDir, manifest)
            val entryFile = File(pluginDir, plugin.entryFile.ifBlank { manifest.entry })
            val script = if (manifest.scriptType == PluginScriptType.MODULE) "" else buildScript(pluginDir, entryFile, manifest)

            ScriptSearchSource(
                manifest = manifest,
                script = script,
                displayName = plugin.displayName,
                localizedManifest = { strings.snapshot(PluginLocales.preferences.value).localize(manifest) },
                customName = plugin.customName,
                iconPath = plugin.iconPath,
                metadataEnabled = plugin.metadataEnabled,
                lyricsEnabled = plugin.lyricsEnabled,
                coverEnabled = plugin.coverEnabled,
                metadataSortOrder = plugin.metadataSortOrder,
                lyricsSortOrder = plugin.lyricsSortOrder,
                coverSortOrder = plugin.coverSortOrder,
                appLogRepository = appLogRepository,
                json = json,
                runtimeFactory = { runtimeFactory(plugin, strings) },
                moduleRoot = if (manifest.scriptType == PluginScriptType.MODULE) pluginDir.canonicalPath else null
            )
        }

    private companion object {
        const val MANIFEST_FILE = "manifest.json"
    }

    private fun buildScript(pluginDir: File, entryFile: File, manifest: PluginManifest): String {
        val includeSources = manifest.includeDirs
            .asSequence()
            .map { includeDir -> includeDir to File(pluginDir, includeDir) }
            .filter { (_, dir) -> dir.isDirectory }
            .flatMap { (includeDir, dir) ->
                dir.walkTopDown()
                    .filter { it.isFile && it.extension.equals("js", ignoreCase = true) }
                    .sortedBy { it.relativeTo(dir).invariantSeparatorsPath }
                    .map { file -> includeDir to file }
            }
            .map { (includeDir, file) ->
                val relativePath =
                    file.relativeTo(File(pluginDir, includeDir)).invariantSeparatorsPath
                IncludedScript(
                    path = "$includeDir/$relativePath",
                    content = file.readText()
                )
            }
            .toList()

        val includePathSetJson = json.encodeToString(includeSources.map { it.path }.toSet())

        val includeBootstrap = """
        (function() {
          var __lyricoDeclaredIncludes = $includePathSetJson;
          var __lyricoDeclaredIncludeMap = Object.create(null);

          __lyricoDeclaredIncludes.forEach(function(path) {
            __lyricoDeclaredIncludeMap[path] = true;
          });

          /*
           * All declared include files have already been concatenated into the same
           * script unit before source.js.
           *
           * Keep include(path) for compatibility with plugins that call it manually.
           * It validates the path, then becomes a no-op.
           */
          globalThis.include = function(path) {
            path = String(path || "");
            if (!Object.prototype.hasOwnProperty.call(__lyricoDeclaredIncludeMap, path)) {
              throw new Error("Include path is not declared in includeDirs: " + path);
            }
          };
        })();
    """.trimIndent()

        return buildString {
            append(includeBootstrap)
            append('\n')

            includeSources.forEach { source ->
                append("\n;")
                append("\n// ===== Platform include: ")
                append(source.path)
                append(" =====\n")
                append(source.content)
                append("\n//# sourceURL=")
                append(source.path)
                append('\n')
            }

            append("\n;")
            append("\n// ===== Platform entry: ")
            append(manifest.entry)
            append(" =====\n")
            append(entryFile.readText())
            append("\n//# sourceURL=")
            append(manifest.entry)
            append('\n')
        }
    }

    private data class IncludedScript(
        val path: String,
        val content: String
    )
}
