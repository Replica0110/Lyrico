@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.image

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.effect.SaltPopupMenuBackdrop
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.moriafly.salt.ui.Icon
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.popup.PopupMenu
import com.moriafly.salt.ui.popup.PopupMenuItem

@Composable
internal fun ImageViewerHeaderSalt(
    title: String, currentPage: Int, itemCount: Int, enabled: Boolean,
    actions: List<ImageViewerMenuAction>?, previewMenuExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit, onDismiss: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.8f), Color.Transparent)))
        .padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        SaltIconButton(LucideIcons.ArrowLeft, stringResource(R.string.action_back), onDismiss, tint = Color.White, size = 48.dp)
        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            Text(title, color = Color.White,
                fontSize = SaltTheme.textStyles.main.fontSize ,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (itemCount > 1) Text("${currentPage + 1} / ${itemCount}", color = Color.White.copy(alpha = 0.6f),
                fontSize = SaltTheme.textStyles.sub.fontSize ,
                modifier = Modifier.padding(top = 2.dp))
        }
        actions?.let { menu ->
            val actions = menu
            Box {
                Box(Modifier.size(48.dp).clip(CircleShape)
                    .clickable(enabled = enabled, role = Role.Button,
                        onClick = { onMenuExpandedChange(true) }),
                    contentAlignment = Alignment.Center) {
                    Icon(rememberVectorPainter(LucideIcons.EllipsisVertical),
                        stringResource(R.string.cd_more_actions),
                        modifier = Modifier.size(24.dp), tint = Color.White)
                }
                PopupMenu(

                    expanded = previewMenuExpanded,
                    onDismissRequest = { onMenuExpandedChange(false) }) {
                    actions.forEach { action ->
                        PopupMenuItem(
                            text = {
                                Column {
                                    Text(text = action.title)
                                    action.summary?.let { summary ->
                                        Text(
                                            text = summary,
                                            style = SaltTheme.textStyles.sub,
                                            color = SaltTheme.colors.subText,
                                        )
                                    }
                                }
                            },
                            enabled = action.enabled,
                            onClick = {
                                onMenuExpandedChange(false)
                                action.onClick()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ViewerInformationSalt(item: ImageViewerItem, info: ImageViewerInfo?, loading: Boolean, failed: Boolean,
    onRetry: () -> Unit, headerGesture: Modifier, scrollState: ScrollState) {
    val context = LocalContext.current
    val summaryColor = SaltTheme.colors.subText
    Column(Modifier.fillMaxSize().verticalScroll(scrollState).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.fillMaxWidth().then(headerGesture), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            info?.lastModified?.let { time ->
                // Salt 侧走自身 main/sub 字号，不把 Miuix 的 fontSize 硬塞给 Salt 控件。
                Text(java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT)
                    .format(java.util.Date(time)), style = SaltTheme.textStyles.main, color = SaltTheme.colors.text)
            }
            Text(item.name, style = SaltTheme.textStyles.sub, color = SaltTheme.colors.text)
        }
        HorizontalDivider(color = SaltTheme.colors.stroke)
        when {
            loading -> CircularProgressIndicator(modifier = Modifier.size(24.dp), color = SaltTheme.colors.highlight, trackColor = SaltTheme.colors.stroke)
            failed -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.image_viewer_error),
                    modifier = Modifier.weight(1f), style = SaltTheme.textStyles.main, color = SaltTheme.colors.text)
                SaltIconButton(LucideIcons.RefreshCw, stringResource(R.string.refresh), onRetry)
            }
            info != null -> {
                if (info.width > 0 && info.height > 0) InformationRowSalt(stringResource(R.string.image_viewer_dimensions), "${info.width} × ${info.height}")
                info.size?.let { InformationRowSalt(stringResource(R.string.label_file_size), android.text.format.Formatter.formatFileSize(context, it)) }
                InformationRowSalt(stringResource(R.string.image_viewer_format), info.mime.substringAfter('/').uppercase(java.util.Locale.ROOT))
                if (info.origin != ImageOrigin.MEMORY) {
                    HorizontalDivider(color = SaltTheme.colors.stroke)
                    val sourceLabel = stringResource(when (info.origin) {
                        ImageOrigin.EMBEDDED -> R.string.label_image_source_embedded
                        ImageOrigin.NETWORK -> R.string.image_viewer_source_network
                        else -> R.string.image_viewer_source_file
                    })
                    Text(sourceLabel, style = SaltTheme.textStyles.sub, color = SaltTheme.colors.text)
                    Text(info.source, style = SaltTheme.textStyles.sub, color = summaryColor)
                }
            }
        }
    }
}
@Composable
private fun InformationRowSalt(label: String, value: String) {
    // 标签=副文、取值=主文；Salt 用自身 sub/main，Miuix 保持原字号与色板。
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(label, modifier = Modifier.weight(1f),
            style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText)
        Text(value, modifier = Modifier.weight(2f),
            style = SaltTheme.textStyles.sub, color = SaltTheme.colors.text)
    }
}
@Composable
internal fun ImageViewerHostSalt(content: @Composable () -> Unit) {
    SaltPopupMenuBackdrop(Modifier.fillMaxSize()) { content() }
}
@Composable
internal fun imageViewerPaletteSalt() = ImageViewerPalette(SaltTheme.colors.background, SaltTheme.colors.subBackground, SaltTheme.colors.text)

@Composable
internal fun PreviewActionSalt(icon: ImageVector, label: String, enabled: Boolean,
    background: Color, tint: Color, wide: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.size(width = if (wide) 96.dp else 48.dp, height = 48.dp)
        .clip(RoundedCornerShape(24.dp)).background(background)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(rememberVectorPainter(icon), label, tint = tint.copy(alpha = if (enabled) 1f else 0.35f), modifier = Modifier.size(24.dp))
    }
}

@Composable
internal fun ViewerErrorTextSalt(text: String) {
    Text(text, color = Color.White)
}

@Composable
internal fun ViewerOverlayIconSalt(icon: ImageVector, description: String?, tint: Color, modifier: Modifier) {
    Icon(rememberVectorPainter(icon), description, tint = tint, modifier = modifier)
}
