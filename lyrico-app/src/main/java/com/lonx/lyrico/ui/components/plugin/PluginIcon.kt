package com.lonx.lyrico.ui.components.plugin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine
import java.io.File

/** Plugin artwork keeps its own contrast; only the placeholder follows the active theme. */
@Composable
fun PluginIcon(
    iconPath: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> PluginIconSalt(iconPath, contentDescription, modifier, size)
        UiEngine.MIUIX -> PluginIconMiuix(iconPath, contentDescription, modifier, size)
    }
}

/** 图标底板与占位图标由主题实现提供，图片加载逻辑保持共享。 */
@Composable
internal fun PluginIconFrame(
    iconPath: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    background: Color,
    placeholder: @Composable () -> Unit,
) {
    val iconFile = iconPath?.takeIf { it.isNotBlank() }?.let(::File)
    var failed by remember(iconFile) { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.22f))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        if (iconFile != null && !failed) {
            AsyncImage(
                model = iconFile,
                onError = { failed = true },
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size),
            )
        } else {
            placeholder()
        }
    }
}
