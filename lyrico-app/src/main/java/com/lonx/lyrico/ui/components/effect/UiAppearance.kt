package com.lonx.lyrico.ui.components.effect

import android.os.Build
import androidx.compose.runtime.staticCompositionLocalOf
import com.lonx.lyrico.data.settings.BottomBarStyle
import com.lonx.lyrico.data.settings.MiuixFloatingBarEffect
import com.lonx.lyrico.data.settings.MiuixTopBarEffect
import com.lonx.lyrico.data.settings.SaltFloatingBarEffect
import com.lonx.lyrico.data.settings.SaltTopBarEffect
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine

/** Only navigation follows the floating bar preference. */
internal fun UiAppearanceSettings.usesGlassNavigation(engine: UiEngine): Boolean =
    engine == UiEngine.MIUIX &&
        miuixBottomBar == BottomBarStyle.FLOATING && miuixFloatingBar == MiuixFloatingBarEffect.GLASS

internal val LocalUiAppearance = staticCompositionLocalOf { UiAppearanceSettings() }

internal fun miuixTopBarEffects(sdk: Int): List<MiuixTopBarEffect> =
    if (sdk >= Build.VERSION_CODES.TIRAMISU) MiuixTopBarEffect.entries
    else listOf(MiuixTopBarEffect.STANDARD)

internal fun saltTopBarEffects(sdk: Int): List<SaltTopBarEffect> = buildList {
    add(SaltTopBarEffect.NONE)
    if (sdk >= Build.VERSION_CODES.S) add(SaltTopBarEffect.MASK)
    if (sdk >= Build.VERSION_CODES.TIRAMISU) add(SaltTopBarEffect.PROGRESSIVE)
}

internal fun miuixFloatingBarEffects(sdk: Int): List<MiuixFloatingBarEffect> =
    if (sdk >= Build.VERSION_CODES.TIRAMISU) MiuixFloatingBarEffect.entries
    else listOf(MiuixFloatingBarEffect.PLAIN)

internal fun saltFloatingBarEffects(sdk: Int): List<SaltFloatingBarEffect> = buildList {
    add(SaltFloatingBarEffect.SOLID)
    if (sdk >= Build.VERSION_CODES.S) add(SaltFloatingBarEffect.BLUR)
    if (sdk >= Build.VERSION_CODES.TIRAMISU) {
        add(SaltFloatingBarEffect.REGULAR)
        add(SaltFloatingBarEffect.TRANSPARENT)
    }
}

internal fun UiAppearanceSettings.forPlatform(sdk: Int): UiAppearanceSettings = copy(
    miuixTopBar = miuixTopBar.takeIf { it in miuixTopBarEffects(sdk) } ?: MiuixTopBarEffect.STANDARD,
    saltTopBar = saltTopBar.takeIf { it in saltTopBarEffects(sdk) } ?: saltTopBarEffects(sdk).last(),
    miuixFloatingBar = miuixFloatingBar.takeIf { it in miuixFloatingBarEffects(sdk) } ?: MiuixFloatingBarEffect.PLAIN,
    saltFloatingBar = saltFloatingBar.takeIf { it in saltFloatingBarEffects(sdk) } ?: saltFloatingBarEffects(sdk).last(),
)
