package com.lonx.lyrico.ui.components.bar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBarState

/** Tracks the visible content without changing native fling or overscroll behavior. */
internal class MiuixTopBarContentState {
    private var provider by mutableStateOf<(() -> Boolean)?>(null)

    fun isContentScrolled(): Boolean = provider?.invoke() ?: false

    fun bind(provider: () -> Boolean) {
        this.provider = provider
    }

    fun unbind(provider: () -> Boolean) {
        // An outgoing pager page must not clear the new page's provider.
        if (this.provider === provider) this.provider = null
    }
}

internal class PageScrollBehavior(
    val nativeBehavior: ScrollBehavior,
    val isContentScrolled: () -> Boolean,
    val contentState: MiuixTopBarContentState,
) : ScrollBehavior by nativeBehavior {
    val overscrollState = MiuixTopBarOverscrollState(nativeBehavior.state)
}

/** Only the visible scroll container may supply elastic displacement to the native bar. */
internal class MiuixTopBarOverscrollState(private val state: TopAppBarState) {
    private var owner: Any? = null

    fun attach(owner: Any) {
        this.owner = owner
        state.overscrollOffset = 0f
    }

    fun update(owner: Any, offset: Float) {
        if (this.owner === owner) state.overscrollOffset = offset
    }

    fun detach(owner: Any) {
        if (this.owner === owner) {
            this.owner = null
            state.overscrollOffset = 0f
        }
    }
}

@Composable
internal fun rememberPageScrollBehavior(isContentScrolled: (() -> Boolean)? = null): PageScrollBehavior {
    val contentScrolled = rememberUpdatedState(isContentScrolled)
    val behavior = MiuixScrollBehavior()
    return remember(behavior) {
        val contentState = MiuixTopBarContentState()
        PageScrollBehavior(
            behavior,
            { contentScrolled.value?.invoke() ?: contentState.isContentScrolled() },
            contentState,
        )
    }
}

/** Keeps scroll state at its existing composition site; only the visible page supplies the bar. */
@Composable
internal fun BindMiuixTopBarScrollState(
    behavior: PageScrollBehavior?,
    active: Boolean = true,
    isContentScrolled: () -> Boolean,
) {
    val currentProvider = rememberUpdatedState(isContentScrolled)
    DisposableEffect(behavior, active) {
        val state = behavior?.contentState
        val provider = { currentProvider.value() }
        if (active) state?.bind(provider)
        onDispose { if (active) state?.unbind(provider) }
    }
}
