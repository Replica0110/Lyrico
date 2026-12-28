package com.lonx.lyrico.ui.components.input

import androidx.compose.runtime.Composable
import com.lonx.lyrico.ui.components.effect.LocalMiuixPageBackdrop
import top.yukonga.miuix.kmp.basic.TextFieldColors
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.glass.GlassTextFieldDefaults

/** 保持同一个输入节点，切换材质时保留焦点、选区和输入法状态。 */
@Composable
internal fun miuixPageTextFieldColors(): TextFieldColors =
    if (LocalMiuixPageBackdrop.current != null) GlassTextFieldDefaults.textFieldColors()
    else TextFieldDefaults.textFieldColors()
