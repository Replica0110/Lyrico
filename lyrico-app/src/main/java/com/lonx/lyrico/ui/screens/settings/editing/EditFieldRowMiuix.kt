package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.button.inlineIconOnGlass
import com.lonx.lyrico.ui.components.card.MiuixListCard
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.input.MiuixListPopup
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun EditFieldRowMiuix(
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
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth().then(dragHandleModifier)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PreferenceIcon(imageVector = icon, tone = iconTone, modifier = Modifier)
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(text = title, modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
                tag?.let { FieldTagChipMiuix(it) }
            }
            Box {
                PillButton(
                    text = stringResource(R.string.cd_more_actions),
                    showText = false,
                    style = PillButtonDefaults.style(PillButtonSize.Small),
                    colors = PillButtonDefaults.colors().inlineIconOnGlass(),
                    onClick = { showMenu = true },
                    leading = {
                        Icon(
                            imageVector = LucideIcons.EllipsisVertical,
                            contentDescription = stringResource(R.string.cd_more_actions),
                            modifier = Modifier.size(20.dp),
                        )
                    },
                )
                MiuixListPopup(
                    show = showMenu,
                    onDismissRequest = { showMenu = false },
                    items = actions.map { action -> DropdownItem(text = action.label, onClick = action.onClick) },
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
    if (inSheet) content() else MiuixListCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp),
        insideMargin = PaddingValues(0.dp),
    ) { content() }
}

@Composable
internal fun FieldTagChipMiuix(text: String) {
    Text(
        text = text,
        fontSize = MiuixTheme.textStyles.footnote1.fontSize,
        color = MiuixTheme.colorScheme.primary,
        modifier = Modifier.clip(RoundedCornerShape(50))
            .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}
