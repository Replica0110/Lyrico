package com.lonx.lyrico.ui.components.plugin

/** 更新源列表项的中性描述，由主题实现渲染为各自的选择控件。 */
internal data class PluginUpdateSourceEntry(
    val title: String,
    val summary: String,
    val selected: Boolean,
    val onSelect: () -> Unit,
)
