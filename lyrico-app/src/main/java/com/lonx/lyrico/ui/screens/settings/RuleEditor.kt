@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.ArtistSplitConfig
import com.lonx.lyrico.data.settings.SettingsDefaults
import com.lonx.lyrico.data.settings.TextRule
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.domain.artist.normalizedArtistKey
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.text.AppText
import com.lonx.lyrico.ui.components.text.AppTextTone
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.SaltTheme
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal enum class RuleGroup(
    val add: Setting,
    val delete: Setting,
    val reset: Setting,
    @param:StringRes val editTitle: Int,
    @param:StringRes val inputHint: Int,
    val defaults: List<TextRule>,
    @param:StringRes val hint: Int? = null,
) {
    LyricsCleanup(
        Setting.AddRule, Setting.DeleteRules, Setting.ResetRules,
        R.string.edit_non_lyrics_cleanup_rule, R.string.non_lyrics_cleanup_rule_input_hint,
        SettingsDefaults.LYRICS_TAG_LINE_KEYWORDS.map { TextRule(it, id = it) },
        hint = R.string.non_lyrics_cleanup_rules_hint,
    ),
    Separators(
        Setting.AddSeparator, Setting.DeleteSeparators, Setting.ResetSeparators,
        R.string.edit_custom_separator, R.string.separator_input_hint,
        ArtistSplitConfig.DEFAULT_SEPARATORS,
    ),
    NoSplitArtists(
        Setting.AddNoSplitArtist, Setting.DeleteNoSplitArtists, Setting.ResetNoSplitArtists,
        R.string.edit_no_split_artist, R.string.artist_name_input_hint,
        ArtistSplitConfig.DEFAULT_NO_SPLIT_ARTISTS,
    );

    private fun matchKey(value: String): String = when (this) {
        NoSplitArtists -> value.normalizedArtistKey()
        LyricsCleanup, Separators -> value.trim().lowercase()
    }

    fun validatedValue(input: String, rules: List<TextRule>, editingId: String?): String? {
        val key = matchKey(input)
        if (key.isEmpty() || '\n' in input || '\r' in input) return null
        if (rules.any { it.id != editingId && matchKey(it.value) == key }) return null
        // “ feat. ”等分隔符的前后空格参与匹配。
        return if (this == Separators) input else input.trim()
    }
}

internal sealed interface RuleChange {
    data class SetEnabled(val id: String, val enabled: Boolean) : RuleChange
    data class Save(val id: String?, val value: String) : RuleChange
    data class Delete(val ids: Set<String>) : RuleChange
    data class Reset(val group: RuleGroup) : RuleChange

    fun applyTo(rules: List<TextRule>): List<TextRule> = when (this) {
        is SetEnabled -> rules.map { if (it.id == id) it.copy(enabled = enabled) else it }
        is Save -> if (id == null) {
            rules + TextRule(value)
        } else {
            rules.map { if (it.id == id) it.copy(value = value) else it }
        }
        is Delete -> rules.filterNot { it.id in ids }
        is Reset -> group.defaults
    }
}

internal fun SettingsItemsScope.ruleSection(
    group: RuleGroup,
    rules: List<TextRule>,
    onChange: (RuleChange) -> Unit,
) {
    section(group.add.section) {
        RuleEditor(group, rules, onChange)
    }
}

@Composable
private fun SettingsItemsScope.RuleEditor(
    group: RuleGroup,
    rules: List<TextRule>,
    onChange: (RuleChange) -> Unit,
) {
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    // null 表示正常编辑。进入删除模式时从空集合开始，不沿用规则的启用状态。
    var deletionIds by rememberSaveable { mutableStateOf<Set<String>?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val selected = deletionIds
    BackHandler(enabled = selected != null && !confirmDelete) { deletionIds = null }

    val hint = when {
        selected == null -> group.hint?.let { stringResource(it) }
        selected.isEmpty() -> stringResource(R.string.rule_delete_hint)
        else -> stringResource(R.string.rule_delete_selected, selected.size)
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 6.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.Top,
    ) {
        if (!hint.isNullOrBlank()) {
            AppText(
                text = hint,
                tone = AppTextTone.Secondary,
                modifier = Modifier.weight(1f).padding(top = 10.dp, end = 6.dp),
            )
        }
        if (selected == null) {
            RuleAction(
                group.reset.icon(), stringResource(group.reset.title), targetModifier(group.reset),
                enabled = rules != group.defaults,
            ) { confirmReset = true }
            RuleAction(
                group.delete.icon(), stringResource(group.delete.title), targetModifier(group.delete),
                enabled = rules.isNotEmpty(),
            ) { deletionIds = emptySet() }
            RuleAction(LucideIcons.Plus, stringResource(group.add.title), targetModifier(group.add)) { editingId = "" }
        } else {
            RuleAction(LucideIcons.Close, stringResource(R.string.cancel)) { deletionIds = null }
            RuleAction(
                LucideIcons.Trash, stringResource(R.string.common_delete),
                enabled = selected.isNotEmpty(), destructive = true,
            ) { confirmDelete = true }
        }
    }
    if (rules.isEmpty()) {
        AppText(
            text = stringResource(R.string.rule_group_empty),
            tone = AppTextTone.Secondary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    } else {
        RuleGrid(
            group = group,
            rules = rules,
            deletionIds = selected,
            onCheckedChange = { id, checked ->
                val current = deletionIds
                if (current == null) {
                    onChange(RuleChange.SetEnabled(id, checked))
                } else {
                    deletionIds = if (checked) current + id else current - id
                }
            },
            onEdit = { editingId = it },
        )
    }
    val reset = stringResource(group.reset.title)
    YesNoDialog(
        show = confirmReset,
        title = reset,
        summary = stringResource(R.string.rule_group_reset_message, stringResource(group.reset.section.title)),
        confirmText = reset,
        onDismissRequest = { confirmReset = false },
        onConfirm = { onChange(RuleChange.Reset(group)) },
    )

    val original = rules.firstOrNull { it.id == editingId }
    SettingsValueDialog(
        show = editingId == "" || original != null,
        title = stringResource(if (original == null) group.add.title else group.editTitle),
        initialValue = original?.value.orEmpty(),
        hint = stringResource(group.inputHint),
        invalidMessage = stringResource(R.string.invalid_or_duplicate_rule),
        keyboardType = KeyboardType.Text,
        trimInput = false,
        parseValue = { group.validatedValue(it, rules, original?.id) },
        onDismiss = { editingId = null },
        onSave = { value ->
            if (value != original?.value) onChange(RuleChange.Save(original?.id, value))
        },
    )
    val pending = if (confirmDelete && selected != null) rules.filter { it.id in selected } else emptyList()
    val lyrics = group == RuleGroup.LyricsCleanup
    YesNoDialog(
        show = pending.isNotEmpty(),
        title = stringResource(group.delete.title),
        summary = when (pending.size) {
            0 -> null
            1 -> stringResource(
                if (lyrics) R.string.non_lyrics_cleanup_delete_rule_message else R.string.artist_split_delete_rule_message,
                pending.single().value.trim(),
            )
            else -> stringResource(
                if (lyrics) R.string.delete_cleanup_rules_message else R.string.delete_artist_rules_message,
                pending.size,
            )
        },
        confirmText = stringResource(R.string.common_delete),
        onDismissRequest = { confirmDelete = false },
        onConfirm = {
            onChange(RuleChange.Delete(pending.mapTo(mutableSetOf()) { it.id }))
            deletionIds = null
        },
    )
}

@Composable
private fun RuleAction(
    icon: ImageVector,
    description: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    Box(modifier) {
        if (LocalUiEngine.current == UiEngine.SALT) {
            SaltIconButton(
                icon, description, onClick,
                enabled = enabled,
                iconSize = 20.dp,
                tint = if (destructive && enabled) SaltTheme.colors.error else SaltTheme.colors.text,
            )
        } else {
            IconButton(onClick = onClick, enabled = enabled) {
                Icon(
                    icon, description, modifier = Modifier.size(20.dp),
                    tint = when {
                        !enabled -> MiuixTheme.colorScheme.disabledOnSurface
                        destructive -> MiuixTheme.colorScheme.error
                        else -> MiuixTheme.colorScheme.onSurface
                    },
                )
            }
        }
    }
}
