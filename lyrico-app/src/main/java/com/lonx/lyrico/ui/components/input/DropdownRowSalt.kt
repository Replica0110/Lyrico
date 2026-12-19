@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.input

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.moriafly.salt.ui.ItemDropdown
import com.moriafly.salt.ui.popup.PopupMenuItem

/** 默认显示选中项的文本，可用 [valueText] 单独指定右侧值。 */
@Composable
internal fun SaltDropdownRow(
    title: String,
    labels: List<String>,
    selectedIndex: Int,
    sub: String? = null,
    icon: ImageVector? = null,
    tone: PreferenceIconTone = PreferenceIconTone.Tools,
    enabled: Boolean = true,
    valueText: String? = null,
    onSelectedIndexChange: (Int) -> Unit,
) {
    ItemDropdown(
        text = title,
        value = valueText ?: labels.getOrNull(selectedIndex).orEmpty(),
        sub = sub,
        enabled = enabled,
        iconPainter = icon?.let { rememberVectorPainter(it) },
        iconColor = tone.color(),
    ) {
        labels.forEachIndexed { index, label ->
            PopupMenuItem(
                text = label,
                selected = index == selectedIndex,
                onClick = {
                    state.dismiss()
                    onSelectedIndexChange(index)
                },
            )
        }
    }
}
