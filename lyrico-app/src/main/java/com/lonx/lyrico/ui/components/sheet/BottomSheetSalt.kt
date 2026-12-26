@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.sheet

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import com.lonx.lyrico.ui.components.message.TopMessageDialogLayer
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.sheet.Sheet
import com.moriafly.salt.ui.sheet.SheetDisplayMode
import com.moriafly.salt.ui.sheet.SheetProperties
import com.moriafly.salt.ui.sheet.rememberSheetState

private class SheetRequest(val window: WindowInfo)

private val LocalSheetRequests = staticCompositionLocalOf<SnapshotStateList<SheetRequest>> {
    error("SaltBottomSheet requires LyricoSaltTheme")
}

@Composable
internal fun ProvideSaltSheetHost(content: @Composable () -> Unit) {
    val requests = remember { mutableStateListOf<SheetRequest>() }
    CompositionLocalProvider(LocalSheetRequests provides requests, content = content)
}

/**
 * SaltUI 在同一个窗口只允许显示一个 Sheet。打开歌曲详情或歌词设置时，暂时隐藏原弹层，
 * 返回时恢复它。只有业务端真正关闭弹层时才触发 [onDismissFinished]。
 * [scrollContent] 仅用于正文没有自带滚动容器的场景。
 */
@Composable
internal fun SaltBottomSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit = {},
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    scrollContent: Boolean = false,
    groupContent: Boolean = false,
    allowDismiss: Boolean = true,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    var keepComposed by remember { mutableStateOf(show) }
    if (!show && !keepComposed) return

    val state = rememberSheetState()
    val finished by rememberUpdatedState(onDismissFinished)
    LaunchedEffect(show) {
        if (show) {
            keepComposed = true
        } else {
            state.awaitHidden()
            keepComposed = false
            finished()
        }
    }

    val window = LocalWindowInfo.current
    val requests = LocalSheetRequests.current
    val request = remember(window) { SheetRequest(window) }
    if (show) {
        DisposableEffect(requests, request) {
            requests.add(request)
            onDispose { requests.remove(request) }
        }
    }
    // 增删请求在组合提交时生效。所有弹层只按同一份栈切换，避免交接时短暂把焦点还给背景页。
    val visible = requests.lastOrNull { it.window === window } === request
    Sheet(
        visible = visible,
        state = state,
        onDismissRequest = { if (show) onDismissRequest() },
        title = title?.takeIf { it.isNotBlank() },
        properties = SheetProperties(
            displayMode = SheetDisplayMode.Bottom,
            dismissible = allowDismiss,
            dragEnabled = allowDismiss,
            retainStateWhenHidden = show && !visible,
        ),
        actions = { footer?.invoke() },
    ) {
        if (visible) TopMessageDialogLayer()
        header?.invoke()
        Column(
            Modifier.fillMaxWidth()
                .weight(1f, fill = false)
                .then(if (scrollContent) Modifier.verticalScroll(rememberScrollState()) else Modifier)
        ) {
            if (groupContent) {
                RoundedColumn {
                    Column(Modifier.fillMaxWidth().padding(SaltTheme.dimens.padding), content = content)
                }
            } else {
                content()
            }
        }
    }
}
