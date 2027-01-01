package com.lonx.lyrico.data.settings

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsPreferencesTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun customArtistMatchingAPreviouslyHiddenDefaultOnlyAppearsOnce() {
        val config = json.decodeFromString(ArtistSplitConfigSerializer,
            """{"customNoSplitArtists":[{"name":"Simon & Garfunkel","id":"custom"}]}"""
        )
        assertEquals(ArtistSplitConfig.DEFAULT_NO_SPLIT_ARTISTS.size, config.noSplitArtists.size)
        assertEquals(TextRule("Simon & Garfunkel", id = "custom"), config.noSplitArtists.single {
            it.value == "Simon & Garfunkel"
        })
    }

    @Test
    fun absentOrMalformedAppearanceUsesDefaults() {
        assertEquals(UiAppearanceSettings(), json.decodeUiAppearance(null))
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
