package com.lonx.lyrico.ui.components.bar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AlphabetSideBarIndicatorMiuix(
    item: AlphabetSideBarItem?,
    visible: Boolean
) {
    AnimatedVisibility(
        visible = visible && item != null,
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut()
    ) {
        if (item != null) {
            Box(
                modifier = Modifier
                    .width(50.dp)
                    .height(50.dp)
                    .background(
                        color = MiuixTheme.colorScheme.primary,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                when (item) {
                    AlphabetSideBarItem.ScrollTop -> {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_up_24dp),
                            modifier = Modifier.size(30.dp),
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onPrimary
                        )
                    }

                    is AlphabetSideBarItem.Section -> {
                        Text(
                            text = item.value,
                            style = MiuixTheme.textStyles.title1,
                            color = MiuixTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AlphabetSideBarCellMiuix(
    item: AlphabetSideBarItem,
    selected: Boolean,
    size: Dp
) {
    // 字号随格位高度推导（最小格仅 10dp），是布局约束而非照搬某个引擎的主题字号。
    val fontSize = when {
        size < 15.dp -> 6.sp
        size < 20.dp -> 9.sp
        size < 24.dp -> 10.sp
        else -> 12.sp
    }
    val iconSize = when {
        size < 15.dp -> size * 0.78f
        size < 20.dp -> size * 0.70f
        size < 24.dp -> size * 0.66f
        else -> size * 0.62f
    }
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        when (item) {
            AlphabetSideBarItem.ScrollTop -> {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_up_24dp),
                    contentDescription = null,
                    tint = if (selected) {
                        MiuixTheme.colorScheme.primary
                    } else {
                        MiuixTheme.colorScheme.onSurfaceContainer
                    },
                    modifier = Modifier.size(iconSize)
                )
            }

            is AlphabetSideBarItem.Section -> {
                Text(
                    text = item.value,
                    style = MiuixTheme.textStyles.body2.copy(fontSize = fontSize),
                    color = if (selected) {
                        MiuixTheme.colorScheme.primary
                    } else {
                        MiuixTheme.colorScheme.onSurfaceContainer
                    },
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}
