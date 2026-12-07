package com.lonx.lyrico.worker.processor

import com.lonx.lyrico.data.plugin.PluginSourceType
import com.lonx.lyrico.data.song.search.SearchSource

internal fun MatchMetadataTaskConfig.resolveSources(
    availableSources: List<SearchSource>,
    sourceType: PluginSourceType
): List<SearchSource> {
    // An empty new snapshot means no sources, while legacy tasks used it for the default order.
    val order = if (hasSourceSnapshot || enabledSourceOrderIds.isNotEmpty()) {
        enabledSourceOrderIds
    } else {
        matchConfig.selectSourceIds(availableSources.map { it.id }, sourceType)
    }
    val byId = availableSources.associateBy { it.id }
    return order.distinct().mapNotNull(byId::get)
}
