package com.lonx.lyrico.ui.screens.plugin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.plugin.PluginConfigField
import com.lonx.lyrico.data.plugin.isSatisfied
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine


@Composable
internal fun PluginConfigFormItems(
    fields: List<PluginConfigField>,
    values: Map<String, String>,
    validationErrors: Map<String, String>,
    onValueChange: (String, String) -> Unit
) {
    if (fields.isEmpty()) return
    val salt = LocalUiEngine.current == UiEngine.SALT
    val grouped = fields.groupBy { it.group.ifBlank { DEFAULT_CONFIG_GROUP } }
    grouped.forEach { (group, groupFields) ->
        if (groupFields.none { it.dependency.isSatisfied(values) }) return@forEach
        val groupTitle = if (group == DEFAULT_CONFIG_GROUP) stringResource(R.string.source_config_basic)
        else groupFields.first().groupTitle ?: group
        val fieldsContent: @Composable () -> Unit = {
            Column(Modifier.animateContentSize()) {
                groupFields.forEach { field ->
                    AnimatedVisibility(visible = field.dependency.isSatisfied(values)) {
                        PluginConfigFormItem(
                            field = field,
                            value = values[field.key].orEmpty(),
                            error = validationErrors[field.key],
                            onValueChange = { onValueChange(field.key, it) }
                        )
                    }
                }
            }
        }
        if (salt) PluginConfigGroupSalt(groupTitle, fieldsContent)
        else PluginConfigGroupMiuix(groupTitle, fieldsContent)
    }
}

@Composable
private fun PluginConfigFormItem(
    field: PluginConfigField,
    value: String,
    error: String?,
    onValueChange: (String) -> Unit
) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        PluginConfigFormItemSalt(field, value, error, onValueChange)
    } else {
        PluginConfigFormItemMiuix(field, value, error, onValueChange)
    }
}

private const val DEFAULT_CONFIG_GROUP = "__basic__"
