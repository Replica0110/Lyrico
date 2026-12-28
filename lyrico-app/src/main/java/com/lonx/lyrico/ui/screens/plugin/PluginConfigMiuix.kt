package com.lonx.lyrico.ui.screens.plugin

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.plugin.PluginConfigField
import com.lonx.lyrico.data.plugin.PluginConfigFieldType
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.card.MiuixPageCard
import com.lonx.lyrico.ui.components.editor.rememberEditorTextFieldState
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.MiuixDropdownPreference
import com.lonx.lyrico.ui.components.input.miuixPageTextFieldColors
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.PluginConfigIllustration
import com.lonx.lyrico.ui.components.plugin.labelRes
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.pageOverscrollMiuix
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import dev.jeziellago.compose.markdowntext.MarkdownText
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic


@Composable
internal fun PluginConfigMiuix(
    title: String,
    uiState: SearchSourceConfigUiState,
    hasConfigContent: Boolean,
    onSave: () -> Unit,
    onBack: () -> Unit,
    onValueChange: (String, String) -> Unit,
) {
    val scrollState = rememberScrollState()
    val topAppBarScrollBehavior = rememberPageScrollBehavior { scrollState.canScrollBackward }
    PageScaffold(
        title = title,
        onBack = onBack,
        miuixTopBar = {
            MiuixTopAppBar(
                color = Color.Transparent,
                defaultWindowInsetsPadding = false,
                title = title,
                navigationIcon = {
                    MiuixTopBarIconButton(onClick = onBack) {
                        Icon(LucideIcons.ArrowLeft, stringResource(R.string.action_back))
                    }
                },
                actions = {
                    MiuixTopBarIconButton(onClick = onSave) {
                        Icon(LucideIcons.Check, stringResource(R.string.source_config_save))
                    }
                },
                scrollBehavior = topAppBarScrollBehavior
            )
        }
    ) { paddingValues ->
        Column(
            Modifier.fillMaxSize().scrollEndHaptic().pageOverscrollMiuix(topAppBarScrollBehavior)
                .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
                .imePadding().verticalScroll(scrollState)
                .padding(scaffoldContentPadding(paddingValues, bottomExtra = 12.dp))
        ) {
            if (uiState.errorMessage != null) {
                Text(
                    text = stringResource(R.string.source_config_invalid_source),
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    textAlign = TextAlign.Center,
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions
                )
                return@PageScaffold
            }
            PluginConfigSourceInfoMiuix(uiState)
            if (!hasConfigContent) {
                IllustratedEmptyState(
                    illustration = { PluginConfigIllustration(it) },
                    title = stringResource(R.string.source_config_empty),
                    modifier = Modifier.fillMaxWidth(),
                )
                return@PageScaffold
            }
            if (!uiState.pluginEnabled) {
                MiuixPageCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 8.dp),
                    color = MiuixTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.source_config_plugin_disabled_hint),
                        modifier = Modifier.padding(16.dp),
                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        fontSize = 14.sp
                    )
                }
            }
            PluginConfigFormItems(uiState.configFields, uiState.values, uiState.validationErrors, onValueChange)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
internal fun PluginConfigGroupMiuix(title: String, content: @Composable () -> Unit) {
    SmallTitle(text = title)
    MiuixPageCard(modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp)) { content() }
}

@Composable
internal fun PluginConfigFormItemMiuix(
    field: PluginConfigField,
    value: String,
    error: String?,
    onValueChange: (String) -> Unit
) {
    when (field.type) {
        PluginConfigFieldType.SWITCH -> SwitchPreference(
            title = field.title,
            summary = error ?: field.summary,
            checked = value.toBooleanStrictOrNull() ?: false,
            onCheckedChange = { onValueChange(it.toString()) }
        )
        PluginConfigFieldType.DROPDOWN -> {
            val selectedIndex = field.options.indexOfFirst { it.value == value }.coerceAtLeast(0)
            val entry = remember(field.options, selectedIndex, onValueChange) {
                DropdownEntry(items = field.options.mapIndexed { index, option ->
                    DropdownItem(
                        text = option.label,
                        summary = option.summary.takeIf { it.isNotBlank() },
                        selected = index == selectedIndex,
                        onClick = { onValueChange(option.value) }
                    )
                })
            }
            MiuixDropdownPreference(
                title = field.title,
                summary = error ?: field.summary,
                entry = entry,
                enabled = field.options.isNotEmpty(),
                collapseOnSelection = true
            )
        }
        PluginConfigFieldType.TEXT,
        PluginConfigFieldType.TEXTAREA,
        PluginConfigFieldType.PASSWORD,
        PluginConfigFieldType.NUMBER -> {
            var passwordVisible by rememberSaveable(field.key) { mutableStateOf(false) }
            val isPassword = field.type == PluginConfigFieldType.PASSWORD
            val keyboardOptions = if (field.type == PluginConfigFieldType.NUMBER) KeyboardOptions(keyboardType = KeyboardType.Number)
            else KeyboardOptions.Default
            val inputState = rememberEditorTextFieldState(value, onValueChange)
            val lineLimits = if (field.type == PluginConfigFieldType.TEXTAREA) {
                TextFieldLineLimits.MultiLine(minHeightInLines = 2, maxHeightInLines = 8)
            } else TextFieldLineLimits.SingleLine
            val numberInputTransformation = if (field.type == PluginConfigFieldType.NUMBER) {
                InputTransformation {
                    val digits = asCharSequence().filter(Char::isDigit)
                    if (digits.length != length) replace(0, length, digits)
                }
            } else null
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                GlassTextField(
                    modifier = Modifier.fillMaxWidth(),
                    state = inputState,
                    colors = miuixPageTextFieldColors(),
                    label = field.title,
                    outputTransformation = if (isPassword && !passwordVisible) {
                        OutputTransformation {
                            // Keep each character boundary available to cursor/selection mapping.
                            for (index in 0 until length) replace(index, index + 1, "•")
                        }
                    } else null,
                    keyboardOptions = keyboardOptions,
                    trailingIcon = if (isPassword) {
                        {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) LucideIcons.EyeOff else LucideIcons.Eye,
                                    contentDescription = stringResource(
                                        if (passwordVisible) R.string.password_hide else R.string.password_show
                                    )
                                )
                            }
                        }
                    } else null,
                    lineLimits = lineLimits,
                    inputTransformation = numberInputTransformation,
                )
                error?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, fontSize = MiuixTheme.textStyles.footnote1.fontSize, color = MiuixTheme.colorScheme.error)
                }
                field.summary?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, fontSize = MiuixTheme.textStyles.footnote1.fontSize, color = MiuixTheme.colorScheme.onSurfaceVariantActions)
                }
            }
        }
        PluginConfigFieldType.MARKDOWN -> {
            val markdown = field.defaultValue.ifBlank { field.summary }
            if (!markdown.isNullOrEmpty()) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                ) {
                    field.title.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.SemiBold)
                    }
                    MarkdownText(
                        modifier = Modifier.fillMaxWidth(),
                        markdown = markdown,
                        linkColor = MiuixTheme.colorScheme.primary,
                        style = MiuixTheme.textStyles.body2.copy(color = MiuixTheme.colorScheme.onSurface)
                    )
                }
            }
        }
    }
}

@Composable
private fun PluginConfigSourceInfoMiuix(uiState: SearchSourceConfigUiState) {
    val sourceTypeLabels = uiState.sourceTypes.map { stringResource(it.labelRes()) }
    val typeText = stringResource(
        R.string.plugin_type_with_value,
        sourceTypeLabels.joinToString(" / ")
    )
    val apiText = stringResource(R.string.plugin_api_versions_with_value, uiState.apiVersion, uiState.minHostApiVersion)
    MiuixPageCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 8.dp),
        color = MiuixTheme.colorScheme.secondaryContainer
    ) {
        Column(Modifier.padding(16.dp)) {
            if (uiState.sourceTypes.isNotEmpty()) {
                Text(typeText, color = MiuixTheme.colorScheme.onSurfaceVariantActions, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
            }
            Text(apiText, color = MiuixTheme.colorScheme.onSurfaceVariantActions, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.plugin_update_url), fontSize = 13.sp, color = MiuixTheme.colorScheme.onSurfaceVariantActions)
            SelectionContainer { Text(uiState.updateUrl ?: "—", fontSize = 13.sp) }
            uiState.installSourceUrl?.let {
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.plugin_install_source), fontSize = 13.sp, color = MiuixTheme.colorScheme.onSurfaceVariantActions)
                SelectionContainer { Text(it, fontSize = 13.sp) }
            }
        }
    }
}
