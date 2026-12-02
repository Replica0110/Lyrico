package com.lonx.lyrico.data.settings

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsPreferencesTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun absentAppearanceUsesDefaults() {
        assertEquals(UiAppearanceSettings(), json.decodeUiAppearance(null))
    }

    @Test
    fun malformedAppearanceUsesDefaults() {
        assertEquals(UiAppearanceSettings(), json.decodeUiAppearance("invalid"))
    }

    @Test
    fun engineChoicesAreIndependent() {
        val original = UiAppearanceSettings(saltFloatingBar = SaltFloatingBarEffect.TRANSPARENT)
        val updated = original.copy(miuixTopBar = MiuixTopBarEffect.GLASS_BLUR)
        assertEquals(original.saltTopBar, updated.saltTopBar)
        assertEquals(original.saltFloatingBar, updated.saltFloatingBar)
    }

    @Test
    fun appearanceSerializationPreservesAllChoices() {
        val appearance = UiAppearanceSettings(
            miuixTopBar = MiuixTopBarEffect.GLASS,
            saltTopBar = SaltTopBarEffect.MASK,
            miuixBottomBar = BottomBarStyle.STANDARD,
            saltBottomBar = BottomBarStyle.FLOATING,
            miuixFloatingBar = MiuixFloatingBarEffect.PLAIN,
            saltFloatingBar = SaltFloatingBarEffect.TRANSPARENT,
        )
        assertEquals(appearance, json.decodeUiAppearance(json.encodeToString(appearance)))
    }
}
