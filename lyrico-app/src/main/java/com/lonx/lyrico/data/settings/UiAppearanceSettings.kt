package com.lonx.lyrico.data.settings

import androidx.annotation.StringRes
import com.lonx.lyrico.R
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonTransformingSerializer

@Serializable
data class UiAppearanceSettings(
    val miuixTopBar: MiuixTopBarEffect = MiuixTopBarEffect.STANDARD,
    val saltTopBar: SaltTopBarEffect = SaltTopBarEffect.PROGRESSIVE,
    val miuixBottomBar: BottomBarStyle = BottomBarStyle.FLOATING,
    val saltBottomBar: BottomBarStyle = BottomBarStyle.FLOATING,
    val miuixFloatingBar: MiuixFloatingBarEffect = MiuixFloatingBarEffect.GLASS,
    val saltFloatingBar: SaltFloatingBarEffect = SaltFloatingBarEffect.REGULAR,
    @Serializable(with = PlaybackLyricsStyleSerializer::class)
    val playbackLyrics: PlaybackLyricsStyle = PlaybackLyricsStyle(),
    val miuixGlass: Boolean = true,
)

@Serializable
enum class PlaybackLyricsFont(@field:StringRes val labelRes: Int) {
    DEFAULT(R.string.playback_font_default),
    SERIF(R.string.playback_serif),
    MONOSPACE(R.string.playback_monospace),
}

@Serializable
data class PlaybackLyricsStyle(
    val sizeSp: Int = 22,
    val font: PlaybackLyricsFont = PlaybackLyricsFont.DEFAULT,
    val bold: Boolean = true,
    val ruby: Boolean = true,
    val romanization: Boolean = true,
    val translation: Boolean = true,
) {
    fun normalized() = copy(sizeSp = sizeSp.coerceIn(SIZE_RANGE))

    companion object {
        val SIZE_RANGE = 16..36
    }
}

// 同时兼容本地设置和备份里原有的衬线体开关。
private object PlaybackLyricsStyleSerializer :
    JsonTransformingSerializer<PlaybackLyricsStyle>(PlaybackLyricsStyle.serializer()) {
    override fun transformDeserialize(element: JsonElement): JsonElement {
        if (element !is JsonObject || "font" in element || element["serif"] != JsonPrimitive(true)) return element
        return JsonObject(element - "serif" + ("font" to JsonPrimitive(PlaybackLyricsFont.SERIF.name)))
    }
}

@Serializable
enum class MiuixTopBarEffect(@field:StringRes val labelRes: Int) {
    STANDARD(R.string.bar_effect_standard),
    GLASS(R.string.bar_effect_native_glass),
    GLASS_BLUR(R.string.bar_effect_glass_progressive),
}

@Serializable
enum class SaltTopBarEffect(@field:StringRes val labelRes: Int) {
    NONE(R.string.interface_effect_none),
    MASK(R.string.bar_effect_mask),
    PROGRESSIVE(R.string.bar_effect_progressive),
}

@Serializable
enum class BottomBarStyle(@field:StringRes val labelRes: Int) {
    STANDARD(R.string.bar_effect_standard),
    FLOATING(R.string.bar_style_floating),
}

@Serializable
enum class MiuixFloatingBarEffect(@field:StringRes val labelRes: Int) {
    PLAIN(R.string.bar_effect_plain_fill),
    GLASS(R.string.bar_effect_native_glass),
}

@Serializable
enum class SaltFloatingBarEffect(@field:StringRes val labelRes: Int) {
    SOLID(R.string.bar_effect_color_fill),
    BLUR(R.string.interface_effect_frosted_glass),
    REGULAR(R.string.bar_effect_regular_glass),
    TRANSPARENT(R.string.bar_effect_transparent_glass),
}
