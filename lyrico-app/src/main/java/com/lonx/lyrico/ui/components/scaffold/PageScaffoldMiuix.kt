package com.lonx.lyrico.ui.components.scaffold

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Modifier
import com.lonx.lyrico.ui.components.bar.MiuixTopBarContainer
import com.lonx.lyrico.ui.components.bar.miuixTopBarSource
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.bar.rememberMiuixTopBarBackdrop
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun PageScaffoldMiuix(
    topBar: @Composable () -> Unit,
    snackbarHost: @Composable () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val backdrop = rememberMiuixTopBarBackdrop()
    Scaffold(
        topBar = { MiuixTopBarContainer(backdrop) { topBar() } },
        snackbarHost = snackbarHost,
        content = { padding ->
            Box(Modifier.fillMaxSize().miuixTopBarSource(backdrop)) { content(padding) }
        },
    )
}

@Composable
internal fun Modifier.pageScrollMiuix(behavior: PageScrollBehavior, active: Boolean = true): Modifier =
    scrollEndHaptic().pageOverscrollMiuix(behavior, active).nestedScroll(behavior.nestedScrollConnection)

/** Forward damped movement and spring frames, including short pages with no consumed scroll. */
@Composable
internal fun Modifier.pageOverscrollMiuix(behavior: PageScrollBehavior, active: Boolean = true): Modifier {
    val state = behavior.overscrollState
    val owner = remember(state) { Any() }
    val onOffsetChanged = remember(state, owner) { { offset: Float -> state.update(owner, offset) } }
    DisposableEffect(state, owner, active) {
        if (active) state.attach(owner)
        onDispose { state.detach(owner) }
    }
    return overScrollVertical(onOffsetChanged = onOffsetChanged)
}
