@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.message

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.material.glassSource
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal class MessageRow(val handle: TopMessageHandle, val transition: Transition<Boolean>)

internal val LocalMessageRows = compositionLocalOf<List<MessageRow>> { emptyList() }

/** Navigation can finish before the message timeout, so the host belongs to the activity. */
@Composable
internal fun TopMessageHost(
    messages: TopMessageState = remember { TopMessageState() },
    content: @Composable () -> Unit,
) {
    val windows = remember { mutableStateListOf<Any>() }
    val bars = remember { mutableStateMapOf<Any, Dp>() }
    val rows = rememberMessageRows(messages)
    CompositionLocalProvider(
        LocalTopMessages provides messages,
        LocalMessageRows provides rows,
        LocalMessageWindows provides windows,
        LocalMessageTopBars provides bars,
    ) {
        Box(Modifier.fillMaxSize()) {
            // Exiting rows still need their backdrop until the last frame.
            val saltSource = rememberMessageGlassSource(windows.isEmpty() && rows.isNotEmpty())
            val page = if (saltSource != null) Modifier.glassSource(saltSource) else Modifier
            Box(Modifier.fillMaxSize().then(page)) { content() }
            messages.visible.forEach { handle -> key(handle) { MessageTimeout(handle) } }
            if (windows.isEmpty()) TopMessageOverlay { messageSurfaceModifier(saltSource) }
        }
    }
}

@Composable
private fun MessageTimeout(handle: TopMessageHandle) {
    val current = handle.message
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(handle, current, accessibility) {
        val duration = current.durationMillis ?: return@LaunchedEffect
        delay(accessibility?.calculateRecommendedTimeoutMillis(
            duration,
            containsIcons = current.icon != null || current.showProgress,
            containsText = true,
            containsControls = current.action != null || current.showCloseButton,
        ) ?: duration)
        // An update can arrive before Compose restarts this effect on the next frame.
        if (handle.message === current) handle.dismiss()
    }
}

@Composable
private fun rememberMessageRows(messages: TopMessageState): List<MessageRow> {
    val visible = messages.visible
    val folded = messages.folded
    val rows = remember(messages) { visible.toMutableStateList() }
    LaunchedEffect(visible, folded) {
        // Dismissed rows stay until their exit finishes. Folded rows move to the disclosure.
        val next = visible.toMutableList()
        val incoming = visible.takeWhile { it !in rows }.size
        rows.forEachIndexed { index, handle ->
            if (handle !in visible && handle !in folded) next.add(minOf(incoming + index, next.size), handle)
        }
        if (rows != next) {
            rows.clear()
            rows.addAll(next)
        }
    }
    // The activity owns the transitions so handing a message to a dialog does not restart it.
    return rows.filterNot { it in folded }.map { handle ->
        key(handle) {
            val shown = remember { MutableTransitionState(false) }
            shown.targetState = handle in visible
            val transition = rememberTransition(shown, label = "MessageVisibility")
            if (!shown.targetState && shown.isIdle && !shown.currentState) {
                LaunchedEffect(handle) { rows.remove(handle) }
            }
            remember(transition) { MessageRow(handle, transition) }
        }
    }
}

@Composable
internal fun TopMessageOverlay(
    // Each card owns its glass interaction state, including cards in the expanded list.
    surface: @Composable () -> Modifier = { messageSurfaceModifier(null) },
) {
    val rows = LocalMessageRows.current
    if (rows.isEmpty()) return
    val messages = LocalTopMessages.current
    val salt = LocalUiEngine.current == UiEngine.SALT
    val foreground = if (salt) SaltTheme.colors.text else MiuixTheme.colorScheme.onSurfaceContainer
    val style = if (salt) SaltTheme.textStyles.main else MiuixTheme.textStyles.body2
    CompositionLocalProvider(LocalContentColor provides foreground) {
        ProvideTextStyle(
            style.copy(color = foreground, fontSize = 15.sp, lineHeight = 20.sp, lineBreak = LineBreak.Heading)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = messageTopInset())
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .clipToBounds(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val folded = messages.folded
                VisibleMessages(rows, messages, surface)
                if (folded.isNotEmpty()) FoldedMessages(folded, surface)
            }
        }
    }
}

@Composable
private fun FoldedMessages(folded: List<TopMessageHandle>, surface: @Composable () -> Modifier) {
    var expanded by remember { mutableStateOf(false) }
    val label = if (expanded) stringResource(R.string.message_collapse)
    else pluralStringResource(R.plurals.message_pending_count, folded.size, folded.size)
    val color = LocalContentColor.current
    Row(
        modifier = Modifier.padding(bottom = if (expanded) 0.dp else 14.dp).then(surface())
            .clickable(role = Role.Button) { expanded = !expanded }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
        Canvas(Modifier.size(14.dp).rotate(if (expanded) 180f else 0f)) {
            val tip = Offset(size.width * 0.5f, size.height * 0.65f)
            drawLine(color, Offset(size.width * 0.2f, size.height * 0.35f), tip, 1.5.dp.toPx(), StrokeCap.Round)
            drawLine(color, Offset(size.width * 0.8f, size.height * 0.35f), tip, 1.5.dp.toPx(), StrokeCap.Round)
        }
    }
    if (expanded) {
        Column(
            Modifier.heightIn(max = minOf(280.dp, LocalWindowInfo.current.containerDpSize.height * 0.35f))
                .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (handle in folded) key(handle) { MessageSurface(handle, surface()) }
        }
    }
}

@Composable
private fun ColumnScope.VisibleMessages(
    rows: List<MessageRow>,
    messages: TopMessageState,
    surface: @Composable () -> Modifier,
) {
    val scroll = rememberScrollState()
    Column(
        Modifier.weight(1f, fill = false).verticalScroll(scroll)
            .padding(start = 16.dp, end = 16.dp, bottom = if (messages.folded.isEmpty()) 14.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        for (row in rows) key(row.handle) {
            // Run only on entry. Updating a long message must not interrupt reading it.
            LaunchedEffect(row.handle) {
                if (row.handle === messages.visible.firstOrNull()) scroll.scrollTo(0)
            }
            row.transition.AnimatedVisibility(
                visible = { it },
                enter = expandVertically(tween(200), expandFrom = Alignment.Top, clip = false) +
                    slideInVertically(tween(200)) { -it / 2 } + fadeIn(tween(150)),
                exit = shrinkVertically(tween(160), shrinkTowards = Alignment.Top, clip = false) +
                    slideOutVertically(tween(160)) { -it / 2 } + fadeOut(tween(110)),
            ) {
                Box(Modifier.padding(top = 8.dp)) { MessageSurface(row.handle, surface()) }
            }
        }
    }
}

@Composable
private fun MessageSurface(handle: TopMessageHandle, surface: Modifier) {
    // Only the handle enters or exits. A task result updates the same opaque row in place.
    val message = handle.message
    val foreground = LocalContentColor.current
    val close = stringResource(R.string.action_close)
    val hasControls = message.showCloseButton || message.action != null
    val taps = if (hasControls) {
        // Keep taps on the message body from reaching a toolbar action underneath.
        Modifier.pointerInput(Unit) { detectTapGestures(onTap = {}) }
    } else {
        Modifier.clickable(indication = null, interactionSource = null, onClickLabel = close, onClick = handle::dismiss)
    }
    Row(
        modifier = surface.then(taps)
            .semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
                dismiss {
                    handle.dismiss()
                    true
                }
            }
            .padding(start = 16.dp, end = if (hasControls) 2.dp else 16.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val iconSlot = Modifier.size(19.dp)
        when {
            message.showProgress -> Box(iconSlot, contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = messageAccent(),
                    trackColor = Color.Transparent,
                    strokeWidth = 2.dp,
                )
            }
            message.icon != null -> {
                val salt = LocalUiEngine.current == UiEngine.SALT
                val tint = when (message.kind) {
                    MessageKind.Success -> messageAccent()
                    MessageKind.Error -> if (salt) SaltTheme.colors.error else MiuixTheme.colorScheme.error
                    else -> foreground
                }
                Icon(message.icon, null, iconSlot, tint = tint)
            }
        }
        Column(Modifier.weight(1f, fill = false).padding(vertical = 11.dp), Arrangement.spacedBy(2.dp)) {
            Text(
                text = message.text,
                fontWeight = if (message.detail == null) FontWeight.Normal else FontWeight.Medium,
                maxLines = message.maxLines,
                overflow = TextOverflow.Ellipsis,
            )
            message.detail?.let {
                Text(it, color = foreground.copy(alpha = 0.84f), fontSize = 13.sp, lineHeight = 18.sp)
            }
        }
        if (hasControls) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                message.action?.invoke(this, handle)
                if (message.showCloseButton) {
                    TopMessageButton(close, icon = LucideIcons.Close, onClick = handle::dismiss)
                }
            }
        }
    }
}
