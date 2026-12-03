package com.lonx.lyrico.ui.components.dialog

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import kotlinx.coroutines.flow.first

/** Run once per opening, after the field is attached to a focused dialog window. */
@Composable
internal fun dialogInputFocusModifier(
    state: TextFieldState,
    show: Boolean = true,
): Modifier {
    val requester = remember { FocusRequester() }
    var placed by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val window = LocalWindowInfo.current
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(show, state, window) {
        if (!show) return@LaunchedEffect
        snapshotFlow { placed && window.isWindowFocused }.first { it }
        requester.requestFocus()
        snapshotFlow { focused }.first { it }
        // Let the focused field establish its text-input session before showing IME.
        withFrameNanos { }
        keyboard?.show()
    }

    return Modifier.focusRequester(requester)
        .onFocusChanged { focused = it.isFocused }
        .onGloballyPositioned { placed = true }
}
