package com.lonx.lyrico.ui.screens.plugin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.plugin.PluginConfigField
import com.lonx.lyrico.data.plugin.PluginConfigFieldType
import com.lonx.lyrico.data.plugin.isSatisfied
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.editor.rememberEditorTextFieldState
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.SaltTextInput
import com.lonx.lyrico.ui.theme.LocalUiEngine
import dev.jeziellago.compose.markdowntext.MarkdownText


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
