package com.lonx.lyrico.ui.screens.settings

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.preference.PaletteOption
import com.lonx.lyrico.ui.components.preference.SettingsItemPresentation
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.theme.LocalUiEngine

internal class SettingsItemsScope(
    presentation: SettingsItemPresentation,
    private val focus: SettingFocus?,
    private val animateChanges: Boolean,
) : SettingsItemPresentation by presentation {
    val items = linkedMapOf<String, @Composable LazyItemScope.() -> Unit>()

    fun item(key: String, content: @Composable () -> Unit) {
        items[key] = {
            if (animateChanges) {
                // Stable keys keep the results visible while the user refines the query.
                Box(
                    Modifier.animateItem(
                        fadeInSpec = tween(180),
                        placementSpec = null,
                        fadeOutSpec = tween(120),
                    )
                ) { content() }
            } else {
                content()
            }
        }
    }

    fun section(section: SettingsSection, content: @Composable ColumnScope.() -> Unit) {
        item(section.name) {
            val target = focus?.takeIf { it.setting.section == section }
            Column(target?.sectionModifier ?: Modifier) {
                SectionTitle(stringResource(section.title))
                Group(content = content)
            }
        }
    }

    fun targetModifier(setting: Setting): Modifier =
        focus?.takeIf { it.setting == setting }?.rowModifier ?: Modifier

    @Composable
    fun RuleButtons(add: Setting, reset: Setting, onAdd: () -> Unit, onReset: () -> Unit) {
        when (LocalUiEngine.current) {
            UiEngine.MIUIX -> RuleButtonsMiuix(add, reset, onAdd, onReset)
            UiEngine.SALT -> RuleButtonsSalt(add, reset, onAdd, onReset)
        }
    }

    @Composable
    fun Link(setting: Setting, navigator: AppNavigator) {
        Action(setting, onClick = { navigator.navigate(setting.direction()) })
    }

    @Composable
    fun Action(
        setting: Setting,
        title: String = stringResource(setting.title),
        summary: String? = setting.summary?.let { stringResource(it) },
        value: String? = null,
        holdDownState: Boolean = false,
        enabled: Boolean = true,
        onClick: () -> Unit,
    ) = focus.TargetRow(setting) {
        Action(title, summary, setting.icon(), setting.tone, value, holdDownState, enabled, onClick)
    }

    @Composable
    fun Toggle(
        setting: Setting,
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit,
        enabled: Boolean = true,
    ) = focus.TargetRow(setting) {
        Toggle(
            stringResource(setting.title), checked, onCheckedChange,
            setting.summary?.let { stringResource(it) }, enabled, setting.icon(), setting.tone,
        )
    }

    @Composable
    fun Choice(
        setting: Setting,
        selectedIndex: Int,
        onSelectedIndexChange: (Int) -> Unit,
        items: List<String> = setting.options(LocalResources.current, LocalUiEngine.current),
        enabled: Boolean = true,
        valueText: String? = null,
    ) = focus.TargetRow(setting) {
        Choice(
            stringResource(setting.title), items, selectedIndex, onSelectedIndexChange,
            setting.summary?.let { stringResource(it) }, setting.icon(), setting.tone, enabled, valueText,
        )
    }

    @Composable
    fun Spinner(
        setting: Setting,
        items: List<PaletteOption>,
        selectedIndex: Int,
        onSelectedIndexChange: (Int) -> Unit,
    ) = focus.TargetRow(setting) {
        Spinner(stringResource(setting.title), items, selectedIndex, onSelectedIndexChange, setting.icon(), setting.tone)
    }

    @Composable
    fun Range(
        setting: Setting,
        value: Float,
        onValueChange: (Float) -> Unit,
        onValueChangeFinished: () -> Unit,
        valueText: String,
        valueRange: ClosedFloatingPointRange<Float>,
        steps: Int,
    ) = focus.TargetRow(setting) {
        Range(
            stringResource(setting.title), value, onValueChange, onValueChangeFinished, valueText,
            setting.summary?.let { stringResource(it) }, valueRange, steps, setting.icon(), setting.tone,
        )
    }
}
