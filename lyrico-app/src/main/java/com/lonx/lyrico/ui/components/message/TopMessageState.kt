package com.lonx.lyrico.ui.components.message

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.vector.ImageVector
import com.lonx.lyrico.ui.components.icons.LucideIcons

internal enum class MessageKind { Info, Success, Error, Progress }

internal class TopMessage(
    val text: String,
    val kind: MessageKind = MessageKind.Info,
    val detail: String? = null,
    val icon: ImageVector? = when (kind) {
        MessageKind.Success -> LucideIcons.Check
        MessageKind.Error -> LucideIcons.CircleExclamationPoint
        else -> null
    },
    val showProgress: Boolean = kind == MessageKind.Progress && icon == null,
    val durationMillis: Long? = when (kind) {
        MessageKind.Progress -> null
        MessageKind.Error -> 6000L
        MessageKind.Success -> 2600L
        MessageKind.Info -> 3000L
    },
    val showCloseButton: Boolean = durationMillis == null && kind != MessageKind.Progress,
    val maxLines: Int = Int.MAX_VALUE,
    val action: (@Composable RowScope.(TopMessageHandle) -> Unit)? = null,
)

/** Folding never dismisses the occurrence or replaces its task handle. */
internal class TopMessageHandle(
    initial: TopMessage,
    private var owner: TopMessageState?,
    private var onDismiss: (() -> Unit)?,
) {
    var message by mutableStateOf(initial)
        private set

    fun update(next: TopMessage): Boolean {
        val state = owner ?: return false
        if (next.durationMillis != null && this in state.folded) state.requeue(this)
        message = next
        return true
    }

    fun dismiss() {
        val state = owner ?: return
        owner = null
        state.remove(this)
        val callback = onDismiss
        onDismiss = null
        callback?.invoke()
    }
}

internal class TopMessageState(private val maxVisible: Int = 3) {
    init { require(maxVisible > 0) }

    private val queue = mutableStateListOf<TopMessageHandle>()

    private data class Stack(val visible: List<TopMessageHandle>, val folded: List<TopMessageHandle>)

    // Replay in arrival order. Only a message without a deadline can hold up the queue
    // indefinitely. Timed rows keep their slots and timers, and overflow waits its turn.
    private val stack by derivedStateOf {
        val visible = mutableListOf<TopMessageHandle>()
        val folded = mutableListOf<TopMessageHandle>()
        for (handle in queue) {
            if (visible.size == maxVisible) {
                val oldest = visible.indexOfFirst { it.message.durationMillis == null }
                if (oldest < 0) break
                folded.add(visible.removeAt(oldest))
            }
            visible.add(handle)
        }
        // Display newest first in both groups without changing who gets the next slot.
        Stack(visible.asReversed(), folded.asReversed())
    }

    val visible: List<TopMessageHandle> get() = stack.visible
    val folded: List<TopMessageHandle> get() = stack.folded

    /** A hidden task's timed result joins the queue without interrupting a running timeout. */
    internal fun requeue(handle: TopMessageHandle) {
        queue.remove(handle)
        queue.add(handle)
    }

    internal fun remove(handle: TopMessageHandle) {
        queue.remove(handle)
    }

    fun show(text: String, kind: MessageKind = MessageKind.Info): TopMessageHandle {
        if (kind != MessageKind.Progress) {
            queue.firstOrNull {
                val item = it.message
                item.kind == kind && item.text == text && item.detail == null && item.action == null &&
                    !item.showCloseButton && item.durationMillis != null
            }?.let { return it }
        }
        return show(TopMessage(text, kind))
    }

    /** Repeated taps on the same constraint or copy button should not back up the queue. */
    fun hint(text: String, icon: ImageVector? = LucideIcons.Info, durationMillis: Long = 3500L) {
        if (queue.any { it.message.kind == MessageKind.Info && it.message.text == text && it.message.action == null }) return
        show(TopMessage(text, icon = icon, durationMillis = durationMillis))
    }

    fun copied(text: String) = hint(text, icon = LucideIcons.Copy, durationMillis = 1800L)

    fun show(message: TopMessage, onDismiss: () -> Unit = {}): TopMessageHandle {
        val handle = TopMessageHandle(message, this, onDismiss)
        queue.add(handle)
        return handle
    }
}

internal val LocalTopMessages = staticCompositionLocalOf<TopMessageState> { error("Missing TopMessageHost") }
