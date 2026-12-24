@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.plugin

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.overscroll
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.plugin.PluginConfigField
import com.lonx.lyrico.data.plugin.PluginConfigFieldType
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.PluginConfigIllustration
import com.lonx.lyrico.ui.components.plugin.labelRes
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.moriafly.salt.ui.ItemDropdown
import com.moriafly.salt.ui.ItemOuterTip
import com.moriafly.salt.ui.ItemOuterTitle
import com.moriafly.salt.ui.ItemSwitcher
import com.moriafly.salt.ui.ItemValue
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.innerPadding
import com.moriafly.salt.ui.popup.PopupMenuItem
import com.moriafly.salt.ui.screen.ScreenCard


@Composable
internal fun PluginConfigSalt(
    title: String,
    uiState: SearchSourceConfigUiState,
    hasConfigContent: Boolean,
    onSave: () -> Unit,
    onBack: () -> Unit,
    onValueChange: (String, String) -> Unit,
) {
    PageScaffold(
        title = title,
        onBack = onBack,
        actions = { SaltIconButton(LucideIcons.Check, stringResource(R.string.source_config_save), onClick = onSave) },
    ) { paddingValues ->
        // Salt 的 verticalScroll 默认没有过度滚动，短内容时拖不动；挂上 Cupertino 效果对齐列表页。
        val overscrollEffect = rememberOverscrollEffect()
        Column(
            Modifier.then(if (overscrollEffect != null) Modifier.overscroll(overscrollEffect) else Modifier)
                .fillMaxSize().verticalScroll(rememberScrollState())
                .padding(scaffoldContentPadding(paddingValues, bottomExtra = 12.dp))
        ) {
            if (uiState.errorMessage != null) {
                Text(
                    text = stringResource(R.string.source_config_invalid_source),
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    textAlign = TextAlign.Center,
                    style = SaltTheme.textStyles.main,
                    color = SaltTheme.colors.subText
                )
                return@PageScaffold
            }
            PluginConfigSourceInfoSalt(uiState)
            if (!hasConfigContent) {
                IllustratedEmptyState(
                    illustration = { PluginConfigIllustration(it) },
                    title = stringResource(R.string.source_config_empty),
                    modifier = Modifier.fillMaxWidth(),
                )
                return@PageScaffold
            }
            if (!uiState.pluginEnabled) {
                ItemOuterTip(text = stringResource(R.string.source_config_plugin_disabled_hint))
            }
            PluginConfigFormItems(uiState.configFields, uiState.values, uiState.validationErrors, onValueChange)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
internal fun PluginConfigGroupSalt(title: String, content: @Composable () -> Unit) {
    ItemOuterTitle(text = title)
    // ScreenCard 自带外边距，不再叠加，否则分组标题离上一组内容的距离会翻倍。
    ScreenCard { content() }
}

@Composable
internal fun PluginConfigFormItemSalt(
    field: PluginConfigField,
    value: String,
    error: String?,
    onValueChange: (String) -> Unit
) {
    when (field.type) {
        PluginConfigFieldType.SWITCH -> ItemSwitcher(
            state = value.toBooleanStrictOrNull() ?: false,
            onChange = { onValueChange(it.toString()) },
            text = field.title,
            sub = error ?: field.summary
        )
        PluginConfigFieldType.DROPDOWN -> {
            val selectedIndex = field.options.indexOfFirst { it.value == value }.coerceAtLeast(0)
            ItemDropdown(
                text = field.title,
                sub = error ?: field.summary,
                value = field.options.getOrNull(selectedIndex)?.label.orEmpty(),
                enabled = field.options.isNotEmpty()
            ) {
                field.options.forEachIndexed { index, option ->
                    PopupMenuItem(
                        text = option.label,
                        sub = option.summary.takeIf { it.isNotBlank() },
                        selected = index == selectedIndex,
                        onClick = { state.dismiss(); onValueChange(option.value) }
                    )
                }
            }
        }
        PluginConfigFieldType.TEXT,
        PluginConfigFieldType.TEXTAREA,
        PluginConfigFieldType.PASSWORD,
        PluginConfigFieldType.NUMBER -> {
            var passwordVisible by androidx.compose.runtime.saveable.rememberSaveable(field.key) {
                androidx.compose.runtime.mutableStateOf(false)
            }
            val isPassword = field.type == PluginConfigFieldType.PASSWORD
            val keyboardOptions = if (field.type == PluginConfigFieldType.NUMBER) {
                androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
            } else androidx.compose.foundation.text.KeyboardOptions.Default
            val inputState = com.lonx.lyrico.ui.components.editor.rememberEditorTextFieldState(value, onValueChange)
            val lineLimits = if (field.type == PluginConfigFieldType.TEXTAREA) {
                androidx.compose.foundation.text.input.TextFieldLineLimits.MultiLine(minHeightInLines = 2, maxHeightInLines = 8)
            } else androidx.compose.foundation.text.input.TextFieldLineLimits.SingleLine
            val numberInputTransformation = if (field.type == PluginConfigFieldType.NUMBER) {
                androidx.compose.foundation.text.input.InputTransformation {
                    val digits = asCharSequence().filter(Char::isDigit)
                    if (digits.length != length) replace(0, length, digits)
                }
            } else null
            com.lonx.lyrico.ui.components.input.SaltTextInput(
                state = inputState,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                backgroundColor = SaltTheme.colors.background,
                label = field.title,
                summary = field.summary,
                error = error,
                keyboardOptions = keyboardOptions,
                lineLimits = lineLimits,
                secure = isPassword,
                passwordVisible = passwordVisible,
                inputTransformation = numberInputTransformation,
                actionContent = if (isPassword) {
                    {
                        SaltIconButton(
                            icon = if (passwordVisible) LucideIcons.EyeOff else LucideIcons.Eye,
                            label = stringResource(if (passwordVisible) R.string.password_hide else R.string.password_show),
                            onClick = { passwordVisible = !passwordVisible },
                            size = 32.dp, iconSize = 18.dp,
                        )
                    }
                } else null,
            )
        }
        PluginConfigFieldType.MARKDOWN -> {
            val markdown = field.defaultValue.ifBlank { field.summary }
            if (!markdown.isNullOrEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().innerPadding(),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                ) {
                    field.title.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = SaltTheme.textStyles.main, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    }
                    dev.jeziellago.compose.markdowntext.MarkdownText(
                        modifier = Modifier.fillMaxWidth(),
                        markdown = markdown,
                        linkColor = SaltTheme.colors.highlight,
                        style = SaltTheme.textStyles.main.copy(color = SaltTheme.colors.text)
                    )
                }
            }
        }
    }
}

@Composable
private fun PluginConfigSourceInfoSalt(uiState: SearchSourceConfigUiState) {
    val sourceTypeLabels = uiState.sourceTypes.map { stringResource(it.labelRes()) }
    val typeText = stringResource(
        R.string.plugin_type_with_value,
        sourceTypeLabels.joinToString(" / ")
    )
    val apiText = stringResource(R.string.plugin_api_versions_with_value, uiState.apiVersion, uiState.minHostApiVersion)
    ScreenCard {
        ItemValue(text = typeText, sub = apiText)
        SelectionContainer {
            ItemValue(text = stringResource(R.string.plugin_update_url), sub = uiState.updateUrl ?: "—")
            uiState.installSourceUrl?.let {
                ItemValue(text = stringResource(R.string.plugin_install_source), sub = it)
            }
        }
    }
}
