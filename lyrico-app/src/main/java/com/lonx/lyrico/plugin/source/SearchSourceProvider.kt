package com.lonx.lyrico.plugin.source

import com.lonx.lyrico.data.plugin.PluginSourceType
import com.lonx.lyrico.data.plugin.supportsSourceType
import com.lonx.lyrico.data.song.search.SearchSource
import com.lonx.lyrico.data.song.search.isEnabledFor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map


class SearchSourceProvider(
    private val pluginManager: PluginSearchSourceManager
) {
    fun observeAllSources(): Flow<List<SearchSource>> {
        return pluginManager.observeSources()
    }

    fun observeAvailableTypes(): Flow<Set<PluginSourceType>> =
        observeAllSources().map { it.availableSourceTypes() }.distinctUntilChanged()

    suspend fun getAllSources(): List<SearchSource> {
        return pluginManager.getSources()
    }

    fun observeSources(sourceType: PluginSourceType): Flow<List<SearchSource>> {
        return pluginManager.observeSources(sourceType).map { sources ->
            sources.forSourceType(sourceType)
        }
    }

    suspend fun getSources(sourceType: PluginSourceType): List<SearchSource> {
        return pluginManager.getSources(sourceType).forSourceType(sourceType)
    }

    suspend fun getSourceWithState(pluginId: String): SearchSourceWithState? {
        return pluginManager.getSourceWithState(pluginId)
    }

}

private fun SearchSource.isAvailableFor(type: PluginSourceType): Boolean =
    capabilities.supportsSourceType(type) && isEnabledFor(type)

internal fun List<SearchSource>.availableSourceTypes(): Set<PluginSourceType> =
    PluginSourceType.entries.filterTo(mutableSetOf()) { type -> any { it.isAvailableFor(type) } }

internal fun List<SearchSource>.forSourceType(
    sourceType: PluginSourceType
): List<SearchSource> = filter { it.isAvailableFor(sourceType) }.sortedWith(
    compareBy<SearchSource> { source ->
        when (sourceType) {
            PluginSourceType.METADATA -> source.metadataSortOrder
            PluginSourceType.LYRICS -> source.lyricsSortOrder
            PluginSourceType.COVER -> source.coverSortOrder
        }
    }.thenBy { it.name }
)
