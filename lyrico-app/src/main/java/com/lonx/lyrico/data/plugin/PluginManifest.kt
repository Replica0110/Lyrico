package com.lonx.lyrico.data.plugin

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

@Serializable
data class PluginManifest(
    val id: String,
    val name: String,
    val versionCode: Int,
    val versionName: String,
    val author: String = "",
    val description: String = "",
    val apiVersion: Int,
    val minHostApiVersion: Int = 1,
    val entry: String = "source.js",
    val includeDirs: List<String> = emptyList(),
    val icon: String? = null,
    val capabilities: Set<PluginCapability> = emptySet(),
    val configFields: List<PluginConfigField> = emptyList(),
    val i18n: PluginI18n? = null,
    val updateUrl: String? = null,
    val scriptType: PluginScriptType = PluginScriptType.SCRIPT
)

@Serializable
enum class PluginScriptType {
    @SerialName("script")
    SCRIPT,
    @SerialName("module")
    MODULE
}

@Serializable
data class PluginI18n(
    val defaultLocale: String,
    val resources: Map<String, String>
)

@Serializable
enum class PluginCapability {
    @SerialName("searchSongs")
    SEARCH_SONGS,
    @SerialName("getLyrics")
    GET_LYRICS,
    @SerialName("searchCovers")
    SEARCH_COVERS
}

enum class PluginSourceType {
    METADATA,
    LYRICS,
    COVER
}

fun Set<PluginCapability>.normalizedPluginCapabilities(): Set<PluginCapability> =
    ifEmpty { setOf(PluginCapability.SEARCH_SONGS) }

fun Set<PluginCapability>.displaySourceTypes(): Set<PluginSourceType> {
    val normalized = normalizedPluginCapabilities()
    return buildSet {
        if (PluginCapability.SEARCH_SONGS in normalized) add(PluginSourceType.METADATA)
        if (PluginCapability.GET_LYRICS in normalized) add(PluginSourceType.LYRICS)
        if (PluginCapability.SEARCH_COVERS in normalized) add(PluginSourceType.COVER)
    }
}

fun Set<PluginCapability>.supportsSourceType(sourceType: PluginSourceType): Boolean {
    val normalized = normalizedPluginCapabilities()
    return when (sourceType) {
        PluginSourceType.METADATA -> PluginCapability.SEARCH_SONGS in normalized
        PluginSourceType.LYRICS -> PluginCapability.GET_LYRICS in normalized
        PluginSourceType.COVER -> PluginCapability.SEARCH_COVERS in normalized
    }
}

@Serializable
data class PluginConfigField(
    val key: String,
    val title: String,
    val summary: String? = null,
    val group: String = "",
    val type: PluginConfigFieldType,
    val required: Boolean = false,
    val defaultValue: String = "",
    val options: List<PluginConfigOption> = emptyList(),
    val dependency: PluginConfigDependency? = null,
    // Resolved presentation only; group remains the stable grouping identity.
    @kotlinx.serialization.Transient
    val groupTitle: String? = null
)

@Serializable
enum class PluginConfigFieldType {
    @SerialName("text")
    TEXT,
    @SerialName("password")
    PASSWORD,
    @SerialName("number")
    NUMBER,
    @SerialName("switch")
    SWITCH,
    @SerialName("dropdown")
    DROPDOWN,
    @SerialName("textarea")
    TEXTAREA,
    @SerialName("markdown")
    MARKDOWN
}

@Serializable
data class PluginConfigOption(
    val value: String,
    val label: String,
    val summary: String = ""
)

@Serializable(with = PluginConfigDependencySerializer::class)
sealed interface PluginConfigDependency {
    @Serializable
    @SerialName("match")
    data class Match(
        val key: String,
        val value: String
    ) : PluginConfigDependency

    @Serializable
    @SerialName("and")
    data class And(
        val conditions: List<PluginConfigDependency>
    ) : PluginConfigDependency

    @Serializable
    @SerialName("or")
    data class Or(
        val conditions: List<PluginConfigDependency>
    ) : PluginConfigDependency

    @Serializable
    @SerialName("not")
    data class Not(
        val condition: PluginConfigDependency
    ) : PluginConfigDependency
}

object PluginConfigDependencySerializer : KSerializer<PluginConfigDependency> {
    override val descriptor: SerialDescriptor =
        buildClassSerialDescriptor("PluginConfigDependency")

    override fun serialize(encoder: Encoder, value: PluginConfigDependency) {
        require(encoder is JsonEncoder)
        val json = encoder.json
        val (discriminator, inner) = when (value) {
            is PluginConfigDependency.Match -> "match" to json.encodeToJsonElement(
                PluginConfigDependency.Match.serializer(), value
            )
            is PluginConfigDependency.And -> "and" to json.encodeToJsonElement(
                PluginConfigDependency.And.serializer(), value
            )
            is PluginConfigDependency.Or -> "or" to json.encodeToJsonElement(
                PluginConfigDependency.Or.serializer(), value
            )
            is PluginConfigDependency.Not -> "not" to json.encodeToJsonElement(
                PluginConfigDependency.Not.serializer(), value
            )
        }
        encoder.encodeJsonElement(JsonObject(mapOf(discriminator to inner)))
    }

    override fun deserialize(decoder: Decoder): PluginConfigDependency {
        require(decoder is JsonDecoder)
        val element = decoder.decodeJsonElement()
        val obj = element.jsonObject
        val json = decoder.json
        return when {
            obj.containsKey("match") -> json.decodeFromJsonElement(
                PluginConfigDependency.Match.serializer(), obj.getValue("match")
            )
            obj.containsKey("and") -> json.decodeFromJsonElement(
                PluginConfigDependency.And.serializer(), obj.getValue("and")
            )
            obj.containsKey("or") -> json.decodeFromJsonElement(
                PluginConfigDependency.Or.serializer(), obj.getValue("or")
            )
            obj.containsKey("not") -> json.decodeFromJsonElement(
                PluginConfigDependency.Not.serializer(), obj.getValue("not")
            )
            else -> throw SerializationException(
                "Unknown config dependency discriminator, expected [match, and, or, not], got: ${obj.keys}"
            )
        }
    }
}

/** 配置项显隐条件：缺省视为满足；[PluginConfigDependency.Match] 按当前取值精确比较。 */
fun PluginConfigDependency?.isSatisfied(values: Map<String, String>): Boolean = when (this) {
    null -> true
    is PluginConfigDependency.Match -> values[key] == value
    is PluginConfigDependency.And -> conditions.all { it.isSatisfied(values) }
    is PluginConfigDependency.Or -> conditions.any { it.isSatisfied(values) }
    is PluginConfigDependency.Not -> !condition.isSatisfied(values)
}
