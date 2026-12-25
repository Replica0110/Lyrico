package com.lonx.lyrico.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.MiuixTopBarContainer
import com.lonx.lyrico.ui.components.bar.miuixTopBarSource
import com.lonx.lyrico.ui.components.bar.rememberMiuixTopBarBackdrop
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.input.MiuixDropdownPreference
import com.lonx.lyrico.ui.components.scaffold.pageOverscrollMiuix
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic


@Composable
internal fun SettingsPageMiuix(
    initialized: Boolean,
    onBack: () -> Unit,
    title: String,
    listState: LazyListState,
    searchBar: (@Composable () -> Unit)?,
    scope: SettingsItemsScope,
) {
    val behavior = rememberPageScrollBehavior { listState.canScrollBackward }
    val backdrop = rememberMiuixTopBarBackdrop()
    Scaffold(
        modifier = if (searchBar != null) Modifier.imePadding() else Modifier,
        topBar = {
            MiuixTopBarContainer(backdrop) {
                com.lonx.lyrico.ui.components.bar.MiuixTopAppBar(
                    title = title,
                    color = Color.Transparent,
                    defaultWindowInsetsPadding = false,
                    navigationIcon = {
                        com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton(onClick = onBack) {
                            Icon(
                                LucideIcons.ArrowLeft,
                                stringResource(R.string.action_back),
                            )
                        }
                    },
                    scrollBehavior = behavior,
                )
            }
        }
    ) { padding ->
        if (initialized) {
            Box(Modifier.fillMaxSize().miuixTopBarSource(backdrop)) {
                LazyColumn(
                    state = listState,
                    modifier =
                        Modifier.fillMaxSize()
                            .scrollEndHaptic()
                            .pageOverscrollMiuix(behavior)
                            .nestedScroll(behavior.nestedScrollConnection),
                    contentPadding = scaffoldContentPadding(padding, bottomExtra = 12.dp),
                    overscrollEffect = null,
                ) {
                    if (searchBar != null) {
                        item(key = "search") {
                            Box(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                searchBar()
                            }
                        }
                    }
                    scope.items.forEach { (key, row) -> item(key = key) { row() } }
                }
            }
        } else
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(size = 32.dp)
            }
    }
}

internal object MiuixSettingsItems : SettingsItemPresentation {
    @Composable
    override fun SectionTitle(text: String) {
        SmallTitle(text)
    }

    @Composable
    override fun Group(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
        Card(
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

@Composable
internal fun SettingsItemsScope.RuleButtonsMiuix(add: Setting, reset: Setting, onAdd: () -> Unit, onReset: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(
            onClick = onAdd,
            modifier = Modifier.weight(1f).then(targetModifier(add)),
            colors = ButtonDefaults.buttonColorsPrimary(),
        ) {
            Icon(LucideIcons.Plus, null, Modifier.size(18.dp), tint = MiuixTheme.colorScheme.onPrimary)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(add.title), color = MiuixTheme.colorScheme.onPrimary, style = MiuixTheme.textStyles.button)
        }
        Button(
            onClick = onReset,
            modifier = Modifier.weight(1f).then(targetModifier(reset)),
        ) {
            Icon(LucideIcons.RotateCcw, null, Modifier.size(18.dp), tint = MiuixTheme.colorScheme.onSecondaryContainer)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(reset.title), color = MiuixTheme.colorScheme.onSecondaryContainer, style = MiuixTheme.textStyles.button)
        }
    }
}
