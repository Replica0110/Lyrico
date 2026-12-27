@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.preference

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.input.SaltDropdownRow
import com.moriafly.salt.ui.Item
import com.moriafly.salt.ui.ItemDropdown
import com.moriafly.salt.ui.ItemOuterTitle
import com.moriafly.salt.ui.ItemSlider
import com.moriafly.salt.ui.ItemSwitcher
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.innerPadding
import com.moriafly.salt.ui.popup.PopupMenuItem
import com.moriafly.salt.ui.screen.ScreenCard

internal object SettingsItemsSalt : SettingsItemPresentation {
    @Composable
    override fun SectionTitle(text: String) {
        ItemOuterTitle(text)
    }

    @Composable
    override fun Group(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
        ScreenCard(modifier = modifier, content = content)
    }

    @Composable
    override fun Action(
        title: String,
        summary: String?,
        icon: ImageVector?,
        tone: PreferenceIconTone,
        value: String?,
        holdDownState: Boolean,
        enabled: Boolean,
        onClick: () -> Unit,
    ) {
        Item(
            text = title,
            sub = summary,
            onClick = onClick,
            enabled = enabled,
            tag = value,
            iconPainter = icon?.let { rememberVectorPainter(it) },
            iconColor = tone.color(),
        )
    }

    @Composable
    override fun Toggle(
        title: String,
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit,
        summary: String?,
        enabled: Boolean,
        icon: ImageVector?,
        tone: PreferenceIconTone,
    ) {
        ItemSwitcher(
            text = title,
            sub = summary,
            state = checked,
            enabled = enabled,
            onChange = onCheckedChange,
            iconPainter = icon?.let { rememberVectorPainter(it) },
            iconColor = tone.color(),
        )
    }

    @Composable
    override fun Choice(
        title: String,
        items: List<String>,
        selectedIndex: Int,
        onSelectedIndexChange: (Int) -> Unit,
        summary: String?,
        icon: ImageVector?,
        tone: PreferenceIconTone,
        enabled: Boolean,
        valueText: String?,
    ) {
        SaltDropdownRow(
            title = title,
            valueText = valueText,
            labels = items,
            selectedIndex = selectedIndex,
            sub = summary,
            icon = icon,
            tone = tone,
            enabled = enabled,
            onSelectedIndexChange = onSelectedIndexChange,
        )
    }

    @Composable
    override fun Spinner(
        title: String,
        items: List<PaletteOption>,
        selectedIndex: Int,
        onSelectedIndexChange: (Int) -> Unit,
        icon: ImageVector?,
        tone: PreferenceIconTone,
    ) {
        ItemDropdown(

            text = title,
            value = items.getOrNull(selectedIndex)?.title.orEmpty(),
            iconPainter = icon?.let { rememberVectorPainter(it) },
            iconColor = tone.color(),
        ) {
            items.forEachIndexed { index, option ->
                PopupMenuItem(
                    text = option.title,
                    selected = index == selectedIndex,
                    onClick = {
                        state.dismiss()
                        onSelectedIndexChange(index)
                    },
                )
            }
        }
    }

    @Composable
    override fun Range(
        title: String,
        value: Float,
        onValueChange: (Float) -> Unit,
        onValueChangeFinished: () -> Unit,
        valueText: String,
        summary: String?,
        valueRange: ClosedFloatingPointRange<Float>,
        steps: Int,
        icon: ImageVector?,
        tone: PreferenceIconTone,
    ) {
        Column {
            ItemSlider(
                value = value,
                onValueChange = onValueChange,
                text = title,
                sub = valueText,
                valueRange = valueRange,
                steps = steps,
                onValueChangeFinished = onValueChangeFinished,
                iconPainter = icon?.let { rememberVectorPainter(it) },
                iconColor = tone.color(),
            )
            summary?.let {
                Text(
                    text = it,
                    style = SaltTheme.textStyles.sub,
                    color = SaltTheme.colors.subText,
                    modifier = Modifier.innerPadding(vertical = false).padding(bottom = 12.dp),
                )
            }
        }
    }
}
