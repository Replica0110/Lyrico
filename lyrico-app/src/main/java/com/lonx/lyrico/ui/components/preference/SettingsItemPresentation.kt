package com.lonx.lyrico.ui.components.preference

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone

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
