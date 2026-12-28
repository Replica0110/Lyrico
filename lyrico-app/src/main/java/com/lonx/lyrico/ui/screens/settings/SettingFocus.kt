package com.lonx.lyrico.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.BottomBarStyle
import com.lonx.lyrico.data.settings.NetworkProxyMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import kotlin.math.roundToInt
import kotlinx.coroutines.CompletableDeferred

internal fun Setting.resolveTarget(name: String?, state: SettingsUiState?, engine: UiEngine): SettingFocus? {
    if (name == null) return null
    val target = child(name) ?: return null
    if (state != null) {
        val bottomStyle = when (engine) {
            UiEngine.MIUIX -> state.uiAppearance.miuixBottomBar
            UiEngine.SALT -> state.uiAppearance.saltBottomBar
        }
        when {
            target == Setting.KeyColor && !state.monetEnable -> return SettingFocus(Setting.Monet, requiresChange = true)
            target == Setting.FloatingEffect && bottomStyle != BottomBarStyle.FLOATING ->
                return SettingFocus(Setting.BottomStyle, requiresChange = true, option = R.string.bar_style_floating)
            engine == UiEngine.MIUIX && !state.uiAppearance.miuixGlass &&
                (target == Setting.TopEffect || target == Setting.FloatingEffect) ->
                return SettingFocus(Setting.MiuixGlass, requiresChange = true)
            target == Setting.OnlyTranslation && !state.translationEnabled ->
                return SettingFocus(Setting.Translation, requiresChange = true)
            (target == Setting.ProxyType || target == Setting.ProxyAddress) &&
                state.networkSettings.proxyMode != NetworkProxyMode.CUSTOM ->
                return SettingFocus(Setting.Proxy, requiresChange = true, option = R.string.network_proxy_custom)
        }
    }
    return SettingFocus(target)
}

/** A standalone lazy item can be scrolled to directly once its position is known. */
@Composable
internal fun ScrollToSetting(list: LazyListState, target: String?, index: Int) {
    var visited by rememberSaveable(target) { mutableStateOf(false) }
    if (target == null || index < 0 || visited) return
    LaunchedEffect(list, target, index) {
        list.scrollToItem(index)
        visited = true
    }
}

/** For rows inside a card, measure the row relative to the lazy item containing the card. */
@Composable
internal fun rememberListFocus(list: LazyListState, setting: Setting?, index: Int): SettingFocus? {
    if (setting == null) return null
    var visited by rememberSaveable(setting) { mutableStateOf(false) }
    val focus = remember(setting) { if (visited) null else SettingFocus(setting) }
    LaunchedEffect(focus) {
        focus?.show(list, index) { visited = true }
    }
    return focus
}

@Composable
internal fun SettingFocus?.TargetRow(setting: Setting, content: @Composable () -> Unit) {
    if (this?.setting == setting) Box(rowModifier) { content() } else content()
}

internal class SettingFocus(
    val setting: Setting,
    val requiresChange: Boolean = false,
    @param:StringRes val option: Int? = null,
) {
    private data class RowBounds(val top: Int, val height: Int)

    private val rowBounds = CompletableDeferred<RowBounds>()
    private var section: LayoutCoordinates? = null

    val sectionModifier = Modifier.onPlaced { if (!rowBounds.isCompleted) section = it }

    val rowModifier = Modifier.onGloballyPositioned { row ->
        val parent = section ?: return@onGloballyPositioned
        val top = parent.localPositionOf(row, Offset.Zero).y.roundToInt()
        section = null
        rowBounds.complete(RowBounds(top, row.size.height))
    }

    suspend fun show(list: LazyListState, index: Int, onFocused: () -> Unit) {
        // The group is a single lazy item. Measure the actual row before scrolling within tall groups.
        list.scrollToItem(index)
        val row = rowBounds.await()
        val layout = list.layoutInfo
        val viewport = layout.viewportEndOffset - layout.afterContentPadding
        if (row.top + row.height > viewport) {
            val margin = (viewport - row.height).coerceAtLeast(0) / 2
            list.scrollToItem(index, row.top - margin)
        }
        onFocused()
    }

    @Composable
    fun ShowPrerequisiteHint() {
        if (!requiresChange) return
        val messages = LocalTopMessages.current
        val label = stringResource(setting.title)
        val hint = if (option == null) {
            stringResource(R.string.settings_enable_first, label)
        } else {
            stringResource(R.string.settings_select_first, label, stringResource(option))
        }
        LaunchedEffect(this) { messages.hint(hint, durationMillis = 4500L) }
    }
}
