package com.lonx.lyrico.data.settings

import androidx.annotation.StringRes
import com.lonx.lyrico.R
import kotlinx.serialization.Serializable


@Serializable
data class UiAppearanceSettings(
    val miuixTopBar: MiuixTopBarEffect = MiuixTopBarEffect.STANDARD,
    val saltTopBar: SaltTopBarEffect = SaltTopBarEffect.PROGRESSIVE,
    val miuixBottomBar: BottomBarStyle = BottomBarStyle.FLOATING,
    val saltBottomBar: BottomBarStyle = BottomBarStyle.FLOATING,
    val miuixFloatingBar: MiuixFloatingBarEffect = MiuixFloatingBarEffect.GLASS,
    val saltFloatingBar: SaltFloatingBarEffect = SaltFloatingBarEffect.REGULAR,
)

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
