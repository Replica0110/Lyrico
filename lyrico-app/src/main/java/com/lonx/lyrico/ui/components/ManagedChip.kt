package com.lonx.lyrico.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine

/** 胶囊换行网格，规则类页面共用。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipGrid(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

/** 沿用艺术家拆分规则的胶囊样式，移除边框与勾选圈。 */
@Composable
fun ManagedChip(
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> ManagedChipSalt(text, modifier, onClick, onDelete)
        UiEngine.MIUIX -> ManagedChipMiuix(text, modifier, onClick, onDelete)
    }
}
