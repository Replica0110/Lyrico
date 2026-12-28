package com.lonx.lyrico.ui.components.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.effect.LocalMiuixMenuWindowHost
import com.lonx.lyrico.ui.components.effect.LocalMiuixPageBackdrop
import com.lonx.lyrico.ui.components.effect.rememberMiuixPanelBackdrop
import com.lonx.lyrico.ui.components.message.TopMessageDialogLayer
import top.yukonga.miuix.kmp.glass.GlassDialogDefaults
import top.yukonga.miuix.kmp.glass.glassDialogSurface
import top.yukonga.miuix.kmp.layout.DialogMotion
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.window.WindowDialog

/** Keeps dialog content and dismissal ownership independent of the selected material. */
@Composable
internal fun MiuixDialog(
    show: Boolean,
    modifier: Modifier = Modifier,
    title: String? = null,
    summary: String? = null,
    onDismissRequest: () -> Unit,
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val backdrop = LocalMiuixBackdrop.current
    if (backdrop != null) {
        val panelBackdrop = rememberMiuixPanelBackdrop(backdrop)
        val containerColor = GlassDialogDefaults.containerColor()
        val material = GlassDialogDefaults.material()
        val stroke = GlassDialogDefaults.stroke()
        val nativeSurface = glassDialogSurface(backdrop, material, stroke, containerColor)
        OverlayDialog(
            show = show,
            renderInRootScaffold = !LocalMiuixMenuWindowHost.current,
            modifier = modifier,
            title = title,
            summary = summary,
            backgroundColor = containerColor,
            dimColor = GlassDialogDefaults.ScrimColor,
            motion = DialogMotion.Glass,
            onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
            surface = {
                panelBackdrop.capture(scrimColor).then(nativeSurface())
            },
        ) {
            CompositionLocalProvider(
                LocalMiuixBackdrop provides panelBackdrop,
                LocalMiuixPageBackdrop provides null,
                content = content,
            )
        }
    } else {
        WindowDialog(
            show = show,
            modifier = modifier,
            title = title,
            summary = summary,
            onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
            content = {
                TopMessageDialogLayer()
                CompositionLocalProvider(
                    LocalMiuixMenuWindowHost provides true,
                    LocalMiuixPageBackdrop provides null,
                    content = content,
                )
            },
        )
    }
}
