package com.lonx.lyrico.ui.components.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.components.scaffold.LocalScaffoldIncludesStartPadding

internal val ContentBreathingRoom = 12.dp

internal val LocalLibraryBottomContentPadding = staticCompositionLocalOf { ContentBreathingRoom }

/**
 * 资料库顶栏/底栏是叠在列表上的毛玻璃，列表本身铺满屏幕。
 * 字母索引需要单独避开这两块，否则会被挡住。
 */
@Composable
internal fun Modifier.libraryOverlayInsets(
    paddingValues: PaddingValues,
    extraTop: Dp = 0.dp,
    extraBottom: Dp = 0.dp,
): Modifier {
    val layoutDirection = LocalLayoutDirection.current
    return padding(
        start = if (LocalScaffoldIncludesStartPadding.current) {
            paddingValues.calculateStartPadding(layoutDirection)
        } else {
            0.dp
        },
        top = paddingValues.calculateTopPadding() + extraTop,
        end = paddingValues.calculateEndPadding(layoutDirection),
        bottom = paddingValues.calculateBottomPadding() + LocalLibraryBottomContentPadding.current + extraBottom,
    )
}
