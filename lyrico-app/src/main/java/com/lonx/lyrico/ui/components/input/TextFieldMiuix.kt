package com.lonx.lyrico.ui.components.input

import androidx.compose.runtime.Composable
import com.lonx.lyrico.ui.components.effect.LocalMiuixPageBackdrop
import top.yukonga.miuix.kmp.basic.TextFieldColors
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.glass.GlassTextFieldDefaults

/** GlassTextField 委托给 TextField。关闭玻璃时只还原普通配色，避免替换输入节点丢失焦点和选区。 */
@Composable
internal fun miuixPageTextFieldColors(): TextFieldColors =
    if (LocalMiuixPageBackdrop.current != null) GlassTextFieldDefaults.textFieldColors()
    else TextFieldDefaults.textFieldColors()
