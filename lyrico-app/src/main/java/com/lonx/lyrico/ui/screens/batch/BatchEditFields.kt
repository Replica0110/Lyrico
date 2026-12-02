package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.editor.rememberEditorTextFieldState
import com.lonx.lyrico.ui.theme.LocalUiEngine

/**
 * 单首歌的字段编辑控件：文本字段、自定义标签、封面、评级，以及承载它们的卡片。
 * 每项都自带 Salt 与 Miuix 两套实现，调用方只传状态与回调。
 */

/**
 * 单个标签编辑字段
 * value 为 "<keep>" 时表示不修改该字段
 */
@Composable
internal fun BatchEditFieldItem(
    field: BatchEditField,
    value: String,
    onValueChange: (String) -> Unit,
    onSelectFromSongs: () -> Unit,
    isMultiline: Boolean = false
) {
    val fieldState = rememberEditorTextFieldState(value, onValueChange)
    when (LocalUiEngine.current) {
        UiEngine.SALT -> BatchEditFieldItemSalt(
            field = field,
            value = value,
            onValueChange = onValueChange,
            onSelectFromSongs = onSelectFromSongs,
            isMultiline = isMultiline,
            fieldState = fieldState,
        )
        UiEngine.MIUIX -> BatchEditFieldItemMiuix(
            field = field,
            value = value,
            onValueChange = onValueChange,
            onSelectFromSongs = onSelectFromSongs,
            isMultiline = isMultiline,
            fieldState = fieldState,
        )
    }
}

/**
 * 自定义标签编辑字段
 */
@Composable
internal fun BatchEditCustomFieldItem(
    keyName: String,
    value: String,
    onValueChange: (String) -> Unit,
    onKeep: () -> Unit,
    onSelectFromSongs: () -> Unit,
) {
    val fieldState = rememberEditorTextFieldState(value, onValueChange)
    when (LocalUiEngine.current) {
        UiEngine.SALT -> BatchEditCustomFieldItemSalt(
            keyName = keyName,
            value = value,
            onValueChange = onValueChange,
            onKeep = onKeep,
            onSelectFromSongs = onSelectFromSongs,
            fieldState = fieldState,
        )
        UiEngine.MIUIX -> BatchEditCustomFieldItemMiuix(
            keyName = keyName,
            value = value,
            onValueChange = onValueChange,
            onKeep = onKeep,
            onSelectFromSongs = onSelectFromSongs,
            fieldState = fieldState,
        )
    }
}

/**
 * 封面编辑区
 */
@Composable
internal fun BatchEditCoverSection(
    coverUri: Any?,
    isRemoved: Boolean,
    onCoverClick: () -> Unit
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> BatchEditCoverSectionSalt(
            coverUri = coverUri,
            isRemoved = isRemoved,
            onCoverClick = onCoverClick,
        )
        UiEngine.MIUIX -> BatchEditCoverSectionMiuix(
            coverUri = coverUri,
            isRemoved = isRemoved,
            onCoverClick = onCoverClick,
        )
    }
}

@Composable
internal fun BatchEditRatingItem(
    rating: Int,
    isModified: Boolean,
    onRatingChange: (Int) -> Unit,
    onRevert: () -> Unit
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> BatchEditRatingItemSalt(
            rating = rating,
            isModified = isModified,
            onRatingChange = onRatingChange,
            onRevert = onRevert,
        )
        UiEngine.MIUIX -> BatchEditRatingItemMiuix(
            rating = rating,
            isModified = isModified,
            onRatingChange = onRatingChange,
            onRevert = onRevert,
        )
    }
}

@Composable
internal fun BatchEditorGroup(content: @Composable ColumnScope.() -> Unit) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> BatchEditorGroupSalt(
            content = content,
        )
        UiEngine.MIUIX -> BatchEditorGroupMiuix(
            content = content,
        )
    }
}
