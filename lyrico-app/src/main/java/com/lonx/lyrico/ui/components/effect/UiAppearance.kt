package com.lonx.lyrico.ui.components.effect

import android.os.Build
import androidx.compose.runtime.staticCompositionLocalOf
import com.lonx.lyrico.data.settings.MiuixFloatingBarEffect
import com.lonx.lyrico.data.settings.MiuixTopBarEffect
import com.lonx.lyrico.data.settings.SaltFloatingBarEffect
import com.lonx.lyrico.data.settings.SaltTopBarEffect
import com.lonx.lyrico.data.settings.UiAppearanceSettings

internal val LocalUiAppearance = staticCompositionLocalOf { UiAppearanceSettings().forPlatform(Build.VERSION.SDK_INT) }

internal fun supportsMiuixGlass(sdk: Int): Boolean = sdk >= Build.VERSION_CODES.TIRAMISU

internal fun miuixTopBarEffects(sdk: Int): List<MiuixTopBarEffect> =
    if (supportsMiuixGlass(sdk)) MiuixTopBarEffect.entries
    else listOf(MiuixTopBarEffect.STANDARD)

internal fun saltTopBarEffects(sdk: Int): List<SaltTopBarEffect> = buildList {
    add(SaltTopBarEffect.NONE)
    if (sdk >= Build.VERSION_CODES.S) add(SaltTopBarEffect.MASK)
    if (sdk >= Build.VERSION_CODES.TIRAMISU) add(SaltTopBarEffect.PROGRESSIVE)
}

internal fun miuixFloatingBarEffects(sdk: Int): List<MiuixFloatingBarEffect> =
    if (supportsMiuixGlass(sdk)) MiuixFloatingBarEffect.entries
    else listOf(MiuixFloatingBarEffect.PLAIN)

internal fun saltFloatingBarEffects(sdk: Int): List<SaltFloatingBarEffect> = buildList {
    add(SaltFloatingBarEffect.SOLID)
    if (sdk >= Build.VERSION_CODES.S) add(SaltFloatingBarEffect.BLUR)
    if (sdk >= Build.VERSION_CODES.TIRAMISU) {
        add(SaltFloatingBarEffect.REGULAR)
        add(SaltFloatingBarEffect.TRANSPARENT)
    }
}

internal fun UiAppearanceSettings.forPlatform(sdk: Int): UiAppearanceSettings {
    val glass = miuixGlass && supportsMiuixGlass(sdk)
    return copy(
        miuixGlass = glass,
        miuixTopBar = if (glass) miuixTopBar else MiuixTopBarEffect.STANDARD,
        miuixFloatingBar = if (glass) miuixFloatingBar else MiuixFloatingBarEffect.PLAIN,
        saltTopBar = saltTopBar.takeIf { it in saltTopBarEffects(sdk) } ?: saltTopBarEffects(sdk).last(),
        saltFloatingBar = saltFloatingBar.takeIf { it in saltFloatingBarEffects(sdk) } ?: saltFloatingBarEffects(sdk).last(),
    )
}
