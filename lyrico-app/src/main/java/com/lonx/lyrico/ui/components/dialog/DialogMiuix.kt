package com.lonx.lyrico.ui.components.dialog

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.effect.LocalMiuixMenuWindowHost
import com.lonx.lyrico.ui.components.effect.rememberMiuixPanelBackdrop
import com.lonx.lyrico.ui.components.message.TopMessageDialogLayer
import top.yukonga.miuix.kmp.glass.GlassDialogDefaults
import top.yukonga.miuix.kmp.glass.glassDialogSurface
import top.yukonga.miuix.kmp.layout.DialogDefaults
import top.yukonga.miuix.kmp.layout.DialogMotion
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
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
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val panelBackdrop = backdrop?.let { rememberMiuixPanelBackdrop(it) }
        val containerColor = if (backdrop != null) GlassDialogDefaults.containerColor() else DialogDefaults.backgroundColor()
        val nativeSurface = backdrop?.let { glassDialogSurface(it, containerColor = containerColor) }
        OverlayDialog(
            show = show,
            modifier = modifier,
            title = title,
            summary = summary,
            backgroundColor = containerColor,
            dimColor = if (backdrop != null) GlassDialogDefaults.ScrimColor else MiuixTheme.colorScheme.windowDimming,
            motion = if (backdrop != null) DialogMotion.Glass else DialogMotion.Default,
            onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
            surface = if (panelBackdrop == null || nativeSurface == null) null else ({
                panelBackdrop.capture(scrimColor).then(nativeSurface())
            }),
        ) {
            CompositionLocalProvider(
                LocalGlassDialog provides (backdrop != null),
                LocalMiuixBackdrop provides panelBackdrop,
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
                CompositionLocalProvider(LocalMiuixMenuWindowHost provides true, content = content)
            },
        )
    }
}
