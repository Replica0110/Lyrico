package com.lonx.lyrico.ui.screens.settings

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.navigation.DestinationsNavigator


@Composable
internal fun SettingsCategoryPage(
    page: Setting,
    target: String?,
    navigator: DestinationsNavigator,
    state: SettingsUiState? = null,
    initialized: Boolean = state?.isInitialized ?: true,
    content: SettingsItemsScope.() -> Unit,
) {
    val engine = LocalUiEngine.current
    var visited by rememberSaveable(target) { mutableStateOf(false) }
    // Resolve once after loading so changing a switch never scrolls the page again.
    val focus = remember(target, initialized) {
        if (!initialized || visited) null else page.resolveTarget(target, state, engine)
    }
    SettingsPage(
        engine = engine,
        initialized = initialized,
        onBack = { navigator.popBackStack() },
        title = stringResource(page.title),
        focus = focus,
        onFocused = { visited = true },
        content = content,
    )
}

/** Shared settings definitions; native controls live in SettingsSalt/SettingsMiuix. */
@Composable
internal fun SettingsPage(
    engine: UiEngine,
    initialized: Boolean,
    onBack: () -> Unit,
    title: String = stringResource(R.string.settings_title),
    focus: SettingFocus? = null,
    onFocused: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    searchBar: (@Composable () -> Unit)? = null,
    content: SettingsItemsScope.() -> Unit,
) {
    val presentation = when (engine) {
        UiEngine.SALT -> SaltSettingsItems
        UiEngine.MIUIX -> MiuixSettingsItems
    }
    val scope = SettingsItemsScope(presentation, focus, animateChanges = searchBar != null).apply(content)
    val context = LocalContext.current
    LaunchedEffect(focus) {
        if (focus != null) {
            val index = scope.items.keys.indexOf(focus.setting.section.name)
            if (index >= 0) focus.show(context, listState, index, onFocused)
        }
    }
    when (engine) {
        UiEngine.SALT -> SettingsPageSalt(initialized, onBack, title, listState, searchBar, scope)
        UiEngine.MIUIX -> SettingsPageMiuix(initialized, onBack, title, listState, searchBar, scope)
    }
}

internal data class PaletteOption(val title: String, val color: Color)

internal interface SettingsItemPresentation {
    @Composable fun SectionTitle(text: String)

    @Composable
    fun Group(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit)

    @Composable
    fun Action(
        title: String,
        summary: String? = null,
        icon: ImageVector? = null,
        tone: PreferenceIconTone = PreferenceIconTone.Tools,
        value: String? = null,
        holdDownState: Boolean = false,
        enabled: Boolean = true,
        onClick: () -> Unit,
    )

    @Composable
    fun Toggle(
        title: String,
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit,
        summary: String? = null,
        enabled: Boolean = true,
        icon: ImageVector? = null,
        tone: PreferenceIconTone = PreferenceIconTone.Tools,
    )

    @Composable
    fun Choice(
        title: String,
        items: List<String>,
        selectedIndex: Int,
        onSelectedIndexChange: (Int) -> Unit,
        summary: String? = null,
        icon: ImageVector? = null,
        tone: PreferenceIconTone = PreferenceIconTone.Tools,
        enabled: Boolean = true,
        valueText: String? = null,
    )

    @Composable
    fun Spinner(
        title: String,
        items: List<PaletteOption>,
        selectedIndex: Int,
        onSelectedIndexChange: (Int) -> Unit,
        icon: ImageVector? = null,
        tone: PreferenceIconTone = PreferenceIconTone.Tools,
    )

    @Composable
    fun Range(
        title: String,
        value: Float,
        onValueChange: (Float) -> Unit,
        onValueChangeFinished: () -> Unit,
        valueText: String,
        summary: String? = null,
        valueRange: ClosedFloatingPointRange<Float>,
        steps: Int,
        icon: ImageVector? = null,
        tone: PreferenceIconTone = PreferenceIconTone.Tools,
    )
}
