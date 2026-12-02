package com.lonx.lyrico.ui.components.bar

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBarState

class MiuixTopBarContentStateTest {
    @Test
    fun shortContentReportsElasticMovementWithoutChangingActualScroll() {
        val native = NativeBehavior()
        native.state.contentOffset = 0f
        val content = MiuixTopBarContentState()
        content.bind { false }
        val behavior = PageScrollBehavior(native, content::isContentScrolled, content)
        val owner = Any()
        behavior.overscrollState.attach(owner)

        behavior.overscrollState.update(owner, -80f)
        assertFalse(behavior.isContentScrolled())
        assertEquals(0f, native.state.contentOffset, 0f)
        assertEquals(-80f, native.state.overscrollOffset, 0f)

        behavior.overscrollState.update(owner, -20f)
        assertEquals(-20f, native.state.overscrollOffset, 0f)
        behavior.overscrollState.update(owner, 0f)
        assertEquals(0f, native.state.overscrollOffset, 0f)
    }

    @Test
    fun outgoingPageSpringAndDisposalCannotOverwriteVisiblePageOverscroll() {
        val state = NativeBehavior().state
        val overscroll = MiuixTopBarOverscrollState(state)
        val outgoing = Any()
        val visible = Any()
        overscroll.attach(outgoing)
        overscroll.update(outgoing, -80f)
        overscroll.attach(visible)
        assertEquals(0f, state.overscrollOffset, 0f)
        overscroll.update(visible, -40f)
        overscroll.update(outgoing, -10f)
        overscroll.detach(outgoing)
        assertEquals(-40f, state.overscrollOffset, 0f)

        overscroll.detach(visible)
        assertEquals(0f, state.overscrollOffset, 0f)
        overscroll.update(visible, -5f)
        assertEquals(0f, state.overscrollOffset, 0f)
    }

    @Test
    fun interruptedFlingCannotClearActualContentPosition() {
        val native = NativeBehavior()
        val content = MiuixTopBarContentState()
        var canScrollBackward = true
        content.bind { canScrollBackward }
        val behavior = PageScrollBehavior(native, content::isContentScrolled, content)

        native.state.contentOffset = 0f
        assertTrue(behavior.isContentScrolled())
        canScrollBackward = false
        assertFalse(behavior.isContentScrolled())
        assertSame(native.nestedScrollConnection, behavior.nestedScrollConnection)
        assertSame(native.state, behavior.state)
    }

    @Test
    fun restoredAndProgrammaticallyScrolledContentIsObservedWithoutDragEvents() {
        val content = MiuixTopBarContentState()
        var canScrollBackward = true
        content.bind { canScrollBackward }
        assertTrue(content.isContentScrolled())
        canScrollBackward = false
        assertFalse(content.isContentScrolled())
        canScrollBackward = true
        assertTrue(content.isContentScrolled())
    }

    @Test
    fun outgoingPageDisposalDoesNotClearVisiblePage() {
        val content = MiuixTopBarContentState()
        val outgoing = { false }
        val visible = { true }
        content.bind(outgoing)
        content.bind(visible)
        content.unbind(outgoing)
        assertTrue(content.isContentScrolled())
    }

    @Test
    fun switchingToAnUnscrolledPageClearsMaterialEvenIfOldPageWasScrolled() {
        val content = MiuixTopBarContentState()
        val outgoing = { true }
        val visible = { false }
        content.bind(outgoing)
        content.bind(visible)
        content.unbind(outgoing)
        assertFalse(content.isContentScrolled())
    }

    @Test
    fun removingVisibleContentClearsTheState() {
        val content = MiuixTopBarContentState()
        val visible = { true }
        content.bind(visible)
        content.unbind(visible)
        assertFalse(content.isContentScrolled())
    }

    private class NativeBehavior : ScrollBehavior {
        override val state = TopAppBarState(-100f, 0f, -200f)
        override val isPinned = false
        override val snapAnimationSpec: AnimationSpec<Float>? = null
        override val flingAnimationSpec: DecayAnimationSpec<Float>? = null
        override val nestedScrollConnection = object : NestedScrollConnection {}
    }
}
