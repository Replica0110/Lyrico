package com.lonx.lyrico.ui.components.image

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.MiuixGlassIconButton
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.effect.LocalMiuixMenuWindowHost
import com.lonx.lyrico.ui.components.effect.LocalMiuixPageBackdrop
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.MiuixMenuButton
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ImageViewerHeaderMiuix(
    title: String, currentPage: Int, itemCount: Int, enabled: Boolean,
    actions: List<ImageViewerMenuAction>?, previewMenuExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit, onDismiss: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.8f), Color.Transparent)))
        .padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        val buttonTint = if (LocalMiuixPageBackdrop.current != null) MiuixTheme.colorScheme.onSurface else Color.White
        PreviewActionMiuix(LucideIcons.ArrowLeft, stringResource(R.string.action_back), enabled = true,
            background = Color.Transparent, tint = buttonTint, onClick = onDismiss)
        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            Text(title, color = Color.White,
                fontSize = MiuixTheme.textStyles.body1.fontSize,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (itemCount > 1) Text("${currentPage + 1} / ${itemCount}", color = Color.White.copy(alpha = 0.6f),
                fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                modifier = Modifier.padding(top = 2.dp))
        }
        actions?.let { menu ->
            val actions = menu
            val entry = DropdownEntry(items = actions.map { action ->
                DropdownItem(
                    text = action.title, summary = action.summary, enabled = action.enabled,
                    onClick = action.onClick)
            })
            MiuixMenuButton(
                entry = entry, enabled = enabled, useWindowHost = true,
                minWidth = 48.dp, minHeight = 48.dp,
                buttonBackdrop = LocalMiuixPageBackdrop.current,
            ) {
                Icon(LucideIcons.EllipsisVertical, stringResource(R.string.cd_more_actions), tint = buttonTint)
            }
        }
    }
}

@Composable
internal fun ViewerInformationMiuix(item: ImageViewerItem, info: ImageViewerInfo?, loading: Boolean, failed: Boolean,
    onRetry: () -> Unit, headerGesture: Modifier, scrollState: ScrollState) {
    val context = LocalContext.current
    val summaryColor = MiuixTheme.colorScheme.onSurfaceVariantSummary
    Column(Modifier.fillMaxSize().verticalScroll(scrollState).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.fillMaxWidth().then(headerGesture), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            info?.lastModified?.let { time ->
                // Salt 侧走自身 main/sub 字号，不把 Miuix 的 fontSize 硬塞给 Salt 控件。
                Text(java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT)
                    .format(java.util.Date(time)), fontSize = MiuixTheme.textStyles.body1.fontSize)
            }
            Text(item.name, fontSize = MiuixTheme.textStyles.body2.fontSize)
        }
        HorizontalDivider()
        when {
            loading -> CircularProgressIndicator(size = 24.dp)
            failed -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.image_viewer_error), modifier = Modifier.weight(1f))
                IconButton(onClick = onRetry) { Icon(LucideIcons.RefreshCw, stringResource(R.string.refresh)) }
            }
            info != null -> {
                if (info.width > 0 && info.height > 0) InformationRowMiuix(stringResource(R.string.image_viewer_dimensions), "${info.width} × ${info.height}")
                info.size?.let { InformationRowMiuix(stringResource(R.string.label_file_size), android.text.format.Formatter.formatFileSize(context, it)) }
                InformationRowMiuix(stringResource(R.string.image_viewer_format), info.mime.substringAfter('/').uppercase(java.util.Locale.ROOT))
                if (info.origin != ImageOrigin.MEMORY) {
                    HorizontalDivider()
                    val sourceLabel = stringResource(when (info.origin) {
                        ImageOrigin.EMBEDDED -> R.string.label_image_source_embedded
                        ImageOrigin.NETWORK -> R.string.image_viewer_source_network
                        else -> R.string.image_viewer_source_file
                    })
                    Text(sourceLabel, fontSize = MiuixTheme.textStyles.body2.fontSize)
                    Text(info.source, fontSize = MiuixTheme.textStyles.footnote1.fontSize, color = summaryColor)
                }
            }
        }
    }
}
@Composable
private fun InformationRowMiuix(label: String, value: String) {
    // 标签=副文、取值=主文；Salt 用自身 sub/main，Miuix 保持原字号与色板。
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(label, fontSize = MiuixTheme.textStyles.footnote1.fontSize,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.weight(1f))
        Text(value, fontSize = MiuixTheme.textStyles.footnote1.fontSize, modifier = Modifier.weight(2f))
    }
}
@Composable
internal fun ImageViewerHostMiuix(content: @Composable (Modifier) -> Unit) {
    // 预览位于独立窗口，只记录图片与信息面板，避免把操作按钮录进自己的背景。
    val backdrop = if (LocalMiuixBackdrop.current != null) rememberLayerBackdrop(backgroundColor = Color.Black) else null
    CompositionLocalProvider(
        LocalMiuixBackdrop provides backdrop,
        LocalMiuixPageBackdrop provides backdrop,
        LocalMiuixMenuWindowHost provides true,
    ) {
        if (backdrop != null) {
            Scaffold(containerColor = Color.Transparent) {
                content(Modifier.layerBackdrop(backdrop))
            }
        } else {
            content(Modifier)
        }
    }
}
@Composable
internal fun imageViewerPaletteMiuix() = ImageViewerPalette(MiuixTheme.colorScheme.surface, MiuixTheme.colorScheme.surfaceVariant, MiuixTheme.colorScheme.onSurface)

@Composable
internal fun PreviewActionMiuix(icon: ImageVector, label: String, enabled: Boolean,
    background: Color, tint: Color, wide: Boolean = false, onClick: () -> Unit) {
    val backdrop = LocalMiuixPageBackdrop.current
    val size = Modifier.size(width = if (wide) 96.dp else 48.dp, height = 48.dp)
    if (backdrop != null) {
        MiuixGlassIconButton(onClick, enabled, modifier = size, backdrop = backdrop, size = 48.dp) {
            Icon(icon, label, tint = MiuixTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
        }
    } else {
        IconButton(onClick = onClick, enabled = enabled,
            modifier = size.clip(RoundedCornerShape(24.dp)).background(background)) {
            Icon(icon, label, tint = tint.copy(alpha = if (enabled) 1f else 0.35f), modifier = Modifier.size(24.dp))
        }
    }
}
@Composable
internal fun ViewerErrorTextMiuix(text: String) {
    Text(text, color = Color.White)
}

@Composable
internal fun ViewerOverlayIconMiuix(icon: ImageVector, description: String?, tint: Color, modifier: Modifier) {
    Icon(icon, description, tint = tint, modifier = modifier)
}
