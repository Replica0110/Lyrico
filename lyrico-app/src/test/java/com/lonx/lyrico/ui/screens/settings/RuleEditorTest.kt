package com.lonx.lyrico.ui.screens.settings

import com.lonx.lyrico.data.lyrics.LyricsOperation
import com.lonx.lyrico.data.settings.ArtistSplitConfig
import com.lonx.lyrico.data.settings.TextRule
import com.lonx.lyrico.data.settings.enabledValues
import com.lonx.lyrico.domain.artist.ArtistNameSplitter
import com.lonx.lyrico.domain.lyrics.LyricsProcessingResult
import com.lonx.lyrico.domain.lyrics.LyricsProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleEditorTest {
    @Test
    fun allGroupsSupportTheSameActionsOnDefaultsAndAddedRules() {
        for (group in RuleGroup.entries) {
            val rules = RuleChange.Save(null, "custom").applyTo(group.defaults)
            for (original in listOf(rules.first(), rules.last())) {
                val disabled = RuleChange.SetEnabled(original.id, false).applyTo(rules)
                val edited = RuleChange.Save(original.id, "updated").applyTo(disabled)
                val index = rules.indexOf(original)
                assertEquals(original.copy(value = "updated", enabled = false), edited[index])
                assertEquals(rules - original, RuleChange.Delete(setOf(original.id)).applyTo(edited))
                val enabled = RuleChange.SetEnabled(original.id, true).applyTo(edited)
                assertEquals(original.copy(value = "updated"), enabled[index])
                assertEquals(group.defaults, RuleChange.Reset(group).applyTo(enabled))
                assertTrue(RuleChange.Delete(setOf(original.id)).applyTo(listOf(original)).isEmpty())
            }
        }
    }

    @Test
    fun validationIncludesUncheckedRulesAndPreservesSeparatorSpaces() {
        val separators = RuleGroup.Separators
        val disabled = listOf(TextRule(" feat. ", enabled = false, id = "feat_dot"))
        assertNull(separators.validatedValue("FEAT.", disabled, null))
        assertEquals(" feat. ", separators.validatedValue(" feat. ", disabled, "feat_dot"))
        assertNull(RuleGroup.NoSplitArtists.validatedValue(" simon   & garfunkel ", ArtistSplitConfig().noSplitArtists, null))
        assertNull(RuleGroup.LyricsCleanup.validatedValue("op:", RuleGroup.LyricsCleanup.defaults, null))
        for (group in RuleGroup.entries) {
            assertNull(group.validatedValue("   ", emptyList(), null))
            assertNull(group.validatedValue("a\nb", emptyList(), null))
        }
    }

    @Test
    fun artistSplittingOnlyUsesCheckedSeparatorsAndExceptions() {
        val defaults = ArtistSplitConfig()
        val raw = "Simon & Garfunkel / Guest"
        fun split(config: ArtistSplitConfig) = ArtistNameSplitter.splitArtists(raw, config)
        assertEquals(listOf("Simon & Garfunkel", "Guest"), split(defaults))
        val unprotected = defaults.copy(
            noSplitArtists = RuleChange.SetEnabled("simon_and_garfunkel", false).applyTo(defaults.noSplitArtists)
        )
        assertEquals(listOf("Simon", "Garfunkel", "Guest"), split(unprotected))
        val withoutSlash = unprotected.copy(
            separators = RuleChange.SetEnabled("slash", false).applyTo(unprotected.separators)
        )
        assertEquals(listOf("Simon", "Garfunkel / Guest"), split(withoutSlash))
        assertEquals(listOf(raw), split(defaults.copy(separators = emptyList())))
        val edited = defaults.copy(separators = RuleChange.Save("slash", " + ").applyTo(defaults.separators))
        assertEquals(listOf("A/B", "C"), ArtistNameSplitter.splitArtists("A/B + C", edited))
        val protected = defaults.copy(noSplitArtists = RuleChange.Save("simon_and_garfunkel", "A & B").applyTo(defaults.noSplitArtists))
        assertEquals(listOf("A & B", "C"), ArtistNameSplitter.splitArtists("A & B / C", protected))
        assertEquals(listOf("Simon", "Garfunkel", "Guest"), split(protected))
    }

    @Test
    fun disablingAllCleanupRulesLeavesLyricsUnchanged() {
        val input = "作词：甲\n作曲：乙\n歌词\n"
        val rules = listOf(TextRule("作词：", enabled = false), TextRule("作曲："))
        val options = LyricsOperation.REMOVE_TAGS.processingOptions().copy(tagLineKeywords = rules.enabledValues())
        assertEquals(LyricsProcessingResult.Changed("作词：甲\n歌词\n"), LyricsProcessor.process(input, options))
        val disabled = RuleChange.SetEnabled(rules.last().id, false).applyTo(rules)
        assertEquals(LyricsProcessingResult.Unchanged, LyricsProcessor.process(input, options.copy(tagLineKeywords = disabled.enabledValues())))
    }
}
