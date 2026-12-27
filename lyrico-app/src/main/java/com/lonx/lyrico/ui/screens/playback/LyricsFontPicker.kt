@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.playback

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.PlaybackLyricsFont
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.ItemContainer
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import top.yukonga.miuix.kmp.basic.BasicComponent

internal fun TextStyle.withLyricsFont(font: PlaybackLyricsFont, bold: Boolean) = copy(
    fontFamily = when (font) {
        PlaybackLyricsFont.DEFAULT -> fontFamily
        PlaybackLyricsFont.SERIF -> FontFamily.Serif
        PlaybackLyricsFont.MONOSPACE -> FontFamily.Monospace
    },
    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
)

@Composable
internal fun LyricsFontPicker(
    selected: PlaybackLyricsFont,
    bold: Boolean,
    body: TextStyle,
    onSelect: (PlaybackLyricsFont) -> Unit,
) {
    val title = stringResource(R.string.playback_font)
    val options: @Composable () -> Unit = {
        val colors = PillButtonDefaults.colors()
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(IntrinsicSize.Min).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (font in PlaybackLyricsFont.entries) {
                val checked = font == selected
                val text = body.withLyricsFont(font, bold).copy(
                    color = colors.contentColor(selected = checked, enabled = true), textAlign = TextAlign.Center,
                )
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp))
                        .background(colors.containerColor(selected = checked, enabled = true))
                        .selectable(selected = checked, role = Role.RadioButton) { if (!checked) onSelect(font) }
                        .padding(vertical = 8.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    // 系统中文字体可能回退到同一字形，拉丁字母能直接看出字体差异。
                    BasicText(
                        stringResource(R.string.playback_font_sample), Modifier.clearAndSetSemantics {},
                        style = text.copy(fontSize = 23.sp, lineHeight = 28.sp),
                    )
                    BasicText(stringResource(font.labelRes), style = text.copy(fontSize = 13.sp, lineHeight = 19.sp))
                }
            }
        }
    }
    when (LocalUiEngine.current) {
        UiEngine.MIUIX -> BasicComponent(title = title, bottomAction = options)
        UiEngine.SALT -> ItemContainer {
            Column(Modifier.fillMaxWidth()) {
                Text(title, style = SaltTheme.textStyles.main)
                options()
            }
        }
    }
}
