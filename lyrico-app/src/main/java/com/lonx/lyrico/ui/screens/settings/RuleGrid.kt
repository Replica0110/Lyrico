@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.TextRule
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.Icon as SaltIcon
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text as SaltText
import com.moriafly.salt.ui.icons.Check
import com.moriafly.salt.ui.icons.SaltIcons
import com.moriafly.salt.ui.icons.Uncheck
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun RuleGrid(
    group: RuleGroup,
    rules: List<TextRule>,
    deletionIds: Set<String>?,
    onCheckedChange: (String, Boolean) -> Unit,
    onEdit: (String) -> Unit,
) {
    val gap = 6.dp
    val textWidth = when (group) {
        RuleGroup.Separators -> 54.dp
        RuleGroup.LyricsCleanup -> 92.dp
        RuleGroup.NoSplitArtists -> 196.dp
    }
    val minWidth = 42.dp + textWidth * LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth().padding(12.dp)) {
        val columns = ((maxWidth + gap) / (minWidth + gap)).toInt().coerceAtLeast(1)
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            rules.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { rule ->
                        key(rule.id) {
                            RuleItem(
                                text = rule.value.trim(),
                                checked = deletionIds?.contains(rule.id) ?: rule.enabled,
                                separator = group == RuleGroup.Separators,
                                onCheckedChange = { onCheckedChange(rule.id, it) },
                                onEdit = if (deletionIds == null) ({ onEdit(rule.id) }) else null,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun RuleItem(
    text: String,
    checked: Boolean,
    separator: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val symbol = separator && text.length == 1
    val salt = LocalUiEngine.current == UiEngine.SALT
    val color = if (salt) SaltTheme.colors.text else MiuixTheme.colorScheme.onSurface
    val secondary = if (salt) SaltTheme.colors.subText else MiuixTheme.colorScheme.onSurfaceVariantSummary
    val selecting = onEdit == null
    val background = if (selecting && checked) {
        (if (salt) SaltTheme.colors.highlight else MiuixTheme.colorScheme.primary).copy(alpha = 0.12f)
    } else color.copy(alpha = 0.045f)
    val toggle = Modifier.toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
    Row(
        modifier = modifier.clip(RoundedCornerShape(12.dp)).background(background)
            .then(if (selecting) toggle else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(36.dp).then(
                if (selecting) Modifier else toggle.semantics { contentDescription = text }
            ),
            contentAlignment = Alignment.Center,
        ) {
            if (salt) {
                SaltIcon(
                    painter = rememberVectorPainter(if (checked) SaltIcons.Check else SaltIcons.Uncheck),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = if (checked) SaltTheme.colors.highlight else secondary,
                )
            } else {
                // Miuix 强制使用原始尺寸，仅缩小图形，保留外层的勾选区域。
                Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.scale(0.65f))
            }
        }
        val edit = if (onEdit == null) Modifier else Modifier.clickable(
            role = Role.Button, onClickLabel = stringResource(R.string.common_edit), onClick = onEdit,
        )
        Box(
            modifier = Modifier.weight(1f).then(edit)
                .heightIn(min = 36.dp)
                .padding(end = 6.dp),
            contentAlignment = if (separator) Alignment.Center else Alignment.CenterStart,
        ) {
            val labelColor = if (checked || selecting) color else secondary
            if (salt) {
                SaltText(
                    text = text,
                    color = labelColor,
                    style = if (symbol) SaltTheme.textStyles.main else SaltTheme.textStyles.sub,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = text,
                    color = labelColor,
                    style = if (symbol) MiuixTheme.textStyles.body1 else MiuixTheme.textStyles.footnote1,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
