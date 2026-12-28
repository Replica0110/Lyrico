package com.lonx.lyrico.ui.components.effect

import com.lonx.lyrico.data.settings.MiuixFloatingBarEffect
import com.lonx.lyrico.data.settings.MiuixTopBarEffect
import com.lonx.lyrico.data.settings.SaltTopBarEffect
import com.lonx.lyrico.data.settings.SaltFloatingBarEffect
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class UiAppearanceTest {
    @Test
    fun glassSwitchPreservesStoredBarEffectsAndDoesNotAffectSalt() {
        val legacy = Json.decodeFromString<UiAppearanceSettings>("""{"miuixTopBar":"GLASS_BLUR"}""")
        assertEquals(true, legacy.forPlatform(33).miuixGlass)
        val off = legacy.copy(miuixGlass = false)
        val restored = Json.decodeFromString<UiAppearanceSettings>(Json.encodeToString(off))
        assertEquals(
            off.copy(miuixTopBar = MiuixTopBarEffect.STANDARD, miuixFloatingBar = MiuixFloatingBarEffect.PLAIN),
            restored.forPlatform(35),
        )
        assertEquals(legacy, restored.copy(miuixGlass = true).forPlatform(35))
    }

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
        assertEquals(false, resolved.miuixGlass)
        assertEquals(MiuixFloatingBarEffect.PLAIN, resolved.miuixFloatingBar)
        assertEquals(MiuixTopBarEffect.STANDARD, resolved.miuixTopBar)
        assertEquals(SaltTopBarEffect.MASK, resolved.saltTopBar)
        assertEquals(SaltFloatingBarEffect.BLUR, resolved.saltFloatingBar)
        assertEquals(SaltFloatingBarEffect.TRANSPARENT, saved.saltFloatingBar)
    }
}
