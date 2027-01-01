package com.lonx.lyrico.data.plugin

import com.lonx.lyrico.data.db.dao.PluginSubscriptionDao
import com.lonx.lyrico.data.db.dao.SourcePluginDao
import com.lonx.lyrico.data.db.entity.PluginSubscriptionEntity
import com.lonx.lyrico.data.db.entity.SourcePluginEntity
import com.lonx.lyrico.data.db.entity.displaySourceTypes
import com.lonx.lyrico.data.db.entity.isEnabledFor
import com.lonx.lyrico.data.db.entity.sortOrderFor
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal data class PluginPreference(val enabled: Boolean, val order: Int)

@Serializable
internal data class PluginSubscriptionPreference(val name: String, val url: String, val enabled: Boolean)

internal typealias PluginPreferences = Map<String, Map<PluginSourceType, PluginPreference>>

internal fun List<SourcePluginEntity>.preferences(): PluginPreferences = associate { plugin ->
    plugin.id to plugin.displaySourceTypes.associateWith { type ->
        PluginPreference(plugin.isEnabledFor(type), plugin.sortOrderFor(type))
    }
}

internal suspend fun SourcePluginDao.applyPreferences(target: PluginPreferences?, names: Map<String, String>?) {
    val now = System.currentTimeMillis()
    for (plugin in getAll()) {
        val id = plugin.id
        names?.get(id)?.let { name ->
            val customName = name.trim().ifEmpty { null }
            if (customName != plugin.customName) updateCustomName(id, customName, now)
        }
        val sources = target?.get(id) ?: continue
        for (type in plugin.displaySourceTypes) {
            val next = sources[type] ?: continue
            if (next.enabled != plugin.isEnabledFor(type)) when (type) {
                PluginSourceType.METADATA -> setMetadataEnabled(id, next.enabled, now)
                PluginSourceType.LYRICS -> setLyricsEnabled(id, next.enabled, now)
                PluginSourceType.COVER -> setCoverEnabled(id, next.enabled, now)
            }
            if (next.order != plugin.sortOrderFor(type)) when (type) {
                PluginSourceType.METADATA -> updateMetadataSortOrder(id, next.order, now)
                PluginSourceType.LYRICS -> updateLyricsSortOrder(id, next.order, now)
                PluginSourceType.COVER -> updateCoverSortOrder(id, next.order, now)
            }
        }
    }
}

// 按 URL 保留本机已有订阅的 ID，列表顺序即订阅顺序，不从备份导入目录缓存。
internal suspend fun PluginSubscriptionDao.restoreSubscriptions(target: List<PluginSubscriptionPreference>) {
    val existing = getSubscriptions().associateBy { it.url }.toMutableMap()
    target.forEachIndexed { index, item ->
        val id = existing.remove(item.url)?.id ?: UUID.randomUUID().toString()
        upsert(PluginSubscriptionEntity(id, item.name, item.url, item.enabled, index))
    }
    for (removed in existing.values) delete(removed.id)
}
