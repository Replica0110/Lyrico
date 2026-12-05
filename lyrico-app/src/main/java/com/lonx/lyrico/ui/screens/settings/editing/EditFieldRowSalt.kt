@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.moriafly.salt.ui.Card
import com.moriafly.salt.ui.Icon
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Switcher
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.innerPadding
import com.moriafly.salt.ui.popup.PopupMenu
import com.moriafly.salt.ui.popup.PopupMenuItem


@Composable
internal fun EditFieldRowSalt(
    title: String,
    icon: ImageVector,
    iconTone: PreferenceIconTone,
    tag: String?,
    actions: List<EditFieldRowAction>,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    dragHandleModifier: Modifier,
    inSheet: Boolean,
) {
    var showMenu by remember { mutableStateOf(false) }
    // 拖拽把手覆盖整行；操作菜单使用 Salt 原生弹出菜单。
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth().then(dragHandleModifier).innerPadding(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painter = rememberVectorPainter(icon),
                contentDescription = null,
                modifier = Modifier.size(SaltTheme.dimens.itemIcon),
                tint = iconTone.color(),
            )
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f, fill = false),
                    style = SaltTheme.textStyles.main,
                    color = SaltTheme.colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                tag?.let { FieldTagChipSalt(it) }
            }
            Box {
                SaltIconButton(
                    icon = LucideIcons.EllipsisVertical,
                    label = stringResource(R.string.cd_more_actions),
                    onClick = { showMenu = true },
                    size = 36.dp,
                    iconSize = 20.dp,
                )
                PopupMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    actions.forEach { action ->
                        PopupMenuItem(
                            text = {
                                Text(
                                    text = action.label,
                                    color = if (action.destructive) SaltTheme.colors.error else SaltTheme.colors.text,
                                )
                            },
                            onClick = { showMenu = false; action.onClick() },
                        )
                    }
                }
            }
            Switcher(state = checked, onChange = onCheckedChange)
        }
    }
    if (inSheet) content() else Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp),
    ) { content() }
}

@Composable
internal fun FieldTagChipSalt(text: String) {
    Text(
        text = text,
        style = SaltTheme.textStyles.sub,
        color = SaltTheme.colors.highlight,
        maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(50))
            .background(SaltTheme.colors.highlight.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}
