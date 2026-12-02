package com.lonx.lyrico.ui.components.effect

import com.lonx.lyrico.data.settings.MiuixTopBarEffect
import com.lonx.lyrico.data.settings.SaltTopBarEffect
import com.lonx.lyrico.data.settings.SaltFloatingBarEffect
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class UiAppearanceTest {
    @Test
    fun miuixBarsRequireAndroid13ForGlass() {
        assertEquals(listOf(MiuixTopBarEffect.STANDARD), miuixTopBarEffects(32))
        assertEquals(MiuixTopBarEffect.entries, miuixTopBarEffects(33))
    }

    @Test
    fun saltTopBarChoicesFollowPlatformSupport() {
        assertEquals(listOf(SaltTopBarEffect.NONE), saltTopBarEffects(30))
        assertEquals(listOf(SaltTopBarEffect.NONE, SaltTopBarEffect.MASK), saltTopBarEffects(31))
        assertEquals(SaltTopBarEffect.entries, saltTopBarEffects(33))
    }

    @Test
    fun saltFloatingGlassRequiresAndroid13() {
        assertEquals(listOf(SaltFloatingBarEffect.SOLID), saltFloatingBarEffects(30))
        assertEquals(listOf(SaltFloatingBarEffect.SOLID, SaltFloatingBarEffect.BLUR), saltFloatingBarEffects(31))
        assertEquals(SaltFloatingBarEffect.entries, saltFloatingBarEffects(33))
    }

    @Test
    fun renderingFallbackDoesNotChangeTheSavedChoices() {
        val saved = UiAppearanceSettings(
            miuixTopBar = MiuixTopBarEffect.GLASS_BLUR,
            saltTopBar = SaltTopBarEffect.PROGRESSIVE,
            saltFloatingBar = SaltFloatingBarEffect.TRANSPARENT,
        )
        val resolved = saved.forPlatform(31)
        assertEquals(MiuixTopBarEffect.STANDARD, resolved.miuixTopBar)
        assertEquals(SaltTopBarEffect.MASK, resolved.saltTopBar)
        assertEquals(SaltFloatingBarEffect.BLUR, resolved.saltFloatingBar)
        assertEquals(SaltFloatingBarEffect.TRANSPARENT, saved.saltFloatingBar)
    }
}
