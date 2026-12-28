package com.lonx.lyrico.ui.components.sheet

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.onConsumedWindowInsetsChanged
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.MiuixTopBarEffect
import com.lonx.lyrico.ui.components.bar.LocalGlassTopBar
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.effect.LocalMiuixMenuWindowHost
import com.lonx.lyrico.ui.components.effect.LocalUiAppearance
import com.lonx.lyrico.ui.components.effect.rememberMiuixPanelBackdrop
import com.lonx.lyrico.ui.components.message.TopMessageDialogLayer
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassBottomSheetDefaults
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowBottomSheet

/** Apply to scrollable content, including the bottom clearance when the caller owns scrolling. */
internal val LocalSheetHeaderPadding = compositionLocalOf { PaddingValues(0.dp) }

/** Optional title, tools and footer; callers supply only what the task needs. */
@Composable
internal fun MiuixBottomSheet(
    show: Boolean,
    title: String? = null,
    enableNestedScroll: Boolean = true,
    allowDismiss: Boolean = true,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit = {},
    tools: (@Composable () -> Unit)? = null,
    endAction: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    scrollContent: Boolean = false,
    contentHandlesBottomInsets: Boolean = false,
    scrollOffset: (() -> Float)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val backdrop = LocalMiuixBackdrop.current
    val preferred = if (backdrop == null) MiuixTopBarEffect.STANDARD else LocalUiAppearance.current.miuixTopBar
    // Switching hosts mid-dismissal can recreate the editor and lose its pending callback.
    var session by remember { mutableStateOf<MiuixTopBarEffect?>(null) }
    if (show && session == null) SideEffect { session = preferred }
    val effect = session ?: preferred
    val finished = {
        session = null
        onDismissFinished()
    }
    val sheetTitle = title?.takeIf { it.isNotBlank() }
    val glass = effect != MiuixTopBarEffect.STANDARD && backdrop != null
    // Match RC06: the sheet fills to the window edge and only the content clears the bottom bars.
    val contentInsets = WindowInsets.navigationBars.union(WindowInsets.captionBar).only(WindowInsetsSides.Bottom)
    val headerAction: (@Composable () -> Unit)? = endAction?.let { action ->
        { CompositionLocalProvider(LocalGlassTopBar provides glass) { action() } }
    }
    var consumedInsets by remember { mutableStateOf(WindowInsets(0)) }
    val body by rememberUpdatedState<@Composable (PaddingValues) -> Unit>({ padding ->
        val bottomSpace = if (glass) 16.dp else 12.dp
        val bottomClearance = contentInsets.exclude(consumedInsets).asPaddingValues().calculateBottomPadding() + bottomSpace
        val bodyPadding = PaddingValues(
            top = padding.calculateTopPadding(),
            bottom = if (contentHandlesBottomInsets && footer == null) bottomClearance else 0.dp,
        )
        Column(
            Modifier.fillMaxWidth()
                .onConsumedWindowInsetsChanged { consumedInsets = it }
                .consumeWindowInsets(contentInsets),
        ) {
            CompositionLocalProvider(LocalSheetHeaderPadding provides if (scrollContent) PaddingValues(0.dp) else bodyPadding) {
                Column(
                    Modifier.fillMaxWidth()
                        .weight(1f, fill = false)
                        .then(if (scrollContent) Modifier.verticalScroll(rememberScrollState()).padding(padding) else Modifier)
                        .padding(bottom = when {
                            footer != null -> 12.dp
                            contentHandlesBottomInsets && !scrollContent -> 0.dp
                            else -> bottomClearance
                        }),
                    content = content,
                )
            }
            footer?.let {
                Column(Modifier.fillMaxWidth().padding(bottom = bottomClearance)) { it() }
            }
        }
    })
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        WindowBottomSheet(
            show = show,
            title = sheetTitle,
            endAction = headerAction,
            enableNestedScroll = enableNestedScroll,
            allowDismiss = allowDismiss,
            onDismissRequest = onDismissRequest,
            onDismissFinished = finished,
        ) {
            TopMessageDialogLayer()
            CompositionLocalProvider(
                LocalMiuixMenuWindowHost provides true,
                LocalGlassSheet provides false,
            ) {
                tools?.let { SheetTools(it) }
                body(PaddingValues(0.dp))
            }
        }
    } else if (effect == MiuixTopBarEffect.STANDARD || backdrop == null) {
        val panel = backdrop?.let { rememberMiuixPanelBackdrop(it) }
        val scrim = rememberUpdatedState(MiuixTheme.colorScheme.windowDimming)
        OverlayBottomSheet(
            modifier = panel?.capture(scrim) ?: Modifier,
            show = show,
            title = sheetTitle,
            endAction = headerAction,
            enableNestedScroll = enableNestedScroll,
            allowDismiss = allowDismiss,
            onDismissRequest = onDismissRequest,
            onDismissFinished = finished,
        ) {
            CompositionLocalProvider(LocalMiuixBackdrop provides null) {
                tools?.let { SheetTools(it) }
            }
            CompositionLocalProvider(LocalMiuixBackdrop provides panel, LocalGlassSheet provides false) {
                body(PaddingValues(0.dp))
            }
        }
    } else {
        val panel = rememberMiuixPanelBackdrop(backdrop)
        val progressive = effect == MiuixTopBarEffect.GLASS_BLUR
        GlassBottomSheet(
            show = show,
            title = sheetTitle,
            endAction = headerAction,
            backdrop = backdrop,
            modifier = panel.capture(rememberUpdatedState(GlassBottomSheetDefaults.ScrimColor)),
            progressiveBlur = progressive,
            scrollOffset = scrollOffset,
            enableNestedScroll = enableNestedScroll,
            allowDismiss = allowDismiss,
            onDismissRequest = onDismissRequest,
            onDismissFinished = finished,
            headerBottomContent = {
                CompositionLocalProvider(LocalGlassTopBar provides true) {
                    tools?.let { SheetTools(it) }
                }
            },
        ) { padding ->
            CompositionLocalProvider(LocalMiuixBackdrop provides panel, LocalGlassSheet provides true) {
                body(padding)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SheetTools(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}
