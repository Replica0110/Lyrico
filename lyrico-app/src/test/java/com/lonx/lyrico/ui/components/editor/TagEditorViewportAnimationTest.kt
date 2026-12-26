package com.lonx.lyrico.ui.components.editor

import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.ui.unit.Constraints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TagEditorViewportAnimationTest {
    @Test
    fun longLyricsStillHaveVisibleExpansionDuringTheFirstEightyMilliseconds() {
        val progress = animation(expanding = true).getValueFromNanos(80_000_000L)

        // A 1,000-line field in a viewport that fits roughly 30 lines should still
        // be visibly growing, rather than filling the viewport in the first frames.
        val height = tagEditorViewportHeight(20_000, 200, progress)

        assertTrue(height > 200f)
        assertTrue(height < 600f)
    }

    @Test
    fun expansionAndCollapseBothProgressAndReachTheirExactHeights() {
        for (fullHeight in listOf(240, 800, 20_000)) {
            val expanding = animation(expanding = true)
            val collapsing = animation(expanding = false)
            val expansionHeights = (0..400 step 20).map { millis ->
                tagEditorViewportHeight(fullHeight, 200, expanding.getValueFromNanos(millis * 1_000_000L))
            }
            val collapseHeights = (0..400 step 20).map { millis ->
                tagEditorViewportHeight(fullHeight, 200, collapsing.getValueFromNanos(millis * 1_000_000L))
            }

            assertEquals(200f, expansionHeights.first(), 0f)
            assertEquals(fullHeight.toFloat(), expansionHeights.last(), 0f)
            assertEquals(fullHeight.toFloat(), collapseHeights.first(), 0f)
            assertEquals(200f, collapseHeights.last(), 0f)
            assertTrue(expansionHeights.zipWithNext().all { (before, after) -> after >= before })
            assertTrue(collapseHeights.zipWithNext().all { (before, after) -> after <= before })
            assertTrue(expansionHeights[10] in 200f..fullHeight.toFloat())
            assertTrue(collapseHeights[10] in 200f..fullHeight.toFloat())
        }
    }

    @Test
    fun oversizedTtmlKeepsParentWidthAndExpandsToItsNaturalHeight() {
        val fullHeight = 322_953
        for (width in listOf(1080, 9000)) {
            val parent = Constraints.fixedWidth(width)
            val heights = (0..100).map { step ->
                val viewport = parent.tagEditorViewportConstraints(fullHeight, 600, step / 100f)
                assertEquals(width, viewport.minWidth)
                assertEquals(width, viewport.maxWidth)
                viewport.maxHeight
            }

            assertEquals(600, heights.first())
            assertTrue(heights.dropLast(1).all { it in 600..fullHeight })
            assertTrue(heights.zipWithNext().all { (before, after) -> after >= before })
            assertEquals(Constraints.Infinity, heights.last())
        }
    }

    @Test
    fun viewportRespectsParentHeightBounds() {
        val parent = Constraints(maxWidth = 1080, minHeight = 300, maxHeight = 1200)
        assertEquals(300, parent.tagEditorViewportConstraints(322_953, 200, 0f).maxHeight)
        assertEquals(parent, parent.tagEditorViewportConstraints(322_953, 200, 0.99f))
        assertEquals(parent, parent.tagEditorViewportConstraints(322_953, 200, 1f))
    }

    @Test
    fun fieldsShorterThanTheCollapsedHeightKeepTheirNaturalHeight() {
        assertEquals(0f, tagEditorViewportHeight(0, 0, 0.5f), 0f)
        for (progress in listOf(0f, 0.25f, 0.5f, 0.75f, 1f)) {
            assertEquals(100f, tagEditorViewportHeight(100, 200, progress), 0f)
        }
    }

    private fun animation(expanding: Boolean) = TargetBasedAnimation(
        animationSpec = tagEditorViewportAnimationSpec,
        typeConverter = Float.VectorConverter,
        initialValue = if (expanding) 0f else 1f,
        targetValue = if (expanding) 1f else 0f,
    )
}
