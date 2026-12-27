@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.settings.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.moriafly.salt.ui.Icon
import com.moriafly.salt.ui.ItemContainer
import com.moriafly.salt.ui.JustifiedRow
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.RoundedColumnType
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.icons.Check
import com.moriafly.salt.ui.icons.SaltIcons
import com.moriafly.salt.ui.icons.Uncheck


@Composable
internal fun DefaultPlayerSettingSalt(
    choices: List<PlayerChoice>,
    selected: String?,
    maxListHeight: Dp,
    onSelect: (String?) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = maxListHeight),
        verticalArrangement = Arrangement.spacedBy(0.dp),
        overscrollEffect = null,
    ) {
        items(choices, key = { it.component ?: "built-in" }) { choice ->
            RoundedColumn(type = RoundedColumnType.InList) {
                PlayerChoiceItemSalt(choice, selected = selected == choice.component) { onSelect(choice.component) }
            }
        }
    }
}

@Composable
private fun PlayerChoiceItemSalt(choice: PlayerChoice, selected: Boolean, onSelect: () -> Unit) {
    val appIcon: @Composable () -> Unit = {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(SaltTheme.colors.subBackground),
            contentAlignment = Alignment.Center,
        ) {
            if (choice.icon != null) AsyncImage(model = choice.icon, contentDescription = null, modifier = Modifier.fillMaxSize())
            else Icon(
                painter = rememberVectorPainter(if (choice.component == null) LucideIcons.AudioLines else LucideIcons.Music),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = PreferenceIconTone.Tools.color(),
            )
        }
    }
    SaltPlayerItem(
        text = choice.label,
        sub = choice.summary,
        icon = appIcon,
        modifier = Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
        endContent = {
            Icon(
                painter = rememberVectorPainter(if (selected) SaltIcons.Check else SaltIcons.Uncheck),
                contentDescription = null,
                tint = if (selected) SaltTheme.colors.highlight else SaltTheme.colors.subText,
                modifier = Modifier.size(SaltTheme.dimens.itemIcon),
            )
        },
    )
}

/** SaltUI 3.0.0-beta02 Item has no trailing-content slot; keep custom content in its base container. */
@Composable
private fun SaltPlayerItem(
    text: String,
    sub: String,
    icon: @Composable () -> Unit,
    endContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    ItemContainer(modifier = modifier.fillMaxWidth().heightIn(min = SaltTheme.dimens.item)) {
        JustifiedRow(
            verticalAlignment = Alignment.CenterVertically,
            startContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SaltTheme.dimens.subPadding),
                ) {
                    icon()
                    Column(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(text, style = SaltTheme.textStyles.main, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(sub, style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            },
            endContent = endContent,
        )
    }
}
