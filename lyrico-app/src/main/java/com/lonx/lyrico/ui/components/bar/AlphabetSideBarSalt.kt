@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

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
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Icon as SaltIcon
import com.moriafly.salt.ui.Text as SaltText

@Composable
internal fun AlphabetSideBarIndicatorSalt(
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
                        color = SaltTheme.colors.highlight ,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                when (item) {
                    AlphabetSideBarItem.ScrollTop -> {
                        SaltIcon(
                            painter = painterResource(R.drawable.ic_arrow_up_24dp),
                            modifier = Modifier.size(30.dp),
                            contentDescription = null,
                            tint = SaltTheme.colors.onHighlight
                        )
                    }

                    is AlphabetSideBarItem.Section -> {
                        SaltText(
                            text = item.value,
                            style = SaltTheme.textStyles.main.copy(
                                fontSize = 30.sp,
                                lineHeight = 36.sp
                            ),
                            color = SaltTheme.colors.onHighlight,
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
internal fun AlphabetSideBarCellSalt(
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
                SaltIcon(
                    painter = painterResource(R.drawable.ic_arrow_up_24dp),
                    contentDescription = null,
                    tint = if (selected) {
                        SaltTheme.colors.highlight
                    } else {
                        SaltTheme.colors.subText
                    },
                    modifier = Modifier.size(iconSize)
                )
            }

            is AlphabetSideBarItem.Section -> {
                SaltText(
                    text = item.value,
                    style = SaltTheme.textStyles.sub.copy(fontSize = fontSize),
                    color = if (selected) {
                        SaltTheme.colors.highlight
                    } else {
                        SaltTheme.colors.subText
                    },
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}
