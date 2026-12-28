package com.lonx.lyrico.ui.components.button

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults

/** GlassIconButton 没有 enabled 参数，统一处理禁用时的操作、语义和外观。 */
@Composable
internal fun MiuixGlassIconButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    size: Dp = GlassTopAppBarDefaults.ButtonSize,
    content: @Composable () -> Unit,
) {
    GlassIconButton(
        onClick = { if (enabled) onClick() },
        modifier = modifier
            .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
            .semantics {
                role = Role.Button
                if (!enabled) disabled()
            },
        inheritTopBarMaterial = backdrop == null,
        backdrop = backdrop,
        size = size,
        content = content,
    )
}
