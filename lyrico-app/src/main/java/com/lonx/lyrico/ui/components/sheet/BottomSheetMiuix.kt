package com.lonx.lyrico.ui.components.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.effect.LocalMiuixMenuWindowDim
import com.lonx.lyrico.ui.components.effect.LocalMiuixMenuWindowHost
import com.lonx.lyrico.ui.components.effect.LocalMiuixPageBackdrop
import com.lonx.lyrico.ui.components.effect.rememberMiuixPanelBackdrop
import com.lonx.lyrico.ui.components.message.TopMessageDialogLayer
import top.yukonga.miuix.kmp.glass.GlassBottomSheetDefaults
import top.yukonga.miuix.kmp.glass.glassBottomSheetSurface
import top.yukonga.miuix.kmp.layout.BottomSheetOverlayLayout
import top.yukonga.miuix.kmp.layout.SheetMotion
import top.yukonga.miuix.kmp.window.WindowBottomSheet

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
    footer: (@Composable () -> Unit)? = null,
    scrollContent: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val body by rememberUpdatedState<@Composable () -> Unit>({
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            tools?.let {
                SheetTools(it)
            }
            Column(
                Modifier.fillMaxWidth()
                    .weight(1f, fill = false)
                    .then(if (scrollContent) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                    .padding(bottom = if (footer == null) 16.dp else 12.dp),
                content = content,
            )
            footer?.let {
                Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) { it() }
            }
        }
    })
    val backdrop = LocalMiuixBackdrop.current
    if (backdrop != null) {
        val panelBackdrop = rememberMiuixPanelBackdrop(backdrop)
        val containerColor = GlassBottomSheetDefaults.containerColor()
        val material = GlassBottomSheetDefaults.material()
        val stroke = GlassBottomSheetDefaults.stroke()
        val nativeSurface = glassBottomSheetSurface(backdrop, material, stroke, containerColor)
        BottomSheetOverlayLayout(
            show = show,
            renderInRootScaffold = !LocalMiuixMenuWindowHost.current,
            title = title?.takeIf { it.isNotBlank() },
            enableNestedScroll = enableNestedScroll,
            allowDismiss = allowDismiss,
            onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
            backgroundColor = containerColor,
            insideMargin = GlassBottomSheetDefaults.InsideMargin,
            dimColor = GlassBottomSheetDefaults.ScrimColor,
            motion = SheetMotion.Glass,
            surface = {
                val surface = nativeSurface()
                if (isOverscroll) surface else panelBackdrop.capture(scrimColor).then(surface)
            },
        ) {
            CompositionLocalProvider(
                LocalMiuixBackdrop provides panelBackdrop,
                LocalMiuixPageBackdrop provides null,
                content = body,
            )
        }
    } else {
        WindowBottomSheet(
            show = show,
            title = title?.takeIf { it.isNotBlank() },
            enableNestedScroll = enableNestedScroll,
            allowDismiss = allowDismiss,
            onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
            content = {
                TopMessageDialogLayer()
                CompositionLocalProvider(
                    LocalMiuixMenuWindowHost provides true,
                    LocalMiuixMenuWindowDim provides false,
                    LocalMiuixPageBackdrop provides null,
                    content = body,
                )
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SheetTools(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}
