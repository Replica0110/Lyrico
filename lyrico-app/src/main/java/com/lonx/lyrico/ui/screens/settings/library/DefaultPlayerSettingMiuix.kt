package com.lonx.lyrico.ui.screens.settings.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun DefaultPlayerSettingMiuix(
    choices: List<PlayerChoice>,
    selected: String?,
    maxListHeight: Dp,
    onSelect: (String?) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = maxListHeight),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        overscrollEffect = null,
    ) {
        items(choices, key = { it.component ?: "built-in" }) { choice ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer),
            ) {
                PlayerChoiceItemMiuix(choice, selected = selected == choice.component) { onSelect(choice.component) }
            }
        }
    }
}

@Composable
private fun PlayerChoiceItemMiuix(choice: PlayerChoice, selected: Boolean, onSelect: () -> Unit) {
    val appIcon: @Composable () -> Unit = {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(MiuixTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (choice.icon != null) AsyncImage(model = choice.icon, contentDescription = null, modifier = Modifier.fillMaxSize())
            else Icon(if (choice.component == null) LucideIcons.AudioLines else LucideIcons.Music, null, Modifier.size(24.dp), tint = PreferenceIconTone.Tools.color())
        }
    }
    BasicComponent(
        title = choice.label,
        summary = choice.summary,
        startAction = appIcon,
        endActions = { Checkbox(state = if (selected) ToggleableState.On else ToggleableState.Off, onClick = onSelect) },
        onClick = onSelect,
        role = Role.RadioButton,
        modifier = Modifier.semantics { this.selected = selected },
    )
}
