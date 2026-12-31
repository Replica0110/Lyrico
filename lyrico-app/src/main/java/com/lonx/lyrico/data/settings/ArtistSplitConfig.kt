package com.lonx.lyrico.data.settings

import com.lonx.lyrico.domain.artist.normalizedArtistKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonTransformingSerializer
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import java.util.UUID

@Serializable
data class ArtistSplitConfig(
    val enabled: Boolean = true,
    val separators: List<TextRule> = DEFAULT_SEPARATORS,
    val noSplitArtists: List<TextRule> = DEFAULT_NO_SPLIT_ARTISTS,
) {
    companion object {
        val DEFAULT_SEPARATORS = listOf(
            TextRule("/", id = "slash"),
            TextRule("／", id = "fullwidth_slash"),
            TextRule(";", id = "semicolon"),
            TextRule("；", id = "fullwidth_semicolon"),
            TextRule(",", id = "comma"),
            TextRule("，", id = "fullwidth_comma"),
            TextRule("、", id = "ideographic_comma"),
            TextRule("&", id = "ampersand"),
            TextRule(" feat. ", id = "feat_dot"),
            TextRule(" ft. ", id = "ft_dot"),
            TextRule(" featuring ", id = "featuring"),
        )

        val DEFAULT_NO_SPLIT_ARTISTS = listOf(
            TextRule("Simon & Garfunkel", id = "simon_and_garfunkel"),
            TextRule("Earth, Wind & Fire", id = "earth_wind_and_fire"),
            TextRule("BUMP OF CHICKEN", id = "bump_of_chicken"),
        )
    }
}

// 旧配置只保存相对内置列表的改动。本地设置与导入的备份共用同一套转换。
internal object ArtistSplitConfigSerializer :
    JsonTransformingSerializer<ArtistSplitConfig>(ArtistSplitConfig.serializer()) {
    private val legacyJson = Json { ignoreUnknownKeys = true }

    override fun transformDeserialize(element: JsonElement): JsonElement {
        if (element !is JsonObject || "separators" in element || "noSplitArtists" in element) return element
        val legacy = legacyJson.decodeFromJsonElement<LegacyConfig>(element)
        val separators = ArtistSplitConfig.DEFAULT_SEPARATORS.filterNot { it.id in legacy.hiddenBuiltinSeparatorIds }
        // 旧页面不显示内置艺术家，可能已有同名自定义项。保留用户填写的名称和 ID。
        val customArtists = legacy.customNoSplitArtists.map { TextRule(it.name, id = it.id) }
        val customNames = customArtists.mapTo(mutableSetOf()) { it.value.normalizedArtistKey() }
        val artists = ArtistSplitConfig.DEFAULT_NO_SPLIT_ARTISTS
            .filterNot { it.value.normalizedArtistKey() in customNames }
            .map { it.copy(enabled = legacy.builtinNoSplitArtistOverrides[it.id] ?: it.enabled) }
        return legacyJson.encodeToJsonElement(
            ArtistSplitConfig(
                enabled = legacy.enabled,
                separators = separators + legacy.customSeparators,
                noSplitArtists = artists + customArtists,
            )
        )
    }

    @Serializable
    private data class LegacyConfig(
        val enabled: Boolean = true,
        val hiddenBuiltinSeparatorIds: Set<String> = emptySet(),
        val customSeparators: List<TextRule> = emptyList(),
        val builtinNoSplitArtistOverrides: Map<String, Boolean> = emptyMap(),
        val customNoSplitArtists: List<LegacyArtist> = emptyList(),
    )

    @Serializable
    private data class LegacyArtist(val name: String, val id: String = UUID.randomUUID().toString())
}
