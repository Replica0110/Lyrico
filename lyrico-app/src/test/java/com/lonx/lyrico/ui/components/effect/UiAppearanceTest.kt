package com.lonx.lyrico.ui.components.effect

import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.BottomBarStyle
import com.lonx.lyrico.data.settings.MiuixFloatingBarEffect
import com.lonx.lyrico.data.settings.MiuixTopBarEffect
import com.lonx.lyrico.data.settings.SaltTopBarEffect
import com.lonx.lyrico.data.settings.SaltFloatingBarEffect
import com.lonx.lyrico.data.settings.UiAppearanceSettings
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.screens.library.useLibraryRail
import org.junit.Assert.assertEquals
import org.junit.Test

class UiAppearanceTest {
    @Test
    fun glassNavigationIsIndependentOfTopBar() {
        val settings = MiuixTopBarEffect.entries.flatMap { top ->
            BottomBarStyle.entries.flatMap { bottom ->
                MiuixFloatingBarEffect.entries.map { floating ->
                    UiAppearanceSettings(miuixTopBar = top, miuixBottomBar = bottom, miuixFloatingBar = floating)
                }
            }
        }
        val glass = UiAppearanceSettings(
            miuixTopBar = MiuixTopBarEffect.GLASS,
            miuixBottomBar = BottomBarStyle.FLOATING,
            miuixFloatingBar = MiuixFloatingBarEffect.GLASS,
        )
        assertEquals(
            MiuixTopBarEffect.entries.map { glass.copy(miuixTopBar = it) },
            settings.filter { it.forPlatform(33).usesGlassNavigation(UiEngine.MIUIX) },
        )
        assertEquals(false, settings.any { it.forPlatform(32).usesGlassNavigation(UiEngine.MIUIX) })
        assertEquals(false, settings.any { it.forPlatform(35).usesGlassNavigation(UiEngine.SALT) })
    }

    @Test
    fun miuixRailFollowsOrientationAndSaltKeepsItsHeightRule() {
        assertEquals(true, useLibraryRail(900.dp, 650.dp, UiEngine.MIUIX))
        assertEquals(false, useLibraryRail(840.dp, 1200.dp, UiEngine.MIUIX))
        assertEquals(false, useLibraryRail(400.dp, 450.dp, UiEngine.MIUIX))
        assertEquals(false, useLibraryRail(900.dp, 650.dp, UiEngine.SALT))
        assertEquals(true, useLibraryRail(599.dp, 400.dp, UiEngine.SALT))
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
        assertEquals(MiuixTopBarEffect.STANDARD, resolved.miuixTopBar)
        assertEquals(SaltTopBarEffect.MASK, resolved.saltTopBar)
        assertEquals(SaltFloatingBarEffect.BLUR, resolved.saltFloatingBar)
        assertEquals(SaltFloatingBarEffect.TRANSPARENT, saved.saltFloatingBar)
    }
}
