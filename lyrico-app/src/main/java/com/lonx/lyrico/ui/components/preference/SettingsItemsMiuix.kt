package com.lonx.lyrico.ui.components.preference

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.components.card.MiuixPageCard
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.input.MiuixDropdownPreference
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal object SettingsItemsMiuix : SettingsItemPresentation {
    @Composable
    override fun SectionTitle(text: String) {
        SmallTitle(text)
    }

    @Composable
    override fun Group(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
        MiuixPageCard(
            modifier = modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
            content = content,
        )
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
        ArrowPreference(
            title = title,
            summary = summary,
            startAction = { icon?.let { PreferenceIcon(it, tone) } },
            endActions = {
                value?.let {
                    Text(
                        text = it,
                        fontSize = MiuixTheme.textStyles.body2.fontSize,
                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    )
                }
            },
            holdDownState = holdDownState,
            enabled = enabled,
            onClick = onClick,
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
        SwitchPreference(
            title = title,
            summary = summary,
            checked = checked,
            enabled = enabled,
            startAction = { icon?.let { PreferenceIcon(it, tone) } },
            onCheckedChange = onCheckedChange,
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
        MiuixDropdownPreference(
            title = title,
            valueText = valueText,
            summary = summary,
            enabled = enabled,
            items = items,
            selectedIndex = selectedIndex,
            startAction = { icon?.let { PreferenceIcon(it, tone) } },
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
        MiuixDropdownPreference(
            title = title,
            items = items.map { it.title },
            selectedIndex = selectedIndex,
            onSelectedIndexChange = onSelectedIndexChange,
            startAction = { icon?.let { PreferenceIcon(it, tone) } },
        )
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
        SliderPreference(
            title = title,
            value = value,
            onValueChange = onValueChange,
            valueText = valueText,
            summary = summary,
            valueRange = valueRange,
            steps = steps,
            showKeyPoints = true,
            hapticEffect = SliderDefaults.SliderHapticEffect.Step,
            onValueChangeFinished = onValueChangeFinished,
            startAction = { icon?.let { PreferenceIcon(it, tone) } },
        )
    }
}
